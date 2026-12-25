package com.krishinest_ai.data

import android.content.Context
import android.content.SharedPreferences
import com.krishinest_ai.data.local.KrishiNestSqliteDb
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * SQLite-backed offline repository & mutation queue (Sections 3.4 & 4.1).
 * Delegates all entity storage (`batches`, `sheds`, `seeds`, `orders`, `listings`, `requests`,
 * `issues`, `alerts`, `queued_mutations`) to `KrishiNestSqliteDb` while transparently migrating
 * any legacy SharedPreferences JSON snapshot on first boot.
 */
class NurseryCacheStore(context: Context) {
    private val db: KrishiNestSqliteDb = KrishiNestSqliteDb.getInstance(context)
    private val legacyPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val changeTick: StateFlow<Long> = db.changeTick

    init {
        migrateLegacyPrefsIfNeeded()
    }

    var lastSyncedAtMillis: Long?
        get() = db.getMetaLong(KEY_LAST_SYNCED)
        set(value) {
            db.setMetaLong(KEY_LAST_SYNCED, value)
        }

    fun saveSnapshot(
        batches: List<NurseryBatch>,
        sheds: List<NurseryShed>,
        seeds: List<SeedLot>,
        orders: List<MarketplaceOrder>,
        listings: List<MyListing>,
        requests: List<PlantRequestItem> = emptyList(),
        issues: List<NurseryIssue> = emptyList(),
        alerts: List<AlertItem> = emptyList(),
    ) {
        db.saveFullSnapshot(
            batches = batches,
            sheds = sheds,
            seeds = seeds,
            orders = orders,
            listings = listings,
            requests = requests,
            issues = issues,
            alerts = alerts,
        )
    }

    data class CachedData(
        val batches: List<NurseryBatch>,
        val sheds: List<NurseryShed>,
        val seeds: List<SeedLot>,
        val orders: List<MarketplaceOrder>,
        val listings: List<MyListing>,
        val requests: List<PlantRequestItem> = emptyList(),
        val lastSyncedAtMillis: Long?,
    )

    fun loadSnapshot(): CachedData? = runCatching {
        if (!db.hasAnyCachedRows() && lastSyncedAtMillis == null) return null
        CachedData(
            batches = db.loadBatches(),
            sheds = db.loadSheds(),
            seeds = db.loadSeeds(),
            orders = db.loadOrders(),
            listings = db.loadListings(),
            requests = db.loadRequests(),
            lastSyncedAtMillis = lastSyncedAtMillis,
        )
    }.getOrNull()

    fun enqueueMutation(mutation: QueuedMutation) {
        val current = loadQueue().toMutableList()
        current.add(mutation)
        saveQueue(current)
    }

    fun loadQueue(): List<QueuedMutation> = db.loadQueue()

    fun saveQueue(items: List<QueuedMutation>) {
        db.replaceQueue(items)
    }

    fun clear() {
        db.wipeAllTables()
        legacyPrefs.edit().clear().apply()
    }

    fun clearAll() = clear()

    private fun migrateLegacyPrefsIfNeeded() {
        runCatching {
            val rawQueue = legacyPrefs.getString(KEY_QUEUE, null)
            if (!rawQueue.isNullOrBlank()) {
                val arr = JSONArray(rawQueue)
                val migrated = List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    QueuedMutation(
                        id = o.optString("id"),
                        kind = o.optString("kind"),
                        targetId = o.optString("targetId"),
                        payloadJson = o.optString("payloadJson"),
                        createdAtMillis = o.optLong("createdAtMillis"),
                    )
                }
                if (migrated.isNotEmpty() && db.loadQueue().isEmpty()) {
                    db.replaceQueue(migrated)
                }
                legacyPrefs.edit().remove(KEY_QUEUE).apply()
            }
            val legacySynced = legacyPrefs.getLong(KEY_LAST_SYNCED, 0L)
            if (legacySynced > 0L && db.getMetaLong(KEY_LAST_SYNCED) == null) {
                db.setMetaLong(KEY_LAST_SYNCED, legacySynced)
            }
            if (legacyPrefs.contains(KEY_SNAPSHOT)) {
                legacyPrefs.edit().remove(KEY_SNAPSHOT).remove(KEY_LAST_SYNCED).apply()
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "krishinest_nursery_cache"
        private const val KEY_SNAPSHOT = "snapshot_json"
        private const val KEY_LAST_SYNCED = "last_synced_ms"
        private const val KEY_QUEUE = "offline_queue_json"
    }
}
