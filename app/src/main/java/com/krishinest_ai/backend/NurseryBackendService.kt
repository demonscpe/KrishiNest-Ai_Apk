package com.krishinest_ai.backend

import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.BatchHistoryEntry
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.NurseryReviewItem
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.PlantRequestProgressUpdate
import com.krishinest_ai.data.QualityAssessmentItem
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.nursery.profile.FullNurseryProfile
import com.krishinest_ai.ui.nursery.schemes.SchemeEligibilityItem
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.session.toAssistantLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Exact Android mirror of:
 * - Backend/app/modules/nursery/router.py & schemas.py
 * - Backend/app/modules/marketplace/router.py & orders.py & plant_requests.py
 * - Backend/app/modules/notifications/router.py
 *
 * All reads and writes go through FastAPI so Firestore security rules remain strictly enforced.
 */
class NurseryBackendService(
    private val http: BackendHttpClient = BackendHttpClient(),
) {
    data class NurseryProfileMeta(
        val publicId: String = "",
        val nurseryName: String,
        val ownerName: String,
        val verified: Boolean,
        val verificationStatus: String,
        val latitude: Double?,
        val longitude: Double?,
    )

    suspend fun getProfileMeta(token: String): ApiResult<NurseryProfileMeta> =
        http.request("GET", "/users/me", token) { text ->
            val obj = JSONObject(text)
            val uid = obj.optString("uid")
            val d = obj.optJSONObject("nursery_details")
            NurseryProfileMeta(
                publicId = if (uid.isNotBlank()) sha256Hex(uid) else "",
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

    private fun parseBatchJson(b: JSONObject): NurseryBatch {
        val photos = b.optJSONArray("photo_file_ids") ?: JSONArray()
        val plantCount = b.optInt("plant_count", 0)
        val trayCount = if (b.has("tray_count") && !b.isNull("tray_count")) b.optInt("tray_count") else null
        val perTray = if (b.has("plants_per_tray") && !b.isNull("plants_per_tray")) b.optInt("plants_per_tray") else null
        return NurseryBatch(
            id = b.optString("id"),
            batchName = b.optString("batch_name", ""),
            crop = b.optString("crop", "Crop"),
            variety = b.optString("variety", ""),
            growthStage = b.optString("growth_stage", "seedling").trim().lowercase().ifBlank { "seedling" },
            plantCount = plantCount,
            shedId = b.optString("shed_id", ""),
            shedName = b.optString("shed_name", ""),
            section = b.optString("section", ""),
            status = b.optString("status", "active").trim().lowercase().ifBlank { "active" },
            isSample = b.optBoolean("is_sample", false),
            expectedReadyDate = b.optString("expected_ready_date").takeIf { it.isNotBlank() && it != "null" },
            sowingDate = b.optString("sowing_date").takeIf { it.isNotBlank() && it != "null" },
            plantingDate = b.optString("planting_date").takeIf { it.isNotBlank() && it != "null" },
            seasonalSuitability = b.optString("seasonal_suitability").takeUnless { it == "null" }.orEmpty(),
            seedQuantity = b.optInt("seed_quantity", plantCount.coerceAtLeast(1)),
            germinatedCount = b.optInt("germinated_count", plantCount),
            trayCount = trayCount,
            plantsPerTray = perTray,
            seedLotId = b.optString("seed_lot_id").takeIf { it.isNotBlank() && it != "null" },
            notes = b.optString("notes").takeUnless { it == "null" }.orEmpty(),
            revision = b.optInt("revision", 1),
            photoFileIds = List(photos.length()) { j -> photos.optString(j) },
        )
    }

    suspend fun listBatches(token: String): ApiResult<List<NurseryBatch>> =
        http.request("GET", "/nursery/batches", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i -> parseBatchJson(arr.getJSONObject(i)) }
        }

    suspend fun listSheds(token: String): ApiResult<List<NurseryShed>> =
        http.request("GET", "/nursery/sheds", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val s = arr.getJSONObject(i)
                val secArr = s.optJSONArray("sections") ?: JSONArray()
                val photos = s.optJSONArray("photo_file_ids") ?: JSONArray()
                NurseryShed(
                    id = s.optString("id"),
                    name = s.optString("name", "Space"),
                    structureType = s.optString("structure_type", "shed"),
                    capacity = s.optInt("capacity", 1).coerceAtLeast(1),
                    occupied = s.optInt("occupied", 0),
                    sections = List(secArr.length()) { j -> secArr.optString(j) },
                    isSample = s.optBoolean("is_sample", false),
                    photoFileIds = List(photos.length()) { j -> photos.optString(j) },
                )
            }
        }

    /** Matches Backend ShedInput (POST /api/v1/nursery/sheds) */
    suspend fun createShed(
        token: String,
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String> = emptyList(),
    ): ApiResult<NurseryShed> = saveShed("POST", "/nursery/sheds", token, name, capacity, structureType, sections, photoFileIds)

    /** Matches Backend ShedInput (PUT /api/v1/nursery/sheds/{id}) */
    suspend fun updateShed(
        token: String,
        shedId: String,
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String> = emptyList(),
    ): ApiResult<NurseryShed> = saveShed("PUT", "/nursery/sheds/$shedId", token, name, capacity, structureType, sections, photoFileIds)

    private suspend fun saveShed(
        method: String,
        path: String,
        token: String,
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String>,
    ): ApiResult<NurseryShed> {
        val body = buildShedPayload(name, capacity, structureType, sections, photoFileIds)
        return http.request(method, path, token, body) { text -> parseShed(text, name, capacity, structureType) }
    }

    fun buildShedPayload(
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String> = emptyList(),
    ): JSONObject {
        val cleanSections = sections
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .ifEmpty { listOf("Section A") }
        val safeType = when (structureType.lowercase()) {
            "polyhouse", "shed", "shade_net" -> structureType.lowercase()
            else -> "polyhouse"
        }
        return JSONObject()
            .put("name", name.trim())
            .put("capacity", capacity.coerceAtLeast(1))
            .put("structure_type", safeType)
            .put("is_sample", false)
            .put("sections", JSONArray(cleanSections))
            .put("photo_file_ids", JSONArray(photoFileIds.distinct().take(5)))
    }

    suspend fun saveShedRaw(
        token: String,
        shedId: String?,
        body: JSONObject,
    ): ApiResult<Unit> {
        val path = if (shedId.isNullOrBlank()) "/nursery/sheds" else "/nursery/sheds/$shedId"
        val method = if (shedId.isNullOrBlank()) "POST" else "PUT"
        return http.request(method, path, token, body) { _ -> }
    }

    private fun parseShed(
        text: String,
        fallbackName: String,
        fallbackCapacity: Int,
        fallbackType: String,
    ): NurseryShed {
        val s = JSONObject(text)
        val secArr = s.optJSONArray("sections") ?: JSONArray()
        val photos = s.optJSONArray("photo_file_ids") ?: JSONArray()
        return NurseryShed(
            id = s.optString("id"),
            name = s.optString("name", fallbackName),
            structureType = s.optString("structure_type", fallbackType),
            capacity = s.optInt("capacity", fallbackCapacity).coerceAtLeast(1),
            occupied = s.optInt("occupied", 0),
            sections = List(secArr.length()) { j -> secArr.optString(j) },
            isSample = s.optBoolean("is_sample", false),
            photoFileIds = List(photos.length()) { j -> photos.optString(j) },
        )
    }

    suspend fun deleteShed(
        token: String,
        shedId: String,
        deleteBatches: Boolean,
        expectedBatchIds: List<String>,
    ): ApiResult<Unit> {
        val cleanBatchIds = expectedBatchIds.map { it.trim() }.filter { it.isNotBlank() }
        val qs = if (deleteBatches) {
            val encodedIds = java.net.URLEncoder.encode(cleanBatchIds.joinToString(","), "UTF-8")
            "?delete_batches=true&expected_batch_ids=$encodedIds"
        } else {
            ""
        }
        return http.request("DELETE", "/nursery/sheds/$shedId$qs", token) { _ -> }
    }

    /** Matches Backend BatchInput (POST /api/v1/nursery/batches or PUT /api/v1/nursery/batches/{id}) */
    suspend fun saveBatchRaw(
        token: String,
        batchId: String?,
        body: JSONObject,
    ): ApiResult<Unit> {
        val path = if (batchId.isNullOrBlank()) "/nursery/batches" else "/nursery/batches/$batchId"
        val method = if (batchId.isNullOrBlank()) "POST" else "PUT"
        return http.request(method, path, token, body) { _ -> }
    }

    suspend fun saveBatchReturning(
        token: String,
        batchId: String?,
        body: JSONObject,
    ): ApiResult<NurseryBatch> {
        val path = if (batchId.isNullOrBlank()) "/nursery/batches" else "/nursery/batches/$batchId"
        val method = if (batchId.isNullOrBlank()) "POST" else "PUT"
        return http.request(method, path, token, body) { text ->
            parseBatchJson(JSONObject(text))
        }
    }

    fun buildBatchPayload(
        batchName: String = "",
        crop: String,
        variety: String,
        sowingDate: String,
        plantingDate: String? = null,
        expectedReadyDate: String? = null,
        seasonalSuitability: String = "",
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        trayCount: Int? = null,
        plantsPerTray: Int? = null,
        stage: String,
        shedId: String,
        section: String,
        status: String = "active",
        seedLotId: String? = null,
        photoFileIds: List<String> = emptyList(),
        notes: String = "",
        revision: Int? = null,
    ): JSONObject {
        val safeSeeds = seedQty.coerceAtLeast(1)
        val safeGerminated = germinated.coerceIn(0, safeSeeds)
        val safePlants = plantCount.coerceIn(0, safeGerminated)
        val obj = JSONObject()
            .put("batch_name", batchName.trim())
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("sowing_date", sowingDate)
            .put("seasonal_suitability", seasonalSuitability.trim())
            .put("seed_quantity", safeSeeds)
            .put("germinated_count", safeGerminated)
            .put("plant_count", safePlants)
            .put("growth_stage", stage.trim().lowercase().ifBlank { "sown" })
            .put("shed_id", shedId.trim())
            .put("section", section.trim())
            .put("status", status.trim().lowercase().ifBlank { "active" })
            .put("is_sample", false)
            .put("photo_file_ids", JSONArray(photoFileIds.take(5)))
            .put("notes", notes.trim())
        if (!plantingDate.isNullOrBlank()) obj.put("planting_date", plantingDate.trim())
        if (!expectedReadyDate.isNullOrBlank()) obj.put("expected_ready_date", expectedReadyDate.trim())
        if (!seedLotId.isNullOrBlank()) obj.put("seed_lot_id", seedLotId.trim())
        if (trayCount != null && trayCount > 0 && plantsPerTray != null && plantsPerTray > 0) {
            obj.put("tray_count", trayCount).put("plants_per_tray", plantsPerTray)
        }
        if (revision != null && revision >= 1) obj.put("revision", revision)
        return obj
    }

    suspend fun createBatch(
        token: String,
        batchName: String = "",
        crop: String,
        variety: String,
        sowingDate: String,
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        stage: String,
        shedId: String,
        section: String,
    ): ApiResult<Unit> = saveBatchRaw(
        token = token,
        batchId = null,
        body = buildBatchPayload(
            batchName = batchName,
            crop = crop,
            variety = variety,
            sowingDate = sowingDate,
            seedQty = seedQty,
            germinated = germinated,
            plantCount = plantCount,
            stage = stage,
            shedId = shedId,
            section = section,
        ),
    )

    suspend fun deleteBatch(token: String, batchId: String): ApiResult<Unit> =
        http.request("DELETE", "/nursery/batches/$batchId", token) { _ -> }

    suspend fun getBatchHistory(token: String, batchId: String): ApiResult<List<BatchHistoryEntry>> =
        http.request("GET", "/nursery/batches/$batchId/history", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val e = arr.getJSONObject(i)
                val curr = e.optJSONObject("current")
                val prev = e.optJSONObject("previous")
                val plants = curr?.optInt("plant_count", 0) ?: 0
                val germ = curr?.optInt("germinated_count", 0) ?: 0
                val stage = curr?.optString("growth_stage").orEmpty()
                val prevStage = prev?.optString("growth_stage").orEmpty()
                val summary = when {
                    prev == null -> "Batch created ($stage · $plants plants)"
                    e.has("marketplace_order_id") -> "Marketplace handover ($plants plants left)"
                    prevStage != stage && stage.isNotBlank() -> "Stage changed: $prevStage -> $stage"
                    prev.optString("status") != curr?.optString("status") -> "Status: ${curr?.optString("status")}"
                    else -> "Updated ($plants plants, $germ germinated)"
                }
                BatchHistoryEntry(
                    id = e.optString("id"),
                    changedAt = e.optString("changed_at"),
                    summary = summary,
                    actorUid = e.optString("actor_uid"),
                    plantCount = plants,
                    germinatedCount = germ,
                    stage = stage,
                )
            }
        }

    suspend fun estimateGermination(
        token: String,
        crop: String,
        variety: String,
        seedLotId: String?,
        seedQuantity: Int,
        seasonal: String,
    ): ApiResult<String> {
        val body = JSONObject()
            .put("crop", crop.trim())
            .put("variety", variety.trim())
            .put("seed_quantity", seedQuantity.coerceAtLeast(1))
            .put("seasonal_suitability", seasonal.trim())
        if (!seedLotId.isNullOrBlank()) body.put("seed_lot_id", seedLotId.trim())
        return http.request("POST", "/nursery/batches/estimate-germination", token, body) { text ->
            val obj = JSONObject(text)
            val rate = obj.optDouble(
                "expected_germination_pct",
                obj.optDouble("estimated_germination_rate", obj.optDouble("germination_percent", 0.0)),
            )
            val expected = obj.optInt(
                "expected_germinated_count",
                obj.optInt("estimated_germinated_count", 0),
            )
            val survivalPct = obj.optDouble("expected_survival_pct", 0.0)
            val surviving = obj.optInt("expected_surviving_plants", 0)
            when {
                rate > 0 && survivalPct > 0 ->
                    "Expected germination ~${rate.toInt()}% (~$expected seedlings · ~${survivalPct.toInt()}% survival -> ~$surviving plants)"
                rate > 0 ->
                    "Expected germination ~${rate.toInt()}% (~$expected seedlings)"
                else -> "Estimate ready for $seedQuantity seeds."
            }
        }
    }

    suspend fun revokeBatchPassport(token: String, batchId: String): ApiResult<Unit> =
        http.request("DELETE", "/nursery/batches/$batchId/passport", token) { _ -> }

    data class QualityCheckResult(
        val title: String,
        val assessment: String,
        val observations: List<String>,
        val nextSteps: List<String>,
        val uncertainty: String,
        val classifierLabel: String,
        val classifierConfidencePct: Int,
        val saved: Boolean,
    )

    suspend fun assessSeedlingQuality(
        token: String,
        batchId: String,
        imageDataUri: String,
        trayNumber: Int? = null,
        heightCm: Double? = null,
        leafCount: Int? = null,
        save: Boolean = true,
    ): ApiResult<QualityCheckResult> {
        val body = JSONObject()
            .put("batch_id", batchId.trim())
            .put("image", imageDataUri)
            .put("save", save)
        if (trayNumber != null && trayNumber >= 1) body.put("tray_number", trayNumber)
        if (heightCm != null && heightCm > 0.0) body.put("height_cm", heightCm.coerceAtMost(500.0))
        if (leafCount != null && leafCount >= 0) body.put("leaf_count", leafCount.coerceAtMost(1000))
        return http.request("POST", "/quality/assess", token, body, readTimeoutMs = 45_000) { text ->
            val obj = JSONObject(text)
            val res = obj.optJSONObject("result") ?: obj
            val cls = obj.optJSONObject("classifier")
            val obs = res.optJSONArray("observations") ?: JSONArray()
            val steps = res.optJSONArray("next_steps") ?: JSONArray()
            val conf = cls?.optDouble("classifier_confidence", 0.0) ?: 0.0
            QualityCheckResult(
                title = res.optString("title", "Seedling Quality Assessment"),
                assessment = res.optString("assessment", ""),
                observations = List(obs.length()) { i -> obs.optString(i) }.filter { it.isNotBlank() },
                nextSteps = List(steps.length()) { i -> steps.optString(i) }.filter { it.isNotBlank() },
                uncertainty = res.optString("uncertainty", ""),
                classifierLabel = cls?.optString("classifier_label").orEmpty().ifBlank { "Advisory Check" },
                classifierConfidencePct = (conf * 100.0).toInt().coerceIn(0, 100),
                saved = obj.optBoolean("saved", save),
            )
        }
    }

    suspend fun listQualityAssessments(token: String, batchId: String): ApiResult<List<QualityAssessmentItem>> =
        http.request("GET", "/quality/batches/$batchId/assessments", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val q = arr.getJSONObject(i)
                val nested = q.optJSONObject("assessment")
                val label = q.optString("classifier_label")
                    .ifBlank { q.optString("grade") }
                    .ifBlank { q.optString("quality_grade") }
                    .ifBlank { nested?.optString("title").orEmpty() }
                    .ifBlank { "Advisory Check" }
                val rawConf = if (q.has("classifier_confidence") && !q.isNull("classifier_confidence")) {
                    q.optDouble("classifier_confidence", 0.0) * 100.0
                } else {
                    q.optDouble("score", q.optDouble("overall_score", 0.0))
                }
                val summary = nested?.optString("assessment").orEmpty()
                    .ifBlank { q.optString("summary") }
                    .ifBlank { q.optString("notes") }
                QualityAssessmentItem(
                    id = q.optString("id"),
                    grade = label,
                    score = rawConf,
                    summary = summary,
                    createdAt = q.optString("created_at"),
                )
            }
        }

    suspend fun saveListing(
        token: String,
        batchId: String,
        pricePerPlant: Double,
        pricePerTray: Double?,
        minimumPlants: Int,
        contact: String,
        published: Boolean,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("batch_id", batchId)
            .put("price_per_plant", pricePerPlant)
            .put("minimum_plants", minimumPlants.coerceAtLeast(1))
            .put("contact", contact.trim())
            .put("published", published)
        if (pricePerTray != null && pricePerTray > 0) body.put("price_per_tray", pricePerTray)
        return http.request("PUT", "/marketplace/my-listings", token, body) { _ -> }
    }

    data class UploadedFileResult(
        val fileId: String,
        val objectPath: String,
        val contentType: String,
        val sizeBytes: Int,
    ) {
        val displayFileName: String
            get() = objectPath.substringAfterLast('/').ifBlank { "Document" }
    }

    data class FileDownloadInfo(
        val fileId: String,
        val signedUrl: String,
        val fileName: String,
    )

    private fun normalizeMimeType(contentType: String, fileName: String): String {
        val base = contentType.substringBefore(';').trim().lowercase()
        return when {
            base == "image/jpg" || base == "image/pjpeg" -> "image/jpeg"
            base in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain", "application/json") -> base
            else -> {
                val ext = fileName.substringAfterLast('.', "").lowercase()
                when (ext) {
                    "pdf" -> "application/pdf"
                    "png" -> "image/png"
                    "webp" -> "image/webp"
                    "jpg", "jpeg" -> "image/jpeg"
                    "csv" -> "text/csv"
                    else -> if (base.isNotBlank()) base else "application/pdf"
                }
            }
        }
    }

    /**
     * Full 3-step Supabase upload matching frontend/src/lib/api-client.js uploadFileViaBackend():
     * 1. POST /files/upload-sessions -> signed_url + upload_session_id
     * 2. PUT bytes (fixed-length) to Supabase signed_url
     * 3. POST /files/upload-sessions/{id}/complete -> FileMetadata (file_id + object_path)
     */
    suspend fun uploadFile(
        token: String,
        bucket: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ): ApiResult<String> = when (val res = uploadFileDetailed(token, bucket, fileName, contentType, bytes)) {
        is ApiResult.Success -> ApiResult.Success(res.data.fileId)
        is ApiResult.Error -> res
    }

    suspend fun uploadFileDetailed(
        token: String,
        bucket: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ): ApiResult<UploadedFileResult> {
        if (bytes.isEmpty()) return ApiResult.Error("Selected file is empty.")
        val safeName = fileName.ifBlank { "upload.pdf" }
        val normalizedMime = normalizeMimeType(contentType, safeName)
        val intentBody = JSONObject()
            .put("bucket", bucket)
            .put("file_name", safeName)
            .put("content_type", normalizedMime)
            .put("size_bytes", bytes.size)

        val intentRes = http.request(
            method = "POST",
            path = "/files/upload-sessions",
            token = token,
            body = intentBody,
            connectTimeoutMs = 15_000,
            readTimeoutMs = 45_000,
        ) { text ->
            val obj = JSONObject(text)
            obj.optString("upload_session_id") to obj.optString("signed_url")
        }
        val (sessionId, signedUrl) = when (intentRes) {
            is ApiResult.Success -> intentRes.data
            is ApiResult.Error -> return intentRes
        }
        if (sessionId.isBlank() || signedUrl.isBlank()) {
            return ApiResult.Error("Storage upload session could not be created.")
        }

        val putError: String? = withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(signedUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    doOutput = true
                    setFixedLengthStreamingMode(bytes.size)
                    connectTimeout = 15_000
                    readTimeout = 45_000
                    setRequestProperty("Content-Type", normalizedMime)
                    outputStream.use { it.write(bytes) }
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    null
                } else {
                    val err = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    "Upload service rejected file ($code)${if (err.isNotBlank()) ": ${err.take(140)}" else "."}"
                }
            } catch (e: Exception) {
                "Unable to upload file (${e.localizedMessage ?: "network error"})."
            } finally {
                conn?.disconnect()
            }
        }
        if (putError != null) {
            return ApiResult.Error(putError)
        }

        return http.request(
            method = "POST",
            path = "/files/upload-sessions/$sessionId/complete",
            token = token,
            body = JSONObject(),
            connectTimeoutMs = 15_000,
            readTimeoutMs = 45_000,
        ) { text ->
            val obj = JSONObject(text)
            UploadedFileResult(
                fileId = obj.optString("file_id"),
                objectPath = obj.optString("object_path"),
                contentType = obj.optString("content_type", normalizedMime),
                sizeBytes = obj.optInt("size_bytes", bytes.size),
            )
        }
    }

    suspend fun getFileDownloadUrl(token: String, fileId: String): ApiResult<FileDownloadInfo> =
        http.request("GET", "/files/$fileId/download-url", token) { text ->
            val signedUrl = JSONObject(text).optString("signed_url")
            val rawPath = runCatching { URL(signedUrl).path }.getOrNull().orEmpty()
            val fileName = rawPath.substringAfterLast('/')
                .let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
                .ifBlank { "Document_${fileId.take(6)}" }
            FileDownloadInfo(fileId = fileId, signedUrl = signedUrl, fileName = fileName)
        }

    suspend fun deleteFile(token: String, fileId: String): ApiResult<Unit> =
        http.request("DELETE", "/files/$fileId", token) { _ -> }

    suspend fun listSeedLots(token: String): ApiResult<List<SeedLot>> =
        http.request("GET", "/nursery/seeds", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val sd = arr.getJSONObject(i)
                val hasTh = sd.has("low_stock_threshold") && !sd.isNull("low_stock_threshold")
                val hasGerm = sd.has("germination_rate") && !sd.isNull("germination_rate")
                SeedLot(
                    id = sd.optString("id"),
                    crop = sd.optString("crop", "Seed"),
                    variety = sd.optString("variety", ""),
                    category = sd.optString("category", "vegetable"),
                    quantity = sd.optDouble("quantity", 0.0),
                    unit = sd.optString("unit", "seeds"),
                    lowStockThreshold = if (hasTh) sd.optDouble("low_stock_threshold") else null,
                    expiryDate = sd.optString("expiry_date").takeIf { it.isNotBlank() && it != "null" },
                    supplier = sd.optString("supplier").takeUnless { it == "null" }.orEmpty(),
                    lotNumber = sd.optString("lot_number").takeUnless { it == "null" }.orEmpty(),
                    grade = sd.optString("grade", "ungraded").ifBlank { "ungraded" },
                    germinationRate = if (hasGerm) sd.optDouble("germination_rate") else null,
                    revision = sd.optInt("revision", 1).coerceAtLeast(1),
                )
            }
        }

    /** Matches Backend SeedLotInput (POST /api/v1/nursery/seeds, extra="forbid") */
    suspend fun createSeedLot(
        token: String,
        crop: String,
        variety: String,
        category: String,
        quantity: Double,
        unit: String,
        lowStockThreshold: Double?,
        supplier: String = "",
        lotNumber: String = "",
        expiryDate: String? = null,
        grade: String = "ungraded",
        gradeCheckedOn: String? = null,
        gradeNotes: String = "",
    ): ApiResult<Unit> {
        val validCategory = if (category in ALLOWED_SEED_CATEGORIES) category else "other"
        val safeUnit = if (unit == "kg") "kg" else "seeds"
        val cleanQty = if (safeUnit == "seeds") quantity.toInt().toDouble() else quantity
        val safeGrade = when (grade.trim().uppercase()) {
            "A", "A+", "A+ CERTIFIED" -> "A"
            "B", "GRADE B", "TRUTHFULLY LABELLED" -> "B"
            "C", "GRADE C" -> "C"
            else -> "ungraded"
        }
        val body = JSONObject()
            .put("crop", crop.trim().take(100))
            .put("variety", variety.trim().take(100))
            .put("category", validCategory)
            .put("quantity", cleanQty)
            .put("unit", safeUnit)
            .put("supplier", supplier.trim().take(150))
            .put("lot_number", lotNumber.trim().take(100))
        if (lowStockThreshold != null && lowStockThreshold >= 0) {
            body.put(
                "low_stock_threshold",
                if (safeUnit == "seeds") lowStockThreshold.toInt().toDouble() else lowStockThreshold,
            )
        }
        val cleanExpiry = expiryDate?.trim()?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        if (cleanExpiry != null) body.put("expiry_date", cleanExpiry)
        val cleanChecked = gradeCheckedOn?.trim()?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        if (safeGrade != "ungraded" && cleanChecked != null) {
            body.put("grade", safeGrade)
                .put("grade_checked_on", cleanChecked)
                .put("grade_notes", gradeNotes.trim().ifBlank { "Inspected on $cleanChecked" }.take(1000))
        }
        return http.request("POST", "/nursery/seeds", token, body) { _ -> }
    }

    suspend fun deleteSeedLot(token: String, lotId: String, revision: Int): ApiResult<Unit> =
        http.request("DELETE", "/nursery/seeds/$lotId?revision=${revision.coerceAtLeast(1)}", token) { _ -> }

    /** Updates an existing seed lot's quantity via PUT /nursery/seeds/{id} (SeedLotUpdate schema). */
    suspend fun updateSeedLotQuantity(
        token: String,
        lot: SeedLot,
        newQuantity: Double,
    ): ApiResult<Unit> {
        val validCategory = if (lot.category in ALLOWED_SEED_CATEGORIES) lot.category else "vegetable"
        val safeUnit = if (lot.unit == "kg") "kg" else "seeds"
        val cleanQty = if (safeUnit == "seeds") newQuantity.coerceAtLeast(0.0).toInt().toDouble() else newQuantity.coerceAtLeast(0.0)
        val safeGrade = if (lot.grade in listOf("A", "B", "C")) lot.grade else "ungraded"
        val body = JSONObject()
            .put("crop", lot.crop.trim().take(100))
            .put("variety", lot.variety.trim().ifBlank { "Standard" }.take(100))
            .put("category", validCategory)
            .put("quantity", cleanQty)
            .put("unit", safeUnit)
            .put("supplier", lot.supplier.trim().take(150))
            .put("lot_number", lot.lotNumber.trim().take(100))
            .put("revision", lot.revision.coerceAtLeast(1))
        if (lot.lowStockThreshold != null && lot.lowStockThreshold >= 0) {
            body.put(
                "low_stock_threshold",
                if (safeUnit == "seeds") lot.lowStockThreshold.toInt().toDouble() else lot.lowStockThreshold,
            )
        }
        if (lot.germinationRate != null && lot.germinationRate in 0.0..100.0) {
            body.put("germination_rate", lot.germinationRate)
        }
        val cleanExpiry = lot.expiryDate?.trim()?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        if (cleanExpiry != null) body.put("expiry_date", cleanExpiry)
        if (safeGrade != "ungraded") {
            val todayIso = java.time.LocalDate.now().toString()
            body.put("grade", safeGrade)
                .put("grade_checked_on", todayIso)
                .put("grade_notes", "Quantity updated on $todayIso")
        }
        return http.request("PUT", "/nursery/seeds/${lot.id}", token, body) { _ -> }
    }

    suspend fun listIssues(token: String): ApiResult<List<NurseryIssue>> =
        http.request("GET", "/nursery/issues", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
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

    private fun parseOrderJson(o: JSONObject): MarketplaceOrder {
        val id = o.optString("id")
        val reqCode = o.optString("req_id")
            .ifBlank { o.optString("request_code") }
            .ifBlank { "KN-${id.takeLast(6).uppercase()}" }
        val amount = when {
            o.has("subtotal") && !o.isNull("subtotal") -> o.optDouble("subtotal", 0.0)
            o.has("total_amount") && !o.isNull("total_amount") -> o.optDouble("total_amount", 0.0)
            else -> 0.0
        }
        val tsObj = o.optJSONObject("fulfilment_timestamps")
        val tsMap = buildMap<String, String> {
            tsObj?.keys()?.forEach { k ->
                val v = tsObj.optString(k)
                if (v.isNotBlank() && v != "null") put(k, v)
            }
        }
        val payOpt = o.optString("payment_option", "pay_at_nursery").trim().lowercase()
        val st = o.optString("status", "requested").trim().lowercase()
        fun JSONObject.optStr(key: String): String =
            if (!has(key) || isNull(key)) "" else optString(key).takeUnless { it == "null" }.orEmpty()
        val rawStage = o.optStr("fulfilment_stage").trim().lowercase().ifBlank { st }
        val rank = mapOf(
            "requested" to 0,
            "confirmed" to 1,
            "packed" to 2,
            "dispatched" to 3,
            "ready" to 4,
            "delivered" to 5,
        )
        val effectiveStage = when {
            st in setOf("cancelled", "rejected") -> st
            (rank[st] ?: 0) > (rank[rawStage] ?: 0) -> st
            else -> rawStage
        }

        return MarketplaceOrder(
            id = id,
            requestCode = reqCode,
            farmerName = o.optString("farmer_name", "Farmer"),
            phone = o.optString("phone", ""),
            crop = o.optString("crop", ""),
            variety = o.optString("variety", ""),
            quantity = o.optInt("quantity", 0),
            unit = o.optString("unit", "plant"),
            totalAmount = amount,
            status = st,
            fulfilment = o.optString("fulfilment", "pickup").trim().lowercase(),
            paymentOption = payOpt,
            nurseryUnread = o.optInt("nursery_unread", 0),
            createdAt = o.optString("created_at", ""),
            batchId = o.optStr("batch_id"),
            listingId = o.optStr("listing_id"),
            plants = o.optInt("plants", o.optInt("quantity", 0)),
            unitPrice = o.optDouble("unit_price", 0.0),
            address = o.optStr("address"),
            notes = o.optStr("notes"),
            paymentStatus = o.optStr("payment_status").trim().lowercase().ifBlank { if (payOpt == "online") "unpaid" else "pay_at_nursery" },
            paymentMethod = o.optStr("payment_method"),
            paymentReference = o.optStr("payment_reference"),
            paidAt = o.optStr("paid_at"),
            refundedAt = o.optStr("refunded_at"),
            refundReference = o.optStr("refund_reference"),
            refundReason = o.optStr("refund_reason"),
            fulfilmentStage = effectiveStage,
            fulfilmentTimestamps = tsMap,
            trackingNote = o.optStr("tracking_note"),
            rejectionReason = o.optStr("rejection_reason"),
            cancellationReason = o.optStr("cancellation_reason"),
            invoiceNumber = o.optStr("invoice_number"),
            nurseryContact = o.optStr("nursery_contact"),
            updatedAt = o.optStr("updated_at").ifBlank { o.optStr("created_at") },
            farmerUnread = o.optInt("farmer_unread", 0),
            nurseryName = o.optStr("nursery_name"),
        )
    }

    /** Matches Backend/app/modules/marketplace/orders.py (req_id, subtotal, plants, payment_option) */
    suspend fun listOrders(token: String): ApiResult<List<MarketplaceOrder>> =
        http.request("GET", "/marketplace/orders", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i -> parseOrderJson(arr.getJSONObject(i)) }
        }

    suspend fun updateOrderStatus(
        token: String,
        orderId: String,
        status: String,
        reason: String = "",
        cashCollected: Boolean = false,
    ): ApiResult<MarketplaceOrder> {
        val cleanStatus = status.trim().lowercase()
        val body = JSONObject()
            .put("status", cleanStatus)
            .put("reason", reason.trim())
            .put("cash_collected", cashCollected)
            .put("cod_collected", cashCollected)
        return http.request("PATCH", "/marketplace/orders/$orderId", token, body) { text ->
            parseOrderJson(JSONObject(text))
        }
    }

    suspend fun updateOrderTracking(
        token: String,
        orderId: String,
        stage: String,
        note: String = "",
    ): ApiResult<MarketplaceOrder> {
        val cleanStage = stage.trim().lowercase()
        val body = JSONObject()
            .put("stage", cleanStage)
            .put("note", note.trim())
        return http.request("PATCH", "/marketplace/orders/$orderId/tracking", token, body) { text ->
            parseOrderJson(JSONObject(text))
        }
    }

    suspend fun downloadOrderPdf(
        token: String,
        orderId: String,
        isInvoice: Boolean,
    ): ApiResult<ByteArray> {
        val kind = if (isInvoice) "invoice" else "receipt"
        return http.requestBytes("/marketplace/orders/$orderId/$kind", token, accept = "application/pdf")
    }

    suspend fun listMyListings(token: String): ApiResult<List<MyListing>> =
        http.request("GET", "/marketplace/my-listings", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val l = arr.getJSONObject(i)
                fun JSONObject.optStr(key: String): String =
                    if (!has(key) || isNull(key)) "" else optString(key).takeUnless { it == "null" }.orEmpty()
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
                    section = l.optStr("section"),
                    space = l.optStr("space"),
                    plantsPerTray = if (l.has("plants_per_tray") && !l.isNull("plants_per_tray")) l.optInt("plants_per_tray") else null,
                    growthStage = l.optStr("growth_stage"),
                    expectedReadyDate = l.optStr("expected_ready_date").ifBlank { null },
                    batchStatus = l.optStr("batch_status").ifBlank { "active" },
                    pricePerTray = if (l.has("price_per_tray") && !l.isNull("price_per_tray")) l.optDouble("price_per_tray") else null,
                    minimumPlants = l.optInt("minimum_plants", 1),
                    contact = l.optStr("contact"),
                    openOrders = l.optInt("open_orders", 0),
                    deliveredOrders = l.optInt("delivered_orders", 0),
                    averageRating = if (l.has("average_rating") && !l.isNull("average_rating")) l.optDouble("average_rating") else null,
                    reviewCount = l.optInt("review_count", 0),
                    createdAt = l.optStr("created_at"),
                    updatedAt = l.optStr("updated_at"),
                )
            }
        }

    suspend fun toggleListingVisibility(
        token: String,
        batchId: String,
        published: Boolean,
    ): ApiResult<Unit> {
        val body = JSONObject().put("published", published)
        return http.request("PATCH", "/marketplace/my-listings/$batchId", token, body) { _ -> }
    }

    suspend fun deleteListing(
        token: String,
        batchId: String,
    ): ApiResult<Unit> = http.request("DELETE", "/marketplace/my-listings/$batchId", token) { _ -> }

    private fun parsePlantRequestJson(p: JSONObject): PlantRequestItem {
        fun JSONObject.optStr(key: String): String =
            if (!has(key) || isNull(key)) "" else optString(key).takeUnless { it == "null" }.orEmpty()
        val updatesArr = p.optJSONArray("updates") ?: JSONArray()
        val updates = List(updatesArr.length()) { j ->
            val u = updatesArr.getJSONObject(j)
            val pIds = u.optJSONArray("photo_file_ids") ?: JSONArray()
            PlantRequestProgressUpdate(
                status = u.optStr("status").trim().lowercase(),
                message = u.optStr("message"),
                photoFileIds = List(pIds.length()) { k -> pIds.optString(k) }.filter { it.isNotBlank() },
                actorRole = u.optStr("actor_role").ifBlank { "nursery" },
                createdAt = u.optStr("created_at"),
            )
        }
        return PlantRequestItem(
            id = p.optString("id"),
            crop = p.optString("crop", "Plant"),
            farmerName = p.optString("farmer_name", "Farmer"),
            quantity = p.optInt("quantity", 0),
            nurseryUnread = p.optInt("nursery_unread", 0),
            status = p.optString("status", "requested").trim().lowercase(),
            variety = p.optStr("variety"),
            neededWithinDays = p.optInt("needed_within_days", 30),
            notes = p.optStr("notes"),
            updates = updates,
            createdAt = p.optStr("created_at"),
            updatedAt = p.optStr("updated_at"),
            farmerUnread = p.optInt("farmer_unread", 0),
            nurseryName = p.optStr("nursery_name"),
            rejectionReason = p.optStr("rejection_reason"),
        )
    }

    suspend fun listPlantRequests(token: String): ApiResult<List<PlantRequestItem>> =
        http.request("GET", "/marketplace/plant-requests", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i -> parsePlantRequestJson(arr.getJSONObject(i)) }
        }

    suspend fun updatePlantRequest(
        token: String,
        requestId: String,
        status: String?,
        message: String,
        photoFileIds: List<String> = emptyList(),
    ): ApiResult<PlantRequestItem> {
        val body = JSONObject()
            .put("message", message.trim())
            .put("photo_file_ids", JSONArray(photoFileIds.take(5)))
        val normalizedStatus = status?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (normalizedStatus != null) body.put("status", normalizedStatus)
        return http.request("PATCH", "/marketplace/plant-requests/$requestId", token, body) { text ->
            parsePlantRequestJson(JSONObject(text))
        }
    }

    suspend fun listNurseryReviews(publicId: String): ApiResult<List<NurseryReviewItem>> {
        if (publicId.length != 64) return ApiResult.Success(emptyList())
        return http.request("GET", "/marketplace/nurseries/$publicId/reviews", token = null) { text ->
            val obj = JSONObject(text)
            val arr = obj.optJSONArray("reviews") ?: JSONArray()
            List(arr.length()) { i ->
                val r = arr.getJSONObject(i)
                fun JSONObject.optStr(key: String): String =
                    if (!has(key) || isNull(key)) "" else optString(key).takeUnless { it == "null" }.orEmpty()
                NurseryReviewItem(
                    id = r.optString("id"),
                    orderId = r.optStr("order_id"),
                    listingId = r.optStr("listing_id"),
                    reviewerName = r.optStr("reviewer_name").ifBlank { "Farmer" },
                    crop = r.optStr("crop"),
                    rating = r.optInt("rating", 5),
                    comment = r.optStr("comment"),
                    reply = r.optStr("reply").ifBlank { null },
                    repliedAt = r.optStr("replied_at").ifBlank { null },
                    createdAt = r.optStr("created_at"),
                )
            }
        }
    }

    suspend fun replyToReview(
        token: String,
        reviewId: String,
        reply: String,
    ): ApiResult<Unit> {
        val body = JSONObject().put("reply", reply.trim())
        return http.request("POST", "/marketplace/reviews/$reviewId/reply", token, body) { _ -> }
    }

    suspend fun listThreadMessages(
        token: String,
        isPlantRequest: Boolean,
        threadId: String,
    ): ApiResult<List<ThreadMessageItem>> {
        val kind = if (isPlantRequest) "plant-requests" else "orders"
        return http.request("GET", "/marketplace/$kind/$threadId/messages", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val m = arr.getJSONObject(i)
                val pArr = m.optJSONArray("photo_file_ids") ?: JSONArray()
                ThreadMessageItem(
                    id = m.optString("id"),
                    senderRole = m.optString("sender_role", "farmer"),
                    senderLabel = m.optString("sender_label", "Farmer"),
                    body = m.optString("body", ""),
                    photoFileIds = List(pArr.length()) { j -> pArr.optString(j) }.filter { it.isNotBlank() },
                    createdAt = m.optString("created_at", ""),
                )
            }
        }
    }

    suspend fun sendThreadMessage(
        token: String,
        isPlantRequest: Boolean,
        threadId: String,
        bodyText: String,
        photoFileIds: List<String> = emptyList(),
    ): ApiResult<ThreadMessageItem> {
        val kind = if (isPlantRequest) "plant-requests" else "orders"
        val body = JSONObject()
            .put("body", bodyText.trim())
            .put("photo_file_ids", JSONArray(photoFileIds.take(4)))
        return http.request("POST", "/marketplace/$kind/$threadId/messages", token, body) { text ->
            val m = JSONObject(text)
            val pArr = m.optJSONArray("photo_file_ids") ?: JSONArray()
            ThreadMessageItem(
                id = m.optString("id"),
                senderRole = m.optString("sender_role", "nursery"),
                senderLabel = m.optString("sender_label", "Nursery"),
                body = m.optString("body", ""),
                photoFileIds = List(pArr.length()) { j -> pArr.optString(j) }.filter { it.isNotBlank() },
                createdAt = m.optString("created_at", ""),
            )
        }
    }

    suspend fun listAlerts(token: String): ApiResult<List<AlertItem>> =
        http.request("GET", "/notifications/alerts", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val a = arr.getJSONObject(i)
                AlertItem(
                    id = a.optString("id"),
                    title = a.optString("title", "Alert"),
                    body = a.optString("body").ifBlank { a.optString("message", "") },
                    read = a.optBoolean("read", false),
                    createdAt = a.optString("created_at", ""),
                    type = a.optString("type", ""),
                )
            }
        }

    suspend fun markAlertRead(token: String, alertId: String): ApiResult<Unit> =
        http.request("PATCH", "/notifications/alerts/$alertId/read", token, JSONObject()) { _ -> }

    suspend fun markAllAlertsRead(token: String): ApiResult<Unit> =
        http.request("PATCH", "/notifications/alerts/read-all", token, JSONObject()) { _ -> }

    suspend fun deleteAlert(token: String, alertId: String): ApiResult<Unit> =
        http.request("DELETE", "/notifications/alerts/$alertId", token) { _ -> }

    suspend fun clearAllAlerts(token: String): ApiResult<Unit> =
        http.request("DELETE", "/notifications/alerts", token) { _ -> }

    suspend fun checkHealthLive(): ApiResult<String> =
        http.request("GET", "/health/live", token = null) { text -> text }

    data class AssistantTurn(
        val role: String,
        val content: String,
    )

    data class AssistantCitation(
        val sourceName: String,
        val sourceUrl: String,
    )

    data class AssistantReplyData(
        val answer: String,
        val asOf: String = "",
        val truncated: Boolean = false,
        val citations: List<AssistantCitation> = emptyList(),
    )

    data class PreparedAssistantAction(
        val answer: String,
        val actionType: String?,
        val payloadJson: String?,
        val summary: String,
        val detailLines: List<String> = emptyList(),
    )

    /** Calls POST /api/v1/nursery-assistant with conversation history and citations. */
    suspend fun askAssistant(
        token: String,
        message: String,
        language: String = "en",
        history: List<AssistantTurn> = emptyList(),
    ): ApiResult<AssistantReplyData> {
        val safeLang = toAssistantLanguage(language)
        val historyArr = JSONArray().apply {
            history.takeLast(8).forEach { turn ->
                if (turn.content.isNotBlank()) {
                    put(
                        JSONObject()
                            .put("role", if (turn.role == "assistant") "assistant" else "user")
                            .put("content", turn.content.take(2000)),
                    )
                }
            }
        }
        val body = JSONObject()
            .put("message", message.trim())
            .put("language", safeLang)
            .put("history", historyArr)
        return http.request("POST", "/nursery-assistant", token, body, readTimeoutMs = 30_000) { text ->
            val obj = JSONObject(text)
            val citeArr = obj.optJSONArray("citations") ?: JSONArray()
            val citations = List(citeArr.length()) { i ->
                val c = citeArr.optJSONObject(i) ?: JSONObject()
                AssistantCitation(
                    sourceName = c.optString("source_name").ifBlank { "Source ${i + 1}" },
                    sourceUrl = c.optString("source_url"),
                )
            }.filter { it.sourceUrl.isNotBlank() || it.sourceName.isNotBlank() }
            AssistantReplyData(
                answer = obj.optString("answer").ifBlank { obj.optString("reply", "No answer returned.") },
                asOf = obj.optString("as_of"),
                truncated = obj.optBoolean("truncated", false),
                citations = citations,
            )
        }
    }

    /** Calls POST /api/v1/nursery-assistant/prepare-action to parse record creation/update intents. */
    suspend fun prepareAssistantAction(
        token: String,
        message: String,
        language: String = "en",
        history: List<AssistantTurn> = emptyList(),
    ): ApiResult<PreparedAssistantAction> {
        val safeLang = toAssistantLanguage(language)
        val historyArr = JSONArray().apply {
            history.takeLast(8).forEach { turn ->
                if (turn.content.isNotBlank()) {
                    put(
                        JSONObject()
                            .put("role", if (turn.role == "assistant") "assistant" else "user")
                            .put("content", turn.content.take(2000)),
                    )
                }
            }
        }
        val body = JSONObject()
            .put("message", message.trim())
            .put("language", safeLang)
            .put("history", historyArr)
        return http.request("POST", "/nursery-assistant/prepare-action", token, body, readTimeoutMs = 30_000) { text ->
            val obj = JSONObject(text)
            val actionObj = obj.optJSONObject("action")
            val actionType = actionObj?.optString("type")?.takeIf { it.isNotBlank() && it != "null" }
            val payloadObj = actionObj?.optJSONObject("payload")
            val summary = summarizePreparedAction(actionType, payloadObj)
            val details = buildPreparedActionDetails(actionType, payloadObj)
            PreparedAssistantAction(
                answer = obj.optString("answer").ifBlank { "Ready to proceed." },
                actionType = actionType,
                payloadJson = payloadObj?.toString(),
                summary = summary,
                detailLines = details,
            )
        }
    }

    private fun buildPreparedActionDetails(actionType: String?, payload: JSONObject?): List<String> {
        if (actionType.isNullOrBlank() || payload == null) return emptyList()
        val rec = payload.optJSONObject("record") ?: payload
        return buildList {
            fun addIfPresent(label: String, key: String) {
                if (rec.has(key) && !rec.isNull(key)) {
                    val v = rec.optString(key).trim()
                    if (v.isNotBlank() && v != "null") add("$label: $v")
                }
            }
            addIfPresent("Name", "name")
            addIfPresent("Type", "structure_type")
            addIfPresent("Capacity", "capacity")
            addIfPresent("Crop", "crop")
            addIfPresent("Variety", "variety")
            addIfPresent("Plants", "plant_count")
            addIfPresent("Seeds sown", "seed_quantity")
            addIfPresent("Stage", "growth_stage")
            addIfPresent("Section", "section")
            addIfPresent("Quantity", "quantity")
            addIfPresent("Unit", "unit")
            addIfPresent("Price / plant", "price_per_plant")
            addIfPresent("Minimum plants", "minimum_plants")
            addIfPresent("Customer", "customer_name")
            addIfPresent("Issue", "title")
        }.take(6)
    }

    private fun summarizePreparedAction(actionType: String?, payload: JSONObject?): String {
        if (actionType.isNullOrBlank() || payload == null) return ""
        val rec = payload.optJSONObject("record") ?: payload
        return when (actionType) {
            "create_space" -> "Create growing space: ${rec.optString("name")} (${rec.optString("structure_type", "polyhouse")}, cap ${rec.optInt("capacity")})"
            "update_space" -> "Update space: ${rec.optString("name")} (cap ${rec.optInt("capacity")})"
            "create_batch" -> "Create batch: ${rec.optString("crop")} ${rec.optString("variety")} (${rec.optInt("plant_count")} plants)"
            "update_batch" -> "Update batch: ${rec.optString("crop")} (${rec.optInt("plant_count")} plants, ${rec.optString("growth_stage")})"
            "create_seed_lot" -> "Add seed lot: ${rec.optString("crop")} (${rec.optDouble("quantity")} ${rec.optString("unit", "packets")})"
            "update_seed_lot" -> "Update seed lot: ${rec.optString("crop")} (${rec.optDouble("quantity")} ${rec.optString("unit", "packets")})"
            "save_listing" -> "Save marketplace listing: Rs ${rec.optDouble("price_per_plant")}/plant, min ${rec.optInt("minimum_plants")}"
            "set_listing_visibility" -> "${if (payload.optBoolean("published")) "Publish" else "Hide"} marketplace listing"
            "create_order" -> "Record walk-in order: ${payload.optString("customer_name")} (${payload.optInt("quantity")} plants)"
            "create_issue" -> "Log nursery issue: ${payload.optString("title")}"
            else -> actionType.replace("_", " ")
        }
    }

    /** Executes a confirmed prepared action matching frontend/src/app/(dashboard)/assistant/page.jsx. */
    suspend fun executePreparedAssistantAction(
        token: String,
        actionType: String,
        rawPayloadJson: String,
    ): ApiResult<String> {
        val payload = runCatching { JSONObject(rawPayloadJson) }.getOrNull()
            ?: return ApiResult.Error("Invalid action payload.")
        return when (actionType) {
            "create_space" -> http.request("POST", "/nursery/sheds", token, payload) { "Growing space created!" }
            "update_space" -> {
                val targetId = payload.optString("target_id")
                val record = payload.optJSONObject("record") ?: payload
                if (targetId.isBlank()) ApiResult.Error("Missing space ID.")
                else http.request("PUT", "/nursery/sheds/$targetId", token, record) { "Growing space updated!" }
            }
            "create_batch" -> http.request("POST", "/nursery/batches", token, payload) { "Seedling batch created!" }
            "update_batch" -> {
                val targetId = payload.optString("target_id")
                val record = payload.optJSONObject("record") ?: payload
                if (targetId.isBlank()) ApiResult.Error("Missing batch ID.")
                else http.request("PUT", "/nursery/batches/$targetId", token, record) { "Batch updated!" }
            }
            "create_seed_lot" -> http.request("POST", "/nursery/seeds", token, payload) { "Seed lot created!" }
            "update_seed_lot" -> {
                val targetId = payload.optString("target_id")
                val record = payload.optJSONObject("record") ?: payload
                if (targetId.isBlank()) ApiResult.Error("Missing seed lot ID.")
                else http.request("PUT", "/nursery/seeds/$targetId", token, record) { "Seed lot updated!" }
            }
            "save_listing" -> http.request("PUT", "/marketplace/my-listings", token, payload) { "Marketplace listing saved!" }
            "set_listing_visibility" -> {
                val batchId = payload.optString("batch_id")
                val body = JSONObject().put("published", payload.optBoolean("published"))
                if (batchId.isBlank()) ApiResult.Error("Missing batch ID for listing.")
                else http.request("PATCH", "/marketplace/my-listings/$batchId", token, body) { "Listing visibility updated!" }
            }
            "create_order" -> http.request("POST", "/nursery/orders", token, payload) { "Manual order recorded!" }
            "create_issue" -> http.request("POST", "/nursery/issues", token, payload) { "Nursery issue logged!" }
            else -> ApiResult.Error("Unsupported action type: $actionType")
        }
    }

    /** Calls POST /api/v1/nursery-assistant/speech and decodes base64 audio bytes. */
    suspend fun synthesizeAssistantSpeech(
        token: String,
        text: String,
        language: String = "en",
    ): ApiResult<ByteArray> {
        val safeLang = toAssistantLanguage(language)
        val body = JSONObject()
            .put("text", text.trim().take(2800))
            .put("language", safeLang)
        return http.request("POST", "/nursery-assistant/speech", token, body, readTimeoutMs = 30_000) { resp ->
            val obj = JSONObject(resp)
            val b64 = obj.optString("audio")
            if (b64.isBlank()) error("No audio returned by server.")
            Base64.decode(b64, Base64.DEFAULT)
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Digital Twin Map Layout & Photon Place Search (matches frontend nursery-map.jsx)
    // ─────────────────────────────────────────────────────────────────────

    data class PlaceSearchResult(
        val id: String,
        val label: String,
        val name: String,
        val city: String,
        val district: String,
        val state: String,
        val country: String,
        val latitude: Double,
        val longitude: Double,
    )

    data class MapPointData(
        val lat: Double,
        val lng: Double,
    )

    data class MapStructureData(
        val id: String,
        val name: String,
        val kind: String = "polyhouse",
        val shedId: String? = null,
        val lat: Double,
        val lng: Double,
        val width: Double = 18.0,
        val height: Double = 10.0,
        val rotation: Double = 0.0,
        val corners: List<MapPointData> = emptyList(),
    )

    data class NurseryLayoutData(
        val center: MapPointData = MapPointData(17.385, 78.4867),
        val zoom: Int = 18,
        val boundary: List<MapPointData> = emptyList(),
        val structures: List<MapStructureData> = emptyList(),
    )

    suspend fun searchPlaces(query: String): ApiResult<List<PlaceSearchResult>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext ApiResult.Success(emptyList())
        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = URL("https://photon.komoot.io/api/?q=$encoded&limit=8")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "KrishiNestAI-Android/1.0")
            }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) return@withContext ApiResult.Error("Place search failed ($code)")
            val features = JSONObject(text).optJSONArray("features") ?: JSONArray()
            val results = buildList {
                for (i in 0 until features.length()) {
                    val f = features.optJSONObject(i) ?: continue
                    val p = f.optJSONObject("properties") ?: JSONObject()
                    val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                    if (coords.length() < 2) continue
                    val lng = coords.optDouble(0, Double.NaN)
                    val lat = coords.optDouble(1, Double.NaN)
                    if (lat.isNaN() || lng.isNaN()) continue
                    val name = p.optString("name")
                    val city = p.optString("city").ifBlank { p.optString("town").ifBlank { p.optString("village") } }
                    val district = p.optString("district")
                    val state = p.optString("state")
                    val country = p.optString("country")
                    val parts = listOf(
                        name,
                        p.optString("street"),
                        city,
                        district,
                        state,
                        country,
                    ).filter { it.isNotBlank() && it != "null" }.distinct()
                    val label = parts.joinToString(", ").ifBlank { "%.4f, %.4f".format(lat, lng) }
                    add(
                        PlaceSearchResult(
                            id = "${p.optString("osm_id")}_$i",
                            label = label,
                            name = name.ifBlank { city.ifBlank { label } },
                            city = city,
                            district = district,
                            state = state,
                            country = country,
                            latitude = lat,
                            longitude = lng,
                        ),
                    )
                }
            }
            ApiResult.Success(results)
        } catch (e: Exception) {
            ApiResult.Error("Unable to search places (${e.localizedMessage ?: "network error"}).", isNetworkError = true)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun getNurseryLayout(token: String): ApiResult<NurseryLayoutData> =
        http.request("GET", "/nursery/layout", token) { text ->
            parseNurseryLayout(JSONObject(text))
        }

    suspend fun saveNurseryLayout(token: String, layout: NurseryLayoutData): ApiResult<NurseryLayoutData> {
        val body = JSONObject()
            .put("center", JSONObject().put("lat", layout.center.lat).put("lng", layout.center.lng))
            .put("zoom", layout.zoom.coerceIn(2, 20))
            .put(
                "boundary",
                JSONArray().apply {
                    layout.boundary.forEach { pt ->
                        put(JSONObject().put("lat", pt.lat).put("lng", pt.lng))
                    }
                },
            )
            .put(
                "structures",
                JSONArray().apply {
                    layout.structures.forEach { st ->
                        put(
                            JSONObject()
                                .put("id", st.id)
                                .put("name", st.name.trim().ifBlank { "Structure" })
                                .put("kind", st.kind)
                                .put("shed_id", st.shedId ?: JSONObject.NULL)
                                .put("lat", st.lat)
                                .put("lng", st.lng)
                                .put("width", st.width.coerceIn(1.0, 500.0))
                                .put("height", st.height.coerceIn(1.0, 500.0))
                                .put("rotation", st.rotation)
                                .put(
                                    "corners",
                                    JSONArray().apply {
                                        st.corners.forEach { pt ->
                                            put(JSONObject().put("lat", pt.lat).put("lng", pt.lng))
                                        }
                                    },
                                ),
                        )
                    }
                },
            )
        return http.request("PUT", "/nursery/layout", token, body) { text ->
            parseNurseryLayout(JSONObject(text))
        }
    }

    private fun parseNurseryLayout(obj: JSONObject): NurseryLayoutData {
        val centerObj = obj.optJSONObject("center")
        val center = MapPointData(
            lat = centerObj?.optDouble("lat", 17.385)?.takeIf { !it.isNaN() } ?: 17.385,
            lng = centerObj?.optDouble("lng", 78.4867)?.takeIf { !it.isNaN() } ?: 78.4867,
        )
        val bArr = obj.optJSONArray("boundary") ?: JSONArray()
        val boundary = List(bArr.length()) { i ->
            val p = bArr.optJSONObject(i) ?: JSONObject()
            MapPointData(p.optDouble("lat", 0.0), p.optDouble("lng", 0.0))
        }.filter { it.lat != 0.0 || it.lng != 0.0 }

        val sArr = obj.optJSONArray("structures") ?: JSONArray()
        val structures = List(sArr.length()) { i ->
            val s = sArr.optJSONObject(i) ?: JSONObject()
            val cArr = s.optJSONArray("corners") ?: JSONArray()
            val corners = List(cArr.length()) { j ->
                val p = cArr.optJSONObject(j) ?: JSONObject()
                MapPointData(p.optDouble("lat", 0.0), p.optDouble("lng", 0.0))
            }
            MapStructureData(
                id = s.optString("id").ifBlank { "st_$i" },
                name = s.optString("name").ifBlank { "Structure ${i + 1}" },
                kind = s.optString("kind").ifBlank { "polyhouse" },
                shedId = s.optString("shed_id").takeIf { it.isNotBlank() && it != "null" },
                lat = s.optDouble("lat", center.lat),
                lng = s.optDouble("lng", center.lng),
                width = s.optDouble("width", 18.0).coerceAtLeast(1.0),
                height = s.optDouble("height", 10.0).coerceAtLeast(1.0),
                rotation = s.optDouble("rotation", 0.0),
                corners = corners,
            )
        }
        return NurseryLayoutData(
            center = center,
            zoom = obj.optInt("zoom", 18).coerceIn(2, 20),
            boundary = boundary,
            structures = structures,
        )
    }

    data class BatchPassportSummary(
        val token: String,
        val grade: String,
        val crop: String,
        val variety: String,
        val plantCount: Int,
        val growthStage: String,
        val issuedAt: String,
    )

    suspend fun getOrIssueBatchPassport(
        token: String,
        batchId: String,
        issueIfMissing: Boolean = false,
    ): ApiResult<BatchPassportSummary> {
        val existing = http.request("GET", "/nursery/batches/$batchId/passport", token) { text ->
            parsePassport(JSONObject(text))
        }
        if (existing is ApiResult.Success || !issueIfMissing) return existing
        val body = JSONObject().put("grade", "Grade A")
        return http.request("POST", "/nursery/batches/$batchId/passport", token, body) { text ->
            parsePassport(JSONObject(text))
        }
    }

    private fun parsePassport(obj: JSONObject) = BatchPassportSummary(
        token = obj.optString("token"),
        grade = obj.optString("grade", "Grade A"),
        crop = obj.optString("crop"),
        variety = obj.optString("variety"),
        plantCount = obj.optInt("plant_count", 0),
        growthStage = obj.optString("growth_stage"),
        issuedAt = obj.optString("issued_at"),
    )

    data class PassportVerificationSummary(
        val token: String,
        val valid: Boolean,
        val revoked: Boolean,
        val nurseryName: String,
        val crop: String,
        val variety: String,
        val grade: String,
        val plantCount: Int,
        val growthStage: String,
        val chainStatus: String,
    )

    suspend fun verifyPublicPassport(rawInput: String): ApiResult<PassportVerificationSummary> {
        val trimmed = rawInput.trim()
        val token = trimmed
            .substringAfter("passport/", trimmed)
            .substringAfter("passports/", trimmed.substringAfter("passport/", trimmed))
            .substringBefore('?')
            .substringBefore('#')
            .trim('/')
            .trim()
        if (!token.matches(Regex("^[A-Za-z0-9_-]{8,128}$"))) {
            return ApiResult.Error("Enter a valid passport QR token (8–128 characters).")
        }
        val verifyRes = http.request("GET", "/passports/$token/verify", token = null) { JSONObject(it) }
        val detailsRes = http.request("GET", "/passports/$token", token = null) { JSONObject(it) }
        return when (verifyRes) {
            is ApiResult.Error -> verifyRes
            is ApiResult.Success -> {
                val v = verifyRes.data
                val d = (detailsRes as? ApiResult.Success)?.data ?: v
                val chainOk = v.optBoolean("valid", v.optBoolean("verified", !d.optBoolean("revoked", false)))
                val revoked = v.optBoolean("revoked", d.optBoolean("revoked", false))
                ApiResult.Success(
                    PassportVerificationSummary(
                        token = token,
                        valid = chainOk && !revoked,
                        revoked = revoked,
                        nurseryName = d.optString("nursery_name", "Registered Nursery"),
                        crop = d.optString("crop", ""),
                        variety = d.optString("variety", ""),
                        grade = d.optString("grade", "Grade A"),
                        plantCount = d.optInt("plant_count", 0),
                        growthStage = d.optString("growth_stage", ""),
                        chainStatus = when {
                            revoked -> "Revoked passport — no longer active"
                            chainOk -> "Cryptographic hash-chain verified"
                            else -> "Verification check failed"
                        },
                    ),
                )
            }
        }
    }

    suspend fun getBatchPredictionSummary(token: String, batchId: String): ApiResult<String> =
        http.request("GET", "/nursery/batches/$batchId/prediction", token) { text ->
            val obj = JSONObject(text)
            val ready = obj.optString("predicted_ready_date").ifBlank {
                obj.optString("expected_ready_date")
            }
            val rangeStart = obj.optString("range_start")
            val rangeEnd = obj.optString("range_end")
            val days = when {
                obj.has("remaining_days_estimate") && !obj.isNull("remaining_days_estimate") ->
                    obj.optInt("remaining_days_estimate")
                obj.has("days_remaining") && !obj.isNull("days_remaining") ->
                    obj.optInt("days_remaining")
                obj.has("estimated_days_remaining") && !obj.isNull("estimated_days_remaining") ->
                    obj.optInt("estimated_days_remaining")
                else -> null
            }
            val conf = obj.optString("confidence_level")
                .ifBlank { obj.optString("confidence") }
                .ifBlank { obj.optString("confidence_label") }
            val factorsArr = obj.optJSONArray("factors")
            val factorLines = if (factorsArr != null && factorsArr.length() > 0) {
                List(minOf(3, factorsArr.length())) { i -> "• ${factorsArr.optString(i)}" }
                    .filter { it.length > 2 }
                    .joinToString("\n")
            } else {
                obj.optString("explanation").ifBlank { obj.optString("summary") }
            }
            buildList {
                if (ready.isNotBlank()) {
                    val window = if (rangeStart.isNotBlank() && rangeEnd.isNotBlank()) " ($rangeStart to $rangeEnd)" else ""
                    add("Predicted ready date: $ready$window")
                }
                if (days != null) add("Estimated days left: $days day${if (days == 1) "" else "s"}")
                if (conf.isNotBlank()) add("Confidence: ${conf.replaceFirstChar(Char::uppercase)}")
                if (factorLines.isNotBlank()) add(factorLines)
            }.joinToString("\n").ifBlank { "Prediction loaded successfully." }
        }

    suspend fun createIssue(token: String, title: String, owner: String): ApiResult<Unit> {
        val body = JSONObject()
            .put("title", title.trim())
            .put("owner", owner.trim().ifBlank { "Owner" })
            .put("status", "open")
        return http.request("POST", "/nursery/issues", token, body) { _ -> }
    }

    suspend fun resolveIssue(token: String, issueId: String, title: String, owner: String): ApiResult<Unit> {
        val body = JSONObject()
            .put("title", title.trim())
            .put("owner", owner.trim().ifBlank { "Owner" })
            .put("status", "resolved")
        return http.request("PUT", "/nursery/issues/$issueId", token, body) { _ -> }
    }

    /** Fetches complete nursery profile matching Backend UserProfileResponse. */
    suspend fun getFullNurseryProfile(token: String): ApiResult<FullNurseryProfile> =
        http.request("GET", "/users/me", token) { text ->
            parseFullNurseryProfile(JSONObject(text))
        }

    /** Saves editable nursery details via PATCH /api/v1/users/me (exact NurseryDetails schema). */
    suspend fun updateFullNurseryProfile(
        token: String,
        profile: FullNurseryProfile,
    ): ApiResult<FullNurseryProfile> {
        val details = JSONObject()
            .put("nursery_name", profile.nurseryName.trim())
            .put("owner_name", profile.ownerName.trim())
            .put("registration_number", profile.registrationNumber.trim())
            .put("years_in_operation", profile.yearsInOperation.coerceIn(0, 200))
            .put("address_line", profile.addressLine.trim())
            .put("village_town", profile.villageTown.trim())
            .put("mandal_taluk", profile.mandalTaluk.trim())
            .put("district", profile.district.trim())
            .put("state", profile.state.trim())
            .put("pin_code", profile.pinCode.trim())
            .put("phone_number", profile.phoneNumber.trim())
            .put("nursery_type", profile.nurseryType)
            .put("categories", JSONArray(profile.categories.ifEmpty { listOf("vegetable") }))
            .put("specialties", profile.specialties.trim().ifBlank { "Seedlings" })
            .put("production_capacity", profile.productionCapacity.coerceAtLeast(0))
            .put("capacity_period", profile.capacityPeriod)
            .put("delivery_available", profile.deliveryAvailable)
            .put("operating_hours", profile.operatingHours.trim())
            .put("facilities", profile.facilities.trim())
            .put("photo_file_ids", JSONArray(profile.photoFileIds.take(5)))
            .put("document_file_ids", JSONArray(profile.documentFileIds.take(5)))
        if (profile.whatsappNumber.isNotBlank()) {
            details.put("whatsapp_number", profile.whatsappNumber.trim())
        }
        if (profile.deliveryAvailable && profile.deliveryRadiusKm != null && profile.deliveryRadiusKm > 0) {
            details.put("delivery_radius_km", profile.deliveryRadiusKm)
        }
        if (profile.latitude != null && profile.longitude != null) {
            details.put("latitude", profile.latitude)
            details.put("longitude", profile.longitude)
        }
        val body = JSONObject()
            .put("display_name", profile.ownerName.trim())
            .put("phone_number", profile.phoneNumber.trim())
            .put("nursery_details", details)
        return http.request("PATCH", "/users/me", token, body, connectTimeoutMs = 15_000, readTimeoutMs = 30_000) { text ->
            parseFullNurseryProfile(JSONObject(text))
        }
    }

    private fun parseFullNurseryProfile(obj: JSONObject): FullNurseryProfile {
        val d = obj.optJSONObject("nursery_details")
        val catsArr = d?.optJSONArray("categories") ?: JSONArray()
        val photosArr = d?.optJSONArray("photo_file_ids") ?: JSONArray()
        val docsArr = d?.optJSONArray("document_file_ids") ?: JSONArray()
        fun JSONObject?.str(key: String): String =
            if (this == null || !has(key) || isNull(key)) "" else optString(key).takeUnless { it == "null" }.orEmpty()

        return FullNurseryProfile(
            uid = obj.optString("uid"),
            email = obj.str("email"),
            verified = obj.optBoolean("verified", false),
            verificationStatus = obj.optString("verification_status", "unverified"),
            verificationReason = obj.str("verification_reason").ifBlank { null },
            verifiedAt = obj.str("verified_at").ifBlank { null },
            nurseryName = d.str("nursery_name").ifBlank { obj.str("display_name") },
            ownerName = d.str("owner_name").ifBlank { obj.str("display_name") },
            registrationNumber = d.str("registration_number"),
            yearsInOperation = d?.optInt("years_in_operation", 0) ?: 0,
            nurseryType = d.str("nursery_type").ifBlank { "both" },
            categories = List(catsArr.length()) { i -> catsArr.optString(i) }.filter { it.isNotBlank() }.ifEmpty { listOf("vegetable") },
            specialties = d.str("specialties"),
            productionCapacity = d?.optInt("production_capacity", 0) ?: 0,
            capacityPeriod = d.str("capacity_period").ifBlank { "season" },
            addressLine = d.str("address_line"),
            villageTown = d.str("village_town"),
            mandalTaluk = d.str("mandal_taluk"),
            district = d.str("district"),
            state = d.str("state"),
            pinCode = d.str("pin_code"),
            latitude = if (d != null && d.has("latitude") && !d.isNull("latitude")) d.optDouble("latitude") else null,
            longitude = if (d != null && d.has("longitude") && !d.isNull("longitude")) d.optDouble("longitude") else null,
            phoneNumber = d.str("phone_number").ifBlank { obj.str("phone_number") },
            whatsappNumber = d.str("whatsapp_number"),
            operatingHours = d.str("operating_hours"),
            deliveryAvailable = d?.optBoolean("delivery_available", false) ?: false,
            deliveryRadiusKm = if (d != null && d.has("delivery_radius_km") && !d.isNull("delivery_radius_km")) {
                d.optDouble("delivery_radius_km")
            } else {
                null
            },
            facilities = d.str("facilities"),
            photoFileIds = List(photosArr.length()) { i -> photosArr.optString(i) }.filter { it.isNotBlank() },
            documentFileIds = List(docsArr.length()) { i -> docsArr.optString(i) }.filter { it.isNotBlank() },
        )
    }

    /** Mirrors Backend/app/modules/enterprise/router.py POST /api/v1/schemes/evaluate */
    suspend fun evaluateSchemes(token: String): ApiResult<SchemeEvaluationResult> =
        http.request("POST", "/schemes/evaluate", token, JSONObject()) { text ->
            val obj = JSONObject(text)
            val arr = obj.optJSONArray("eligible_schemes") ?: JSONArray()
            val items = List(arr.length()) { i ->
                val e = arr.getJSONObject(i)
                val docsArr = e.optJSONArray("documents_needed") ?: JSONArray()
                SchemeEligibilityItem(
                    schemeId = e.optString("scheme_id"),
                    name = e.optString("name"),
                    eligible = e.optBoolean("eligible", false),
                    reason = e.optString("reason"),
                    documentsNeeded = List(docsArr.length()) { j -> docsArr.optString(j) },
                    portalUrl = e.optString("portal_url"),
                )
            }
            SchemeEvaluationResult(
                state = obj.optString("state", "Telangana"),
                nurseryVerified = obj.optBoolean("nursery_verified", false),
                totalNurseryCapacity = obj.optInt("total_nursery_capacity", 0),
                eligibleSchemes = items,
                readinessStatement = obj.optString("readiness_statement"),
            )
        }

    data class SchemeApplicationItem(
        val id: String,
        val schemeId: String,
        val schemeName: String,
        val referenceNumber: String,
        val status: String,
        val deadlineDate: String? = null,
        val notes: String = "",
        val createdAt: String = "",
    )

    suspend fun downloadSchemeReadinessPdf(token: String): ApiResult<ByteArray> =
        http.requestBytes("/schemes/readiness.pdf", token, accept = "application/pdf")

    suspend fun listSchemeApplications(token: String): ApiResult<List<SchemeApplicationItem>> =
        http.request("GET", "/schemes/applications", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val a = arr.getJSONObject(i)
                SchemeApplicationItem(
                    id = a.optString("id"),
                    schemeId = a.optString("scheme_id"),
                    schemeName = a.optString("scheme_name"),
                    referenceNumber = a.optString("reference_number"),
                    status = a.optString("status", "submitted"),
                    deadlineDate = a.optString("deadline_date").takeIf { it.isNotBlank() && it != "null" },
                    notes = a.optString("notes").takeUnless { it == "null" }.orEmpty(),
                    createdAt = a.optString("created_at"),
                )
            }
        }

    suspend fun createSchemeApplication(
        token: String,
        schemeId: String,
        schemeName: String,
        referenceNumber: String,
        status: String = "submitted",
        deadlineDate: String? = null,
        notes: String = "",
    ): ApiResult<SchemeApplicationItem> {
        val body = JSONObject()
            .put("scheme_id", schemeId.trim().take(60))
            .put("scheme_name", schemeName.trim().take(180))
            .put("reference_number", referenceNumber.trim().take(80))
            .put("status", status)
            .put("notes", notes.trim().take(600))
        val cleanDeadline = deadlineDate?.trim()?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        if (cleanDeadline != null) body.put("deadline_date", cleanDeadline)
        return http.request("POST", "/schemes/applications", token, body) { text ->
            val a = JSONObject(text)
            SchemeApplicationItem(
                id = a.optString("id"),
                schemeId = a.optString("scheme_id", schemeId),
                schemeName = a.optString("scheme_name", schemeName),
                referenceNumber = a.optString("reference_number", referenceNumber),
                status = a.optString("status", status),
                deadlineDate = a.optString("deadline_date").takeIf { it.isNotBlank() && it != "null" },
                notes = a.optString("notes").takeUnless { it == "null" }.orEmpty(),
                createdAt = a.optString("created_at"),
            )
        }
    }

    data class DailyWeatherForecast(
        val dateIso: String,
        val dayLabel: String,
        val minTempC: Int,
        val maxTempC: Int,
        val rainChancePct: Int,
        val rainMm: Double,
        val et0Mm: Double,
    )

    data class DetailedWeatherReport(
        val tempC: Int,
        val humidityPct: Int,
        val windKph: Int,
        val rainChancePct: Int,
        val rainTimeLabel: String,
        val todayEt0Mm: Double,
        val conditionLabel: String,
        val horticultureTip: String,
        val polyhouseAdvice: List<String>,
        val daily: List<DailyWeatherForecast>,
    )

    /** Rich 7-day Open-Meteo horticulture microclimate forecast (temp, humidity, wind, FAO ET0, daily rain). */
    suspend fun fetchDetailedWeather(lat: Double?, lng: Double?): ApiResult<DetailedWeatherReport> =
        withContext(Dispatchers.IO) {
            if (lat == null || lng == null) {
                return@withContext ApiResult.Error("Select or search a nursery location to load live 7-day weather.")
            }
            var conn: HttpURLConnection? = null
            try {
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng" +
                        "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code" +
                        "&hourly=precipitation_probability" +
                        "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,et0_fao_evapotranspiration" +
                        "&forecast_days=7&timezone=auto",
                )
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7_000
                    readTimeout = 8_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "KrishiNestAI-Android/1.0")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext ApiResult.Error("Weather service returned HTTP $code.")
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                val curr = json.optJSONObject("current")
                val temp = curr?.optDouble("temperature_2m", 30.0)?.let { kotlin.math.round(it).toInt() } ?: 30
                val humidity = curr?.optInt("relative_humidity_2m", 58) ?: 58
                val wind = curr?.optDouble("wind_speed_10m", 10.0)?.let { kotlin.math.round(it).toInt() } ?: 10
                val wCode = curr?.optInt("weather_code", 0) ?: 0

                val hourly = json.optJSONObject("hourly")
                val rainArr = hourly?.optJSONArray("precipitation_probability")
                val timeArr = hourly?.optJSONArray("time")
                var maxRain24h = 0
                var peakTimeIso = ""
                if (rainArr != null) {
                    for (i in 0 until minOf(rainArr.length(), 24)) {
                        val v = rainArr.optInt(i, 0)
                        if (v > maxRain24h) {
                            maxRain24h = v
                            peakTimeIso = timeArr?.optString(i).orEmpty()
                        }
                    }
                }

                val dailyObj = json.optJSONObject("daily")
                val dTimes = dailyObj?.optJSONArray("time") ?: JSONArray()
                val dMax = dailyObj?.optJSONArray("temperature_2m_max") ?: JSONArray()
                val dMin = dailyObj?.optJSONArray("temperature_2m_min") ?: JSONArray()
                val dProb = dailyObj?.optJSONArray("precipitation_probability_max") ?: JSONArray()
                val dSum = dailyObj?.optJSONArray("precipitation_sum") ?: JSONArray()
                val dEt0 = dailyObj?.optJSONArray("et0_fao_evapotranspiration") ?: JSONArray()

                val dailyList = buildList {
                    for (i in 0 until minOf(7, dTimes.length())) {
                        val iso = dTimes.optString(i)
                        val dayLabel = runCatching {
                            val parsed = java.time.LocalDate.parse(iso)
                            when (i) {
                                0 -> "Today"
                                1 -> "Tomorrow"
                                else -> parsed.dayOfWeek.name.take(3).lowercase().replaceFirstChar(Char::uppercase) +
                                    " ${parsed.dayOfMonth}"
                            }
                        }.getOrDefault(iso)
                        add(
                            DailyWeatherForecast(
                                dateIso = iso,
                                dayLabel = dayLabel,
                                minTempC = kotlin.math.round(dMin.optDouble(i, 21.0)).toInt(),
                                maxTempC = kotlin.math.round(dMax.optDouble(i, 32.0)).toInt(),
                                rainChancePct = dProb.optInt(i, 0),
                                rainMm = kotlin.math.round(dSum.optDouble(i, 0.0) * 10.0) / 10.0,
                                et0Mm = kotlin.math.round(dEt0.optDouble(i, 4.2) * 10.0) / 10.0,
                            ),
                        )
                    }
                }
                val todayEt0 = dailyList.firstOrNull()?.et0Mm ?: 4.2
                val condition = when (wCode) {
                    0 -> "Clear Sky"
                    1, 2 -> "Partly Cloudy"
                    3 -> "Overcast"
                    in 45..48 -> "Fog / Mist"
                    in 51..67 -> "Rain Showers"
                    in 80..82 -> "Monsoon Showers"
                    in 95..99 -> "Thunderstorm"
                    else -> "Fair Growing Conditions"
                }
                val tip = when {
                    maxRain24h >= 55 -> "High rain probability ($maxRain24h%). Skip open-area evening watering and inspect tray drainage."
                    temp >= 35 -> "Heat stress alert ($temp°C). Deploy 50% shade-net, open roof vents, and run midday misting."
                    humidity >= 82 -> "High humidity ($humidity%). Space out pro-trays and avoid late-evening foliar watering to prevent damping-off."
                    todayEt0 >= 5.5 -> "High evapotranspiration (${todayEt0} mm/day). Split tray irrigation into 2 cycles (07:00 & 16:00)."
                    else -> "Balanced microclimate ($temp°C, $humidity% RH). Standard morning tray irrigation & scouting recommended."
                }
                val advice = buildList {
                    if (temp >= 34) add("Polyhouse ventilation: roll up side curtains early (08:30) to keep canopy under 33°C.")
                    else if (temp <= 16) add("Cool night / morning: close polyhouse side curtains before 17:30 to retain warmth for germination.")
                    else add("Ventilation: maintain 40–60% side-vent opening for steady airflow across seedling benches.")

                    if (humidity >= 80) add("Fungal watch: RH is $humidity% — monitor collar zones for Pythium/damping-off and ensure air circulation.")
                    else if (humidity <= 35) add("Low humidity ($humidity%): mist germination trays briefly at midday so cocopeat plugs do not crust.")

                    if (wind >= 18) add("Wind alert ($wind km/h): secure shade-net flaps and postpone foliar spray to avoid drift.")
                    else add("Foliar / WSF window: wind is calm ($wind km/h) — suitable for morning 19:19:19 fertigation.")

                    add("FAO ET₀ demand: $todayEt0 mm/day (~${(todayEt0 * 0.22).let { "%.1f".format(it) }} L per 98-cell tray block).")
                }

                ApiResult.Success(
                    DetailedWeatherReport(
                        tempC = temp,
                        humidityPct = humidity,
                        windKph = wind,
                        rainChancePct = maxRain24h,
                        rainTimeLabel = if (maxRain24h > 0) formatRainHour(peakTimeIso) else "",
                        todayEt0Mm = todayEt0,
                        conditionLabel = condition,
                        horticultureTip = tip,
                        polyhouseAdvice = advice,
                        daily = dailyList,
                    ),
                )
            } catch (e: Exception) {
                ApiResult.Error(
                    "Unable to fetch live weather (${e.localizedMessage ?: "check internet connection"}).",
                    isNetworkError = true,
                )
            } finally {
                conn?.disconnect()
            }
        }

    /** Open-Meteo weather strip using nursery coordinates; returns null when coordinates are missing. */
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

    data class PlantScanSummary(
        val title: String,
        val assessment: String,
        val observations: List<String>,
        val nextSteps: List<String>,
        val uncertainty: String,
    )

    data class DemandForecastEntry(
        val crop: String,
        val forecastedDemand: Int,
        val activeSupply: Int,
        val gap: Int,
        val confidence: String,
        val recommendedTrays98Cell: Int = 0,
        val leadDays: Int = 30,
        val targetSowBy: String = "",
    )

    data class WeeklyForecastPoint(
        val week: String,
        val weekStart: String,
        val expectedPlants: Int,
        val lowerBound: Int,
        val upperBound: Int,
    )

    data class DemandForecastReport(
        val modelVersion: String = "seasonal-es-v1",
        val pooledCrossNurseryUsed: Boolean = false,
        val weeksOfHistory: Int = 0,
        val mapePct: Double? = null,
        val weeklyForecast: List<WeeklyForecastPoint> = emptyList(),
        val entries: List<DemandForecastEntry> = emptyList(),
        val disclaimer: String = "",
    )

    data class IrrigationLineData(
        val id: String,
        val name: String,
        val emitterCount: Int,
        val flowLph: Double,
        val minutesPerCycle: Double,
        val cyclesPerDay: Int,
        val startTime: String,
        val intervalMinutes: Int? = null,
    )

    data class ManualOrderRecord(
        val id: String,
        val batchId: String,
        val customerName: String,
        val quantity: Int,
        val status: String,
        val notes: String,
        val createdAt: String,
    )

    suspend fun runPlantScan(
        token: String,
        scanType: String,
        dataUriImage: String,
    ): ApiResult<PlantScanSummary> {
        val body = JSONObject()
            .put("scan_type", scanType)
            .put("image", dataUriImage)
        return http.request("POST", "/plant-scan", token, body, readTimeoutMs = 45_000) { text ->
            val obj = JSONObject(text)
            val obs = obj.optJSONArray("observations") ?: JSONArray()
            val steps = obj.optJSONArray("next_steps") ?: JSONArray()
            PlantScanSummary(
                title = obj.optString("title", "Plant Analysis"),
                assessment = obj.optString("assessment", ""),
                observations = List(obs.length()) { i -> obs.optString(i) }.filter { it.isNotBlank() },
                nextSteps = List(steps.length()) { i -> steps.optString(i) }.filter { it.isNotBlank() },
                uncertainty = obj.optString("uncertainty", ""),
            )
        }
    }

    suspend fun getDemandForecastReport(token: String): ApiResult<DemandForecastReport> =
        http.request("GET", "/ml/demand-forecast", token) { text ->
            val obj = JSONObject(text)
            val arr = obj.optJSONArray("sowing_recommendations")
                ?: obj.optJSONArray("sowing_plan")
                ?: obj.optJSONArray("forecasts")
                ?: obj.optJSONArray("crops")
                ?: obj.optJSONArray("recommendations")
                ?: JSONArray()
            val entries = List(arr.length()) { i ->
                val f = arr.getJSONObject(i)
                val demand = f.optInt(
                    "projected_4wk_demand",
                    f.optInt("forecasted_demand", f.optInt("projected_demand", 0)),
                )
                val supply = f.optInt(
                    "active_plants",
                    f.optInt("active_supply", f.optInt("current_supply", 0)),
                )
                val gap = f.optInt(
                    "shortage_gap",
                    f.optInt("recommended_gap", f.optInt("gap", (demand - supply).coerceAtLeast(0))),
                )
                val trays98 = f.optInt("recommended_trays_98cell", if (gap > 0) (gap + 97) / 98 else 0)
                DemandForecastEntry(
                    crop = f.optString("crop", "Crop"),
                    forecastedDemand = demand,
                    activeSupply = supply,
                    gap = gap,
                    confidence = f.optString("confidence", f.optString("trend", "4-week forecast")),
                    recommendedTrays98Cell = trays98,
                    leadDays = f.optInt("lead_days", 30).coerceAtLeast(7),
                    targetSowBy = f.optString("target_sow_by", ""),
                )
            }
            val wkArr = obj.optJSONArray("weekly_forecast") ?: JSONArray()
            val horizon = List(wkArr.length()) { i ->
                val w = wkArr.getJSONObject(i)
                val exp = w.optInt("expected_plants", 0)
                WeeklyForecastPoint(
                    week = w.optString("week", "W${i + 1}"),
                    weekStart = w.optString("week_start", ""),
                    expectedPlants = exp,
                    lowerBound = w.optInt("lower_bound", (exp * 0.8).toInt()),
                    upperBound = w.optInt("upper_bound", (exp * 1.2).toInt()),
                )
            }
            val mape = if (obj.has("mape_pct") && !obj.isNull("mape_pct")) obj.optDouble("mape_pct") else null
            DemandForecastReport(
                modelVersion = obj.optString("model_version", "seasonal-es-v1"),
                pooledCrossNurseryUsed = obj.optBoolean("pooled_cross_nursery_used", false),
                weeksOfHistory = obj.optInt("weeks_of_history", 0),
                mapePct = mape,
                weeklyForecast = horizon,
                entries = entries,
                disclaimer = obj.optString("disclaimer", ""),
            )
        }

    suspend fun getDemandForecast(token: String): ApiResult<List<DemandForecastEntry>> =
        when (val res = getDemandForecastReport(token)) {
            is ApiResult.Success -> ApiResult.Success(res.data.entries)
            is ApiResult.Error -> res
        }

    suspend fun getIrrigationLines(token: String, shedId: String): ApiResult<List<IrrigationLineData>> =
        http.request("GET", "/nursery/sheds/$shedId/irrigation", token) { text ->
            if (text.isBlank() || text.trim() == "null") return@request emptyList()
            val arr = JSONObject(text).optJSONArray("lines") ?: JSONArray()
            List(arr.length()) { i ->
                val l = arr.getJSONObject(i)
                IrrigationLineData(
                    id = l.optString("id"),
                    name = l.optString("name", "Drip line"),
                    emitterCount = l.optInt("emitter_count", 20),
                    flowLph = l.optDouble("emitter_flow_lph", 2.0),
                    minutesPerCycle = l.optDouble("minutes_per_cycle", 15.0),
                    cyclesPerDay = l.optInt("cycles_per_day", 2),
                    startTime = l.optString("start_time", "07:00"),
                    intervalMinutes = if (l.has("interval_minutes") && !l.isNull("interval_minutes")) l.optInt("interval_minutes") else null,
                )
            }
        }

    suspend fun saveIrrigationLines(
        token: String,
        shedId: String,
        lines: List<IrrigationLineData>,
    ): ApiResult<List<IrrigationLineData>> {
        val arr = JSONArray()
        lines.forEachIndexed { idx, l ->
            val obj = JSONObject()
                .put("id", l.id.ifBlank { "line_${idx + 1}" })
                .put("name", l.name.trim())
                .put("start", JSONObject().put("x", 0.1).put("y", ((idx + 1) * 0.2).coerceAtMost(0.9)))
                .put("end", JSONObject().put("x", 0.9).put("y", ((idx + 1) * 0.2).coerceAtMost(0.9)))
                .put("emitter_count", l.emitterCount.coerceAtLeast(1))
                .put("emitter_flow_lph", l.flowLph.coerceAtLeast(0.5))
                .put("minutes_per_cycle", l.minutesPerCycle.coerceAtLeast(1.0))
                .put("cycles_per_day", l.cyclesPerDay.coerceIn(1, 24))
                .put("start_time", l.startTime.ifBlank { "07:00" })
            if (l.cyclesPerDay > 1) {
                obj.put("interval_minutes", (l.intervalMinutes ?: 240).coerceIn(15, 1439))
            }
            arr.put(obj)
        }
        val body = JSONObject().put("lines", arr)
        return http.request("PUT", "/nursery/sheds/$shedId/irrigation", token, body) { lines }
    }

    suspend fun listManualOrders(token: String): ApiResult<List<ManualOrderRecord>> =
        http.request("GET", "/nursery/orders", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ManualOrderRecord(
                    id = o.optString("id"),
                    batchId = o.optString("batch_id"),
                    customerName = o.optString("customer_name", "Customer"),
                    quantity = o.optInt("quantity", 0),
                    status = o.optString("status", "pending"),
                    notes = o.optString("notes", ""),
                    createdAt = o.optString("created_at", ""),
                )
            }
        }

    suspend fun createManualOrder(
        token: String,
        batchId: String,
        customerName: String,
        quantity: Int,
        notes: String,
    ): ApiResult<Unit> {
        val body = JSONObject()
            .put("batch_id", batchId)
            .put("customer_name", customerName.trim())
            .put("quantity", quantity.coerceAtLeast(1))
            .put("notes", notes.trim())
        return http.request("POST", "/nursery/orders", token, body) { _ -> }
    }

    data class SoilTestRecord(
        val id: String,
        val sampleKind: String, // nursery_media | field_soil
        val mediaType: String,  // cocopeat | vermiculite | perlite | potting_mix | soil | red_soil | black_cotton
        val label: String,
        val shedId: String? = null,
        val labName: String = "",
        val ph: Double,
        val ecDsM: Double? = null,
        val organicCarbonPct: Double? = null,
        val nitrogenKgHa: Double = 0.0,
        val phosphorusKgHa: Double = 0.0,
        val potassiumKgHa: Double = 0.0,
        val porosityPct: Double? = null,
        val ratings: Map<String, String> = emptyMap(),
        val advisorySummary: String = "",
        val notes: String = "",
        val createdAt: String = "",
    )

    data class SoilExtractedValues(
        val ph: Double? = null,
        val ecDsM: Double? = null,
        val nitrogenKgHa: Double? = null,
        val phosphorusKgHa: Double? = null,
        val potassiumKgHa: Double? = null,
        val organicCarbonPct: Double? = null,
        val porosityPct: Double? = null,
        val labName: String = "",
        val message: String = "",
    )

    data class HorticultureCropRec(
        val crop: String,
        val cultivar: String,
        val rootstock: String,
        val category: String,
        val score: Int,
        val suitability: String,
        val reasons: String,
        val limitations: String,
        val citation: String,
    )

    data class FertigationPlanResult(
        val crop: String,
        val rootstock: String,
        val mode: String,
        val stage: String,
        val estimatedCostInr: Double,
        val summaryLines: List<String>,
        val scheduleLines: List<String>,
        val organicAlternatives: String,
        val warnings: List<String>,
        val disclaimer: String,
    )

    suspend fun listSoilTests(token: String): ApiResult<List<SoilTestRecord>> =
        http.request("GET", "/agronomy/soil-tests", token) { text ->
            val arr = BackendHttpClient.parseArray(text)
            List(arr.length()) { i -> parseSoilTest(arr.getJSONObject(i)) }
        }

    suspend fun saveSoilTest(
        token: String,
        sampleKind: String,
        mediaType: String,
        label: String,
        shedId: String?,
        labName: String,
        ph: Double,
        ecDsM: Double?,
        organicCarbonPct: Double?,
        nitrogenKgHa: Double,
        phosphorusKgHa: Double,
        potassiumKgHa: Double,
        porosityPct: Double?,
        notes: String,
    ): ApiResult<SoilTestRecord> {
        val body = JSONObject()
            .put("sample_kind", sampleKind)
            .put("media_type", mediaType)
            .put("label", label.trim())
            .put("lab_name", labName.trim())
            .put("ph", ph.coerceIn(0.0, 14.0))
            .put("nitrogen_kg_ha", nitrogenKgHa.coerceIn(0.0, 5000.0))
            .put("phosphorus_kg_ha", phosphorusKgHa.coerceIn(0.0, 2000.0))
            .put("potassium_kg_ha", potassiumKgHa.coerceIn(0.0, 5000.0))
            .put("notes", notes.trim())
        if (!shedId.isNullOrBlank()) body.put("shed_id", shedId)
        if (ecDsM != null) body.put("ec_ds_m", ecDsM.coerceIn(0.0, 30.0))
        if (organicCarbonPct != null) body.put("organic_carbon_pct", organicCarbonPct.coerceIn(0.0, 100.0))
        if (porosityPct != null) body.put("porosity_pct", porosityPct.coerceIn(0.0, 100.0))
        return http.request("POST", "/agronomy/soil-tests", token, body) { text ->
            parseSoilTest(JSONObject(text))
        }
    }

    suspend fun extractSoilReport(
        token: String,
        sampleKind: String,
        mediaType: String,
        imageDataUri: String,
    ): ApiResult<SoilExtractedValues> {
        val body = JSONObject()
            .put("sample_kind", sampleKind)
            .put("media_type", mediaType)
            .put("image_data_uri", imageDataUri)
        return http.request("POST", "/agronomy/soil-tests/extract", token, body, readTimeoutMs = 45_000) { text ->
            val obj = JSONObject(text)
            val fields = obj.optJSONObject("fields") ?: JSONObject()
            fun optD(k: String): Double? = if (fields.has(k) && !fields.isNull(k)) fields.optDouble(k) else null
            SoilExtractedValues(
                ph = optD("ph"),
                ecDsM = optD("ec_ds_m"),
                nitrogenKgHa = optD("nitrogen_kg_ha"),
                phosphorusKgHa = optD("phosphorus_kg_ha"),
                potassiumKgHa = optD("potassium_kg_ha"),
                organicCarbonPct = optD("organic_carbon_pct"),
                porosityPct = optD("porosity_pct"),
                labName = fields.optString("lab_name"),
                message = obj.optString("message"),
            )
        }
    }

    suspend fun deleteSoilTest(token: String, testId: String): ApiResult<Unit> =
        http.request("DELETE", "/agronomy/soil-tests/$testId", token) { _ -> }

    suspend fun recommendHorticultureCrops(
        token: String,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        season: String,
        waterSource: String,
        protectedCultivation: Boolean,
    ): ApiResult<List<HorticultureCropRec>> {
        val body = JSONObject()
            .put("season", season)
            .put("water_source", waterSource)
            .put("protected_cultivation", protectedCultivation)
        if (!soilTestId.isNullOrBlank()) body.put("soil_test_id", soilTestId)
        if (ph != null) body.put("ph", ph.coerceIn(0.0, 14.0))
        if (ecDsM != null) body.put("ec_ds_m", ecDsM.coerceIn(0.0, 30.0))
        return http.request("POST", "/agronomy/crops/recommend", token, body) { text ->
            val arr = JSONObject(text).optJSONArray("recommendations") ?: JSONArray()
            List(arr.length()) { i ->
                val c = arr.getJSONObject(i)
                HorticultureCropRec(
                    crop = c.optString("crop"),
                    cultivar = c.optString("recommended_cultivar"),
                    rootstock = c.optString("rootstock"),
                    category = c.optString("category"),
                    score = c.optInt("suitability_score", 0),
                    suitability = c.optString("suitability"),
                    reasons = c.optString("reasons"),
                    limitations = c.optString("limitations"),
                    citation = c.optString("citation"),
                )
            }
        }
    }

    private fun buildFertigationBody(
        mode: String,
        crop: String,
        stage: String,
        trayCount: Int,
        plantsPerTray: Int,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        organicPriority: Boolean,
    ): JSONObject {
        val body = JSONObject()
            .put("mode", mode)
            .put("crop", crop.trim())
            .put("stage", stage)
            .put("tray_count", trayCount.coerceIn(1, 500000))
            .put("plants_per_tray", plantsPerTray.coerceIn(1, 512))
            .put("area_acres", 1.0)
            .put("organic_priority", organicPriority)
        if (!soilTestId.isNullOrBlank()) body.put("soil_test_id", soilTestId)
        if (ph != null) body.put("ph", ph.coerceIn(0.0, 14.0))
        if (ecDsM != null) body.put("ec_ds_m", ecDsM.coerceIn(0.0, 30.0))
        return body
    }

    suspend fun calculateFertigation(
        token: String,
        mode: String,
        crop: String,
        stage: String,
        trayCount: Int,
        plantsPerTray: Int,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        organicPriority: Boolean,
    ): ApiResult<FertigationPlanResult> {
        val body = buildFertigationBody(mode, crop, stage, trayCount, plantsPerTray, soilTestId, ph, ecDsM, organicPriority)
        return http.request("POST", "/agronomy/fertigation/calculate", token, body) { text ->
            val obj = JSONObject(text)
            val pq = obj.optJSONObject("product_quantities") ?: JSONObject()
            val summaryLines = buildList {
                if (pq.optString("mode") == "nursery_tray") {
                    add("Watering total: ${pq.optInt("total_seedlings")} seedlings (${pq.optDouble("water_liters_per_cycle", 0.0)} L/cycle)")
                    add("NPK 19:19:19 WSF: ${pq.optDouble("wsf_19_19_19_g_per_cycle", 0.0)} g/cycle")
                    add("Calcium Nitrate: ${pq.optDouble("calcium_nitrate_g_per_cycle", 0.0)} g/cycle")
                    add("Potassium Nitrate (13:0:45): ${pq.optDouble("potassium_nitrate_13_00_45_g_per_cycle", 0.0)} g/cycle")
                    add("Trichoderma Bio: ${pq.optDouble("trichoderma_bio_g_per_batch", 0.0)} g/batch · Target EC ${pq.optDouble("target_solution_ec_ds_m", 1.2)} dS/m")
                } else {
                    add("Urea: ${pq.optDouble("urea_kg", 0.0)} kg · DAP: ${pq.optDouble("dap_kg", 0.0)} kg · MOP: ${pq.optDouble("mop_kg", 0.0)} kg")
                    add("Vermicompost: ${pq.optDouble("vermicompost_kg", 0.0)} kg")
                }
            }
            val schArr = obj.optJSONArray("split_schedule") ?: JSONArray()
            val schLines = List(schArr.length()) { i ->
                val s = schArr.getJSONObject(i)
                val st = s.optString("stage").replace("_", " ").replaceFirstChar(Char::uppercase)
                val tm = s.optString("timing")
                val org = s.optString("organic")
                listOf(st, tm, org).filter { it.isNotBlank() }.joinToString(" · ")
            }
            val warnArr = obj.optJSONArray("warnings") ?: JSONArray()
            FertigationPlanResult(
                crop = obj.optString("crop", crop),
                rootstock = obj.optString("rootstock"),
                mode = obj.optString("mode", mode),
                stage = obj.optString("stage", stage),
                estimatedCostInr = obj.optDouble("estimated_cost_inr", 0.0),
                summaryLines = summaryLines,
                scheduleLines = schLines,
                organicAlternatives = obj.optString("organic_alternatives"),
                warnings = List(warnArr.length()) { i -> warnArr.optString(i) }.filter { it.isNotBlank() },
                disclaimer = obj.optString("disclaimer"),
            )
        }
    }

    suspend fun downloadFertigationPdf(
        token: String,
        mode: String,
        crop: String,
        stage: String,
        trayCount: Int,
        plantsPerTray: Int,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        organicPriority: Boolean,
    ): ApiResult<ByteArray> {
        val body = buildFertigationBody(mode, crop, stage, trayCount, plantsPerTray, soilTestId, ph, ecDsM, organicPriority)
        return http.requestBytes("/agronomy/fertigation/pdf", token, accept = "application/pdf", method = "POST", body = body)
    }

    private fun parseSoilTest(obj: JSONObject): SoilTestRecord {
        fun JSONObject.optD(k: String): Double? = if (has(k) && !isNull(k)) optDouble(k) else null
        fun JSONObject.optStr(k: String): String = if (!has(k) || isNull(k)) "" else optString(k).takeUnless { it == "null" }.orEmpty()
        val rObj = obj.optJSONObject("ratings")
        val ratingsMap = buildMap<String, String> {
            rObj?.keys()?.forEach { k -> put(k, rObj.optString(k)) }
        }
        return SoilTestRecord(
            id = obj.optString("id"),
            sampleKind = obj.optStr("sample_kind").ifBlank { "nursery_media" },
            mediaType = obj.optStr("media_type").ifBlank { "cocopeat" },
            label = obj.optStr("label").ifBlank { "Media Sample" },
            shedId = obj.optStr("shed_id").ifBlank { null },
            labName = obj.optStr("lab_name"),
            ph = obj.optDouble("ph", 6.5),
            ecDsM = obj.optD("ec_ds_m"),
            organicCarbonPct = obj.optD("organic_carbon_pct"),
            nitrogenKgHa = obj.optDouble("nitrogen_kg_ha", 0.0),
            phosphorusKgHa = obj.optDouble("phosphorus_kg_ha", 0.0),
            potassiumKgHa = obj.optDouble("potassium_kg_ha", 0.0),
            porosityPct = obj.optD("porosity_pct"),
            ratings = ratingsMap,
            advisorySummary = obj.optStr("advisory_summary"),
            notes = obj.optStr("notes"),
            createdAt = obj.optStr("created_at"),
        )
    }

    suspend fun fulfillManualOrder(token: String, orderId: String): ApiResult<Unit> =
        http.request("POST", "/nursery/orders/$orderId/fulfill", token, JSONObject()) { _ -> }

    suspend fun changeEmail(token: String, currentPassword: String, newEmail: String): ApiResult<String> {
        val body = JSONObject()
            .put("current_password", currentPassword)
            .put("new_email", newEmail.trim())
        return http.request("POST", "/auth/change-email", token, body) { text ->
            JSONObject(text).optString("message").ifBlank { "Verification email sent to ${newEmail.trim()}." }
        }
    }

    suspend fun changePassword(token: String, currentPassword: String, newPassword: String): ApiResult<String> {
        val body = JSONObject()
            .put("current_password", currentPassword)
            .put("new_password", newPassword)
        return http.request("POST", "/auth/change-password", token, body) { text ->
            JSONObject(text).optString("message").ifBlank { "Password updated. Sign in with your new password." }
        }
    }

    suspend fun saveSeedLotRaw(token: String, existingId: String?, body: JSONObject): ApiResult<Unit> =
        if (existingId.isNullOrBlank()) {
            http.request("POST", "/nursery/seeds", token, body) { _ -> }
        } else {
            http.request("PUT", "/nursery/seeds/$existingId", token, body) { _ -> }
        }

    suspend fun downloadEnterpriseReportPdf(token: String, reportSlug: String): ApiResult<ByteArray> =
        http.requestBytes("/enterprise/reports/$reportSlug", token, accept = "application/pdf")

    // ─────────────────────────────────────────────────────────────────────
    // App Version / Feature Flags, FCM Device Registration, Bulk Stock & Account Lifecycle
    // (Sections 1.4, 4.9, 7.8, 8.1, 8.4, 8.10)
    // ─────────────────────────────────────────────────────────────────────

    data class AppVersionConfig(
        val minSupportedVersionCode: Int,
        val latestVersionCode: Int,
        val latestVersion: String,
        val forceUpdate: Boolean,
        val message: String,
        val paymentsEnabled: Boolean = true,
        val polyhouse3dEnabled: Boolean = true,
        val assistantEnabled: Boolean = true,
    )

    suspend fun fetchAppVersionConfig(): ApiResult<AppVersionConfig> =
        http.request("GET", "/app/version") { text ->
            val obj = JSONObject(text)
            val flags = obj.optJSONObject("feature_flags") ?: JSONObject()
            AppVersionConfig(
                minSupportedVersionCode = obj.optInt("min_supported_version_code", 1),
                latestVersionCode = obj.optInt("latest_version_code", 1),
                latestVersion = obj.optString("latest_version", "1.1.0"),
                forceUpdate = obj.optBoolean("force_update", false),
                message = obj.optString("message", ""),
                paymentsEnabled = flags.optBoolean("payments_enabled", true),
                polyhouse3dEnabled = flags.optBoolean("polyhouse_3d_enabled", true),
                assistantEnabled = flags.optBoolean("assistant_enabled", true),
            )
        }

    suspend fun registerPushDevice(
        authToken: String,
        fcmToken: String,
        deviceName: String,
    ): ApiResult<String> {
        val body = JSONObject()
            .put("token", fcmToken.trim())
            .put("platform", "android")
            .put("device_name", deviceName.take(120))
            .put("user_agent", "KrishiNestAI-Android")
        return http.request("POST", "/notifications/devices", authToken, body) { text ->
            JSONObject(text).optString("id").ifBlank { deviceIdForFcmToken(fcmToken) }
        }
    }

    suspend fun unregisterPushDevice(authToken: String, fcmToken: String): ApiResult<Unit> {
        val deviceId = deviceIdForFcmToken(fcmToken.trim())
        return http.request("DELETE", "/notifications/devices/$deviceId", authToken) { _ -> }
    }

    fun deviceIdForFcmToken(fcmToken: String): String = sha256Hex(fcmToken.trim()).take(32)

    data class BulkStockItem(
        val batchId: String,
        val plantCount: Int,
        val reason: String = "stock_update",
    )

    suspend fun bulkUpdateBatchStock(token: String, items: List<BulkStockItem>): ApiResult<Int> {
        val arr = JSONArray().apply {
            items.forEach { it ->
                put(
                    JSONObject()
                        .put("batch_id", it.batchId)
                        .put("plant_count", it.plantCount)
                        .put("reason", it.reason.take(200)),
                )
            }
        }
        val body = JSONObject().put("changes", arr)
        return http.request("POST", "/nursery/batches/bulk-stock", token, body) { text ->
            JSONObject(text).optInt("updated_count", items.size)
        }
    }

    suspend fun exportMyAccountData(token: String): ApiResult<String> =
        http.request("GET", "/users/me/export", token) { text -> text }

    suspend fun deleteMyAccount(token: String): ApiResult<String> =
        http.request("DELETE", "/users/me", token) { text ->
            runCatching { JSONObject(text).optString("message") }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: "Account deleted."
        }

    data class BasicUserProfileData(
        val displayName: String,
        val phoneNumber: String,
        val email: String,
        val emailVerified: Boolean,
        val photoFileId: String,
        val photoUrl: String,
    )

    suspend fun getBasicUserProfile(token: String): ApiResult<BasicUserProfileData> =
        http.request("GET", "/users/me", token) { text ->
            val obj = JSONObject(text)
            BasicUserProfileData(
                displayName = obj.optString("display_name").takeUnless { it == "null" }.orEmpty(),
                phoneNumber = obj.optString("phone_number").takeUnless { it == "null" }.orEmpty(),
                email = obj.optString("email").takeUnless { it == "null" }.orEmpty(),
                emailVerified = obj.optBoolean("email_verified", false),
                photoFileId = obj.optString("photo_file_id").takeUnless { it == "null" }.orEmpty(),
                photoUrl = obj.optString("photo_url").takeUnless { it == "null" }.orEmpty(),
            )
        }

    /** Updates Farmer display name, phone & optional photo via PATCH /api/v1/users/me (UserProfilePatch schema). */
    suspend fun updateBasicUserProfile(
        token: String,
        displayName: String? = null,
        phoneNumber: String? = null,
        photoFileId: String? = null,
    ): ApiResult<BasicUserProfileData> {
        val body = JSONObject()
        if (!displayName.isNullOrBlank()) body.put("display_name", displayName.trim())
        if (!phoneNumber.isNullOrBlank()) body.put("phone_number", phoneNumber.trim())
        if (!photoFileId.isNullOrBlank()) body.put("photo_file_id", photoFileId.trim())
        return http.request("PATCH", "/users/me", token, body) { text ->
            val obj = JSONObject(text)
            BasicUserProfileData(
                displayName = obj.optString("display_name").takeUnless { it == "null" }.orEmpty(),
                phoneNumber = obj.optString("phone_number").takeUnless { it == "null" }.orEmpty(),
                email = obj.optString("email").takeUnless { it == "null" }.orEmpty(),
                emailVerified = obj.optBoolean("email_verified", false),
                photoFileId = obj.optString("photo_file_id").takeUnless { it == "null" }.orEmpty(),
                photoUrl = obj.optString("photo_url").takeUnless { it == "null" }.orEmpty(),
            )
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        val ALLOWED_SEED_CATEGORIES = listOf(
            "vegetable", "fruit", "flower", "spice", "cereal",
            "pulse", "oilseed", "medicinal", "forest", "plantation", "other",
        )

        /** Escapes CSV formula-injection triggers (=, +, -, @, tab, CR, LF) and quotes safely (Section 3.8). */
        fun escapeCsvCell(raw: Any?): String {
            val s = raw?.toString().orEmpty()
            val neutralized = if (s.isNotEmpty() && s[0] in setOf('=', '+', '-', '@', '\t', '\r', '\n')) {
                "'$s"
            } else {
                s
            }
            return "\"" + neutralized.replace("\"", "\"\"") + "\""
        }

        /** Prepends UTF-8 BOM (\uFEFF) so Excel / LibreOffice render Telugu, Hindi, Tamil & Kannada CSVs cleanly (Section 3.8). */
        fun toUtf8BomCsvBytes(csvContent: String): ByteArray {
            val withBom = if (csvContent.startsWith("\uFEFF")) csvContent else "\uFEFF$csvContent"
            return withBom.toByteArray(Charsets.UTF_8)
        }

        /**
         * Pure, unit-testable seasonal demand projection adjuster for Kharif / Rabi / Zaid horticulture windows.
         * Scales crop demand by agronomic crop-season affinity and recomputes shortage gap & 98-cell tray targets.
         */
        fun applySeasonalDemandAdjustment(
            report: DemandForecastReport,
            season: String,
        ): DemandForecastReport {
            val normalized = season.trim().lowercase()
            if (normalized.isBlank() || normalized == "all") return report

            val horizonFactor = when (normalized) {
                "kharif" -> 1.15
                "rabi" -> 1.10
                "zaid" -> 0.95
                else -> 1.0
            }

            fun cropSeasonMultiplier(cropRaw: String): Double {
                val c = cropRaw.trim().lowercase()
                return when (normalized) {
                    "kharif" -> when {
                        c.contains("chilli") || c.contains("mirchi") || c.contains("brinjal") ||
                            c.contains("eggplant") || c.contains("papaya") || c.contains("marigold") ||
                            c.contains("drumstick") -> 1.22
                        c.contains("tomato") || c.contains("okra") || c.contains("bhendi") -> 1.15
                        c.contains("cabbage") || c.contains("cauliflower") || c.contains("broccoli") -> 0.85
                        else -> 1.12
                    }
                    "rabi" -> when {
                        c.contains("cabbage") || c.contains("cauliflower") || c.contains("onion") ||
                            c.contains("capsicum") || c.contains("broccoli") || c.contains("strawberry") -> 1.25
                        c.contains("tomato") || c.contains("marigold") || c.contains("chrysanthemum") -> 1.16
                        c.contains("watermelon") || c.contains("muskmelon") -> 0.82
                        else -> 1.08
                    }
                    "zaid" -> when {
                        c.contains("watermelon") || c.contains("muskmelon") || c.contains("cucumber") ||
                            c.contains("gourd") || c.contains("ridge") || c.contains("bitter") ||
                            c.contains("okra") -> 1.28
                        c.contains("chilli") || c.contains("tomato") -> 0.96
                        c.contains("cabbage") || c.contains("cauliflower") -> 0.75
                        else -> 0.95
                    }
                    else -> 1.0
                }
            }

            val adjustedHorizon = report.weeklyForecast.map { pt ->
                val scaled = kotlin.math.round(pt.expectedPlants * horizonFactor).toInt().coerceAtLeast(0)
                val low = kotlin.math.round(pt.lowerBound * horizonFactor).toInt().coerceAtLeast(0)
                val high = kotlin.math.round(pt.upperBound * horizonFactor).toInt().coerceAtLeast(scaled)
                pt.copy(expectedPlants = scaled, lowerBound = low, upperBound = high)
            }

            val adjustedEntries = report.entries.map { e ->
                val mult = cropSeasonMultiplier(e.crop)
                val baseDemand = if (e.forecastedDemand > 0) e.forecastedDemand else maxOf(e.activeSupply, 200)
                val scaledDemand = kotlin.math.round(baseDemand * mult).toInt().coerceAtLeast(0)
                val newGap = (scaledDemand - e.activeSupply).coerceAtLeast(0)
                val newTrays = if (newGap > 0) (newGap + 97) / 98 else 0
                e.copy(
                    forecastedDemand = scaledDemand,
                    gap = newGap,
                    recommendedTrays98Cell = newTrays,
                )
            }.sortedWith(
                compareByDescending<DemandForecastEntry> { it.recommendedTrays98Cell }
                    .thenByDescending { it.forecastedDemand },
            )

            return report.copy(
                weeklyForecast = adjustedHorizon,
                entries = adjustedEntries,
            )
        }
    }
}
