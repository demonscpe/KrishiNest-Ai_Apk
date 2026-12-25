package com.krishinest_ai.ui.nursery

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.AttentionItem
import com.krishinest_ai.data.BatchHistoryEntry
import com.krishinest_ai.data.FirebaseAuthClient
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MessagePreview
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryApi
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryCacheStore
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.NurseryReviewItem
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.QualityAssessmentItem
import com.krishinest_ai.data.QueuedMutation
import com.krishinest_ai.data.ReadySoonItem
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.data.SessionStore
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.nursery.profile.FullNurseryProfile
import com.krishinest_ai.ui.nursery.profile.ProfileSettingsState
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.widget.KrishiNestWidgetProvider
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

    private val _schemeEvaluation = MutableStateFlow<SchemeEvaluationResult?>(null)
    val schemeEvaluation: StateFlow<SchemeEvaluationResult?> = _schemeEvaluation.asStateFlow()

    private val _fullProfile = MutableStateFlow<FullNurseryProfile?>(null)
    val fullProfile: StateFlow<FullNurseryProfile?> = _fullProfile.asStateFlow()

    private val _profileSaving = MutableStateFlow(false)
    val profileSaving: StateFlow<Boolean> = _profileSaving.asStateFlow()

    private val _documentNames = MutableStateFlow<Map<String, String>>(emptyMap())
    val documentNames: StateFlow<Map<String, String>> = _documentNames.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    private val _spaceSaving = MutableStateFlow(false)
    val spaceSaving: StateFlow<Boolean> = _spaceSaving.asStateFlow()

    private val _batchSaving = MutableStateFlow(false)
    val batchSaving: StateFlow<Boolean> = _batchSaving.asStateFlow()

    private val _updatingBatchId = MutableStateFlow<String?>(null)
    val updatingBatchId: StateFlow<String?> = _updatingBatchId.asStateFlow()

    private val _marketBusy = MutableStateFlow(false)
    val marketBusy: StateFlow<Boolean> = _marketBusy.asStateFlow()

    private val _syncConflicts = MutableStateFlow<List<QueuedMutation>>(emptyList())
    val syncConflicts: StateFlow<List<QueuedMutation>> = _syncConflicts.asStateFlow()

    @Volatile
    private var ordersMutationEpoch: Long = 0L

    @Volatile
    private var requestsMutationEpoch: Long = 0L

    @Volatile
    private var batchesMutationEpoch: Long = 0L

    private val _settings = MutableStateFlow(
        ProfileSettingsState(
            lowDataMode = sessionStore.lowDataMode,
            notifMaster = sessionStore.notifMaster,
            notifOrders = sessionStore.notifOrders,
            notifMessages = sessionStore.notifMessages,
            notifLowStock = sessionStore.notifLowStock,
            notifAlerts = sessionStore.notifAlerts,
        ),
    )
    val settings: StateFlow<ProfileSettingsState> = _settings.asStateFlow()

    private val backendService = com.krishinest_ai.backend.NurseryBackendService()

    fun setLowDataMode(enabled: Boolean) {
        sessionStore.lowDataMode = enabled
        _settings.value = _settings.value.copy(lowDataMode = enabled)
    }

    fun updateNotificationPrefs(
        master: Boolean? = null,
        orders: Boolean? = null,
        messages: Boolean? = null,
        lowStock: Boolean? = null,
        alerts: Boolean? = null,
    ) {
        val curr = _settings.value
        val next = curr.copy(
            notifMaster = master ?: curr.notifMaster,
            notifOrders = orders ?: curr.notifOrders,
            notifMessages = messages ?: curr.notifMessages,
            notifLowStock = lowStock ?: curr.notifLowStock,
            notifAlerts = alerts ?: curr.notifAlerts,
        )
        sessionStore.notifMaster = next.notifMaster
        sessionStore.notifOrders = next.notifOrders
        sessionStore.notifMessages = next.notifMessages
        sessionStore.notifLowStock = next.notifLowStock
        sessionStore.notifAlerts = next.notifAlerts
        _settings.value = next
    }

    fun loadFullProfile() {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            (backendService.getFullNurseryProfile(token) as? ApiResult.Success)?.data?.let { fp ->
                _fullProfile.value = fp
                resolveFileNames(token, fp.documentFileIds + fp.photoFileIds)
            }
        }
    }

    private fun resolveFileNames(token: String, fileIds: List<String>) {
        fileIds.filter { it.isNotBlank() && !_documentNames.value.containsKey(it) }.forEach { fid ->
            viewModelScope.launch {
                val res = backendService.getFileDownloadUrl(token, fid)
                if (res is ApiResult.Success && res.data.fileName.isNotBlank()) {
                    _documentNames.value = _documentNames.value + (fid to res.data.fileName)
                }
            }
        }
    }

    suspend fun getFileSignedUrl(fileId: String): ApiResult<NurseryBackendService.FileDownloadInfo> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = backendService.getFileDownloadUrl(token, fileId)
        if (res is ApiResult.Success && res.data.fileName.isNotBlank()) {
            _documentNames.value = _documentNames.value + (fileId to res.data.fileName)
        }
        return res
    }

    fun saveFullProfile(
        updated: FullNurseryProfile,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            _profileSaving.value = true
            when (val res = backendService.updateFullNurseryProfile(token, updated)) {
                is ApiResult.Success -> {
                    _fullProfile.value = res.data
                    _profileSaving.value = false
                    _state.value = _state.value.copy(
                        actionMessage = "Nursery profile saved!",
                        nurseryName = res.data.nurseryName,
                        ownerName = res.data.ownerName,
                        verified = res.data.verified,
                        verificationStatus = res.data.verificationStatus,
                        latitude = res.data.latitude,
                        longitude = res.data.longitude,
                    )
                    onSuccess()
                }
                is ApiResult.Error -> {
                    _profileSaving.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    suspend fun changeAccountEmail(currentPassword: String, newEmail: String): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = backendService.changeEmail(token, currentPassword, newEmail)
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = res.data)
        }
        return res
    }

    suspend fun changeAccountPassword(currentPassword: String, newPassword: String): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = backendService.changePassword(token, currentPassword, newPassword)
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = res.data)
        }
        return res
    }

    suspend fun downloadEnterpriseReportPdf(slug: String): ApiResult<ByteArray> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.downloadEnterpriseReportPdf(token, slug)
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            if (email.isBlank()) {
                _state.value = _state.value.copy(errorMessage = "No account email available.")
                return@launch
            }
            when (val res = firebaseAuth.sendPasswordReset(email.trim())) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Password reset link sent to $email.")
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    init {
        val savedUrl = sessionStore.customBackendUrl
        if (savedUrl.isNotBlank()) {
            com.krishinest_ai.backend.BackendConfig.setCustomUrl(savedUrl)
        }
        loadFromCache()
    }

    fun getCustomServerUrl(): String = sessionStore.customBackendUrl

    fun setCustomServerUrl(url: String, onTested: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val clean = url.trim().trimEnd('/')
            sessionStore.customBackendUrl = clean
            com.krishinest_ai.backend.BackendConfig.setCustomUrl(clean)
            if (clean.isNotBlank()) {
                val res = backendService.checkHealthLive()
                if (res is ApiResult.Success) {
                    _state.value = _state.value.copy(actionMessage = "Connected to $clean!")
                    refresh(silent = false)
                    onTested(true, "Connected!")
                } else {
                    val msg = (res as? ApiResult.Error)?.message ?: "Could not reach $clean"
                    onTested(false, msg)
                }
            } else {
                _state.value = _state.value.copy(actionMessage = "Reset to auto-detect URL.")
                refresh(silent = false)
                onTested(true, "Auto-detect restored.")
            }
        }
    }

    suspend fun createSpaceDirect(
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
    ): ApiResult<NurseryShed> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.createShed(token, name, capacity, structureType, sections)
    }

    suspend fun updateSpaceDirect(
        shedId: String,
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String>,
    ): ApiResult<NurseryShed> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.updateShed(token, shedId, name, capacity, structureType, sections, photoFileIds)
    }

    suspend fun createBatchDirect(
        shedId: String,
        section: String,
        batchName: String,
        crop: String,
        variety: String,
        sowingDate: String,
        plantingDate: String?,
        readyDate: String?,
        seasonal: String,
        seedLotId: String?,
        seedQty: Int,
        germ: Int,
        plants: Int,
        trays: Int?,
        perTray: Int?,
        stage: String,
        status: String,
        notes: String,
    ): ApiResult<Unit> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        val payload = backendService.buildBatchPayload(
            batchName = batchName,
            crop = crop,
            variety = variety,
            sowingDate = sowingDate,
            plantingDate = plantingDate,
            expectedReadyDate = readyDate,
            seasonalSuitability = seasonal,
            seedQty = seedQty,
            germinated = germ,
            plantCount = plants,
            trayCount = trays,
            plantsPerTray = perTray,
            stage = stage,
            shedId = shedId,
            section = section,
            status = status,
            seedLotId = seedLotId,
            notes = notes,
        )
        return backendService.saveBatchRaw(token, null, payload)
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
            plantRequests = cached.requests,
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

            flushOfflineQueue(token)
            val startOrdersEpoch = ordersMutationEpoch
            val startRequestsEpoch = requestsMutationEpoch
            val startBatchesEpoch = batchesMutationEpoch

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
                val schemesDef = async { api.evaluateSchemes(token) }
                val fullProfileDef = async { backendService.getFullNurseryProfile(token) }

                val metaRes = metaDef.await()
                val batchesRes = batchesDef.await()
                val shedsRes = shedsDef.await()
                val seedsRes = seedsDef.await()
                val issuesRes = issuesDef.await()
                val ordersRes = ordersDef.await()
                val listingsRes = listingsDef.await()
                val plantReqRes = plantReqDef.await()
                val alertsRes = alertsDef.await()
                (schemesDef.await() as? ApiResult.Success)?.data?.let {
                    _schemeEvaluation.value = it
                }
                (fullProfileDef.await() as? ApiResult.Success)?.data?.let { fp ->
                    _fullProfile.value = fp
                    resolveFileNames(token, fp.documentFileIds + fp.photoFileIds)
                }

                val meta = (metaRes as? ApiResult.Success)?.data
                val publicId = meta?.publicId?.takeIf { it.isNotBlank() } ?: _state.value.nurseryPublicId
                val reviewsRes = if (publicId.isNotBlank()) backendService.listNurseryReviews(publicId) else ApiResult.Success(emptyList())
                val reviews = (reviewsRes as? ApiResult.Success)?.data ?: _state.value.reviews
                val lat = meta?.latitude ?: _state.value.latitude
                val lng = meta?.longitude ?: _state.value.longitude
                val weather = if (lat != null && lng != null) api.fetchWeather(lat, lng) else null

                val anySuccess = listOf(metaRes, batchesRes, shedsRes, seedsRes, ordersRes, listingsRes)
                    .any { it is ApiResult.Success }

                val sheds = (shedsRes as? ApiResult.Success)?.data ?: _state.value.sheds
                val shedNames = sheds.associate { it.id to it.name }
                val rawBatches = if (batchesMutationEpoch == startBatchesEpoch) {
                    (batchesRes as? ApiResult.Success)?.data ?: _state.value.batches
                } else {
                    _state.value.batches
                }
                val batches = rawBatches.map { b ->
                    if (b.shedName.isBlank()) b.copy(shedName = shedNames[b.shedId].orEmpty()) else b
                }
                val seeds = (seedsRes as? ApiResult.Success)?.data ?: _state.value.seeds
                val issues = (issuesRes as? ApiResult.Success)?.data ?: _state.value.issues
                // Never let an older in-flight refresh revert a newer order/request mutation
                val orders = if (ordersMutationEpoch == startOrdersEpoch) {
                    (ordersRes as? ApiResult.Success)?.data ?: _state.value.allOrders
                } else {
                    _state.value.allOrders
                }
                val listings = (listingsRes as? ApiResult.Success)?.data ?: _state.value.listings
                val plantReqs = if (requestsMutationEpoch == startRequestsEpoch) {
                    (plantReqRes as? ApiResult.Success)?.data ?: _state.value.plantRequests
                } else {
                    _state.value.plantRequests
                }
                val alerts = (alertsRes as? ApiResult.Success)?.data ?: _state.value.alerts

                if (anySuccess) {
                    cache.saveSnapshot(
                        batches = batches,
                        sheds = sheds,
                        seeds = seeds,
                        orders = orders,
                        listings = listings,
                        requests = plantReqs,
                        issues = issues,
                        alerts = alerts,
                    )
                }

                val base = _state.value.copy(
                    nurseryPublicId = publicId,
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
                    reviews = reviews,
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
                val snap = _state.value
                val weatherLine = snap.weather?.let { "${it.tempC}°C · Rain ${it.rainChancePercent}% — ${it.tip}" }
                    ?: "Grow smarter. Trace every plant."
                KrishiNestWidgetProvider.saveSnapshotAndRefresh(
                    context = getApplication(),
                    title = snap.nurseryName.ifBlank { "KrishiNest AI Nursery" },
                    ordersCount = snap.newOrdersCount,
                    lowStockCount = snap.lowStockCount,
                    weatherLine = weatherLine,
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

    private fun applyUpdatedOrderImmediately(updated: MarketplaceOrder, successMsg: String) {
        ordersMutationEpoch++
        val cur = _state.value
        val nextOrders = if (cur.allOrders.any { it.id == updated.id }) {
            cur.allOrders.map { if (it.id == updated.id) updated else it }
        } else {
            listOf(updated) + cur.allOrders
        }
        cache.saveSnapshot(
            batches = cur.batches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            orders = nextOrders,
            listings = cur.listings,
            requests = cur.plantRequests,
            issues = cur.issues,
            alerts = cur.alerts,
        )
        _state.value = computeDashboard(
            current = cur.copy(updatingOrderId = null, actionMessage = successMsg, errorMessage = null),
            batches = cur.batches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            issues = cur.issues,
            orders = nextOrders,
            listings = cur.listings,
            plantRequests = cur.plantRequests,
            reviews = cur.reviews,
            alerts = cur.alerts,
            weather = cur.weather,
        )
    }

    private fun applyUpdatedPlantRequestImmediately(updated: PlantRequestItem, successMsg: String) {
        requestsMutationEpoch++
        val cur = _state.value
        val nextReqs = if (cur.plantRequests.any { it.id == updated.id }) {
            cur.plantRequests.map { if (it.id == updated.id) updated else it }
        } else {
            listOf(updated) + cur.plantRequests
        }
        cache.saveSnapshot(
            batches = cur.batches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            orders = cur.allOrders,
            listings = cur.listings,
            requests = nextReqs,
            issues = cur.issues,
            alerts = cur.alerts,
        )
        _state.value = computeDashboard(
            current = cur.copy(actionMessage = successMsg, errorMessage = null),
            batches = cur.batches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            issues = cur.issues,
            orders = cur.allOrders,
            listings = cur.listings,
            plantRequests = nextReqs,
            reviews = cur.reviews,
            alerts = cur.alerts,
            weather = cur.weather,
        )
    }

    private fun updateOrder(
        orderId: String,
        status: String,
        successMsg: String,
        reason: String = "",
        cashCollected: Boolean = false,
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken()
            if (token.isNullOrBlank()) {
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            val cleanStatus = status.trim().lowercase()
            _state.value = _state.value.copy(updatingOrderId = orderId, errorMessage = null)
            when (val res = api.updateOrderStatus(token, orderId, cleanStatus, reason = reason, cashCollected = cashCollected)) {
                is ApiResult.Success -> {
                    applyUpdatedOrderImmediately(res.data, successMsg)
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(updatingOrderId = null, errorMessage = res.message)
                    if (res.statusCode == 409) {
                        refresh(silent = true)
                    }
                    onError(res.message)
                }
            }
        }
    }

    fun updateOrderWithReason(
        orderId: String,
        status: String,
        reason: String,
        cashCollected: Boolean,
        successMsg: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) = updateOrder(orderId, status, successMsg, reason, cashCollected, onError, onDone)

    fun updateOrderTrackingStage(
        orderId: String,
        stage: String,
        note: String = "",
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            val cleanStage = stage.trim().lowercase()
            _state.value = _state.value.copy(updatingOrderId = orderId, errorMessage = null)
            when (val res = backendService.updateOrderTracking(token, orderId, cleanStage, note)) {
                is ApiResult.Success -> {
                    val label = cleanStage.replaceFirstChar(Char::uppercase)
                    applyUpdatedOrderImmediately(res.data, "Order marked $label!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(updatingOrderId = null, errorMessage = res.message)
                    if (res.statusCode == 409) {
                        refresh(silent = true)
                    }
                    onError(res.message)
                }
            }
        }
    }

    suspend fun downloadOrderPdf(orderId: String, isInvoice: Boolean): ApiResult<ByteArray> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.downloadOrderPdf(token, orderId, isInvoice)
    }

    fun updatePlantRequestStatus(
        requestId: String,
        status: String?,
        message: String,
        photoFileIds: List<String> = emptyList(),
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            _marketBusy.value = true
            val targetStatus = status?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            val successMsg = when (targetStatus) {
                "confirmed" -> "Request accepted!"
                "growing" -> "Request marked Growing!"
                "ready" -> "Request marked Ready!"
                "delivered" -> "Request marked Delivered!"
                "rejected" -> "Request rejected."
                else -> "Progress update posted!"
            }
            when (val res = backendService.updatePlantRequest(token, requestId, targetStatus, message, photoFileIds)) {
                is ApiResult.Success -> {
                    _marketBusy.value = false
                    applyUpdatedPlantRequestImmediately(res.data, successMsg)
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    if (res.statusCode == 409) {
                        refresh(silent = true)
                    }
                    onError(res.message)
                }
            }
        }
    }

    fun replyToNurseryReview(
        reviewId: String,
        reply: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            _marketBusy.value = true
            when (val res = backendService.replyToReview(token, reviewId, reply)) {
                is ApiResult.Success -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(actionMessage = "Public reply posted!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun deleteMarketplaceListing(
        batchId: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            _marketBusy.value = true
            when (val res = backendService.deleteListing(token, batchId)) {
                is ApiResult.Success -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(actionMessage = "Listing removed.")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    suspend fun loadThreadMessages(isPlantRequest: Boolean, threadId: String): ApiResult<List<ThreadMessageItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.listThreadMessages(token, isPlantRequest, threadId)
    }

    suspend fun sendThreadMessage(
        isPlantRequest: Boolean,
        threadId: String,
        body: String,
        photoFileIds: List<String> = emptyList(),
    ): ApiResult<ThreadMessageItem> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.sendThreadMessage(token, isPlantRequest, threadId, body, photoFileIds)
    }

    suspend fun runPlantScan(scanType: String, dataUri: String) =
        resolveToken()?.let { backendService.runPlantScan(it, scanType, dataUri) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun fetchDemandForecast() =
        resolveToken()?.let { backendService.getDemandForecast(it) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun fetchDemandForecastReport() =
        resolveToken()?.let { backendService.getDemandForecastReport(it) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun fetchDetailedWeather(lat: Double?, lng: Double?) =
        backendService.fetchDetailedWeather(lat, lng)

    fun refreshSchemeEvaluation() {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            (api.evaluateSchemes(token) as? ApiResult.Success)?.data?.let {
                _schemeEvaluation.value = it
            }
        }
    }

    suspend fun downloadSchemeReadinessPdf(): ApiResult<ByteArray> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.downloadSchemeReadinessPdf(token)
    }

    suspend fun loadSchemeApplications(): ApiResult<List<NurseryBackendService.SchemeApplicationItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return backendService.listSchemeApplications(token)
    }

    suspend fun createSchemeApplication(
        schemeId: String,
        schemeName: String,
        referenceNumber: String,
        status: String = "submitted",
        deadlineDate: String? = null,
        notes: String = "",
    ): ApiResult<NurseryBackendService.SchemeApplicationItem> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = backendService.createSchemeApplication(
            token, schemeId, schemeName, referenceNumber, status, deadlineDate, notes,
        )
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = "Scheme application tracked!")
            refresh(silent = true)
        }
        return res
    }

    suspend fun loadIrrigationLines(shedId: String) =
        resolveToken()?.let { backendService.getIrrigationLines(it, shedId) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun saveIrrigationLines(
        shedId: String,
        lines: List<com.krishinest_ai.backend.NurseryBackendService.IrrigationLineData>,
    ) = resolveToken()?.let { backendService.saveIrrigationLines(it, shedId, lines) }
        ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun loadManualOrders() =
        resolveToken()?.let { backendService.listManualOrders(it) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun createManualOrder(batchId: String, customerName: String, quantity: Int, notes: String) =
        resolveToken()?.let { token ->
            backendService.createManualOrder(token, batchId, customerName, quantity, notes).also {
                if (it is ApiResult.Success) refresh(silent = true)
            }
        } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun fulfillManualOrder(orderId: String) =
        resolveToken()?.let { token ->
            backendService.fulfillManualOrder(token, orderId).also {
                if (it is ApiResult.Success) refresh(silent = true)
            }
        } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun loadSoilTests() =
        resolveToken()?.let { backendService.listSoilTests(it) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun saveSoilTest(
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
    ) = resolveToken()?.let {
        backendService.saveSoilTest(
            it, sampleKind, mediaType, label, shedId, labName, ph, ecDsM,
            organicCarbonPct, nitrogenKgHa, phosphorusKgHa, potassiumKgHa, porosityPct, notes,
        )
    } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun extractSoilReport(sampleKind: String, mediaType: String, imageDataUri: String) =
        resolveToken()?.let { backendService.extractSoilReport(it, sampleKind, mediaType, imageDataUri) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun deleteSoilTest(testId: String) =
        resolveToken()?.let { backendService.deleteSoilTest(it, testId) }
            ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun recommendHorticultureCrops(
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        season: String,
        waterSource: String,
        protectedCultivation: Boolean,
    ) = resolveToken()?.let {
        backendService.recommendHorticultureCrops(it, soilTestId, ph, ecDsM, season, waterSource, protectedCultivation)
    } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun calculateFertigation(
        mode: String,
        crop: String,
        stage: String,
        trayCount: Int,
        plantsPerTray: Int,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        organicPriority: Boolean,
    ) = resolveToken()?.let {
        backendService.calculateFertigation(it, mode, crop, stage, trayCount, plantsPerTray, soilTestId, ph, ecDsM, organicPriority)
    } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun downloadFertigationPdf(
        mode: String,
        crop: String,
        stage: String,
        trayCount: Int,
        plantsPerTray: Int,
        soilTestId: String?,
        ph: Double?,
        ecDsM: Double?,
        organicPriority: Boolean,
    ) = resolveToken()?.let {
        backendService.downloadFertigationPdf(it, mode, crop, stage, trayCount, plantsPerTray, soilTestId, ph, ecDsM, organicPriority)
    } ?: ApiResult.Error("Session expired — please sign in again.")

    suspend fun askAssistant(message: String, language: String): ApiResult<String> {
        return when (val res = askAssistantFull(message, language, emptyList())) {
            is ApiResult.Success -> ApiResult.Success(res.data.answer)
            is ApiResult.Error -> res
        }
    }

    suspend fun askAssistantFull(
        message: String,
        language: String,
        history: List<NurseryBackendService.AssistantTurn>,
    ): ApiResult<NurseryBackendService.AssistantReplyData> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.askAssistant(token, message, language, history)
    }

    suspend fun prepareAssistantAction(
        message: String,
        language: String,
        history: List<NurseryBackendService.AssistantTurn>,
    ): ApiResult<NurseryBackendService.PreparedAssistantAction> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.prepareAssistantAction(token, message, language, history)
    }

    suspend fun executePreparedAssistantAction(
        actionType: String,
        payloadJson: String,
    ): ApiResult<String> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        val res = backendService.executePreparedAssistantAction(token, actionType, payloadJson)
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = res.data)
            refresh(silent = true)
        }
        return res
    }

    suspend fun synthesizeAssistantSpeech(text: String, language: String): ApiResult<ByteArray> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.synthesizeAssistantSpeech(token, text, language)
    }

    suspend fun searchPlaces(query: String): ApiResult<List<NurseryBackendService.PlaceSearchResult>> =
        backendService.searchPlaces(query)

    suspend fun loadNurseryLayout(): ApiResult<NurseryBackendService.NurseryLayoutData> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.getNurseryLayout(token)
    }

    suspend fun saveNurseryLayout(
        layout: NurseryBackendService.NurseryLayoutData,
    ): ApiResult<NurseryBackendService.NurseryLayoutData> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        val res = backendService.saveNurseryLayout(token, layout)
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = "Digital twin map saved!")
        }
        return res
    }

    suspend fun fetchOrIssuePassport(batchId: String, issueIfMissing: Boolean): ApiResult<com.krishinest_ai.backend.NurseryBackendService.BatchPassportSummary> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.getOrIssueBatchPassport(token, batchId, issueIfMissing)
    }

    suspend fun fetchBatchPrediction(batchId: String): ApiResult<String> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.getBatchPredictionSummary(token, batchId)
    }

    suspend fun assessBatchQuality(
        batchId: String,
        imageDataUri: String,
        trayNumber: Int? = null,
        heightCm: Double? = null,
        leafCount: Int? = null,
    ): ApiResult<NurseryBackendService.QualityCheckResult> {
        val token = resolveToken()
            ?: return ApiResult.Error("Please sign in again.", code = "auth_required")
        return backendService.assessSeedlingQuality(
            token = token,
            batchId = batchId,
            imageDataUri = imageDataUri,
            trayNumber = trayNumber,
            heightCm = heightCm,
            leafCount = leafCount,
            save = true,
        )
    }

    suspend fun verifyPassportQr(
        rawTokenOrUrl: String,
    ): ApiResult<NurseryBackendService.PassportVerificationSummary> =
        backendService.verifyPublicPassport(rawTokenOrUrl)

    fun createIssue(title: String, owner: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = backendService.createIssue(token, title, owner)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Issue logged!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun resolveIssue(issueId: String, title: String, owner: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = backendService.resolveIssue(token, issueId, title, owner)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Issue resolved!")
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
            val prev = _state.value.alerts
            val optimistic = prev.map { if (it.id == alertId) it.copy(read = true) else it }
            _state.value = _state.value.copy(
                alerts = optimistic,
                unreadAlertsCount = optimistic.count { !it.read },
            )
            val token = resolveToken() ?: return@launch
            if (api.markAlertRead(token, alertId) is ApiResult.Error) {
                _state.value = _state.value.copy(
                    alerts = prev,
                    unreadAlertsCount = prev.count { !it.read },
                )
            }
        }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            val prev = _state.value.alerts
            if (prev.none { !it.read }) return@launch
            val optimistic = prev.map { it.copy(read = true) }
            _state.value = _state.value.copy(
                alerts = optimistic,
                unreadAlertsCount = 0,
                actionMessage = "All notifications marked as read.",
            )
            val token = resolveToken() ?: return@launch
            when (val res = api.markAllAlertsRead(token)) {
                is ApiResult.Success -> Unit
                is ApiResult.Error -> {
                    // Fallback to individual read calls if connected to an un-updated server instance
                    if (res.statusCode == 404 || res.statusCode == 405) {
                        prev.filter { !it.read }.forEach { api.markAlertRead(token, it.id) }
                    } else {
                        _state.value = _state.value.copy(
                            alerts = prev,
                            unreadAlertsCount = prev.count { !it.read },
                            errorMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun deleteAlert(alertId: String) {
        viewModelScope.launch {
            val prev = _state.value.alerts
            val optimistic = prev.filterNot { it.id == alertId }
            _state.value = _state.value.copy(
                alerts = optimistic,
                unreadAlertsCount = optimistic.count { !it.read },
            )
            val token = resolveToken() ?: return@launch
            if (api.deleteAlert(token, alertId) is ApiResult.Error) {
                // Keep dismissed locally if old backend lacks DELETE route
            }
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            val prev = _state.value.alerts
            if (prev.isEmpty()) return@launch
            _state.value = _state.value.copy(
                alerts = emptyList(),
                unreadAlertsCount = 0,
                actionMessage = "All notifications cleared.",
            )
            val token = resolveToken() ?: return@launch
            when (val res = api.clearAllAlerts(token)) {
                is ApiResult.Success -> Unit
                is ApiResult.Error -> {
                    if (res.statusCode != 404 && res.statusCode != 405) {
                        _state.value = _state.value.copy(
                            alerts = prev,
                            unreadAlertsCount = prev.count { !it.read },
                            errorMessage = res.message,
                        )
                    }
                }
            }
        }
    }

    fun createShed(
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String> = emptyList(),
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        if (_spaceSaving.value) return
        viewModelScope.launch {
            _spaceSaving.value = true
            val payload = backendService.buildShedPayload(name, capacity, structureType, sections, photoFileIds)
            val token = resolveToken()
            if (token.isNullOrBlank()) {
                _spaceSaving.value = false
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            when (val res = backendService.createShed(token, name, capacity, structureType, sections, photoFileIds)) {
                is ApiResult.Success -> {
                    _spaceSaving.value = false
                    _state.value = _state.value.copy(
                        sheds = (_state.value.sheds + res.data).distinctBy { it.id },
                        actionMessage = "Growing space created!",
                    )
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    if (res.isNetworkError) {
                        val tempId = "offline_shed_${System.currentTimeMillis()}"
                        val cleanSections = sections.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.ifEmpty { listOf("Section A") }
                        val offlineShed = NurseryShed(
                            id = tempId,
                            name = name.trim(),
                            structureType = structureType,
                            capacity = capacity.coerceAtLeast(1),
                            occupied = 0,
                            sections = cleanSections,
                            isSample = false,
                            photoFileIds = photoFileIds,
                        )
                        val nextQueue = cache.loadQueue() + QueuedMutation(
                            id = "q_${System.currentTimeMillis()}",
                            kind = "create_shed",
                            targetId = tempId,
                            payloadJson = payload.toString(),
                            createdAtMillis = System.currentTimeMillis(),
                        )
                        cache.saveQueue(nextQueue)
                        _spaceSaving.value = false
                        _state.value = _state.value.copy(
                            sheds = _state.value.sheds + offlineShed,
                            queuedCount = nextQueue.size,
                            actionMessage = "Saved offline — will sync automatically.",
                        )
                        onDone()
                    } else {
                        _spaceSaving.value = false
                        _state.value = _state.value.copy(errorMessage = res.message)
                        onError(res.message)
                    }
                }
            }
        }
    }

    fun updateShed(
        shedId: String,
        name: String,
        capacity: Int,
        structureType: String,
        sections: List<String>,
        photoFileIds: List<String>,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        if (_spaceSaving.value) return
        viewModelScope.launch {
            _spaceSaving.value = true
            val payload = backendService.buildShedPayload(name, capacity, structureType, sections, photoFileIds)
            if (shedId.startsWith("offline_shed_")) {
                val existingQueue = cache.loadQueue()
                val nextQueue = existingQueue.map { q ->
                    if (q.kind == "create_shed" && q.targetId == shedId) {
                        q.copy(payloadJson = payload.toString())
                    } else q
                }
                cache.saveQueue(nextQueue)
                val updatedSheds = _state.value.sheds.map { s ->
                    if (s.id == shedId) {
                        s.copy(
                            name = name.trim(),
                            capacity = capacity.coerceAtLeast(1),
                            structureType = structureType,
                            sections = sections.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() },
                            photoFileIds = photoFileIds,
                        )
                    } else s
                }
                _spaceSaving.value = false
                _state.value = _state.value.copy(sheds = updatedSheds, actionMessage = "Updated offline space.")
                onDone()
                return@launch
            }
            val token = resolveToken()
            if (token.isNullOrBlank()) {
                _spaceSaving.value = false
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            when (val res = backendService.updateShed(token, shedId, name, capacity, structureType, sections, photoFileIds)) {
                is ApiResult.Success -> {
                    val updatedSheds = _state.value.sheds.map { if (it.id == shedId) res.data else it }
                    _spaceSaving.value = false
                    _state.value = _state.value.copy(
                        sheds = updatedSheds,
                        actionMessage = "Growing space updated!",
                    )
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    if (res.isNetworkError) {
                        val nextQueue = cache.loadQueue() + QueuedMutation(
                            id = "q_${System.currentTimeMillis()}",
                            kind = "update_shed",
                            targetId = shedId,
                            payloadJson = payload.toString(),
                            createdAtMillis = System.currentTimeMillis(),
                        )
                        cache.saveQueue(nextQueue)
                        val updatedSheds = _state.value.sheds.map { s ->
                            if (s.id == shedId) {
                                s.copy(
                                    name = name.trim(),
                                    capacity = capacity.coerceAtLeast(1),
                                    structureType = structureType,
                                    sections = sections.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() },
                                    photoFileIds = photoFileIds,
                                )
                            } else s
                        }
                        _spaceSaving.value = false
                        _state.value = _state.value.copy(
                            sheds = updatedSheds,
                            queuedCount = nextQueue.size,
                            actionMessage = "Saved offline — will sync automatically.",
                        )
                        onDone()
                    } else {
                        _spaceSaving.value = false
                        _state.value = _state.value.copy(errorMessage = res.message)
                        onError(res.message)
                    }
                }
            }
        }
    }

    fun deleteShed(
        shedId: String,
        deleteBatches: Boolean,
        expectedBatchIds: List<String>,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        if (_spaceSaving.value) return
        viewModelScope.launch {
            _spaceSaving.value = true
            val token = resolveToken()
            if (token.isNullOrBlank()) {
                _spaceSaving.value = false
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            when (val res = backendService.deleteShed(token, shedId, deleteBatches, expectedBatchIds)) {
                is ApiResult.Success -> {
                    _spaceSaving.value = false
                    _state.value = _state.value.copy(
                        sheds = _state.value.sheds.filterNot { it.id == shedId },
                        actionMessage = "Growing space deleted.",
                    )
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _spaceSaving.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun bulkDeleteSheds(
        targets: List<NurseryShed>,
        allBatches: List<NurseryBatch>,
        deleteBatchesToo: Boolean,
    ) {
        if (_spaceSaving.value || targets.isEmpty()) return
        viewModelScope.launch {
            _spaceSaving.value = true
            val token = resolveToken()
            if (token.isNullOrBlank()) {
                _spaceSaving.value = false
                _state.value = _state.value.copy(errorMessage = "Session expired — please sign in again.")
                return@launch
            }
            var deleted = 0
            var skippedWithBatches = 0
            var lastErr: String? = null
            for (shed in targets) {
                val bIds = allBatches.filter { !it.isSample && it.shedId == shed.id }.map { it.id }
                if (bIds.isNotEmpty() && !deleteBatchesToo) {
                    skippedWithBatches++
                    continue
                }
                when (val res = backendService.deleteShed(token, shed.id, bIds.isNotEmpty(), bIds)) {
                    is ApiResult.Success -> deleted++
                    is ApiResult.Error -> lastErr = res.message
                }
            }
            _spaceSaving.value = false
            val summary = buildString {
                if (deleted > 0) append("Deleted $deleted space${if (deleted > 1) "s" else ""}.")
                if (skippedWithBatches > 0) {
                    if (isNotEmpty()) append(" ")
                    append("Skipped $skippedWithBatches space${if (skippedWithBatches > 1) "s" else ""} with batches.")
                }
                if (deleted == 0 && skippedWithBatches == 0 && lastErr != null) append(lastErr)
            }.ifBlank { lastErr ?: "No spaces deleted." }
            _state.value = _state.value.copy(
                actionMessage = if (deleted > 0) summary else null,
                errorMessage = if (deleted == 0 || lastErr != null) (lastErr ?: summary) else null,
            )
            refresh(silent = true)
        }
    }

    private fun applySavedBatchImmediately(updated: NurseryBatch, successMsg: String) {
        batchesMutationEpoch++
        val cur = _state.value
        val shedName = updated.shedName.ifBlank { cur.sheds.find { it.id == updated.shedId }?.name.orEmpty() }
        val normalized = updated.copy(shedName = shedName)
        val nextBatches = if (cur.batches.any { it.id == normalized.id }) {
            cur.batches.map { if (it.id == normalized.id) normalized else it }
        } else {
            listOf(normalized) + cur.batches
        }
        cache.saveSnapshot(
            batches = nextBatches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            orders = cur.allOrders,
            listings = cur.listings,
            requests = cur.plantRequests,
            issues = cur.issues,
            alerts = cur.alerts,
        )
        _state.value = computeDashboard(
            current = cur.copy(actionMessage = successMsg, errorMessage = null),
            batches = nextBatches,
            sheds = cur.sheds,
            seeds = cur.seeds,
            issues = cur.issues,
            orders = cur.allOrders,
            listings = cur.listings,
            plantRequests = cur.plantRequests,
            reviews = cur.reviews,
            alerts = cur.alerts,
            weather = cur.weather,
        )
    }

    fun saveBatchFull(
        existingId: String?,
        batchName: String,
        crop: String,
        variety: String,
        sowingDate: String,
        plantingDate: String?,
        expectedReadyDate: String?,
        seasonalSuitability: String,
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        trayCount: Int?,
        plantsPerTray: Int?,
        stage: String,
        shedId: String,
        section: String,
        status: String,
        seedLotId: String?,
        photoFileIds: List<String>,
        notes: String,
        revision: Int?,
        successMessage: String? = null,
        onError: (String) -> Unit = {},
        onConflict409: () -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val cleanStage = stage.trim().lowercase().ifBlank { "sown" }
            val cleanStatus = status.trim().lowercase().ifBlank { "active" }
            val payload = backendService.buildBatchPayload(
                batchName = batchName,
                crop = crop,
                variety = variety,
                sowingDate = sowingDate,
                plantingDate = plantingDate,
                expectedReadyDate = expectedReadyDate,
                seasonalSuitability = seasonalSuitability,
                seedQty = seedQty,
                germinated = germinated,
                plantCount = plantCount,
                trayCount = trayCount,
                plantsPerTray = plantsPerTray,
                stage = cleanStage,
                shedId = shedId,
                section = section,
                status = cleanStatus,
                seedLotId = seedLotId,
                photoFileIds = photoFileIds,
                notes = notes,
                revision = if (existingId.isNullOrBlank()) null else revision,
            )

            if (!_state.value.isOnline) {
                val kind = if (existingId.isNullOrBlank()) "create_batch" else "update_batch"
                cache.enqueueMutation(
                    QueuedMutation(
                        id = java.util.UUID.randomUUID().toString(),
                        kind = kind,
                        targetId = existingId.orEmpty(),
                        payloadJson = payload.toString(),
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
                _state.value = _state.value.copy(
                    queuedCount = cache.loadQueue().size,
                    actionMessage = "Saved offline, will sync",
                )
                onDone()
                return@launch
            }

            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            _batchSaving.value = true
            _updatingBatchId.value = existingId ?: "__new__"
            _state.value = _state.value.copy(errorMessage = null)
            when (val res = backendService.saveBatchReturning(token, existingId, payload)) {
                is ApiResult.Success -> {
                    _batchSaving.value = false
                    _updatingBatchId.value = null
                    val msg = successMessage ?: if (existingId.isNullOrBlank()) "Batch created!" else "Batch updated!"
                    applySavedBatchImmediately(res.data, msg)
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _batchSaving.value = false
                    _updatingBatchId.value = null
                    if (res.statusCode == 409) {
                        refresh(silent = true)
                        onError(res.message)
                        onConflict409()
                    } else if (res.isNetworkError) {
                        val kind = if (existingId.isNullOrBlank()) "create_batch" else "update_batch"
                        cache.enqueueMutation(
                            QueuedMutation(
                                id = java.util.UUID.randomUUID().toString(),
                                kind = kind,
                                targetId = existingId.orEmpty(),
                                payloadJson = payload.toString(),
                                createdAtMillis = System.currentTimeMillis(),
                            ),
                        )
                        _state.value = _state.value.copy(
                            queuedCount = cache.loadQueue().size,
                            actionMessage = "Saved offline, will sync",
                        )
                        onDone()
                    } else {
                        _state.value = _state.value.copy(errorMessage = res.message)
                        onError(res.message)
                    }
                }
            }
        }
    }

    fun deleteBatch(batchId: String, onError: (String) -> Unit = {}, onDone: () -> Unit) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                _state.value = _state.value.copy(errorMessage = msg)
                onError(msg)
                return@launch
            }
            _batchSaving.value = true
            _updatingBatchId.value = batchId
            when (val res = backendService.deleteBatch(token, batchId)) {
                is ApiResult.Success -> {
                    batchesMutationEpoch++
                    _batchSaving.value = false
                    _updatingBatchId.value = null
                    _state.value = _state.value.copy(actionMessage = "Batch deleted.")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _batchSaving.value = false
                    _updatingBatchId.value = null
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun updateBatchStageOrStatus(
        batch: NurseryBatch,
        newStage: String = batch.growthStage,
        newStatus: String = batch.status,
        noteAppend: String = "",
        onError: (String) -> Unit = {},
        onConflict409: () -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        val cleanStage = newStage.trim().lowercase()
        val cleanStatus = newStatus.trim().lowercase()
        val successMsg = when {
            cleanStatus == "closed" && batch.status.trim().lowercase() != "closed" -> "Batch closed."
            cleanStatus == "active" && batch.status.trim().lowercase() == "closed" -> "Batch reopened!"
            cleanStage != batch.growthStage.trim().lowercase() ->
                "Stage moved to ${cleanStage.replaceFirstChar(Char::uppercase)}!"
            else -> "Batch updated!"
        }
        val mergedNotes = listOf(batch.notes, noteAppend).filter { it.isNotBlank() }.joinToString("\n")
        saveBatchFull(
            existingId = batch.id,
            batchName = batch.batchName,
            crop = batch.crop,
            variety = batch.variety,
            sowingDate = batch.sowingDate ?: LocalDate.now().toString(),
            plantingDate = batch.plantingDate,
            expectedReadyDate = batch.expectedReadyDate,
            seasonalSuitability = batch.seasonalSuitability,
            seedQty = batch.seedQuantity.coerceAtLeast(1),
            germinated = batch.germinatedCount,
            plantCount = batch.plantCount,
            trayCount = batch.trayCount,
            plantsPerTray = batch.plantsPerTray,
            stage = cleanStage,
            shedId = batch.shedId,
            section = batch.section,
            status = cleanStatus,
            seedLotId = batch.seedLotId,
            photoFileIds = batch.photoFileIds,
            notes = mergedNotes,
            revision = batch.revision,
            successMessage = successMsg,
            onError = onError,
            onConflict409 = onConflict409,
            onDone = onDone,
        )
    }

    suspend fun loadBatchHistory(batchId: String): ApiResult<List<BatchHistoryEntry>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.getBatchHistory(token, batchId)
    }

    suspend fun loadBatchQuality(batchId: String): ApiResult<List<QualityAssessmentItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.listQualityAssessments(token, batchId)
    }

    suspend fun revokeBatchPassport(batchId: String): ApiResult<Unit> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.revokeBatchPassport(token, batchId)
    }

    suspend fun estimateGermination(
        crop: String,
        variety: String,
        seedLotId: String?,
        seedQuantity: Int,
        seasonal: String,
    ): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.estimateGermination(token, crop, variety, seedLotId, seedQuantity, seasonal)
    }

    fun saveMarketplaceListing(
        batchId: String,
        pricePerPlant: Double,
        pricePerTray: Double?,
        minimumPlants: Int,
        contact: String,
        published: Boolean,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            _marketBusy.value = true
            when (
                val res = backendService.saveListing(
                    token, batchId, pricePerPlant, pricePerTray, minimumPlants, contact, published,
                )
            ) {
                is ApiResult.Success -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(actionMessage = "Marketplace listing saved!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _marketBusy.value = false
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun uploadVerificationDocument(
        docName: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ) {
        viewModelScope.launch {
            _uploadError.value = null
            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                _uploadError.value = msg
                _state.value = _state.value.copy(errorMessage = msg)
                return@launch
            }
            _profileSaving.value = true
            val ext = when {
                contentType.equals("image/jpeg", ignoreCase = true) || contentType.equals("image/jpg", ignoreCase = true) -> "jpg"
                contentType.equals("image/png", ignoreCase = true) -> "png"
                contentType.equals("image/webp", ignoreCase = true) -> "webp"
                contentType.equals("application/pdf", ignoreCase = true) -> "pdf"
                else -> fileName.substringAfterLast('.', "").lowercase()
                    .takeIf { it in setOf("pdf", "jpg", "jpeg", "png", "webp") }
                    ?: "pdf"
            }
            val cleanBase = docName.trim().ifBlank { fileName.substringBeforeLast('.') }
                .replace(Regex("[^A-Za-z0-9._ -]"), "_")
                .replace(" ", "_")
                .trim('_')
                .ifBlank { "Verification_Doc" }
            val uploadFileName = "$cleanBase.$ext"

            when (val up = backendService.uploadFileDetailed(token, "agriculture-documents", uploadFileName, contentType, bytes)) {
                is ApiResult.Success -> {
                    val uploaded = up.data
                    val fp = _fullProfile.value
                        ?: (backendService.getFullNurseryProfile(token) as? ApiResult.Success)?.data
                    if (fp != null) {
                        val nextDocs = (fp.documentFileIds + uploaded.fileId).distinct().take(5)
                        when (val patchRes = backendService.updateFullNurseryProfile(token, fp.copy(documentFileIds = nextDocs))) {
                            is ApiResult.Success -> {
                                _fullProfile.value = patchRes.data
                                _documentNames.value = _documentNames.value + (
                                    uploaded.fileId to (docName.trim().ifBlank { uploaded.displayFileName })
                                )
                                val successMsg = if (patchRes.data.verified && !fp.verified) {
                                    "All 5 documents uploaded — your nursery is now Verified!"
                                } else {
                                    "${docName.trim().ifBlank { "Document" }} uploaded (${nextDocs.size}/5)!"
                                }
                                _state.value = _state.value.copy(
                                    actionMessage = successMsg,
                                    verified = patchRes.data.verified,
                                    verificationStatus = patchRes.data.verificationStatus,
                                )
                                refresh(silent = true)
                            }
                            is ApiResult.Error -> {
                                _uploadError.value = patchRes.message
                                _state.value = _state.value.copy(errorMessage = patchRes.message)
                            }
                        }
                    } else {
                        val msg = "Complete your nursery profile details first before attaching documents."
                        _uploadError.value = msg
                        _state.value = _state.value.copy(errorMessage = msg)
                    }
                    _profileSaving.value = false
                }
                is ApiResult.Error -> {
                    _profileSaving.value = false
                    _uploadError.value = up.message
                    _state.value = _state.value.copy(errorMessage = up.message)
                }
            }
        }
    }

    fun removeVerificationDocument(docId: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            val fp = _fullProfile.value
                ?: (backendService.getFullNurseryProfile(token) as? ApiResult.Success)?.data
                ?: return@launch
            _profileSaving.value = true
            val nextDocs = fp.documentFileIds.filterNot { it == docId }
            when (val patchRes = backendService.updateFullNurseryProfile(token, fp.copy(documentFileIds = nextDocs))) {
                is ApiResult.Success -> {
                    _fullProfile.value = patchRes.data
                    backendService.deleteFile(token, docId) // best-effort cleanup in Supabase
                    _state.value = _state.value.copy(
                        actionMessage = "Document removed from verification list.",
                        verified = patchRes.data.verified,
                        verificationStatus = patchRes.data.verificationStatus,
                    )
                    refresh(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = patchRes.message)
            }
            _profileSaving.value = false
        }
    }

    fun uploadNurseryPhoto(
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            _profileSaving.value = true
            when (val up = backendService.uploadFileDetailed(token, "nursery-images", fileName, contentType, bytes)) {
                is ApiResult.Success -> {
                    val uploaded = up.data
                    val fp = _fullProfile.value
                        ?: (backendService.getFullNurseryProfile(token) as? ApiResult.Success)?.data
                    if (fp != null) {
                        val nextPhotos = (fp.photoFileIds + uploaded.fileId).distinct().take(5)
                        when (val patchRes = backendService.updateFullNurseryProfile(token, fp.copy(photoFileIds = nextPhotos))) {
                            is ApiResult.Success -> {
                                _fullProfile.value = patchRes.data
                                _documentNames.value = _documentNames.value + (uploaded.fileId to uploaded.displayFileName)
                                _state.value = _state.value.copy(actionMessage = "Nursery photo uploaded!")
                            }
                            is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = patchRes.message)
                        }
                    } else {
                        _state.value = _state.value.copy(errorMessage = "Load nursery profile before attaching photos.")
                    }
                    _profileSaving.value = false
                }
                is ApiResult.Error -> {
                    _profileSaving.value = false
                    _state.value = _state.value.copy(errorMessage = up.message)
                }
            }
        }
    }

    fun removeNurseryPhoto(photoId: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            val fp = _fullProfile.value
                ?: (backendService.getFullNurseryProfile(token) as? ApiResult.Success)?.data
                ?: return@launch
            _profileSaving.value = true
            val nextPhotos = fp.photoFileIds.filterNot { it == photoId }
            when (val patchRes = backendService.updateFullNurseryProfile(token, fp.copy(photoFileIds = nextPhotos))) {
                is ApiResult.Success -> {
                    _fullProfile.value = patchRes.data
                    backendService.deleteFile(token, photoId)
                    _state.value = _state.value.copy(actionMessage = "Nursery photo removed.")
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = patchRes.message)
            }
            _profileSaving.value = false
        }
    }

    suspend fun uploadSpaceOrBatchPhoto(
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.uploadFile(token, "nursery-images", fileName, contentType, bytes)
    }

    private suspend fun flushOfflineQueue(token: String) {
        val queue = cache.loadQueue()
        if (queue.isEmpty()) {
            _syncConflicts.value = emptyList()
            return
        }
        val remaining = mutableListOf<QueuedMutation>()
        var syncedCount = 0
        for (item in queue) {
            if (item.status == "conflict_409") {
                remaining.add(item)
                continue
            }
            val json = runCatching { org.json.JSONObject(item.payloadJson) }.getOrNull() ?: continue
            val res: ApiResult<*> = when (item.kind) {
                "create_batch" -> backendService.saveBatchRaw(token, null, json)
                "update_batch" -> backendService.saveBatchRaw(token, item.targetId, json)
                "create_shed" -> backendService.saveShedRaw(token, null, json)
                "update_shed" -> backendService.saveShedRaw(token, item.targetId, json)
                "create_seed" -> backendService.saveSeedLotRaw(token, null, json)
                "update_seed" -> backendService.saveSeedLotRaw(token, item.targetId, json)
                "stock_update" -> backendService.bulkUpdateBatchStock(
                    token,
                    listOf(
                        NurseryBackendService.BulkStockItem(
                            batchId = item.targetId,
                            plantCount = json.optInt("plant_count", 0),
                            reason = json.optString("reason", "offline_stock_update"),
                        ),
                    ),
                )
                "create_issue" -> backendService.createIssue(
                    token = token,
                    title = json.optString("title", "Field issue"),
                    owner = json.optString("owner", "Owner"),
                )
                "order_status" -> backendService.updateOrderStatus(
                    token = token,
                    orderId = item.targetId,
                    status = json.optString("status", "confirmed"),
                    reason = json.optString("reason", ""),
                    cashCollected = json.optBoolean("cash_collected", false),
                )
                "qr_scan" -> ApiResult.Success(Unit)
                else -> ApiResult.Success(Unit)
            }
            when {
                res is ApiResult.Success -> syncedCount++
                res is ApiResult.Error && res.statusCode == 409 -> {
                    remaining.add(item.copy(status = "conflict_409", conflictMessage = res.message))
                }
                res is ApiResult.Error && res.isNetworkError -> {
                    remaining.add(item)
                }
            }
        }
        cache.saveQueue(remaining)
        _syncConflicts.value = remaining.filter { it.status == "conflict_409" }
        _state.value = _state.value.copy(queuedCount = remaining.size)
        if (syncedCount > 0) {
            _state.value = _state.value.copy(
                actionMessage = "Synced $syncedCount offline edit${if (syncedCount > 1) "s" else ""}.",
            )
        }
    }

    fun resolveConflictUseServer(item: QueuedMutation) {
        val updated = cache.loadQueue().filterNot { it.id == item.id }
        cache.saveQueue(updated)
        _syncConflicts.value = updated.filter { it.status == "conflict_409" }
        _state.value = _state.value.copy(queuedCount = updated.size, actionMessage = "Kept server version.")
        refresh(silent = true)
    }

    fun resolveConflictKeepMine(item: QueuedMutation) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            val json = runCatching { org.json.JSONObject(item.payloadJson) }.getOrNull() ?: return@launch
            // Align revision with latest known server revision so overwrite succeeds cleanly
            when (item.kind) {
                "update_batch" -> {
                    val latestRev = (api.getBatches(token) as? ApiResult.Success)?.data
                        ?.firstOrNull { it.id == item.targetId }?.revision
                    if (latestRev != null) json.put("revision", latestRev)
                }
                "update_seed" -> {
                    json.remove("revision")
                }
            }
            val resetItem = item.copy(payloadJson = json.toString(), status = "pending", conflictMessage = "")
            val updated = cache.loadQueue().map { if (it.id == item.id) resetItem else it }
            cache.saveQueue(updated)
            flushOfflineQueue(token)
            val startOrdersEpoch = ordersMutationEpoch
            val startRequestsEpoch = requestsMutationEpoch
            val startBatchesEpoch = batchesMutationEpoch
            refresh(silent = true)
        }
    }

    suspend fun exportMyAccountJson(): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.exportMyAccountData(token)
    }

    suspend fun deleteMyAccountPermanent(): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return backendService.deleteMyAccount(token)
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
            val safeSeeds = seedQty.coerceAtLeast(1)
            val safePlants = plantCount.coerceIn(0, safeSeeds)
            val safeGerminated = safePlants.coerceAtLeast(0).coerceAtMost(safeSeeds)
            when (
                val res = api.createBatch(
                    token = token,
                    crop = crop,
                    variety = variety,
                    sowingDate = sowingDate,
                    seedQty = safeSeeds,
                    germinated = safeGerminated,
                    plantCount = safePlants,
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
        supplier: String = "",
        lotNumber: String = "",
        expiryDate: String? = null,
        grade: String = "ungraded",
        gradeCheckedOn: String? = null,
        gradeNotes: String = "",
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (
                val res = api.createSeedLot(
                    token = token,
                    crop = crop,
                    variety = variety,
                    category = category,
                    quantity = quantity,
                    unit = unit,
                    lowStockThreshold = lowStockThreshold,
                    supplier = supplier,
                    lotNumber = lotNumber,
                    expiryDate = expiryDate,
                    grade = grade,
                    gradeCheckedOn = gradeCheckedOn,
                    gradeNotes = gradeNotes,
                )
            ) {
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

    fun deleteSeedLot(lotId: String, revision: Int) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = api.deleteSeedLot(token, lotId, revision)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Seed lot deleted.")
                    refresh(silent = true)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                }
            }
        }
    }

    fun updateSeedLotQuantity(lot: SeedLot, newQuantity: Double, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = api.updateSeedLotQuantity(token, lot, newQuantity)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Updated ${lot.crop} seed stock!")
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
        reviews: List<NurseryReviewItem> = current.reviews,
        alerts: List<AlertItem>,
        weather: WeatherSummary?,
    ): NurseryHomeState {
        // Strictly exclude sample records from every number (matches web app)
        val realBatches = batches.filter { !it.isSample }
        val activeBatches = realBatches.filter { it.status == "active" }
        val realSheds = sheds.filter { !it.isSample }

        val plantsInStock = activeBatches.sumOf { it.plantCount }
        val requestedOrders = orders.filter { it.status.trim().lowercase() == "requested" }
        val todaysOrders = orders.filter {
            it.status.trim().lowercase() in setOf("requested", "confirmed", "ready")
        }.take(5)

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
                        targetTab = "issues",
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
            newPlantRequestsCount = plantRequests.count { it.status == "requested" },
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
            plantRequests = plantRequests,
            reviews = reviews,
            alerts = alerts,
            messages = messages,
            queuedCount = cache.loadQueue().size,
        )
    }
}
