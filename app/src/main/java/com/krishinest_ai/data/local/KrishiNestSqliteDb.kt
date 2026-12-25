package com.krishinest_ai.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.PlantRequestProgressUpdate
import com.krishinest_ai.data.QueuedMutation
import com.krishinest_ai.data.SeedLot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Indexed SQLite local single-source-of-truth database (Sections 4.1, 3.4, 5.4, 5.5, 5.6, 5.7):
 * Replaces SharedPreferences JSON blobs with queryable, indexed SQLite tables while remaining
 * 100% compatible with Kotlin 2.4+ without KSP/annotation-processor fragility.
 *
 * Tables:
 * - batches, sheds, seeds, orders, listings, requests, issues, alerts
 * - queued_mutations (including 409 conflict_409 state)
 * - daily_checklists, spray_fertigation_logs, batch_cost_ledgers, batch_photo_journal
 * - sync_meta (last_synced_ms, delta cursor timestamps)
 */
class KrishiNestSqliteDb private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val _changeTick = MutableStateFlow(0L)
    val changeTick: StateFlow<Long> = _changeTick.asStateFlow()

    private fun bumpChangeTick() {
        _changeTick.value = System.currentTimeMillis()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS sync_meta (
                meta_key TEXT PRIMARY KEY,
                meta_val TEXT NOT NULL
            )
            """.trimIndent(),
        )
        for (table in ENTITY_TABLES) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $table (
                    id TEXT PRIMARY KEY,
                    sort_key TEXT NOT NULL DEFAULT '',
                    payload_json TEXT NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_${table}_sort ON $table(sort_key)")
        }
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS queued_mutations (
                id TEXT PRIMARY KEY,
                kind TEXT NOT NULL,
                target_id TEXT NOT NULL,
                payload_json TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL,
                status TEXT NOT NULL DEFAULT 'pending',
                conflict_message TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_queue_created ON queued_mutations(created_at_ms)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_checklists (
                id TEXT PRIMARY KEY,
                date_iso TEXT NOT NULL,
                task_key TEXT NOT NULL,
                label TEXT NOT NULL,
                completed INTEGER NOT NULL DEFAULT 0,
                reminder_time TEXT NOT NULL DEFAULT '07:00'
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS spray_fertigation_logs (
                id TEXT PRIMARY KEY,
                date_iso TEXT NOT NULL,
                batch_id TEXT NOT NULL,
                batch_label TEXT NOT NULL,
                product TEXT NOT NULL,
                dosage TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS batch_cost_ledgers (
                batch_id TEXT PRIMARY KEY,
                seed_cost REAL NOT NULL DEFAULT 0,
                media_cost REAL NOT NULL DEFAULT 0,
                labour_cost REAL NOT NULL DEFAULT 0,
                water_fert_cost REAL NOT NULL DEFAULT 0,
                target_margin_pct REAL NOT NULL DEFAULT 35,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS batch_photo_journal (
                id TEXT PRIMARY KEY,
                batch_id TEXT NOT NULL,
                date_iso TEXT NOT NULL,
                stage TEXT NOT NULL,
                caption TEXT NOT NULL,
                image_uri TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_journal_batch ON batch_photo_journal(batch_id, date_iso)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getMetaLong(key: String): Long? = synchronized(this) {
        readableDatabase.query("sync_meta", arrayOf("meta_val"), "meta_key = ?", arrayOf(key), null, null, null).use { c ->
            if (c.moveToFirst()) c.getString(0)?.toLongOrNull() else null
        }
    }

    fun setMetaLong(key: String, value: Long?) = synchronized(this) {
        val db = writableDatabase
        if (value == null || value <= 0L) {
            db.delete("sync_meta", "meta_key = ?", arrayOf(key))
        } else {
            val cv = ContentValues().apply {
                put("meta_key", key)
                put("meta_val", value.toString())
            }
            db.insertWithOnConflict("sync_meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        bumpChangeTick()
    }

    private fun replaceEntityTable(table: String, rows: List<Triple<String, String, JSONObject>>) = synchronized(this) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(table, null, null)
            for ((id, sortKey, json) in rows) {
                if (id.isBlank()) continue
                val cv = ContentValues().apply {
                    put("id", id)
                    put("sort_key", sortKey)
                    put("payload_json", json.toString())
                }
                db.insertWithOnConflict(table, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun queryEntityTable(table: String): List<JSONObject> = synchronized(this) {
        val out = mutableListOf<JSONObject>()
        readableDatabase.query(table, arrayOf("payload_json"), null, null, null, null, "sort_key DESC").use { c ->
            while (c.moveToNext()) {
                val raw = c.getString(0) ?: continue
                runCatching { JSONObject(raw) }.getOrNull()?.let { out.add(it) }
            }
        }
        out
    }

    fun saveFullSnapshot(
        batches: List<NurseryBatch>,
        sheds: List<NurseryShed>,
        seeds: List<SeedLot>,
        orders: List<MarketplaceOrder>,
        listings: List<MyListing>,
        requests: List<PlantRequestItem> = emptyList(),
        issues: List<NurseryIssue> = emptyList(),
        alerts: List<AlertItem> = emptyList(),
    ) {
        replaceEntityTable(
            "batches",
            batches.map { b ->
                Triple(
                    b.id,
                    b.expectedReadyDate ?: b.sowingDate ?: "",
                    JSONObject()
                        .put("id", b.id)
                        .put("batchName", b.batchName)
                        .put("crop", b.crop)
                        .put("variety", b.variety)
                        .put("growthStage", b.growthStage)
                        .put("plantCount", b.plantCount)
                        .put("shedId", b.shedId)
                        .put("shedName", b.shedName)
                        .put("section", b.section)
                        .put("status", b.status)
                        .put("isSample", b.isSample)
                        .put("expectedReadyDate", b.expectedReadyDate ?: "")
                        .put("sowingDate", b.sowingDate ?: "")
                        .put("plantingDate", b.plantingDate ?: "")
                        .put("seasonalSuitability", b.seasonalSuitability)
                        .put("seedQuantity", b.seedQuantity)
                        .put("germinatedCount", b.germinatedCount)
                        .put("trayCount", b.trayCount ?: -1)
                        .put("plantsPerTray", b.plantsPerTray ?: -1)
                        .put("seedLotId", b.seedLotId ?: "")
                        .put("notes", b.notes)
                        .put("revision", b.revision)
                        .put("photoFileIds", JSONArray(b.photoFileIds)),
                )
            },
        )
        replaceEntityTable(
            "sheds",
            sheds.map { s ->
                Triple(
                    s.id,
                    s.name,
                    JSONObject()
                        .put("id", s.id)
                        .put("name", s.name)
                        .put("structureType", s.structureType)
                        .put("capacity", s.capacity)
                        .put("occupied", s.occupied)
                        .put("sections", JSONArray(s.sections))
                        .put("isSample", s.isSample)
                        .put("photoFileIds", JSONArray(s.photoFileIds)),
                )
            },
        )
        replaceEntityTable(
            "seeds",
            seeds.map { sd ->
                Triple(
                    sd.id,
                    sd.expiryDate ?: sd.crop,
                    JSONObject()
                        .put("id", sd.id)
                        .put("crop", sd.crop)
                        .put("variety", sd.variety)
                        .put("category", sd.category)
                        .put("quantity", sd.quantity)
                        .put("unit", sd.unit)
                        .put("lowStockThreshold", sd.lowStockThreshold ?: -1.0)
                        .put("expiryDate", sd.expiryDate ?: ""),
                )
            },
        )
        replaceEntityTable(
            "orders",
            orders.map { o ->
                val tsJson = JSONObject().apply {
                    o.fulfilmentTimestamps.forEach { (k, v) -> put(k, v) }
                }
                Triple(
                    o.id,
                    o.createdAt,
                    JSONObject()
                        .put("id", o.id)
                        .put("requestCode", o.requestCode)
                        .put("farmerName", o.farmerName)
                        .put("phone", o.phone)
                        .put("crop", o.crop)
                        .put("variety", o.variety)
                        .put("quantity", o.quantity)
                        .put("unit", o.unit)
                        .put("totalAmount", o.totalAmount)
                        .put("status", o.status)
                        .put("fulfilment", o.fulfilment)
                        .put("paymentOption", o.paymentOption)
                        .put("nurseryUnread", o.nurseryUnread)
                        .put("createdAt", o.createdAt)
                        .put("batchId", o.batchId)
                        .put("listingId", o.listingId)
                        .put("plants", o.plants)
                        .put("unitPrice", o.unitPrice)
                        .put("address", o.address)
                        .put("notes", o.notes)
                        .put("paymentStatus", o.paymentStatus)
                        .put("paymentMethod", o.paymentMethod)
                        .put("paymentReference", o.paymentReference)
                        .put("paidAt", o.paidAt)
                        .put("refundedAt", o.refundedAt)
                        .put("refundReference", o.refundReference)
                        .put("refundReason", o.refundReason)
                        .put("fulfilmentStage", o.fulfilmentStage)
                        .put("fulfilmentTimestamps", tsJson)
                        .put("trackingNote", o.trackingNote)
                        .put("rejectionReason", o.rejectionReason)
                        .put("cancellationReason", o.cancellationReason)
                        .put("invoiceNumber", o.invoiceNumber)
                        .put("nurseryContact", o.nurseryContact)
                        .put("updatedAt", o.updatedAt),
                )
            },
        )
        replaceEntityTable(
            "listings",
            listings.map { l ->
                Triple(
                    l.id.ifBlank { l.batchId },
                    l.updatedAt.ifBlank { l.crop },
                    JSONObject()
                        .put("id", l.id)
                        .put("batchId", l.batchId)
                        .put("crop", l.crop)
                        .put("variety", l.variety)
                        .put("pricePerPlant", l.pricePerPlant)
                        .put("plantCount", l.plantCount)
                        .put("published", l.published)
                        .put("computedStatus", l.computedStatus)
                        .put("section", l.section)
                        .put("space", l.space)
                        .put("plantsPerTray", l.plantsPerTray ?: -1)
                        .put("growthStage", l.growthStage)
                        .put("expectedReadyDate", l.expectedReadyDate ?: "")
                        .put("batchStatus", l.batchStatus)
                        .put("pricePerTray", l.pricePerTray ?: -1.0)
                        .put("minimumPlants", l.minimumPlants)
                        .put("contact", l.contact)
                        .put("openOrders", l.openOrders)
                        .put("deliveredOrders", l.deliveredOrders)
                        .put("averageRating", l.averageRating ?: -1.0)
                        .put("reviewCount", l.reviewCount)
                        .put("createdAt", l.createdAt)
                        .put("updatedAt", l.updatedAt),
                )
            },
        )
        if (requests.isNotEmpty()) {
            replaceEntityTable(
                "requests",
                requests.map { r ->
                    val updatesJson = JSONArray().apply {
                        r.updates.forEach { u ->
                            put(
                                JSONObject()
                                    .put("status", u.status)
                                    .put("message", u.message)
                                    .put("actorRole", u.actorRole)
                                    .put("createdAt", u.createdAt)
                                    .put("photoFileIds", JSONArray(u.photoFileIds)),
                            )
                        }
                    }
                    Triple(
                        r.id,
                        r.createdAt,
                        JSONObject()
                            .put("id", r.id)
                            .put("crop", r.crop)
                            .put("variety", r.variety)
                            .put("farmerName", r.farmerName)
                            .put("quantity", r.quantity)
                            .put("nurseryUnread", r.nurseryUnread)
                            .put("status", r.status)
                            .put("neededWithinDays", r.neededWithinDays)
                            .put("notes", r.notes)
                            .put("updates", updatesJson)
                            .put("createdAt", r.createdAt)
                            .put("updatedAt", r.updatedAt),
                    )
                },
            )
        }
        if (issues.isNotEmpty()) {
            replaceEntityTable(
                "issues",
                issues.map { iss ->
                    Triple(
                        iss.id,
                        iss.status,
                        JSONObject()
                            .put("id", iss.id)
                            .put("title", iss.title)
                            .put("owner", iss.owner)
                            .put("status", iss.status),
                    )
                },
            )
        }
        if (alerts.isNotEmpty()) {
            replaceEntityTable(
                "alerts",
                alerts.map { a ->
                    Triple(
                        a.id,
                        a.createdAt,
                        JSONObject()
                            .put("id", a.id)
                            .put("title", a.title)
                            .put("body", a.body)
                            .put("read", a.read)
                            .put("createdAt", a.createdAt)
                            .put("type", a.type),
                    )
                },
            )
        }
        setMetaLong("last_synced_ms", System.currentTimeMillis())
    }

    fun hasAnyCachedRows(): Boolean = synchronized(this) {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM batches", null).use { c ->
            if (c.moveToFirst() && c.getInt(0) > 0) return@synchronized true
        }
        readableDatabase.rawQuery("SELECT COUNT(*) FROM sheds", null).use { c ->
            c.moveToFirst() && c.getInt(0) > 0
        }
    }

    fun loadBatches(): List<NurseryBatch> = queryEntityTable("batches").map { b ->
        val trayC = b.optInt("trayCount", -1).takeIf { it > 0 }
        val perTray = b.optInt("plantsPerTray", -1).takeIf { it > 0 }
        val photos = b.optJSONArray("photoFileIds") ?: JSONArray()
        NurseryBatch(
            id = b.optString("id"),
            batchName = b.optString("batchName"),
            crop = b.optString("crop"),
            variety = b.optString("variety"),
            growthStage = b.optString("growthStage", "seedling").trim().lowercase().ifBlank { "seedling" },
            plantCount = b.optInt("plantCount"),
            shedId = b.optString("shedId"),
            shedName = b.optString("shedName"),
            section = b.optString("section"),
            status = b.optString("status", "active").trim().lowercase().ifBlank { "active" },
            isSample = b.optBoolean("isSample"),
            expectedReadyDate = b.optString("expectedReadyDate").ifBlank { null },
            sowingDate = b.optString("sowingDate").ifBlank { null },
            plantingDate = b.optString("plantingDate").ifBlank { null },
            seasonalSuitability = b.optString("seasonalSuitability"),
            seedQuantity = b.optInt("seedQuantity", b.optInt("plantCount")),
            germinatedCount = b.optInt("germinatedCount", b.optInt("plantCount")),
            trayCount = trayC,
            plantsPerTray = perTray,
            seedLotId = b.optString("seedLotId").ifBlank { null },
            notes = b.optString("notes"),
            revision = b.optInt("revision", 1),
            photoFileIds = List(photos.length()) { j -> photos.optString(j) },
        )
    }

    fun loadSheds(): List<NurseryShed> = queryEntityTable("sheds").map { s ->
        val secs = s.optJSONArray("sections") ?: JSONArray()
        val photos = s.optJSONArray("photoFileIds") ?: JSONArray()
        NurseryShed(
            id = s.optString("id"),
            name = s.optString("name"),
            structureType = s.optString("structureType", "shed"),
            capacity = s.optInt("capacity", 1),
            occupied = s.optInt("occupied"),
            sections = List(secs.length()) { j -> secs.optString(j) },
            isSample = s.optBoolean("isSample"),
            photoFileIds = List(photos.length()) { j -> photos.optString(j) },
        )
    }

    fun loadSeeds(): List<SeedLot> = queryEntityTable("seeds").map { sd ->
        val th = sd.optDouble("lowStockThreshold", -1.0)
        SeedLot(
            id = sd.optString("id"),
            crop = sd.optString("crop"),
            variety = sd.optString("variety"),
            category = sd.optString("category", "vegetable"),
            quantity = sd.optDouble("quantity"),
            unit = sd.optString("unit", "seeds"),
            lowStockThreshold = if (th >= 0.0) th else null,
            expiryDate = sd.optString("expiryDate").ifBlank { null },
        )
    }

    fun loadOrders(): List<MarketplaceOrder> = queryEntityTable("orders").map { o ->
        val payOpt = o.optString("paymentOption", "pay_at_nursery").trim().lowercase()
        val st = o.optString("status", "requested").trim().lowercase()
        val rawStage = o.optString("fulfilmentStage").trim().lowercase().ifBlank { st }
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
        val tsObj = o.optJSONObject("fulfilmentTimestamps")
        val tsMap = buildMap<String, String> {
            tsObj?.keys()?.forEach { k ->
                val v = tsObj.optString(k)
                if (v.isNotBlank() && v != "null") put(k, v)
            }
        }
        MarketplaceOrder(
            id = o.optString("id"),
            requestCode = o.optString("requestCode"),
            farmerName = o.optString("farmerName"),
            phone = o.optString("phone"),
            crop = o.optString("crop"),
            variety = o.optString("variety"),
            quantity = o.optInt("quantity"),
            unit = o.optString("unit", "plant"),
            totalAmount = o.optDouble("totalAmount"),
            status = st,
            fulfilment = o.optString("fulfilment").trim().lowercase(),
            paymentOption = payOpt,
            nurseryUnread = o.optInt("nurseryUnread"),
            createdAt = o.optString("createdAt"),
            batchId = o.optString("batchId"),
            listingId = o.optString("listingId"),
            plants = o.optInt("plants", o.optInt("quantity")),
            unitPrice = o.optDouble("unitPrice", 0.0),
            address = o.optString("address"),
            notes = o.optString("notes"),
            paymentStatus = o.optString("paymentStatus").trim().lowercase().ifBlank { if (payOpt == "online") "unpaid" else "pay_at_nursery" },
            paymentMethod = o.optString("paymentMethod"),
            paymentReference = o.optString("paymentReference"),
            paidAt = o.optString("paidAt"),
            refundedAt = o.optString("refundedAt"),
            refundReference = o.optString("refundReference"),
            refundReason = o.optString("refundReason"),
            fulfilmentStage = effectiveStage,
            fulfilmentTimestamps = tsMap,
            trackingNote = o.optString("trackingNote"),
            rejectionReason = o.optString("rejectionReason"),
            cancellationReason = o.optString("cancellationReason"),
            invoiceNumber = o.optString("invoiceNumber"),
            nurseryContact = o.optString("nurseryContact"),
            updatedAt = o.optString("updatedAt").ifBlank { o.optString("createdAt") },
        )
    }

    fun loadListings(): List<MyListing> = queryEntityTable("listings").map { l ->
        val ppt = l.optInt("plantsPerTray", -1)
        val ptray = l.optDouble("pricePerTray", -1.0)
        val avgR = l.optDouble("averageRating", -1.0)
        MyListing(
            id = l.optString("id"),
            batchId = l.optString("batchId"),
            crop = l.optString("crop"),
            variety = l.optString("variety"),
            pricePerPlant = l.optDouble("pricePerPlant"),
            plantCount = l.optInt("plantCount"),
            published = l.optBoolean("published"),
            computedStatus = l.optString("computedStatus"),
            section = l.optString("section"),
            space = l.optString("space"),
            plantsPerTray = if (ppt > 0) ppt else null,
            growthStage = l.optString("growthStage"),
            expectedReadyDate = l.optString("expectedReadyDate").ifBlank { null },
            batchStatus = l.optString("batchStatus").ifBlank { "active" },
            pricePerTray = if (ptray >= 0.0) ptray else null,
            minimumPlants = l.optInt("minimumPlants", 1).coerceAtLeast(1),
            contact = l.optString("contact"),
            openOrders = l.optInt("openOrders", 0),
            deliveredOrders = l.optInt("deliveredOrders", 0),
            averageRating = if (avgR >= 0.0) avgR else null,
            reviewCount = l.optInt("reviewCount", 0),
            createdAt = l.optString("createdAt"),
            updatedAt = l.optString("updatedAt"),
        )
    }

    fun loadRequests(): List<PlantRequestItem> = queryEntityTable("requests").map { r ->
        val uArr = r.optJSONArray("updates") ?: JSONArray()
        val updates = List(uArr.length()) { i ->
            val u = uArr.optJSONObject(i) ?: JSONObject()
            val pArr = u.optJSONArray("photoFileIds") ?: JSONArray()
            PlantRequestProgressUpdate(
                status = u.optString("status").trim().lowercase(),
                message = u.optString("message"),
                photoFileIds = List(pArr.length()) { j -> pArr.optString(j) }.filter { it.isNotBlank() },
                actorRole = u.optString("actorRole", "nursery"),
                createdAt = u.optString("createdAt"),
            )
        }
        PlantRequestItem(
            id = r.optString("id"),
            crop = r.optString("crop"),
            farmerName = r.optString("farmerName"),
            quantity = r.optInt("quantity"),
            nurseryUnread = r.optInt("nurseryUnread"),
            status = r.optString("status", "requested").trim().lowercase(),
            variety = r.optString("variety"),
            neededWithinDays = r.optInt("neededWithinDays", 30),
            notes = r.optString("notes"),
            updates = updates,
            createdAt = r.optString("createdAt"),
            updatedAt = r.optString("updatedAt").ifBlank { r.optString("createdAt") },
        )
    }

    // ─── Offline Mutation Queue & 409 Conflict Persistence ───────────────

    fun loadQueue(): List<QueuedMutation> = synchronized(this) {
        val list = mutableListOf<QueuedMutation>()
        readableDatabase.query(
            "queued_mutations",
            arrayOf("id", "kind", "target_id", "payload_json", "created_at_ms", "status", "conflict_message"),
            null,
            null,
            null,
            null,
            "created_at_ms ASC",
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    QueuedMutation(
                        id = c.getString(0),
                        kind = c.getString(1),
                        targetId = c.getString(2),
                        payloadJson = c.getString(3),
                        createdAtMillis = c.getLong(4),
                        status = c.getString(5) ?: "pending",
                        conflictMessage = c.getString(6) ?: "",
                    ),
                )
            }
        }
        list
    }

    fun replaceQueue(items: List<QueuedMutation>) = synchronized(this) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("queued_mutations", null, null)
            items.forEach { m ->
                val cv = ContentValues().apply {
                    put("id", m.id)
                    put("kind", m.kind)
                    put("target_id", m.targetId)
                    put("payload_json", m.payloadJson)
                    put("created_at_ms", m.createdAtMillis)
                    put("status", m.status)
                    put("conflict_message", m.conflictMessage)
                }
                db.insertWithOnConflict("queued_mutations", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        bumpChangeTick()
    }

    // ─── Daily Checklists, Spray Logs, Batch Cost Ledger & Photo Journal ─

    data class ChecklistRow(val id: String, val dateIso: String, val taskKey: String, val label: String, val completed: Boolean, val reminderTime: String)
    data class SprayLogRow(val id: String, val dateIso: String, val batchId: String, val batchLabel: String, val product: String, val dosage: String, val notes: String)
    data class BatchCostRow(val batchId: String, val seedCost: Double, val mediaCost: Double, val labourCost: Double, val waterFertCost: Double, val targetMarginPct: Double)
    data class PhotoJournalRow(val id: String, val batchId: String, val dateIso: String, val stage: String, val caption: String, val imageUri: String)

    fun getOrInitChecklistForDate(dateIso: String): List<ChecklistRow> = synchronized(this) {
        val existing = mutableListOf<ChecklistRow>()
        readableDatabase.query("daily_checklists", null, "date_iso = ?", arrayOf(dateIso), null, null, "id ASC").use { c ->
            while (c.moveToNext()) {
                existing.add(
                    ChecklistRow(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        dateIso = c.getString(c.getColumnIndexOrThrow("date_iso")),
                        taskKey = c.getString(c.getColumnIndexOrThrow("task_key")),
                        label = c.getString(c.getColumnIndexOrThrow("label")),
                        completed = c.getInt(c.getColumnIndexOrThrow("completed")) != 0,
                        reminderTime = c.getString(c.getColumnIndexOrThrow("reminder_time")),
                    ),
                )
            }
        }
        if (existing.isNotEmpty()) return@synchronized existing

        val defaults = listOf(
            ChecklistRow("${dateIso}_1", dateIso, "water_morning", "Morning misting / drip moisture check", false, "07:00"),
            ChecklistRow("${dateIso}_2", dateIso, "scout_pests", "Scout polyhouse trays for damping-off & whitefly", false, "09:30"),
            ChecklistRow("${dateIso}_3", dateIso, "fertigation", "Check WSF / EC meter & fertigation tank", false, "11:00"),
            ChecklistRow("${dateIso}_4", dateIso, "seed_expiry", "Verify low-stock & expiring seed packets", false, "16:00"),
            ChecklistRow("${dateIso}_5", dateIso, "orders_handover", "Confirm pending farmer orders & pack ready trays", false, "17:30"),
        )
        val db = writableDatabase
        defaults.forEach { row ->
            val cv = ContentValues().apply {
                put("id", row.id)
                put("date_iso", row.dateIso)
                put("task_key", row.taskKey)
                put("label", row.label)
                put("completed", 0)
                put("reminder_time", row.reminderTime)
            }
            db.insertWithOnConflict("daily_checklists", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        defaults
    }

    fun setChecklistCompleted(id: String, completed: Boolean) = synchronized(this) {
        val cv = ContentValues().apply { put("completed", if (completed) 1 else 0) }
        writableDatabase.update("daily_checklists", cv, "id = ?", arrayOf(id))
        bumpChangeTick()
    }

    fun listSprayLogs(): List<SprayLogRow> = synchronized(this) {
        val list = mutableListOf<SprayLogRow>()
        readableDatabase.query("spray_fertigation_logs", null, null, null, null, null, "date_iso DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    SprayLogRow(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        dateIso = c.getString(c.getColumnIndexOrThrow("date_iso")),
                        batchId = c.getString(c.getColumnIndexOrThrow("batch_id")),
                        batchLabel = c.getString(c.getColumnIndexOrThrow("batch_label")),
                        product = c.getString(c.getColumnIndexOrThrow("product")),
                        dosage = c.getString(c.getColumnIndexOrThrow("dosage")),
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                    ),
                )
            }
        }
        list
    }

    fun addSprayLog(row: SprayLogRow) = synchronized(this) {
        val cv = ContentValues().apply {
            put("id", row.id)
            put("date_iso", row.dateIso)
            put("batch_id", row.batchId)
            put("batch_label", row.batchLabel)
            put("product", row.product)
            put("dosage", row.dosage)
            put("notes", row.notes)
        }
        writableDatabase.insertWithOnConflict("spray_fertigation_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        bumpChangeTick()
    }

    fun getBatchCost(batchId: String): BatchCostRow? = synchronized(this) {
        readableDatabase.query("batch_cost_ledgers", null, "batch_id = ?", arrayOf(batchId), null, null, null).use { c ->
            if (!c.moveToFirst()) return@synchronized null
            BatchCostRow(
                batchId = batchId,
                seedCost = c.getDouble(c.getColumnIndexOrThrow("seed_cost")),
                mediaCost = c.getDouble(c.getColumnIndexOrThrow("media_cost")),
                labourCost = c.getDouble(c.getColumnIndexOrThrow("labour_cost")),
                waterFertCost = c.getDouble(c.getColumnIndexOrThrow("water_fert_cost")),
                targetMarginPct = c.getDouble(c.getColumnIndexOrThrow("target_margin_pct")),
            )
        }
    }

    fun saveBatchCost(row: BatchCostRow) = synchronized(this) {
        val cv = ContentValues().apply {
            put("batch_id", row.batchId)
            put("seed_cost", row.seedCost)
            put("media_cost", row.mediaCost)
            put("labour_cost", row.labourCost)
            put("water_fert_cost", row.waterFertCost)
            put("target_margin_pct", row.targetMarginPct)
            put("updated_at_ms", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("batch_cost_ledgers", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        bumpChangeTick()
    }

    fun listPhotoJournal(batchId: String): List<PhotoJournalRow> = synchronized(this) {
        val list = mutableListOf<PhotoJournalRow>()
        readableDatabase.query("batch_photo_journal", null, "batch_id = ?", arrayOf(batchId), null, null, "date_iso DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    PhotoJournalRow(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        batchId = c.getString(c.getColumnIndexOrThrow("batch_id")),
                        dateIso = c.getString(c.getColumnIndexOrThrow("date_iso")),
                        stage = c.getString(c.getColumnIndexOrThrow("stage")),
                        caption = c.getString(c.getColumnIndexOrThrow("caption")),
                        imageUri = c.getString(c.getColumnIndexOrThrow("image_uri")),
                    ),
                )
            }
        }
        list
    }

    fun addPhotoJournal(row: PhotoJournalRow) = synchronized(this) {
        val cv = ContentValues().apply {
            put("id", row.id)
            put("batch_id", row.batchId)
            put("date_iso", row.dateIso)
            put("stage", row.stage)
            put("caption", row.caption)
            put("image_uri", row.imageUri)
        }
        writableDatabase.insertWithOnConflict("batch_photo_journal", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        bumpChangeTick()
    }

    fun wipeAllTables() = synchronized(this) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            (ENTITY_TABLES + listOf("sync_meta", "queued_mutations", "daily_checklists", "spray_fertigation_logs", "batch_cost_ledgers", "batch_photo_journal"))
                .forEach { db.delete(it, null, null) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        bumpChangeTick()
    }

    companion object {
        private const val DB_NAME = "krishinest_local.db"
        private const val DB_VERSION = 2
        private val ENTITY_TABLES = listOf("batches", "sheds", "seeds", "orders", "listings", "requests", "issues", "alerts")

        @Volatile
        private var instance: KrishiNestSqliteDb? = null

        fun getInstance(context: Context): KrishiNestSqliteDb =
            instance ?: synchronized(this) {
                instance ?: KrishiNestSqliteDb(context.applicationContext).also { instance = it }
            }
    }
}
