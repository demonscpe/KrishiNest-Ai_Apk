package com.krishinest_ai.ui.farmer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishinest_ai.backend.FarmerBackendService
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.FirebaseAuthClient
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryApi
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.SessionStore
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.widget.KrishiNestWidgetProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FarmerUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOnline: Boolean = true,
    val farmerName: String = "Farmer",
    val phone: String = "",
    val email: String = "",
    val weather: WeatherSummary? = null,
    val fields: List<FarmerBackendService.FarmerFieldData> = emptyList(),
    val plots: List<FarmerBackendService.FarmerPlotData> = emptyList(),
    val crops: List<FarmerBackendService.FarmerCropData> = emptyList(),
    val listings: List<FarmerBackendService.FarmerListingItem> = emptyList(),
    val nurseries: List<FarmerBackendService.PublicNurseryItem> = emptyList(),
    val orders: List<MarketplaceOrder> = emptyList(),
    val plantRequests: List<PlantRequestItem> = emptyList(),
    val wishlist: List<FarmerBackendService.WishlistAlertItem> = emptyList(),
    val schemes: SchemeEvaluationResult? = null,
    val actionMessage: String? = null,
    val errorMessage: String? = null,
)

class FarmerViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val firebaseAuth = FirebaseAuthClient()
    private val api = NurseryApi()
    private val nurseryBackend = NurseryBackendService()
    private val farmerBackend = FarmerBackendService()

    private val _state = MutableStateFlow(FarmerUiState())
    val state: StateFlow<FarmerUiState> = _state.asStateFlow()

    fun seedUser(name: String?, phone: String?, email: String?, isOnline: Boolean) {
        _state.value = _state.value.copy(
            farmerName = name?.takeIf { it.isNotBlank() } ?: _state.value.farmerName,
            phone = phone?.takeIf { it.isNotBlank() } ?: _state.value.phone,
            email = email?.takeIf { it.isNotBlank() } ?: _state.value.email,
            isOnline = isOnline,
        )
    }

    fun clearMessages() {
        _state.value = _state.value.copy(actionMessage = null, errorMessage = null)
    }

    private suspend fun resolveToken(): String? {
        val fb = (firebaseAuth.getCurrentSession(forceRefresh = false) as? ApiResult.Success)?.data
        return fb?.idToken ?: sessionStore.getSession()?.idToken
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _state.value = _state.value.copy(
                    isRefreshing = !_state.value.isInitialLoading,
                    errorMessage = null,
                )
            }
            val token = resolveToken()
            coroutineScope {
                val listingsDef = async { farmerBackend.listListings() }
                val nurseriesDef = async { farmerBackend.listNurseries() }
                val fieldsDef = async { if (token != null) farmerBackend.listFields(token) else ApiResult.Success(emptyList()) }
                val plotsDef = async { if (token != null) farmerBackend.listPlots(token) else ApiResult.Success(emptyList()) }
                val cropsDef = async { if (token != null) farmerBackend.listCrops(token) else ApiResult.Success(emptyList()) }
                val ordersDef = async { if (token != null) api.getOrders(token) else ApiResult.Success(emptyList()) }
                val reqDef = async { if (token != null) nurseryBackend.listPlantRequests(token) else ApiResult.Success(emptyList()) }
                val wishDef = async { if (token != null) farmerBackend.listWishlist(token) else ApiResult.Success(emptyList()) }
                val schemesDef = async { if (token != null) nurseryBackend.evaluateSchemes(token) else ApiResult.Error("offline") }

                val fields = (fieldsDef.await() as? ApiResult.Success)?.data ?: _state.value.fields
                val firstPt = fields.firstOrNull()?.boundary?.firstOrNull()
                val weather = if (firstPt != null) api.fetchWeather(firstPt.lat, firstPt.lng) else api.fetchWeather(17.385, 78.4867)

                _state.value = _state.value.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    weather = weather ?: _state.value.weather,
                    fields = fields,
                    plots = (plotsDef.await() as? ApiResult.Success)?.data ?: _state.value.plots,
                    crops = (cropsDef.await() as? ApiResult.Success)?.data ?: _state.value.crops,
                    listings = (listingsDef.await() as? ApiResult.Success)?.data ?: _state.value.listings,
                    nurseries = (nurseriesDef.await() as? ApiResult.Success)?.data ?: _state.value.nurseries,
                    orders = (ordersDef.await() as? ApiResult.Success)?.data ?: _state.value.orders,
                    plantRequests = (reqDef.await() as? ApiResult.Success)?.data ?: _state.value.plantRequests,
                    wishlist = (wishDef.await() as? ApiResult.Success)?.data ?: _state.value.wishlist,
                    schemes = (schemesDef.await() as? ApiResult.Success)?.data ?: _state.value.schemes,
                )
                val snap = _state.value
                val openOrders = snap.orders.count { it.status !in setOf("delivered", "cancelled", "rejected") }
                val wLine = snap.weather?.let { "${it.tempC}°C · Rain ${it.rainChancePercent}% — ${it.tip}" }
                    ?: "Grow smarter. Trace every plant."
                KrishiNestWidgetProvider.saveSnapshotAndRefresh(
                    context = getApplication(),
                    title = "${snap.farmerName} · KrishiNest Farmer",
                    ordersCount = openOrders,
                    lowStockCount = snap.wishlist.size,
                    weatherLine = wLine,
                )
            }
        }
    }

    suspend fun searchPlaces(query: String) = nurseryBackend.searchPlaces(query)

    suspend fun askAssistantFull(
        message: String,
        language: String,
        history: List<NurseryBackendService.AssistantTurn>,
    ): ApiResult<NurseryBackendService.AssistantReplyData> {
        val token = resolveToken() ?: return ApiResult.Error("Please sign in again.")
        return nurseryBackend.askAssistant(token, message, language, history)
    }

    suspend fun runPlantScan(scanType: String, dataUri: String): ApiResult<NurseryBackendService.PlantScanSummary> {
        val token = resolveToken() ?: return ApiResult.Error("Please sign in again.")
        return nurseryBackend.runPlantScan(token, scanType, dataUri)
    }

    suspend fun verifyPassport(tokenOrUrl: String) = farmerBackend.verifyPassport(tokenOrUrl)

    fun placeOrder(
        listing: FarmerBackendService.FarmerListingItem,
        quantity: Int,
        unit: String,
        farmerName: String,
        phone: String,
        fulfilment: String,
        address: String,
        notes: String,
        paymentOption: String,
        upiId: String,
        onError: (String) -> Unit,
        onDone: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            val expectedPrice = if (unit == "tray") (listing.pricePerTray ?: listing.pricePerPlant) else listing.pricePerPlant
            when (
                val res = farmerBackend.placeOrder(
                    token, listing.id, quantity, unit, expectedPrice,
                    farmerName, phone, fulfilment, address, notes, paymentOption,
                )
            ) {
                is ApiResult.Success -> {
                    val orderId = res.data
                    if (paymentOption == "online" && upiId.isNotBlank()) {
                        farmerBackend.payOrderWithDemoUpi(token, orderId, upiId)
                    }
                    _state.value = _state.value.copy(actionMessage = "Order placed!")
                    refresh(silent = true)
                    onDone(orderId)
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    fun payOrderDemoUpi(orderId: String, upiId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.payOrderWithDemoUpi(token, orderId, upiId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Payment authorized (${res.data})!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun switchToPayAtNursery(orderId: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.switchOrderToPayAtNursery(token, orderId)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Switched to Pay at Nursery.")
                    refresh(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.cancelOrder(token, orderId, reason)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Order cancelled.")
                    refresh(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun submitReview(orderId: String, rating: Int, comment: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.submitOrderReview(token, orderId, rating, comment)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Thank you for reviewing!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    suspend fun downloadOrderReceiptPdf(orderId: String): ApiResult<ByteArray> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.downloadOrderPdf(token, orderId, isInvoice = false)
    }

    suspend fun downloadOrderInvoicePdf(orderId: String): ApiResult<ByteArray> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.downloadOrderPdf(token, orderId, isInvoice = true)
    }

    suspend fun exportMyAccountJson(): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.exportMyAccountData(token)
    }

    suspend fun deleteMyAccountPermanent(): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.deleteMyAccount(token)
    }

    suspend fun loadMessages(isPlantRequest: Boolean, threadId: String): ApiResult<List<ThreadMessageItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.listThreadMessages(token, isPlantRequest, threadId)
    }

    suspend fun sendMessage(
        isPlantRequest: Boolean,
        threadId: String,
        text: String,
        photoIds: List<String> = emptyList(),
    ): ApiResult<ThreadMessageItem> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.sendThreadMessage(token, isPlantRequest, threadId, text, photoIds)
    }

    suspend fun uploadChatPhoto(fileName: String, contentType: String, bytes: ByteArray): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.uploadFile(token, "chat-media", fileName, contentType, bytes)
    }

    fun createPlantRequest(
        nurseryPublicId: String,
        crop: String,
        variety: String,
        quantity: Int,
        neededWithinDays: Int,
        farmerName: String,
        notes: String,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.createPlantRequest(token, nurseryPublicId, crop, variety, quantity, neededWithinDays, farmerName, notes)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Custom plant request submitted!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    fun addWishlist(crop: String, variety: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.addWishlist(token, crop, variety)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Added $crop to wishlist alerts!")
                    refresh(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun removeWishlist(id: String) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            if (farmerBackend.deleteWishlist(token, id) is ApiResult.Success) {
                refresh(silent = true)
            }
        }
    }

    fun saveField(
        existingId: String?,
        name: String,
        location: String,
        boundary: List<NurseryBackendService.MapPointData>,
        waterSource: String,
        soilNotes: String,
        notes: String,
        revision: Int,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.saveField(token, existingId, name, location, boundary, waterSource, soilNotes, notes, revision)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Farm field saved!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    fun createPlot(landId: String, name: String, area: Double, unit: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.createPlot(token, landId, name, area, unit)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Plot added!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun createCrop(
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
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (
                val res = farmerBackend.createCrop(
                    token, landId, plotId, crop, variety, status,
                    plantingDate, expectedDate, quantity, unit, source, notes,
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Crop record added!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    suspend fun loadCropTimeline(cropId: String): ApiResult<List<FarmerBackendService.CropTimelineItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return farmerBackend.listCropTimeline(token, cropId)
    }

    suspend fun addCropTimeline(
        cropId: String,
        kind: String,
        dateIso: String,
        notes: String,
        aliveCount: Int?,
        healthStatus: String?,
    ): ApiResult<Unit> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return farmerBackend.addCropTimeline(token, cropId, kind, dateIso, notes, aliveCount, healthStatus)
    }

    suspend fun changeAccountEmail(currentPwd: String, newEmail: String): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.changeEmail(token, currentPwd, newEmail)
    }

    suspend fun changeAccountPassword(currentPwd: String, newPwd: String): ApiResult<String> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return nurseryBackend.changePassword(token, currentPwd, newPwd)
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            when (val res = firebaseAuth.sendPasswordReset(email)) {
                is ApiResult.Success -> _state.value = _state.value.copy(actionMessage = "Password reset link sent to $email.")
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }
}
