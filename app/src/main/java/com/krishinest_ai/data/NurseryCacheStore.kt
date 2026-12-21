package com.krishinest_ai.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight persistent offline cache for the Nursery dashboard (avoids Room KSP overhead
 * while keeping instant startup, offline browsing, and "Last synced" timestamps).
 */
class NurseryCacheStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lastSyncedAtMillis: Long?
        get() = prefs.getLong(KEY_LAST_SYNCED, 0L).takeIf { it > 0L }
        set(value) {
            prefs.edit().putLong(KEY_LAST_SYNCED, value ?: 0L).apply()
        }

    fun saveSnapshot(
        batches: List<NurseryBatch>,
        sheds: List<NurseryShed>,
        seeds: List<SeedLot>,
        orders: List<MarketplaceOrder>,
        listings: List<MyListing>,
    ) {
        val obj = JSONObject()
            .put("batches", JSONArray().apply {
                batches.forEach { b ->
                    put(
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
                }
            })
            .put("sheds", JSONArray().apply {
                sheds.forEach { s ->
                    put(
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
                }
            })
            .put("seeds", JSONArray().apply {
                seeds.forEach { sd ->
                    put(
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
                }
            })
            .put("orders", JSONArray().apply {
                orders.forEach { o ->
                    put(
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
                            .put("createdAt", o.createdAt),
                    )
                }
            })
            .put("listings", JSONArray().apply {
                listings.forEach { l ->
                    put(
                        JSONObject()
                            .put("id", l.id)
                            .put("batchId", l.batchId)
                            .put("crop", l.crop)
                            .put("variety", l.variety)
                            .put("pricePerPlant", l.pricePerPlant)
                            .put("plantCount", l.plantCount)
                            .put("published", l.published)
                            .put("computedStatus", l.computedStatus),
                    )
                }
            })

        val now = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_SNAPSHOT, obj.toString())
            .putLong(KEY_LAST_SYNCED, now)
            .apply()
    }

    data class CachedData(
        val batches: List<NurseryBatch>,
        val sheds: List<NurseryShed>,
        val seeds: List<SeedLot>,
        val orders: List<MarketplaceOrder>,
        val listings: List<MyListing>,
        val lastSyncedAtMillis: Long?,
    )

    fun loadSnapshot(): CachedData? = runCatching {
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return null
        val obj = JSONObject(raw)
        val batchesArr = obj.optJSONArray("batches") ?: JSONArray()
        val batches = List(batchesArr.length()) { i ->
            val b = batchesArr.getJSONObject(i)
            val trayC = b.optInt("trayCount", -1).takeIf { it > 0 }
            val perTray = b.optInt("plantsPerTray", -1).takeIf { it > 0 }
            val photos = b.optJSONArray("photoFileIds") ?: JSONArray()
            NurseryBatch(
                id = b.optString("id"),
                batchName = b.optString("batchName"),
                crop = b.optString("crop"),
                variety = b.optString("variety"),
                growthStage = b.optString("growthStage", "seedling"),
                plantCount = b.optInt("plantCount"),
                shedId = b.optString("shedId"),
                shedName = b.optString("shedName"),
                section = b.optString("section"),
                status = b.optString("status", "active"),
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
        val shedsArr = obj.optJSONArray("sheds") ?: JSONArray()
        val sheds = List(shedsArr.length()) { i ->
            val s = shedsArr.getJSONObject(i)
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
        val seedsArr = obj.optJSONArray("seeds") ?: JSONArray()
        val seeds = List(seedsArr.length()) { i ->
            val sd = seedsArr.getJSONObject(i)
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
        val ordersArr = obj.optJSONArray("orders") ?: JSONArray()
        val orders = List(ordersArr.length()) { i ->
            val o = ordersArr.getJSONObject(i)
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
                status = o.optString("status"),
                fulfilment = o.optString("fulfilment"),
                paymentOption = o.optString("paymentOption"),
                nurseryUnread = o.optInt("nurseryUnread"),
                createdAt = o.optString("createdAt"),
            )
        }
        val listArr = obj.optJSONArray("listings") ?: JSONArray()
        val listings = List(listArr.length()) { i ->
            val l = listArr.getJSONObject(i)
            MyListing(
                id = l.optString("id"),
                batchId = l.optString("batchId"),
                crop = l.optString("crop"),
                variety = l.optString("variety"),
                pricePerPlant = l.optDouble("pricePerPlant"),
                plantCount = l.optInt("plantCount"),
                published = l.optBoolean("published"),
                computedStatus = l.optString("computedStatus"),
            )
        }
        CachedData(batches, sheds, seeds, orders, listings, lastSyncedAtMillis)
    }.getOrNull()

    fun enqueueMutation(mutation: QueuedMutation) {
        val current = loadQueue().toMutableList()
        current.add(mutation)
        saveQueue(current)
    }

    fun loadQueue(): List<QueuedMutation> = runCatching {
        val raw = prefs.getString(KEY_QUEUE, null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            QueuedMutation(
                id = o.optString("id"),
                kind = o.optString("kind"),
                targetId = o.optString("targetId"),
                payloadJson = o.optString("payloadJson"),
                createdAtMillis = o.optLong("createdAtMillis"),
            )
        }
    }.getOrDefault(emptyList())

    fun saveQueue(items: List<QueuedMutation>) {
        val arr = JSONArray().apply {
            items.forEach { m ->
                put(
                    JSONObject()
                        .put("id", m.id)
                        .put("kind", m.kind)
                        .put("targetId", m.targetId)
                        .put("payloadJson", m.payloadJson)
                        .put("createdAtMillis", m.createdAtMillis),
                )
            }
        }
        prefs.edit().putString(KEY_QUEUE, arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "krishinest_nursery_cache"
        private const val KEY_SNAPSHOT = "snapshot_json"
        private const val KEY_LAST_SYNCED = "last_synced_ms"
        private const val KEY_QUEUE = "offline_queue_json"
    }
}
