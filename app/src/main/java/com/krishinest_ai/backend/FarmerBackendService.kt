package com.krishinest_ai.backend

import com.krishinest_ai.backend.NurseryBackendService.MapPointData
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.PlantRequestProgressUpdate
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Typed REST client for Farmer-role endpoints in FastAPI:
 * - /farmer/fields, /farmer/plots, /farmer/crops, /farmer/crops/{id}/timeline
 * - /marketplace/listings, /marketplace/nurseries, /marketplace/orders, /marketplace/orders/{id}/payments/...
 * - /marketplace/plant-requests, /marketplace/wishlist, /marketplace/orders/{id}/review
 * - /passports/{token}/verify
 */
class FarmerBackendService(
    private val http: BackendHttpClient = BackendHttpClient(),
) {
    data class FarmerFieldData(
        val id: String,
        val name: String,
        val location: String,
        val boundary: List<MapPointData>,
        val areaM2: Double,
        val waterSource: String,
        val soilNotes: String,
        val notes: String,
        val revision: Int = 1,
    )

    data class FarmerPlotData(
        val id: String,
        val landId: String,
        val name: String,
        val area: Double,
        val unit: String,
        val revision: Int = 1,
    )

    data class FarmerCropData(
        val id: String,
        val landId: String,
        val plotId: String,
        val crop: String,
        val variety: String,
        val status: String,
        val plantingDate: String?,
        val expectedDate: String?,
        val quantity: Int,
        val unit: String,
        val source: String,
        val stage: String?,
        val notes: String,
        val aliveCount: Int? = null,
        val survivalPercent: Double? = null,
        val lastSurvivalLog: String? = null,
        val lastGrowthUpdate: String? = null,
        val updatedAt: String = "",
        val revision: Int = 1,
    )

    data class CropHistoryItem(
        val id: String,
        val changedAt: String,
        val summary: String,
        val timelineEntryId: String? = null,
    )

    data class CropTimelineItem(
        val id: String,
        val kind: String,
        val date: String,
        val notes: String,
        val aliveCount: Int?,
        val healthStatus: String?,
    )

    data class FarmerListingItem(
        val id: String,
        val batchId: String,
        val crop: String,
        val variety: String,
        val nurseryName: String,
        val nurseryPublicId: String,
        val nurseryLocation: String,
        val verified: Boolean,
        val pricePerPlant: Double,
        val pricePerTray: Double?,
        val minimumPlants: Int,
        val plantCount: Int,
        val trayCount: Int?,
        val plantsPerTray: Int?,
        val growthStage: String,
        val deliveryAvailable: Boolean,
        val rating: Double,
        val reviewCount: Int,
        val district: String = "",
        val state: String = "",
        val categories: List<String> = emptyList(),
        val deliveryRadiusKm: Double? = null,
        val expectedReadyDate: String = "",
    )

    data class PublicNurseryItem(
        val publicId: String,
        val nurseryName: String,
        val ownerName: String,
        val location: String,
        val verified: Boolean,
        val rating: Double,
        val reviewCount: Int,
        val deliveryAvailable: Boolean,
        val deliveryRadiusKm: Double?,
        val specialties: String,
        val categories: List<String>,
        val district: String = "",
        val state: String = "",
        val nurseryType: String = "",
        val yearsInOperation: Int? = null,
        val facilities: String = "",
        val listingCount: Int = 0,
        val listedPlantCount: Int = 0,
        val listedCrops: List<String> = emptyList(),
    )

    data class WishlistAlertItem(
        val id: String,
        val crop: String,
        val variety: String,
        val createdAt: String,
    )

    data class PassportTrustResult(
        val token: String,
        val valid: Boolean,
        val revoked: Boolean,
        val chainVerified: Boolean,
        val crop: String,
        val variety: String,
        val grade: String,
        val nurseryName: String,
        val plantCount: Int,
        val sowingDate: String,
        val message: String,
    )

    data class DemoPaymentAttempt(
        val attemptId: String,
        val method: String,
        val status: String,
        val nextStep: String,
        val maskedInstrument: String,
        val transactionId: String,
        val amount: Double,
    )

    data class DemoPaymentAuthResult(
        val completed: Boolean,
        val nextStep: String,
        val paymentStatus: String,
        val paymentMethod: String,
        val paymentReference: String,
        val paidAt: String,
        val amountPaid: Double,
        val attempt: DemoPaymentAttempt,
    )

    suspend fun listFields(token: String): ApiResult<List<FarmerFieldData>> =
        http.request("GET", "/farmer/fields", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i -> parseField(arr.getJSONObject(i)) }
        }

    suspend fun saveField(
        token: String,
        existingId: String?,
        name: String,
        location: String,
        boundary: List<MapPointData>,
        waterSource: String,
        soilNotes: String,
        notes: String,
        revision: Int,
    ): ApiResult<FarmerFieldData> {
        val body = JSONObject()
            .put("name", name.trim())
            .put("location", location.trim())
            .put(
                "boundary",
                JSONArray().apply {
                    boundary.forEach { put(JSONObject().put("lat", it.lat).put("lng", it.lng)) }
                },
            )
            .put("water_source", waterSource)
            .put("soil_notes", soilNotes.trim())
            .put("notes", notes.trim())
            .put("revision", if (existingId.isNullOrBlank()) 0 else revision)
        val path = if (existingId.isNullOrBlank()) "/farmer/fields" else "/farmer/fields/$existingId"
        val method = if (existingId.isNullOrBlank()) "POST" else "PUT"
        return http.request(method, path, token, body) { text -> parseField(JSONObject(text)) }
    }

    suspend fun listPlots(token: String): ApiResult<List<FarmerPlotData>> =
        http.request("GET", "/farmer/plots", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val p = arr.getJSONObject(i)
                FarmerPlotData(
                    id = p.optString("id"),
                    landId = p.optString("land_id"),
                    name = p.optString("name", "Plot"),
                    area = p.optDouble("area", 100.0),
                    unit = p.optString("unit", "sqm"),
                    revision = p.optInt("revision", 1),
                )
            }
        }

    suspend fun createPlot(token: String, landId: String, name: String, area: Double, unit: String): ApiResult<Unit> {
        val body = JSONObject()
            .put("land_id", landId)
            .put("name", name.trim())
            .put("area", area)
            .put("unit", unit)
            .put("revision", 1)
        return http.request("POST", "/farmer/plots", token, body) { _ -> }
    }

    suspend fun updatePlot(
        token: String,
        plotId: String,
        landId: String,
        name: String,
        area: Double,
        unit: String,
        revision: Int,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("land_id", landId)
            .put("name", name.trim())
            .put("area", area)
            .put("unit", unit)
            .put("revision", revision.coerceAtLeast(1))
        return http.request("PUT", "/farmer/plots/$plotId", token, body) { _ -> }
    }

    suspend fun deletePlot(token: String, plotId: String, revision: Int): ApiResult<Unit> =
        http.request("DELETE", "/farmer/plots/$plotId?revision=${revision.coerceAtLeast(1)}", token) { _ -> }

    suspend fun listCrops(token: String): ApiResult<List<FarmerCropData>> =
        http.request("GET", "/farmer/crops", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val c = arr.getJSONObject(i)
                fun JSONObject.strOrNull(k: String) =
                    if (!has(k) || isNull(k)) null else optString(k).takeIf { it.isNotBlank() && it != "null" }
                FarmerCropData(
                    id = c.optString("id"),
                    landId = c.optString("land_id"),
                    plotId = c.optString("plot_id"),
                    crop = c.optString("crop", "Crop"),
                    variety = c.optString("variety", ""),
                    status = c.optString("status", "Planted"),
                    plantingDate = c.strOrNull("planting_date"),
                    expectedDate = c.strOrNull("expected_date"),
                    quantity = c.optInt("quantity", 0),
                    unit = c.optString("unit", "plants"),
                    source = c.optString("source", "own seed"),
                    stage = c.strOrNull("stage"),
                    notes = c.optString("notes", ""),
                    aliveCount = if (c.has("alive_count") && !c.isNull("alive_count")) c.optInt("alive_count") else null,
                    survivalPercent = if (c.has("survival_percent") && !c.isNull("survival_percent")) c.optDouble("survival_percent") else null,
                    lastSurvivalLog = c.strOrNull("last_survival_log"),
                    lastGrowthUpdate = c.strOrNull("last_growth_update"),
                    updatedAt = c.optString("updated_at", ""),
                    revision = c.optInt("revision", 1),
                )
            }
        }

    suspend fun createCrop(
        token: String,
        landId: String,
        plotId: String,
        crop: String,
        variety: String,
        status: String,
        plantingDate: String?,
        expectedDate: String?,
        quantity: Int,
        unit: String,
        source: String,
        notes: String,
        stage: String? = null,
    ): ApiResult<Unit> {
        val safeExpected = if (status == "Planned") {
            expectedDate?.takeIf { it.isNotBlank() } ?: java.time.LocalDate.now().plusDays(14).toString()
        } else null
        val safePlanting = if (status != "Planned") {
            plantingDate?.takeIf { it.isNotBlank() } ?: java.time.LocalDate.now().toString()
        } else null
        val resolvedStage = when {
            status in setOf("Harvested", "Failed/Removed") -> "Completed"
            !stage.isNullOrBlank() -> stage
            else -> null
        }
        val body = JSONObject()
            .put("land_id", landId)
            .put("plot_id", plotId)
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("status", status)
            .put("planting_date", safePlanting ?: JSONObject.NULL)
            .put("expected_date", safeExpected ?: JSONObject.NULL)
            .put("quantity", quantity.coerceAtLeast(1))
            .put("unit", unit)
            .put("source", source)
            .put("stage", resolvedStage ?: JSONObject.NULL)
            .put("notes", notes.trim())
            .put("revision", 1)
        return http.request("POST", "/farmer/crops", token, body) { _ -> }
    }

    suspend fun updateCrop(
        token: String,
        cropId: String,
        landId: String,
        plotId: String,
        crop: String,
        variety: String,
        status: String,
        plantingDate: String?,
        expectedDate: String?,
        quantity: Int,
        unit: String,
        source: String,
        stage: String?,
        notes: String,
        revision: Int,
    ): ApiResult<Unit> {
        val safeExpected = if (status == "Planned") {
            expectedDate?.takeIf { it.isNotBlank() } ?: java.time.LocalDate.now().plusDays(14).toString()
        } else null
        val safePlanting = if (status != "Planned") {
            plantingDate?.takeIf { it.isNotBlank() } ?: java.time.LocalDate.now().toString()
        } else null
        val resolvedStage = when {
            status in setOf("Harvested", "Failed/Removed") -> "Completed"
            !stage.isNullOrBlank() -> stage
            else -> null
        }
        val body = JSONObject()
            .put("land_id", landId)
            .put("plot_id", plotId)
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("status", status)
            .put("planting_date", safePlanting ?: JSONObject.NULL)
            .put("expected_date", safeExpected ?: JSONObject.NULL)
            .put("quantity", quantity.coerceAtLeast(1))
            .put("unit", unit)
            .put("source", source)
            .put("stage", resolvedStage ?: JSONObject.NULL)
            .put("notes", notes.trim())
            .put("revision", revision.coerceAtLeast(1))
        return http.request("PUT", "/farmer/crops/$cropId", token, body) { _ -> }
    }

    suspend fun deleteCrop(token: String, cropId: String, revision: Int): ApiResult<Unit> =
        http.request("DELETE", "/farmer/crops/$cropId?revision=${revision.coerceAtLeast(1)}", token) { _ -> }

    suspend fun listCropHistory(token: String, cropId: String): ApiResult<List<CropHistoryItem>> =
        http.request("GET", "/farmer/crops/$cropId/history", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val h = arr.getJSONObject(i)
                val prev = h.optJSONObject("previous")
                val curr = h.optJSONObject("current")
                val parts = mutableListOf<String>()
                if (prev == null) {
                    parts.add("Created (${curr?.optString("status", "")})")
                } else {
                    val ps = prev.optString("status")
                    val cs = curr?.optString("status").orEmpty()
                    if (ps != cs && cs.isNotBlank()) parts.add("Status: $ps → $cs")
                    val pg = prev.optString("stage")
                    val cg = curr?.optString("stage").orEmpty()
                    if (pg != cg && cg.isNotBlank() && cg != "null") parts.add("Stage → $cg")
                    val pq = prev.optInt("quantity", 0)
                    val cq = curr?.optInt("quantity", 0) ?: 0
                    if (pq != cq) parts.add("Qty: $pq → $cq")
                    if (curr?.has("deleted_at") == true && !curr.isNull("deleted_at")) parts.add("Deleted")
                    val pa = if (prev.has("alive_count") && !prev.isNull("alive_count")) prev.optInt("alive_count") else null
                    val ca = if (curr?.has("alive_count") == true && !curr.isNull("alive_count")) curr.optInt("alive_count") else null
                    if (pa != ca && ca != null) parts.add("Alive: $ca")
                    if (parts.isEmpty() && h.optString("timeline_entry").isNotBlank()) parts.add("Timeline observation logged")
                    if (parts.isEmpty()) parts.add("Updated details")
                }
                CropHistoryItem(
                    id = h.optString("id"),
                    changedAt = h.optString("changed_at", ""),
                    summary = parts.joinToString(" · "),
                    timelineEntryId = h.optString("timeline_entry").takeIf { it.isNotBlank() && it != "null" },
                )
            }.sortedByDescending { it.changedAt }
        }

    suspend fun listCropTimeline(token: String, cropId: String): ApiResult<List<CropTimelineItem>> =
        http.request("GET", "/farmer/crops/$cropId/timeline", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val e = arr.getJSONObject(i)
                CropTimelineItem(
                    id = e.optString("id"),
                    kind = e.optString("kind", "growth"),
                    date = e.optString("date"),
                    notes = e.optString("notes"),
                    aliveCount = if (e.has("alive_count") && !e.isNull("alive_count")) e.optInt("alive_count") else null,
                    healthStatus = e.optString("health_status").takeIf { it.isNotBlank() && it != "null" },
                )
            }.sortedByDescending { it.date }
        }

    suspend fun addCropTimeline(
        token: String,
        cropId: String,
        kind: String,
        dateIso: String,
        notes: String,
        aliveCount: Int?,
        healthStatus: String?,
        revision: Int,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("kind", kind)
            .put("date", dateIso)
            .put("notes", notes.trim())
            .put("photo_file_ids", JSONArray())
            .put("alive_count", if (kind == "survival" && aliveCount != null) aliveCount else JSONObject.NULL)
            .put("health_status", if (kind == "survival" && !healthStatus.isNullOrBlank()) healthStatus else JSONObject.NULL)
            .put("revision", revision.coerceAtLeast(1))
        return http.request("POST", "/farmer/crops/$cropId/timeline", token, body) { _ -> }
    }

    suspend fun listListings(): ApiResult<List<FarmerListingItem>> =
        http.request("GET", "/marketplace/listings", token = null) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val catsArr = o.optJSONArray("categories") ?: JSONArray()
                FarmerListingItem(
                    id = o.optString("id"),
                    batchId = o.optString("batch_id"),
                    crop = o.optString("crop", "Seedling"),
                    variety = o.optString("variety", ""),
                    nurseryName = o.optString("nursery_name").ifBlank { o.optString("name") }.ifBlank { "Registered Nursery" },
                    nurseryPublicId = o.optString("nursery_public_id", ""),
                    nurseryLocation = o.optString("nursery_location", ""),
                    verified = o.optBoolean("verified", false),
                    pricePerPlant = o.optDouble("price_per_plant", 0.0),
                    pricePerTray = if (o.has("price_per_tray") && !o.isNull("price_per_tray")) o.optDouble("price_per_tray") else null,
                    minimumPlants = o.optInt("minimum_plants", 1),
                    plantCount = o.optInt("plant_count", 0),
                    trayCount = if (o.has("tray_count") && !o.isNull("tray_count")) o.optInt("tray_count") else null,
                    plantsPerTray = if (o.has("plants_per_tray") && !o.isNull("plants_per_tray")) o.optInt("plants_per_tray") else null,
                    growthStage = o.optString("growth_stage", "ready"),
                    deliveryAvailable = o.optBoolean("delivery_available", false),
                    rating = o.optDouble("average_rating", 0.0),
                    reviewCount = o.optInt("review_count", 0),
                    district = o.optString("district", ""),
                    state = o.optString("state", ""),
                    categories = List(catsArr.length()) { j -> catsArr.optString(j) }.filter { it.isNotBlank() },
                    deliveryRadiusKm = if (o.has("delivery_radius_km") && !o.isNull("delivery_radius_km")) o.optDouble("delivery_radius_km") else null,
                    expectedReadyDate = o.optString("expected_ready_date").takeUnless { it == "null" }.orEmpty(),
                )
            }
        }

    suspend fun listNurseries(): ApiResult<List<PublicNurseryItem>> =
        http.request("GET", "/marketplace/nurseries", token = null) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val n = arr.getJSONObject(i)
                val catsArr = n.optJSONArray("categories") ?: JSONArray()
                val cropsArr = n.optJSONArray("listed_crops") ?: JSONArray()
                val resolvedName = n.optString("name")
                    .ifBlank { n.optString("nursery_name") }
                    .ifBlank { n.optString("display_name") }
                    .ifBlank { "Registered Nursery" }
                PublicNurseryItem(
                    publicId = n.optString("public_id").ifBlank { n.optString("id") },
                    nurseryName = resolvedName,
                    ownerName = n.optString("owner_name", ""),
                    location = n.optString("location", ""),
                    verified = n.optBoolean("verified", false),
                    rating = n.optDouble("average_rating", 0.0),
                    reviewCount = n.optInt("review_count", 0),
                    deliveryAvailable = n.optBoolean("delivery_available", false),
                    deliveryRadiusKm = if (n.has("delivery_radius_km") && !n.isNull("delivery_radius_km")) n.optDouble("delivery_radius_km") else null,
                    specialties = n.optString("specialties", ""),
                    categories = List(catsArr.length()) { j -> catsArr.optString(j) }.filter { it.isNotBlank() },
                    district = n.optString("district", ""),
                    state = n.optString("state", ""),
                    nurseryType = n.optString("nursery_type", ""),
                    yearsInOperation = if (n.has("years_in_operation") && !n.isNull("years_in_operation")) n.optInt("years_in_operation") else null,
                    facilities = n.optString("facilities", ""),
                    listingCount = n.optInt("listing_count", 0),
                    listedPlantCount = n.optInt("listed_plant_count", 0),
                    listedCrops = List(cropsArr.length()) { j -> cropsArr.optString(j) }.filter { it.isNotBlank() },
                )
            }
        }

    suspend fun placeOrder(
        token: String,
        listingId: String,
        quantity: Int,
        unit: String,
        expectedUnitPrice: Double,
        farmerName: String,
        phone: String,
        fulfilment: String,
        address: String,
        notes: String,
        paymentOption: String,
    ): ApiResult<String> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val body = JSONObject()
            .put("request_id", reqId)
            .put("listing_id", listingId)
            .put("quantity", quantity)
            .put("unit", unit)
            .put("expected_unit_price", expectedUnitPrice)
            .put("farmer_name", farmerName.trim())
            .put("phone", phone.trim())
            .put("fulfilment", fulfilment)
            .put("address", address.trim())
            .put("notes", notes.trim())
            .put("payment_option", paymentOption)
        return http.request("POST", "/marketplace/orders", token, body) { text ->
            val obj = JSONObject(text)
            obj.optString("id").ifBlank { obj.optString("req_id", reqId) }
        }
    }

    suspend fun payOrderWithDemoUpi(
        token: String,
        orderId: String,
        upiId: String,
        mpin: String = "1234",
    ): ApiResult<String> = payOrderDemo(
        token = token,
        orderId = orderId,
        method = "upi",
        instrument = JSONObject().put("upi_id", upiId.trim()).put("app", "UPI"),
        mpin = mpin.trim().ifBlank { "1234" },
    )

    /**
     * Full multi-method demo payment flow matching backend payments_demo.py:
     * - upi:        instrument={upi_id, app} -> authorize(step="mpin", value=mpin)
     * - netbanking: instrument={bank_name}   -> authorize(step="bank_login", user_id, password) -> authorize(step="otp", value=otp)
     * - card:       instrument={card_number, card_holder, expiry, cvv} -> authorize(step="otp", value=otp)
     */
    suspend fun payOrderDemo(
        token: String,
        orderId: String,
        method: String,
        instrument: JSONObject,
        mpin: String = "",
        bankUserId: String = "",
        bankPassword: String = "",
        otp: String = "",
    ): ApiResult<String> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val startBody = JSONObject()
            .put("request_id", reqId)
            .put("method", method)
            .put("instrument", instrument)
        val startRes = http.request("POST", "/marketplace/orders/$orderId/payments/start", token, startBody) { text ->
            val obj = JSONObject(text)
            obj.optString("attempt_id") to obj.optString("auth_step", "mpin")
        }
        val (attemptId, step) = when (startRes) {
            is ApiResult.Success -> startRes.data
            is ApiResult.Error -> return startRes
        }

        if (method == "netbanking" && step == "bank_login") {
            val loginBody = JSONObject()
                .put("step", "bank_login")
                .put("user_id", bankUserId.trim())
                .put("password", bankPassword)
            val loginRes = http.request("POST", "/marketplace/orders/$orderId/payments/$attemptId/authorize", token, loginBody) { text ->
                JSONObject(text).optString("next_step", "otp")
            }
            val nextStep = when (loginRes) {
                is ApiResult.Success -> loginRes.data
                is ApiResult.Error -> return loginRes
            }
            val otpBody = JSONObject().put("step", nextStep).put("value", otp.trim())
            return http.request("POST", "/marketplace/orders/$orderId/payments/$attemptId/authorize", token, otpBody) { text ->
                val obj = JSONObject(text)
                obj.optString("payment_reference").ifBlank { obj.optString("payment_status", "paid") }
            }
        }

        val authValue = when (step) {
            "mpin" -> mpin.trim()
            "otp" -> otp.trim()
            else -> mpin.trim()
        }
        val authBody = JSONObject()
            .put("step", step)
            .put("value", authValue)
        return http.request("POST", "/marketplace/orders/$orderId/payments/$attemptId/authorize", token, authBody) { text ->
            val obj = JSONObject(text)
            obj.optString("payment_reference").ifBlank { obj.optString("payment_status", "paid") }
        }
    }

    suspend fun startDemoPayment(
        token: String,
        orderId: String,
        method: String,
        instrument: JSONObject,
    ): ApiResult<DemoPaymentAttempt> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val body = JSONObject()
            .put("request_id", reqId)
            .put("method", method)
            .put("instrument", instrument)
        return http.request("POST", "/marketplace/orders/$orderId/payments/start", token, body) { text ->
            val obj = JSONObject(text)
            DemoPaymentAttempt(
                attemptId = obj.optString("attempt_id"),
                method = obj.optString("method", method),
                status = obj.optString("status", "awaiting_auth"),
                nextStep = obj.optString("next_step", obj.optString("auth_step", "mpin")),
                maskedInstrument = obj.optString("masked_instrument"),
                transactionId = obj.optString("transaction_id"),
                amount = obj.optDouble("amount", 0.0),
            )
        }
    }

    suspend fun authorizeDemoPayment(
        token: String,
        orderId: String,
        attemptId: String,
        step: String,
        value: String = "",
        userId: String = "",
        password: String = "",
    ): ApiResult<DemoPaymentAuthResult> {
        val body = JSONObject().put("step", step)
        if (step == "bank_login") {
            body.put("user_id", userId.trim()).put("password", password)
        } else {
            body.put("value", value.trim())
        }
        return http.request("POST", "/marketplace/orders/$orderId/payments/$attemptId/authorize", token, body) { text ->
            val obj = JSONObject(text)
            val attObj = obj.optJSONObject("attempt") ?: JSONObject()
            DemoPaymentAuthResult(
                completed = obj.optBoolean("completed", false),
                nextStep = obj.optString("next_step", attObj.optString("auth_step", "")),
                paymentStatus = obj.optString("payment_status", "paid"),
                paymentMethod = obj.optString("payment_method", attObj.optString("method", "")),
                paymentReference = obj.optString("payment_reference", attObj.optString("transaction_id", "")),
                paidAt = obj.optString("paid_at", ""),
                amountPaid = obj.optDouble("amount_paid", attObj.optDouble("amount", 0.0)),
                attempt = DemoPaymentAttempt(
                    attemptId = attObj.optString("attempt_id", attemptId),
                    method = attObj.optString("method"),
                    status = attObj.optString("status"),
                    nextStep = attObj.optString("auth_step"),
                    maskedInstrument = attObj.optString("masked_instrument"),
                    transactionId = attObj.optString("transaction_id"),
                    amount = attObj.optDouble("amount", 0.0),
                ),
            )
        }
    }

    suspend fun placeOrderReturning(
        token: String,
        listingId: String,
        quantity: Int,
        unit: String,
        expectedUnitPrice: Double,
        farmerName: String,
        phone: String,
        fulfilment: String,
        address: String,
        notes: String,
        paymentOption: String,
    ): ApiResult<MarketplaceOrder> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val body = JSONObject()
            .put("request_id", reqId)
            .put("listing_id", listingId)
            .put("quantity", quantity)
            .put("unit", unit)
            .put("expected_unit_price", expectedUnitPrice)
            .put("farmer_name", farmerName.trim())
            .put("phone", phone.trim())
            .put("fulfilment", fulfilment)
            .put("address", address.trim())
            .put("notes", notes.trim())
            .put("payment_option", paymentOption)
        return http.request("POST", "/marketplace/orders", token, body) { text ->
            val obj = JSONObject(text)
            val id = obj.optString("id").ifBlank { reqId }
            MarketplaceOrder(
                id = id,
                requestCode = obj.optString("req_id").ifBlank { "KN-REQ-${id.take(6).uppercase()}" },
                farmerName = obj.optString("farmer_name", farmerName),
                phone = obj.optString("phone", phone),
                crop = obj.optString("crop"),
                variety = obj.optString("variety"),
                quantity = obj.optInt("quantity", quantity),
                unit = obj.optString("unit", unit),
                totalAmount = obj.optDouble("subtotal", expectedUnitPrice * quantity),
                status = obj.optString("status", "requested"),
                fulfilment = obj.optString("fulfilment", fulfilment),
                paymentOption = obj.optString("payment_option", paymentOption),
                nurseryUnread = 0,
                createdAt = obj.optString("created_at"),
                batchId = obj.optString("batch_id"),
                listingId = obj.optString("listing_id", listingId),
                plants = obj.optInt("plants", quantity),
                unitPrice = obj.optDouble("unit_price", expectedUnitPrice),
                address = obj.optString("address", address),
                notes = obj.optString("notes", notes),
                paymentStatus = obj.optString("payment_status", if (paymentOption == "online") "unpaid" else "pay_at_nursery"),
                nurseryContact = obj.optString("nursery_contact"),
                nurseryName = obj.optString("nursery_name"),
            )
        }
    }

    suspend fun switchOrderToPayAtNursery(token: String, orderId: String): ApiResult<Unit> =
        http.request("POST", "/marketplace/orders/$orderId/payments/switch-to-nursery", token, JSONObject()) { _ -> }

    suspend fun cancelOrder(token: String, orderId: String, reason: String): ApiResult<Unit> {
        val body = JSONObject().put("status", "cancelled").put("reason", reason.trim().ifBlank { "Cancelled by farmer" })
        return http.request("PATCH", "/marketplace/orders/$orderId", token, body) { _ -> }
    }

    suspend fun submitOrderReview(token: String, orderId: String, rating: Int, comment: String): ApiResult<Unit> {
        val body = JSONObject().put("rating", rating.coerceIn(1, 5)).put("comment", comment.trim())
        return http.request("POST", "/marketplace/orders/$orderId/review", token, body) { _ -> }
    }

    suspend fun createPlantRequest(
        token: String,
        nurseryPublicId: String,
        crop: String,
        variety: String,
        quantity: Int,
        neededWithinDays: Int,
        farmerName: String,
        notes: String,
    ): ApiResult<Unit> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val body = JSONObject()
            .put("request_id", reqId)
            .put("nursery_id", nurseryPublicId)
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("quantity", quantity.coerceAtLeast(1))
            .put("needed_within_days", neededWithinDays.coerceIn(1, 3650))
            .put("farmer_name", farmerName.trim())
            .put("notes", notes.trim())
        return http.request("POST", "/marketplace/plant-requests", token, body) { _ -> }
    }

    suspend fun listWishlist(token: String): ApiResult<List<WishlistAlertItem>> =
        http.request("GET", "/marketplace/wishlist", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val w = arr.getJSONObject(i)
                WishlistAlertItem(
                    id = w.optString("id"),
                    crop = w.optString("crop"),
                    variety = w.optString("variety"),
                    createdAt = w.optString("created_at"),
                )
            }
        }

    suspend fun addWishlist(token: String, crop: String, variety: String): ApiResult<Unit> {
        val body = JSONObject().put("crop", crop.trim()).put("variety", variety.trim())
        return http.request("POST", "/marketplace/wishlist", token, body) { _ -> }
    }

    suspend fun deleteWishlist(token: String, id: String): ApiResult<Unit> =
        http.request("DELETE", "/marketplace/wishlist/$id", token) { _ -> }

    suspend fun verifyPassport(tokenValue: String): ApiResult<PassportTrustResult> {
        val clean = tokenValue.trim().substringAfterLast("/").substringBefore("?")
        if (clean.isBlank()) return ApiResult.Error("Enter or scan a valid passport token.")
        val passRes = http.request("GET", "/passports/$clean", token = null) { text -> JSONObject(text) }
        val verRes = http.request("GET", "/passports/$clean/verify", token = null) { text -> JSONObject(text) }
        if (verRes is ApiResult.Error) return verRes
        val v = (verRes as ApiResult.Success).data
        val p = (passRes as? ApiResult.Success)?.data ?: JSONObject()
        val status = v.optString("status", p.optString("status", "active"))
        val valid = v.optBoolean("valid", false)
        val chainOk = v.optBoolean("chain_valid", v.optBoolean("hash_chain_valid", valid))
        return ApiResult.Success(
            PassportTrustResult(
                token = clean,
                valid = valid,
                revoked = status == "revoked",
                chainVerified = chainOk,
                crop = p.optString("crop", v.optString("crop", "Seedling")),
                variety = p.optString("variety", v.optString("variety", "")),
                grade = p.optString("grade", "Grade A"),
                nurseryName = p.optString("nursery_name", "Verified Nursery"),
                plantCount = p.optInt("plant_count", 0),
                sowingDate = p.optString("sowing_date", ""),
                message = v.optString("message").ifBlank {
                    if (valid) "Authentic traceability chain verified." else "Passport could not be verified."
                },
            ),
        )
    }

    private fun parseField(obj: JSONObject): FarmerFieldData {
        val bArr = obj.optJSONArray("boundary") ?: JSONArray()
        val boundary = List(bArr.length()) { j ->
            val p = bArr.getJSONObject(j)
            MapPointData(p.optDouble("lat", 0.0), p.optDouble("lng", 0.0))
        }
        return FarmerFieldData(
            id = obj.optString("id"),
            name = obj.optString("name", "My Field"),
            location = obj.optString("location", ""),
            boundary = boundary,
            areaM2 = obj.optDouble("area_m2", 0.0),
            waterSource = obj.optString("water_source", "borewell"),
            soilNotes = obj.optString("soil_notes", ""),
            notes = obj.optString("notes", ""),
            revision = obj.optInt("revision", 1),
        )
    }
}
