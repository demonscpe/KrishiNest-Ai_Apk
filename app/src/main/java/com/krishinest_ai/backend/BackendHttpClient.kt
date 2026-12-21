package com.krishinest_ai.backend

import com.krishinest_ai.data.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Shared FastAPI HTTP client mirroring frontend/src/lib/api-client.js.
 * - Sends Firebase ID token in Authorization: Bearer <token>
 * - Parses FastAPI error envelope: { "error": { "code", "message", "details" } }
 * - Falls back automatically between emulator and device LAN URLs on network errors
 */
class BackendHttpClient {
    suspend fun <T> request(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = null,
        connectTimeoutMs: Int = 2_000,
        readTimeoutMs: Int = 10_000,
        parse: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val fullPath = if (normalizedPath.startsWith(BackendConfig.API_PREFIX) || normalizedPath.startsWith("/health")) {
            normalizedPath
        } else {
            "${BackendConfig.API_PREFIX}$normalizedPath"
        }

        val candidates = BackendConfig.candidateBaseUrls()
        var lastNetworkError: IOException? = null

        for (baseUrl in candidates) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$baseUrl$fullPath")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = connectTimeoutMs
                    readTimeout = readTimeoutMs
                    setRequestProperty("Accept", "application/json")
                    if (!token.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                    if (body != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    }
                }
                val code = conn.responseCode
                BackendConfig.markWorking(baseUrl)

                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                return@withContext if (code in 200..299) {
                    ApiResult.Success(parse(text))
                } else {
                    val errObj = runCatching { JSONObject(text).optJSONObject("error") }.getOrNull()
                    val fallbackMsg = runCatching { JSONObject(text).optString("detail") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                    ApiResult.Error(
                        message = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: fallbackMsg
                            ?: "Request failed ($code)",
                        code = errObj?.optString("code")?.takeIf { it.isNotBlank() } ?: "http_$code",
                        statusCode = code,
                    )
                }
            } catch (io: IOException) {
                lastNetworkError = io
            } catch (e: Exception) {
                return@withContext ApiResult.Error(
                    message = e.message ?: "Unexpected error",
                    code = "client_error",
                )
            } finally {
                conn?.disconnect()
            }
        }

        val reason = lastNetworkError?.localizedMessage?.takeIf { it.isNotBlank() }
        ApiResult.Error(
            message = if (reason != null) "Offline — unable to reach backend ($reason)." else "Offline — showing cached data.",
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
        var lastErr: IOException? = null
        for (baseUrl in BackendConfig.candidateBaseUrls()) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL("$baseUrl$fullPath").openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 3_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", accept)
                    if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
                    if (body != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    }
                }
                val code = conn.responseCode
                BackendConfig.markWorking(baseUrl)
                if (code in 200..299) {
                    return@withContext ApiResult.Success(conn.inputStream.use { it.readBytes() })
                }
                val errText = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val msg = runCatching { JSONObject(errText).optJSONObject("error")?.optString("message") }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: "Download failed ($code)"
                return@withContext ApiResult.Error(msg, statusCode = code)
            } catch (io: IOException) {
                lastErr = io
            } catch (e: Exception) {
                return@withContext ApiResult.Error(e.message ?: "Download failed")
            } finally {
                conn?.disconnect()
            }
        }
        ApiResult.Error(lastErr?.localizedMessage ?: "Offline — unable to download file.", isNetworkError = true)
    }

    companion object {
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
