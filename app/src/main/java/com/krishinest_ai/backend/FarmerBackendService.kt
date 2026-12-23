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
        val revision: Int = 1,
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

    suspend fun deletePlot(token: String, plotId: String): ApiResult<Unit> =
        http.request("DELETE", "/farmer/plots/$plotId", token) { _ -> }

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
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("land_id", landId)
            .put("plot_id", plotId)
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("status", status)
            .put("planting_date", if (status == "Planned") JSONObject.NULL else (plantingDate ?: JSONObject.NULL))
            .put("expected_date", if (status == "Planned") (expectedDate ?: JSONObject.NULL) else JSONObject.NULL)
            .put("quantity", quantity.coerceAtLeast(1))
            .put("unit", unit)
            .put("source", source)
            .put("stage", if (status in setOf("Harvested", "Failed/Removed")) "Completed" else JSONObject.NULL)
            .put("notes", notes.trim())
            .put("revision", 1)
        return http.request("POST", "/farmer/crops", token, body) { _ -> }
    }

    suspend fun deleteCrop(token: String, cropId: String): ApiResult<Unit> =
        http.request("DELETE", "/farmer/crops/$cropId", token) { _ -> }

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
            }
        }

    suspend fun addCropTimeline(
        token: String,
        cropId: String,
        kind: String,
        dateIso: String,
        notes: String,
        aliveCount: Int?,
        healthStatus: String?,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("kind", kind)
            .put("date", dateIso)
            .put("notes", notes.trim())
            .put("photo_file_ids", JSONArray())
            .put("alive_count", if (kind == "survival" && aliveCount != null) aliveCount else JSONObject.NULL)
            .put("health_status", if (kind == "survival" && !healthStatus.isNullOrBlank()) healthStatus else JSONObject.NULL)
            .put("revision", 1)
        return http.request("POST", "/farmer/crops/$cropId/timeline", token, body) { _ -> }
    }

    suspend fun listListings(): ApiResult<List<FarmerListingItem>> =
        http.request("GET", "/marketplace/listings", token = null) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FarmerListingItem(
                    id = o.optString("id"),
                    batchId = o.optString("batch_id"),
                    crop = o.optString("crop", "Seedling"),
                    variety = o.optString("variety", ""),
                    nurseryName = o.optString("nursery_name", "Nursery"),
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
                )
            }
        }

    suspend fun listNurseries(): ApiResult<List<PublicNurseryItem>> =
        http.request("GET", "/marketplace/nurseries", token = null) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val n = arr.getJSONObject(i)
                val catsArr = n.optJSONArray("categories") ?: JSONArray()
                PublicNurseryItem(
                    publicId = n.optString("public_id").ifBlank { n.optString("id") },
                    nurseryName = n.optString("nursery_name", "Nursery"),
                    ownerName = n.optString("owner_name", ""),
                    location = n.optString("location", ""),
                    verified = n.optBoolean("verified", false),
                    rating = n.optDouble("average_rating", 0.0),
                    reviewCount = n.optInt("review_count", 0),
                    deliveryAvailable = n.optBoolean("delivery_available", false),
                    deliveryRadiusKm = if (n.has("delivery_radius_km") && !n.isNull("delivery_radius_km")) n.optDouble("delivery_radius_km") else null,
                    specialties = n.optString("specialties", ""),
                    categories = List(catsArr.length()) { j -> catsArr.optString(j) },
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

    suspend fun payOrderWithDemoUpi(token: String, orderId: String, upiId: String): ApiResult<String> {
        val reqId = UUID.randomUUID().toString().replace("-", "")
        val startBody = JSONObject()
            .put("request_id", reqId)
            .put("method", "upi")
            .put("instrument", JSONObject().put("upi_id", upiId.trim()).put("app", "UPI"))
        val startRes = http.request("POST", "/marketplace/orders/$orderId/payments/start", token, startBody) { text ->
            val obj = JSONObject(text)
            obj.optString("attempt_id") to obj.optString("auth_step", "mpin")
        }
        val (attemptId, step) = when (startRes) {
            is ApiResult.Success -> startRes.data
            is ApiResult.Error -> return startRes
        }
        val authBody = JSONObject()
            .put("step", step)
            .put("value", "1234")
        return http.request("POST", "/marketplace/orders/$orderId/payments/$attemptId/authorize", token, authBody) { text ->
            JSONObject(text).optString("status", "paid")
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
