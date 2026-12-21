package com.krishinest_ai.data

import com.krishinest_ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class NurseryApi(
    private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
) {
    private val apiBase = "$baseUrl/api/v1"

    data class NurseryProfileMeta(
        val nurseryName: String,
        val ownerName: String,
        val verified: Boolean,
        val verificationStatus: String,
        val latitude: Double?,
        val longitude: Double?,
    )

    suspend fun getProfileMeta(token: String): ApiResult<NurseryProfileMeta> =
        request("GET", "/users/me", token) { text ->
            val obj = JSONObject(text)
            val d = obj.optJSONObject("nursery_details")
            NurseryProfileMeta(
                nurseryName = d?.optString("nursery_name")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: obj.optString("display_name", "My Nursery"),
                ownerName = d?.optString("owner_name")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: obj.optString("display_name", ""),
                verified = obj.optBoolean("verified", false),
                verificationStatus = obj.optString("verification_status", "unverified"),
                latitude = if (d != null && d.has("latitude") && !d.isNull("latitude")) d.optDouble("latitude") else null,
                longitude = if (d != null && d.has("longitude") && !d.isNull("longitude")) d.optDouble("longitude") else null,
            )
        }

    suspend fun getBatches(token: String): ApiResult<List<NurseryBatch>> =
        request("GET", "/nursery/batches", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val b = arr.getJSONObject(i)
                NurseryBatch(
                    id = b.optString("id"),
                    batchName = b.optString("batch_name", ""),
                    crop = b.optString("crop", "Crop"),
                    variety = b.optString("variety", ""),
                    growthStage = b.optString("growth_stage", "seedling"),
                    plantCount = b.optInt("plant_count", 0),
                    shedId = b.optString("shed_id", ""),
                    shedName = b.optString("shed_name", ""),
                    section = b.optString("section", ""),
                    status = b.optString("status", "active"),
                    isSample = b.optBoolean("is_sample", false),
                    expectedReadyDate = b.optString("expected_ready_date").takeIf { it.isNotBlank() && it != "null" },
                    sowingDate = b.optString("sowing_date").takeIf { it.isNotBlank() && it != "null" },
                )
            }
        }

    suspend fun getSheds(token: String): ApiResult<List<NurseryShed>> =
        request("GET", "/nursery/sheds", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val s = arr.getJSONObject(i)
                val secArr = s.optJSONArray("sections") ?: JSONArray()
                NurseryShed(
                    id = s.optString("id"),
                    name = s.optString("name", "Space"),
                    structureType = s.optString("structure_type", "shed"),
                    capacity = s.optInt("capacity", 1).coerceAtLeast(1),
                    occupied = s.optInt("occupied", 0),
                    sections = List(secArr.length()) { j -> secArr.optString(j) },
                    isSample = s.optBoolean("is_sample", false),
                )
            }
        }

    suspend fun getSeeds(token: String): ApiResult<List<SeedLot>> =
        request("GET", "/nursery/seeds", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val sd = arr.getJSONObject(i)
                val hasTh = sd.has("low_stock_threshold") && !sd.isNull("low_stock_threshold")
                SeedLot(
                    id = sd.optString("id"),
                    crop = sd.optString("crop", "Seed"),
                    variety = sd.optString("variety", ""),
                    category = sd.optString("category", "vegetable"),
                    quantity = sd.optDouble("quantity", 0.0),
                    unit = sd.optString("unit", "seeds"),
                    lowStockThreshold = if (hasTh) sd.optDouble("low_stock_threshold") else null,
                    expiryDate = sd.optString("expiry_date").takeIf { it.isNotBlank() && it != "null" },
                )
            }
        }

    suspend fun getIssues(token: String): ApiResult<List<NurseryIssue>> =
        request("GET", "/nursery/issues", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                NurseryIssue(
                    id = obj.optString("id"),
                    title = obj.optString("title", "Issue"),
                    owner = obj.optString("owner", ""),
                    status = obj.optString("status", "open"),
                )
            }
        }

    suspend fun getOrders(token: String): ApiResult<List<MarketplaceOrder>> =
        request("GET", "/marketplace/orders", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                MarketplaceOrder(
                    id = id,
                    requestCode = o.optString("request_code").ifBlank { "KN-${id.takeLast(6).uppercase()}" },
                    farmerName = o.optString("farmer_name", "Farmer"),
                    phone = o.optString("phone", ""),
                    crop = o.optString("crop", ""),
                    variety = o.optString("variety", ""),
                    quantity = o.optInt("quantity", 0),
                    unit = o.optString("unit", "plant"),
                    totalAmount = o.optDouble("total_amount", 0.0),
                    status = o.optString("status", "requested"),
                    fulfilment = o.optString("fulfilment", "pickup"),
                    paymentOption = o.optString("payment_option", "pay_at_nursery"),
                    nurseryUnread = o.optInt("nursery_unread", 0),
                    createdAt = o.optString("created_at", ""),
                )
            }
        }

    suspend fun getMyListings(token: String): ApiResult<List<MyListing>> =
        request("GET", "/marketplace/my-listings", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val l = arr.getJSONObject(i)
                MyListing(
                    id = l.optString("id"),
                    batchId = l.optString("batch_id"),
                    crop = l.optString("crop", "Seedling"),
                    variety = l.optString("variety", ""),
                    pricePerPlant = l.optDouble("price_per_plant", 0.0),
                    plantCount = l.optInt("plant_count", 0),
                    published = l.optBoolean("published", false),
                    computedStatus = l.optString(
                        "computed_status",
                        if (l.optBoolean("published")) "published" else "hidden",
                    ),
                )
            }
        }

    suspend fun getPlantRequests(token: String): ApiResult<List<PlantRequestItem>> =
        request("GET", "/marketplace/plant-requests", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val p = arr.getJSONObject(i)
                PlantRequestItem(
                    id = p.optString("id"),
                    crop = p.optString("crop", "Plant"),
                    farmerName = p.optString("farmer_name", "Farmer"),
                    quantity = p.optInt("quantity", 0),
                    nurseryUnread = p.optInt("nursery_unread", 0),
                    status = p.optString("status", "open"),
                )
            }
        }

    suspend fun getAlerts(token: String): ApiResult<List<AlertItem>> =
        request("GET", "/notifications/alerts", token) { text ->
            val arr = JSONArray(text)
            List(arr.length()) { i ->
                val a = arr.getJSONObject(i)
                AlertItem(
                    id = a.optString("id"),
                    title = a.optString("title", "Alert"),
                    body = a.optString("body", ""),
                    read = a.optBoolean("read", false),
                    createdAt = a.optString("created_at", ""),
                )
            }
        }

    suspend fun updateOrderStatus(
        token: String,
        orderId: String,
        status: String,
        reason: String = "",
        cashCollected: Boolean = false,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("status", status)
            .put("reason", reason)
            .put("cash_collected", cashCollected)
        return request("PATCH", "/marketplace/orders/$orderId", token, body) { _ -> }
    }

    suspend fun toggleListingVisibility(
        token: String,
        batchId: String,
        published: Boolean,
    ): ApiResult<Unit> {
        val body = JSONObject().put("published", published)
        return request("PATCH", "/marketplace/my-listings/$batchId", token, body) { _ -> }
    }

    suspend fun markAlertRead(token: String, alertId: String): ApiResult<Unit> =
        request("PATCH", "/notifications/alerts/$alertId/read", token, JSONObject()) { _ -> }

    suspend fun createBatch(
        token: String,
        crop: String,
        variety: String,
        sowingDate: String,
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        stage: String,
        shedId: String,
        section: String,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("sowing_date", sowingDate)
            .put("seed_quantity", seedQty)
            .put("germinated_count", germinated)
            .put("plant_count", plantCount)
            .put("growth_stage", stage)
            .put("shed_id", shedId)
            .put("section", section)
            .put("status", "active")
            .put("is_sample", false)
        return request("POST", "/nursery/batches", token, body) { _ -> }
    }

    suspend fun createSeedLot(
        token: String,
        crop: String,
        variety: String,
        category: String,
        quantity: Double,
        unit: String,
        lowStockThreshold: Double?,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("category", category)
            .put("quantity", quantity)
            .put("unit", unit)
        if (lowStockThreshold != null && lowStockThreshold >= 0) {
            body.put("low_stock_threshold", lowStockThreshold)
        }
        return request("POST", "/nursery/seeds", token, body) { _ -> }
    }

    /**
     * Public Open-Meteo weather strip using nursery coordinates.
     * Returns null when the nursery has no coordinates configured.
     */
    suspend fun fetchWeather(lat: Double?, lng: Double?): WeatherSummary? = withContext(Dispatchers.IO) {
        if (lat == null || lng == null) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng" +
                    "&current=temperature_2m&hourly=precipitation_probability&forecast_days=1&timezone=auto",
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(text)
            val temp = json.optJSONObject("current")?.optDouble("temperature_2m", 30.0)?.toInt() ?: 30
            val hourly = json.optJSONObject("hourly")
            val rainArr = hourly?.optJSONArray("precipitation_probability")
            val timeArr = hourly?.optJSONArray("time")
            var maxRain = 0
            var peakTimeIso = ""
            if (rainArr != null) {
                for (i in 0 until minOf(rainArr.length(), 24)) {
                    val v = rainArr.optInt(i, 0)
                    if (v > maxRain) {
                        maxRain = v
                        peakTimeIso = timeArr?.optString(i).orEmpty()
                    }
                }
            }
            val rainTimeLabel = formatRainHour(peakTimeIso)
            val tip = when {
                maxRain >= 50 -> "Rain likely. Skip watering."
                temp >= 35 -> "High heat — keep shade nets closed and mist seedlings."
                else -> "Good growing weather — check tray moisture this evening."
            }
            WeatherSummary(
                tempC = temp,
                rainChancePercent = maxRain,
                rainTimeLabel = if (maxRain > 0) rainTimeLabel else "",
                tip = tip,
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun formatRainHour(iso: String): String {
        val hourStr = iso.substringAfter('T', "").substringBefore(':').toIntOrNull() ?: return ""
        return when {
            hourStr == 0 -> "at 12 AM"
            hourStr < 12 -> "at $hourStr AM"
            hourStr == 12 -> "at 12 PM"
            else -> "at ${hourStr - 12} PM"
        }
    }

    private suspend fun <T> request(
        method: String,
        path: String,
        token: String,
        body: JSONObject? = null,
        parse: (String) -> T,
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$apiBase$path")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code in 200..299) {
                ApiResult.Success(parse(text))
            } else {
                val errObj = runCatching { JSONObject(text).optJSONObject("error") }.getOrNull()
                ApiResult.Error(
                    message = errObj?.optString("message")?.ifBlank { null } ?: "Request failed ($code)",
                    code = errObj?.optString("code"),
                    statusCode = code,
                )
            }
        } catch (_: IOException) {
            ApiResult.Error(
                message = "Offline — showing cached data.",
                code = "network_error",
                isNetworkError = true,
            )
        } catch (e: Exception) {
            ApiResult.Error(message = e.message ?: "Unexpected error", code = "client_error")
        } finally {
            conn?.disconnect()
        }
    }
}
