package com.krishinest_ai.data

import com.krishinest_ai.BuildConfig
import com.krishinest_ai.backend.BackendConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.URL

class KrishiNestApi(
    private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
) {
    private val apiBase: String = "$baseUrl/api/v1"

    suspend fun login(email: String, password: String): ApiResult<AuthTokens> {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
        return request("POST", "/auth/login", body = body) { text ->
            parseAuthTokens(JSONObject(text))
        }
    }

    suspend fun me(idToken: String): ApiResult<UserMe> =
        request("GET", "/auth/me", bearerToken = idToken) { text ->
            val json = JSONObject(text)
            UserMe(
                uid = json.getString("uid"),
                email = json.optString("email").takeIf { it.isNotBlank() && it != "null" },
                role = json.optString("role", "farmer").lowercase(),
            )
        }

    suspend fun createMyProfile(
        idToken: String,
        displayName: String? = null,
        phoneNumber: String? = null,
        preferredLanguage: String = "en",
        nurseryDetails: NurseryDetailsPayload? = null,
    ): ApiResult<UserProfile> {
        val body = JSONObject().put("preferred_language", preferredLanguage)
        if (!displayName.isNullOrBlank()) body.put("display_name", displayName.trim())
        if (!phoneNumber.isNullOrBlank()) body.put("phone_number", phoneNumber.trim())
        if (nurseryDetails != null) {
            body.put("nursery_details", buildNurseryDetailsJson(nurseryDetails))
        }
        return request("POST", "/users/me", bearerToken = idToken, body = body) { text ->
            parseUserProfile(JSONObject(text))
        }
    }

    suspend fun getMyProfile(idToken: String): ApiResult<UserProfile> =
        request("GET", "/users/me", bearerToken = idToken) { text ->
            parseUserProfile(JSONObject(text))
        }

    private fun parseUserProfile(json: JSONObject): UserProfile {
        val details = json.optJSONObject("nursery_details")
        val locationParts = listOf(
            details?.optString("village_town").orEmpty(),
            details?.optString("district").orEmpty(),
            details?.optString("state").orEmpty(),
        ).filter { it.isNotBlank() && it != "null" }.distinct()
        val catsArr = details?.optJSONArray("categories") ?: JSONArray()
        val cats = List(catsArr.length()) { i -> catsArr.optString(i) }.filter { it.isNotBlank() }

        return UserProfile(
            uid = json.getString("uid"),
            email = json.optNullableString("email"),
            emailVerified = json.optBoolean("email_verified", false),
            role = json.optString("role", "farmer").lowercase(),
            status = json.optString("status", "active"),
            displayName = json.optNullableString("display_name")
                ?: details?.optNullableString("owner_name"),
            phoneNumber = json.optNullableString("phone_number")
                ?: details?.optNullableString("phone_number"),
            preferredLanguage = json.optString("preferred_language", "en"),
            verified = json.optBoolean("verified", false),
            verificationStatus = json.optString("verification_status", "unverified"),
            verificationReason = json.optNullableString("verification_reason"),
            nurseryName = details?.optNullableString("nursery_name"),
            nurseryLocation = locationParts.joinToString(", ").takeIf { it.isNotBlank() },
            nurseryType = details?.optNullableString("nursery_type"),
            nurseryCategories = cats,
            deliveryAvailable = details?.optBoolean("delivery_available", false) ?: false,
        )
    }

    private fun buildNurseryDetailsJson(details: NurseryDetailsPayload): JSONObject {
        val detailsJson = JSONObject()
            .put("nursery_name", details.nurseryName.trim())
            .put("owner_name", details.ownerName.trim())
            .put("registration_number", details.registrationNumber.trim())
            .put("years_in_operation", details.yearsInOperation)
            .put("address_line", details.addressLine.trim())
            .put("village_town", details.villageTown.trim())
            .put("mandal_taluk", details.mandalTaluk.trim())
            .put("district", details.district.trim())
            .put("state", details.state.trim())
            .put("pin_code", details.pinCode.trim())
            .put("phone_number", details.phoneNumber.trim())
            .put("nursery_type", details.nurseryType)
            .put("categories", JSONArray(details.categories))
            .put("specialties", details.specialties.trim())
            .put("production_capacity", details.productionCapacity)
            .put("capacity_period", details.capacityPeriod)
            .put("delivery_available", details.deliveryAvailable)
        if (details.deliveryAvailable && details.deliveryRadiusKm != null && details.deliveryRadiusKm > 0) {
            detailsJson.put("delivery_radius_km", details.deliveryRadiusKm)
        }
        return detailsJson
    }

    suspend fun refresh(refreshToken: String): ApiResult<RefreshedTokens> {
        val body = JSONObject().put("refresh_token", refreshToken)
        return request("POST", "/auth/refresh", body = body) { text ->
            val json = JSONObject(text)
            RefreshedTokens(
                uid = json.getString("uid"),
                idToken = json.getString("id_token"),
                refreshToken = json.getString("refresh_token"),
                expiresInSeconds = json.optInt("expires_in", 3600),
            )
        }
    }

    suspend fun registerFarmer(
        displayName: String,
        email: String,
        password: String,
    ): ApiResult<AuthTokens> {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("display_name", displayName.trim())
            .put("role", "farmer")
        return request("POST", "/auth/register", body = body) { text ->
            parseAuthTokens(JSONObject(text))
        }
    }

    suspend fun registerNursery(
        displayName: String,
        email: String,
        password: String,
        details: NurseryDetailsPayload,
    ): ApiResult<AuthTokens> {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("display_name", displayName.trim())
            .put("role", "nursery")
            .put("nursery_details", buildNurseryDetailsJson(details))

        return request("POST", "/auth/register", body = body) { text ->
            parseAuthTokens(JSONObject(text))
        }
    }

    suspend fun patchProfile(
        idToken: String,
        phoneNumber: String? = null,
        preferredLanguage: String? = null,
    ): ApiResult<Unit> {
        val body = JSONObject()
        if (!phoneNumber.isNullOrBlank()) body.put("phone_number", phoneNumber.trim())
        if (!preferredLanguage.isNullOrBlank()) body.put("preferred_language", preferredLanguage)
        if (body.length() == 0) return ApiResult.Success(Unit)
        return request("PATCH", "/users/me", bearerToken = idToken, body = body) { _ -> }
    }

    suspend fun passwordReset(email: String): ApiResult<String> {
        val body = JSONObject().put("email", email.trim())
        return request("POST", "/auth/password-reset", body = body) { text ->
            JSONObject(text).optString(
                "message",
                "If that account exists, a password reset email has been sent.",
            )
        }
    }

    suspend fun getPublicListings(search: String? = null): ApiResult<List<PublicListing>> {
        val query = if (!search.isNullOrBlank()) {
            "?search=${URLEncoder.encode(search.trim(), "UTF-8")}"
        } else {
            ""
        }
        return request("GET", "/marketplace/listings$query") { text ->
            val arr = JSONArray(text)
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                PublicListing(
                    id = obj.optString("id"),
                    crop = obj.optString("crop", "Seedling"),
                    variety = obj.optString("variety", ""),
                    nurseryName = obj.optString("nursery_name", ""),
                    location = obj.optString("nursery_location", ""),
                    verified = obj.optBoolean("verified", false),
                    pricePerPlant = obj.optDouble("price_per_plant", 0.0),
                    plantCount = obj.optInt("plant_count", 0),
                    growthStage = obj.optString("growth_stage", "growing"),
                    deliveryAvailable = obj.optBoolean("delivery_available", false),
                    rating = obj.optDouble("average_rating", 0.0),
                    reviewCount = obj.optInt("review_count", 0),
                )
            }
        }
    }

    suspend fun getPublicNurseries(): ApiResult<List<PublicNursery>> =
        request("GET", "/marketplace/nurseries") { text ->
            val arr = JSONArray(text)
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                val catsArr = obj.optJSONArray("categories") ?: JSONArray()
                val cats = List(catsArr.length()) { i -> catsArr.optString(i) }.filter { it.isNotBlank() }
                PublicNursery(
                    id = obj.optString("id"),
                    name = obj.optString("name", ""),
                    location = obj.optString("location", ""),
                    verified = obj.optBoolean("verified", false),
                    categories = cats,
                    nurseryType = obj.optString("nursery_type", ""),
                    deliveryAvailable = obj.optBoolean("delivery_available", false),
                    yearsInOperation = if (obj.has("years_in_operation") && !obj.isNull("years_in_operation")) {
                        obj.optInt("years_in_operation")
                    } else {
                        null
                    },
                    rating = obj.optDouble("average_rating", 0.0),
                    reviewCount = obj.optInt("review_count", 0),
                )
            }
        }

    private fun parseAuthTokens(json: JSONObject): AuthTokens = AuthTokens(
        uid = json.getString("uid"),
        email = json.getString("email"),
        idToken = json.getString("id_token"),
        refreshToken = json.getString("refresh_token"),
        expiresInSeconds = json.optInt("expires_in", 3600),
    )

    private suspend fun <T> request(
        method: String,
        path: String,
        bearerToken: String? = null,
        body: JSONObject? = null,
        parse: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val candidates = if (baseUrl == BuildConfig.API_BASE_URL.trimEnd('/')) {
            BackendConfig.candidateBaseUrls()
        } else {
            listOf(baseUrl)
        }
        var lastError: IOException? = null
        for (host in candidates) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("$host/api/v1$path")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "KrishiNestAI-Android/${BuildConfig.VERSION_NAME}")
                    if (!bearerToken.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $bearerToken")
                    }
                    if (body != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        outputStream.use { out ->
                            out.write(body.toString().toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                val code = connection.responseCode
                BackendConfig.markWorking(host)
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                return@withContext if (code in 200..299) {
                    ApiResult.Success(parse(text))
                } else {
                    parseError(code, text)
                }
            } catch (io: IOException) {
                lastError = io
            } catch (e: Exception) {
                return@withContext ApiResult.Error(
                    message = e.message ?: "Unexpected error occurred.",
                    code = "client_error",
                )
            } finally {
                connection?.disconnect()
            }
        }
        val detail = lastError?.localizedMessage?.takeIf { it.isNotBlank() }
        ApiResult.Error(
            message = when {
                lastError is SocketTimeoutException ->
                    "Server is waking up on Render. Please wait a few seconds and try again."
                detail != null ->
                    "Unable to reach server ($detail)."
                else ->
                    "Unable to reach server. Please check your internet connection."
            },
            code = "network_error",
            isNetworkError = true,
        )
    }

    private fun parseError(statusCode: Int, responseText: String): ApiResult.Error {
        val parsed = runCatching { JSONObject(responseText).optJSONObject("error") }.getOrNull()
        val code = parsed?.optString("code")?.takeIf { it.isNotBlank() }
        val serverMessage = parsed?.optString("message")?.takeIf { it.isNotBlank() }

        if (statusCode == 429 || code == "rate_limit_exceeded" || code == "too_many_attempts") {
            return ApiResult.Error(
                message = "Too many attempts. Please try again in a minute.",
                code = code ?: "rate_limit_exceeded",
                statusCode = statusCode,
                isRateLimited = true,
            )
        }

        // If FastAPI validation returned field details, make the message friendlier
        val detailsMessage = if (code == "validation_error") {
            parsed.optJSONArray("details")?.let { arr ->
                if (arr.length() > 0) {
                    val first = arr.optJSONObject(0)
                    val msg = first?.optString("msg").orEmpty()
                    val locArr = first?.optJSONArray("loc")
                    val field = locArr?.let { l ->
                        if (l.length() > 0) l.optString(l.length() - 1).replace('_', ' ') else ""
                    }.orEmpty()
                    if (field.isNotBlank() && msg.isNotBlank()) "$field: $msg" else msg
                } else {
                    null
                }
            }
        } else {
            null
        }

        return ApiResult.Error(
            message = when (code) {
                "invalid_credentials" -> "Incorrect email or password. Please check and try again."
                "account_disabled" -> "This account is disabled. Contact support for help."
                "email_already_registered" -> "An account already uses this email. Please sign in instead."
                else -> detailsMessage ?: serverMessage ?: "Request failed ($statusCode)."
            },
            code = code,
            statusCode = statusCode,
        )
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }
}
