package com.krishinest_ai.ui.nursery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.AttentionItem
import com.krishinest_ai.data.FirebaseAuthClient
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MessagePreview
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryApi
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryCacheStore
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.ReadySoonItem
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.data.SessionStore
import com.krishinest_ai.data.WeatherSummary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class NurseryViewModel(application: Application) : AndroidViewModel(application) {
    private val api = NurseryApi()
    private val cache = NurseryCacheStore(application)
    private val sessionStore = SessionStore(application)
    private val firebaseAuth = FirebaseAuthClient()

    private val _state = MutableStateFlow(NurseryHomeState())
    val state: StateFlow<NurseryHomeState> = _state.asStateFlow()

    init {
        loadFromCache()
    }

    private fun loadFromCache() {
        val cached = cache.loadSnapshot() ?: return
        val computed = computeDashboard(
            current = _state.value,
            batches = cached.batches,
            sheds = cached.sheds,
            seeds = cached.seeds,
            issues = emptyList(),
            orders = cached.orders,
            listings = cached.listings,
            plantRequests = emptyList(),
            alerts = emptyList(),
            weather = null,
        )
        _state.value = computed.copy(
            isInitialLoading = false,
            lastSyncedAtMillis = cached.lastSyncedAtMillis,
            isSyncedFromServer = false,
        )
    }

    fun seedHeader(
        nurseryName: String?,
        ownerName: String?,
        verified: Boolean,
        verificationStatus: String,
        isOnline: Boolean,
    ) {
        _state.value = _state.value.copy(
            nurseryName = nurseryName?.takeIf { it.isNotBlank() } ?: _state.value.nurseryName,
            ownerName = ownerName?.takeIf { it.isNotBlank() } ?: _state.value.ownerName,
            verified = verified || _state.value.verified,
            verificationStatus = if (verificationStatus.isNotBlank()) verificationStatus else _state.value.verificationStatus,
            isOnline = isOnline,
        )
    }

    fun setOnline(isOnline: Boolean) {
        _state.value = _state.value.copy(isOnline = isOnline)
    }

    fun clearActionMessage() {
        _state.value = _state.value.copy(actionMessage = null, errorMessage = null)
    }

    /**
     * Fetches all nursery dashboard lists in parallel with async(), filters out is_sample records,
     * caches snapshot locally for instant offline display, and updates UI state.
     */
    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _state.value = _state.value.copy(
                    isRefreshing = !_state.value.isInitialLoading,
                    errorMessage = null,
                )
            }

            val token = resolveToken()
            if (token.isNullOrBlank()) {
                _state.value = _state.value.copy(isInitialLoading = false, isRefreshing = false)
                return@launch
            }

            coroutineScope {
                val metaDef = async { api.getProfileMeta(token) }
                val batchesDef = async { api.getBatches(token) }
                val shedsDef = async { api.getSheds(token) }
                val seedsDef = async { api.getSeeds(token) }
                val issuesDef = async { api.getIssues(token) }
                val ordersDef = async { api.getOrders(token) }
                val listingsDef = async { api.getMyListings(token) }
                val plantReqDef = async { api.getPlantRequests(token) }
                val alertsDef = async { api.getAlerts(token) }

                val metaRes = metaDef.await()
                val batchesRes = batchesDef.await()
                val shedsRes = shedsDef.await()
                val seedsRes = seedsDef.await()
                val issuesRes = issuesDef.await()
                val ordersRes = ordersDef.await()
                val listingsRes = listingsDef.await()
                val plantReqRes = plantReqDef.await()
                val alertsRes = alertsDef.await()

                val meta = (metaRes as? ApiResult.Success)?.data
                val lat = meta?.latitude ?: _state.value.latitude
                val lng = meta?.longitude ?: _state.value.longitude
                val weather = if (lat != null && lng != null) api.fetchWeather(lat, lng) else null

                val anySuccess = listOf(metaRes, batchesRes, shedsRes, seedsRes, ordersRes, listingsRes)
                    .any { it is ApiResult.Success }

                val batches = (batchesRes as? ApiResult.Success)?.data ?: _state.value.batches
                val sheds = (shedsRes as? ApiResult.Success)?.data ?: _state.value.sheds
                val seeds = (seedsRes as? ApiResult.Success)?.data ?: _state.value.seeds
                val issues = (issuesRes as? ApiResult.Success)?.data ?: _state.value.issues
                val orders = (ordersRes as? ApiResult.Success)?.data ?: _state.value.allOrders
                val listings = (listingsRes as? ApiResult.Success)?.data ?: _state.value.listings
                val plantReqs = (plantReqRes as? ApiResult.Success)?.data ?: emptyList()
                val alerts = (alertsRes as? ApiResult.Success)?.data ?: _state.value.alerts

                if (anySuccess) {
                    cache.saveSnapshot(batches, sheds, seeds, orders, listings)
                }

                val base = _state.value.copy(
                    nurseryName = meta?.nurseryName ?: _state.value.nurseryName,
                    ownerName = meta?.ownerName ?: _state.value.ownerName,
                    verified = meta?.verified ?: _state.value.verified,
                    verificationStatus = meta?.verificationStatus ?: _state.value.verificationStatus,
                    latitude = lat,
                    longitude = lng,
                )

                _state.value = computeDashboard(
                    current = base,
                    batches = batches,
                    sheds = sheds,
                    seeds = seeds,
                    issues = issues,
                    orders = orders,
                    listings = listings,
                    plantRequests = plantReqs,
                    alerts = alerts,
                    weather = if (lat != null && lng != null) weather ?: _state.value.weather else null,
                ).copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    isSyncedFromServer = anySuccess,
                    lastSyncedAtMillis = if (anySuccess) System.currentTimeMillis() else cache.lastSyncedAtMillis,
                    ordersError = (ordersRes as? ApiResult.Error)?.message,
                    shedsError = (shedsRes as? ApiResult.Error)?.message,
                    batchesError = (batchesRes as? ApiResult.Error)?.message,
                    errorMessage = if (!anySuccess && batchesRes is ApiResult.Error) batchesRes.message else null,
                )
            }
        }
    }

    fun acceptOrder(orderId: String) = updateOrder(orderId, "confirmed", "Order accepted!")
    fun declineOrder(orderId: String) = updateOrder(orderId, "rejected", "Order declined.")
    fun markOrderReady(orderId: String) = updateOrder(orderId, "ready", "Marked ready for pickup/delivery.")
    fun completeHandover(orderId: String) = updateOrder(
        orderId = orderId,
        status = "delivered",
        successMsg = "Cash collected & handover completed!",
        cashCollected = true,
    )

    private fun updateOrder(
        orderId: String,
        status: String,
        successMsg: String,
        cashCollected: Boolean = false,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = api.updateOrderStatus(token, orderId, status, cashCollected = cashCollected)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = successMsg)
                    refresh(silent = true)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun toggleListing(batchId: String, published: Boolean) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = api.toggleListingVisibility(token, batchId, published)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        actionMessage = if (published) "Listing published." else "Listing hidden.",
                    )
                    refresh(silent = true)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun markAlertRead(alertId: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            if (api.markAlertRead(token, alertId) is ApiResult.Success) {
                val updated = _state.value.alerts.map { if (it.id == alertId) it.copy(read = true) else it }
                _state.value = _state.value.copy(
                    alerts = updated,
                    unreadAlertsCount = updated.count { !it.read },
                )
            }
        }
    }

    fun createBatch(
        crop: String,
        variety: String,
        sowingDate: String,
        seedQty: Int,
        plantCount: Int,
        stage: String,
        shedId: String,
        section: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (
                val res = api.createBatch(
                    token = token,
                    crop = crop,
                    variety = variety,
                    sowingDate = sowingDate,
                    seedQty = seedQty,
                    germinated = maxOf(plantCount, seedQty.coerceAtMost(plantCount)),
                    plantCount = plantCount,
                    stage = stage,
                    shedId = shedId,
                    section = section,
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Batch created!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun createSeedLot(
        crop: String,
        variety: String,
        category: String,
        quantity: Double,
        unit: String,
        lowStockThreshold: Double?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = api.createSeedLot(token, crop, variety, category, quantity, unit, lowStockThreshold)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Seed lot added!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    private suspend fun resolveToken(): String? {
        val fb = (firebaseAuth.getCurrentSession(forceRefresh = false) as? ApiResult.Success)?.data
        return fb?.idToken ?: sessionStore.getSession()?.idToken
    }

    private fun computeDashboard(
        current: NurseryHomeState,
        batches: List<NurseryBatch>,
        sheds: List<NurseryShed>,
        seeds: List<SeedLot>,
        issues: List<NurseryIssue>,
        orders: List<MarketplaceOrder>,
        listings: List<MyListing>,
        plantRequests: List<PlantRequestItem>,
        alerts: List<AlertItem>,
        weather: WeatherSummary?,
    ): NurseryHomeState {
        // Strictly exclude sample records from every number (matches web app)
        val realBatches = batches.filter { !it.isSample }
        val activeBatches = realBatches.filter { it.status == "active" }
        val realSheds = sheds.filter { !it.isSample }

        val plantsInStock = activeBatches.sumOf { it.plantCount }
        val requestedOrders = orders.filter { it.status == "requested" }
        val todaysOrders = orders.filter { it.status == "requested" || it.status == "confirmed" }.take(5)

        val today = LocalDate.now()
        val lowStockLots = seeds.filter { it.isLowStock || it.quantity <= 0.0 }
        val expiredLots = seeds.filter { lot ->
            lot.expiryDate?.let { runCatching { LocalDate.parse(it).isBefore(today) }.getOrDefault(false) } == true
        }
        val listedBatchIds = listings.filter { it.published }.map { it.batchId }.toSet()
        val unlistedReady = activeBatches.filter {
            it.growthStage == "ready" && it.plantCount > 0 && it.id !in listedBatchIds
        }
        val openIssues = issues.filter { it.status == "open" }

        val attention = buildList {
            if (requestedOrders.isNotEmpty()) {
                add(
                    AttentionItem(
                        id = "att_orders",
                        title = "${requestedOrders.size} order${if (requestedOrders.size > 1) "s" else ""} waiting to confirm",
                        targetTab = "orders",
                        count = requestedOrders.size,
                    ),
                )
            }
            if (lowStockLots.isNotEmpty()) {
                add(
                    AttentionItem(
                        id = "att_low_stock",
                        title = "${lowStockLots.size} seed lot${if (lowStockLots.size > 1) "s" else ""} low or out of stock",
                        targetTab = "seeds",
                        count = lowStockLots.size,
                    ),
                )
            }
            if (expiredLots.isNotEmpty()) {
                add(
                    AttentionItem(
                        id = "att_expired",
                        title = "${expiredLots.size} seed lot${if (expiredLots.size > 1) "s" else ""} expired",
                        targetTab = "seeds",
                        count = expiredLots.size,
                    ),
                )
            }
            if (unlistedReady.isNotEmpty()) {
                add(
                    AttentionItem(
                        id = "att_unlisted",
                        title = "${unlistedReady.size} ready batch${if (unlistedReady.size > 1) "es" else ""} not listed",
                        targetTab = "batches",
                        count = unlistedReady.size,
                    ),
                )
            }
            if (openIssues.isNotEmpty()) {
                add(
                    AttentionItem(
                        id = "att_issues",
                        title = "${openIssues.size} open issue${if (openIssues.size > 1) "s" else ""}",
                        targetTab = "profile",
                        count = openIssues.size,
                    ),
                )
            }
        }

        val readySoon = activeBatches.mapNotNull { b ->
            val dateStr = b.expectedReadyDate ?: return@mapNotNull null
            val days = runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(dateStr)).toInt() }.getOrNull()
                ?: return@mapNotNull null
            if (days in 0..7) {
                ReadySoonItem(
                    batchId = b.id,
                    crop = b.crop,
                    label = b.batchName.ifBlank { b.variety.ifBlank { b.id.take(6).uppercase() } },
                    daysLeft = days,
                )
            } else {
                null
            }
        }.sortedBy { it.daysLeft }

        val messages = buildList {
            orders.filter { it.nurseryUnread > 0 }.forEach { o ->
                add(
                    MessagePreview(
                        id = "msg_o_${o.id}",
                        sender = o.farmerName,
                        summary = "${o.farmerName}: \"${o.crop.ifBlank { "Order" }} (${o.requestCode})\"",
                        unreadCount = o.nurseryUnread,
                    ),
                )
            }
            plantRequests.filter { it.nurseryUnread > 0 }.forEach { p ->
                add(
                    MessagePreview(
                        id = "msg_p_${p.id}",
                        sender = "Plant request - ${p.crop}",
                        summary = "Plant request - ${p.crop}",
                        unreadCount = p.nurseryUnread,
                    ),
                )
            }
        }.take(4)

        return current.copy(
            weather = weather,
            plantsInStock = plantsInStock,
            newOrdersCount = requestedOrders.size,
            activeBatchesCount = activeBatches.size,
            lowStockCount = lowStockLots.size,
            unreadAlertsCount = alerts.count { !it.read },
            attentionItems = attention,
            todaysOrders = todaysOrders,
            allOrders = orders,
            sheds = realSheds,
            batches = realBatches,
            readySoon = readySoon,
            seeds = seeds,
            issues = issues,
            listings = listings,
            alerts = alerts,
            messages = messages,
        )
    }
}
