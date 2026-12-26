package com.krishinest_ai.backend

import android.util.Log
import com.krishinest_ai.BuildConfig
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.FirebaseAuthClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.CertificatePinner
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp FastAPI client (Sections 3.3, 3.9, 4.2, 4.8, 7.2, 8.5):
 * - Shared connection pool + configurable per-call connect/read timeouts
 * - Optional SHA-256 certificate pinning (primary + backup pin) on release HTTPS hosts
 * - Single-flight 401 token refresh Mutex: refreshes Firebase ID token once across concurrent calls and retries once
 * - Structured X-Request-ID logging without ever logging tokens or personal data
 * - Automatic Idempotency-Key header on mutating writes (POST / PUT / PATCH / DELETE)
 * - 403 role-mismatch hook & friendly 429 rate-limit message
 * - Exposes pagination cursor metadata (X-Next-Cursor / X-Has-More)
 */
class BackendHttpClient {

    data class PageMeta(
        val nextCursor: String?,
        val hasMore: Boolean,
        val requestId: String,
    )

    suspend fun <T> request(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = null,
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 60_000,
        idempotencyKey: String? = null,
        parse: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val fullPath = if (normalizedPath.startsWith(BackendConfig.API_PREFIX) || normalizedPath.startsWith("/health")) {
            normalizedPath
        } else {
            "${BackendConfig.API_PREFIX}$normalizedPath"
        }

        val candidates = BackendConfig.candidateBaseUrls()
        if (candidates.isEmpty()) {
            return@withContext ApiResult.Error(
                message = "HTTPS production server URL is not configured.",
                code = "invalid_release_endpoint",
            )
        }

        val requestId = UUID.randomUUID().toString()
        val effectiveIdempotencyKey = idempotencyKey ?: if (method.uppercase() in MUTATING_METHODS) {
            UUID.randomUUID().toString()
        } else {
            null
        }
        val activeToken = latestRefreshedToken?.takeIf { !token.isNullOrBlank() && token != it } ?: token

        var lastNetworkError: IOException? = null

        for (baseUrl in candidates) {
            try {
                val callClient = sharedClient.newBuilder()
                    .connectTimeout(connectTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
                    .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
                    .build()

                var attemptResult = executeOnce(
                    client = callClient,
                    url = "$baseUrl$fullPath",
                    method = method.uppercase(),
                    token = activeToken,
                    body = body,
                    accept = "application/json",
                    requestId = requestId,
                    idempotencyKey = effectiveIdempotencyKey,
                )

                BackendConfig.markWorking(baseUrl)

                // Single-flight 401 token refresh + single retry (Section 4.2 & 3.9)
                if (attemptResult.code == 401 && !activeToken.isNullOrBlank()) {
                    val refreshed = refreshTokenSingleFlight(failedToken = activeToken)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        attemptResult = executeOnce(
                            client = callClient,
                            url = "$baseUrl$fullPath",
                            method = method.uppercase(),
                            token = refreshed,
                            body = body,
                            accept = "application/json",
                            requestId = requestId,
                            idempotencyKey = effectiveIdempotencyKey,
                        )
                    }
                }

                val code = attemptResult.code
                val text = String(attemptResult.bytes, Charsets.UTF_8)
                lastPageMeta = attemptResult.pageMeta

                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "$method $normalizedPath -> HTTP $code [req=${attemptResult.pageMeta.requestId}]")
                }

                return@withContext if (code in 200..299) {
                    ApiResult.Success(parse(text))
                } else {
                    if (code == 403) {
                        onRoleMismatchDetected?.invoke()
                    }
                    parseErrorEnvelope(code, text)
                }
            } catch (io: IOException) {
                lastNetworkError = io
            } catch (e: Exception) {
                return@withContext ApiResult.Error(
                    message = e.message ?: "Unexpected error",
                    code = "client_error",
                )
            }
        }

        val reason = lastNetworkError?.localizedMessage?.takeIf { it.isNotBlank() }
        ApiResult.Error(
            message = when {
                lastNetworkError is SocketTimeoutException ->
                    "Server is waking up on Render. Please wait a few seconds and retry."
                reason != null ->
                    "Offline — unable to reach backend ($reason)."
                else ->
                    "Offline — showing cached data."
            },
            code = "network_error",
            isNetworkError = true,
        )
    }

    suspend fun requestBytes(
        path: String,
        token: String?,
        accept: String = "application/pdf",
        method: String = "GET",
        body: JSONObject? = null,
    ): ApiResult<ByteArray> = withContext(Dispatchers.IO) {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val fullPath = if (normalizedPath.startsWith(BackendConfig.API_PREFIX)) normalizedPath else "${BackendConfig.API_PREFIX}$normalizedPath"
        val requestId = UUID.randomUUID().toString()
        val activeToken = latestRefreshedToken?.takeIf { !token.isNullOrBlank() && token != it } ?: token
        var lastErr: IOException? = null

        for (baseUrl in BackendConfig.candidateBaseUrls()) {
            try {
                val callClient = sharedClient.newBuilder()
                    .connectTimeout(15_000L, TimeUnit.MILLISECONDS)
                    .readTimeout(60_000L, TimeUnit.MILLISECONDS)
                    .build()

                var attempt = executeOnce(
                    client = callClient,
                    url = "$baseUrl$fullPath",
                    method = method.uppercase(),
                    token = activeToken,
                    body = body,
                    accept = accept,
                    requestId = requestId,
                    idempotencyKey = null,
                )
                BackendConfig.markWorking(baseUrl)

                if (attempt.code == 401 && !activeToken.isNullOrBlank()) {
                    val refreshed = refreshTokenSingleFlight(failedToken = activeToken)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        attempt = executeOnce(
                            client = callClient,
                            url = "$baseUrl$fullPath",
                            method = method.uppercase(),
                            token = refreshed,
                            body = body,
                            accept = accept,
                            requestId = requestId,
                            idempotencyKey = null,
                        )
                    }
                }

                if (attempt.code in 200..299) {
                    return@withContext ApiResult.Success(attempt.bytes)
                }
                val errText = String(attempt.bytes, Charsets.UTF_8)
                return@withContext parseErrorEnvelope(attempt.code, errText)
            } catch (io: IOException) {
                lastErr = io
            } catch (e: Exception) {
                return@withContext ApiResult.Error(e.message ?: "Download failed")
            }
        }
        ApiResult.Error(
            message = if (lastErr is SocketTimeoutException) {
                "Server is waking up on Render. Please wait a few seconds and retry."
            } else {
                lastErr?.localizedMessage ?: "Offline — unable to download file."
            },
            isNetworkError = true,
        )
    }

    private data class RawHttpOutcome(
        val code: Int,
        val bytes: ByteArray,
        val pageMeta: PageMeta,
    )

    private fun executeOnce(
        client: OkHttpClient,
        url: String,
        method: String,
        token: String?,
        body: JSONObject?,
        accept: String,
        requestId: String,
        idempotencyKey: String?,
    ): RawHttpOutcome {
        val reqBody = when {
            body != null -> body.toString().toRequestBody(JSON_MEDIA_TYPE)
            method in METHODS_REQUIRING_BODY -> ByteArray(0).toRequestBody(null)
            else -> null
        }
        val reqBuilder = Request.Builder()
            .url(url)
            .method(method, reqBody)
            .header("Accept", accept)
            .header("User-Agent", "KrishiNestAI-Android/${BuildConfig.VERSION_NAME}")
            .header("X-Request-ID", requestId)
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        if (!idempotencyKey.isNullOrBlank()) {
            reqBuilder.header("Idempotency-Key", idempotencyKey)
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val bytes = resp.body?.bytes() ?: ByteArray(0)
            val cursor = resp.header("X-Next-Cursor")?.takeIf { it.isNotBlank() }
            val hasMore = resp.header("X-Has-More")?.equals("true", ignoreCase = true) == true
            val serverReqId = resp.header("X-Request-ID")?.takeIf { it.isNotBlank() } ?: requestId
            return RawHttpOutcome(
                code = resp.code,
                bytes = bytes,
                pageMeta = PageMeta(cursor, hasMore, serverReqId),
            )
        }
    }

    private fun parseErrorEnvelope(code: Int, text: String): ApiResult.Error {
        val errObj = runCatching { JSONObject(text).optJSONObject("error") }.getOrNull()
        val errCode = errObj?.optString("code")?.takeIf { it.isNotBlank() } ?: "http_$code"
        val fallbackMsg = runCatching { JSONObject(text).optString("detail") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
        val friendlyMsg = when {
            code == 429 || errCode == "rate_limit_exceeded" || errCode == "too_many_attempts" ->
                "Too many attempts. Please wait a minute and try again."
            code == 403 ->
                errObj?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: "Your account permissions changed. Refreshing your role profile."
            else ->
                errObj?.optString("message")?.takeIf { it.isNotBlank() }
                    ?: fallbackMsg
                    ?: "Request failed ($code)"
        }
        return ApiResult.Error(
            message = friendlyMsg,
            code = errCode,
            statusCode = code,
            isRateLimited = code == 429,
        )
    }

    companion object {
        private const val TAG = "KrishiNestHttp"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val MUTATING_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")
        private val METHODS_REQUIRING_BODY = setOf("POST", "PUT", "PATCH")

        private val refreshMutex = Mutex()

        @Volatile
        private var latestRefreshedToken: String? = null

        @Volatile
        var lastPageMeta: PageMeta? = null
            private set

        @Volatile
        var onRoleMismatchDetected: (() -> Unit)? = null

        fun clearCachedAuthState() {
            latestRefreshedToken = null
        }

        private suspend fun refreshTokenSingleFlight(failedToken: String): String? = refreshMutex.withLock {
            val cached = latestRefreshedToken
            if (!cached.isNullOrBlank() && cached != failedToken) {
                return@withLock cached
            }
            val fresh = (FirebaseAuthClient().getCurrentSession(forceRefresh = true) as? ApiResult.Success)
                ?.data
                ?.idToken
                ?.takeIf { it.isNotBlank() }
            if (fresh != null) {
                latestRefreshedToken = fresh
            }
            fresh
        }

        private val sharedClient: OkHttpClient by lazy {
            val builder = OkHttpClient.Builder()
                .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
                .retryOnConnectionFailure(true)

            // Certificate pinning (Section 7.2): active when primary & optional backup SHA-256 pins are configured
            val pin1 = BuildConfig.API_CERT_PIN_SHA256.trim()
            val pin2 = BuildConfig.API_CERT_PIN_BACKUP_SHA256.trim()
            val host = runCatching { URI(BackendConfig.primaryBaseUrl).host }.getOrNull()
            if (!BuildConfig.DEBUG && !host.isNullOrBlank() && pin1.startsWith("sha256/")) {
                val pinner = CertificatePinner.Builder().apply {
                    add(host, pin1)
                    if (pin2.startsWith("sha256/")) add(host, pin2)
                }.build()
                builder.certificatePinner(pinner)
            }
            builder.build()
        }

        /**
         * Safely reads a FastAPI list response whether returned as a plain JSON array
         * or a paginated envelope `{ "items": [...] }`.
         */
        fun parseArray(text: String): JSONArray {
            val trimmed = text.trim()
            if (trimmed.startsWith("[")) return JSONArray(trimmed)
            val obj = JSONObject(trimmed)
            return obj.optJSONArray("items") ?: JSONArray()
        }
    }
}
