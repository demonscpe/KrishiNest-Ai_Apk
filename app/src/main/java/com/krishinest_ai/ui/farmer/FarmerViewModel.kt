package com.krishinest_ai.ui.farmer

import android.app.Application
import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class FarmerDocumentItem(
    val id: String,
    val docType: String,
    val label: String,
    val fileId: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uploadedAt: String,
)

data class FarmerUiState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOnline: Boolean = true,
    val farmerName: String = "Farmer",
    val phone: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val photoFileId: String = "",
    val photoUrl: String = "",
    val photoUploading: Boolean = false,
    val sendingVerificationLink: Boolean = false,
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
    val documents: List<FarmerDocumentItem> = emptyList(),
    val uploadingDocument: Boolean = false,
    val profileSaving: Boolean = false,
    val documentError: String? = null,
    val actionMessage: String? = null,
    val errorMessage: String? = null,
)

class FarmerViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val docsPrefs = application.getSharedPreferences("farmer_documents_prefs", Context.MODE_PRIVATE)
    private val firebaseAuth = FirebaseAuthClient()
    private val api = NurseryApi()
    private val nurseryBackend = NurseryBackendService()
    private val farmerBackend = FarmerBackendService()

    private val _state = MutableStateFlow(FarmerUiState())
    val state: StateFlow<FarmerUiState> = _state.asStateFlow()

    private fun docsStorageKey(email: String = _state.value.email): String {
        val clean = email.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")
        return if (clean.isNotBlank()) "docs_$clean" else "docs_default"
    }

    private fun loadPersistedDocuments(email: String): List<FarmerDocumentItem> {
        val raw = docsPrefs.getString(docsStorageKey(email), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                FarmerDocumentItem(
                    id = o.optString("id"),
                    docType = o.optString("docType"),
                    label = o.optString("label"),
                    fileId = o.optString("fileId"),
                    fileName = o.optString("fileName"),
                    mimeType = o.optString("mimeType", "application/pdf"),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    uploadedAt = o.optString("uploadedAt"),
                )
            }.filter { it.fileId.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun persistDocuments(list: List<FarmerDocumentItem>) {
        val arr = JSONArray().apply {
            list.forEach { d ->
                put(
                    JSONObject()
                        .put("id", d.id)
                        .put("docType", d.docType)
                        .put("label", d.label)
                        .put("fileId", d.fileId)
                        .put("fileName", d.fileName)
                        .put("mimeType", d.mimeType)
                        .put("sizeBytes", d.sizeBytes)
                        .put("uploadedAt", d.uploadedAt),
                )
            }
        }
        docsPrefs.edit().putString(docsStorageKey(), arr.toString()).apply()
    }

    fun seedUser(name: String?, phone: String?, email: String?, isOnline: Boolean) {
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: _state.value.email
        val docs = if (resolvedEmail != _state.value.email || _state.value.documents.isEmpty()) {
            loadPersistedDocuments(resolvedEmail)
        } else {
            _state.value.documents
        }
        _state.value = _state.value.copy(
            farmerName = name?.takeIf { it.isNotBlank() } ?: _state.value.farmerName,
            phone = phone?.takeIf { it.isNotBlank() } ?: _state.value.phone,
            email = resolvedEmail,
            isOnline = isOnline,
            documents = docs,
        )
    }

    fun clearDocumentError() {
        _state.value = _state.value.copy(documentError = null)
    }

    fun uploadFarmerDocument(
        docType: String,
        label: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                _state.value = _state.value.copy(documentError = "Session expired — please sign in again.")
                return@launch
            }
            _state.value = _state.value.copy(uploadingDocument = true, documentError = null)
            when (val res = nurseryBackend.uploadFile(token, "agriculture-documents", fileName, mimeType, bytes)) {
                is ApiResult.Success -> {
                    val item = FarmerDocumentItem(
                        id = java.util.UUID.randomUUID().toString(),
                        docType = docType,
                        label = label.ifBlank { docType },
                        fileId = res.data,
                        fileName = fileName,
                        mimeType = mimeType,
                        sizeBytes = bytes.size.toLong(),
                        uploadedAt = LocalDate.now().toString(),
                    )
                    // Replace older upload of the same document type if present, or append
                    val updated = _state.value.documents.filterNot { it.docType == docType && docType != "other" } + item
                    persistDocuments(updated)
                    val verifiedCount = setOf("patta", "ror_1b", "adangal_1a", "aadhaar", "bank_passbook")
                        .count { k -> updated.any { it.docType == k } }
                    val msg = if (verifiedCount >= 5) {
                        "$label uploaded! All 5 docs complete — Profile Verified!"
                    } else {
                        "$label uploaded! ($verifiedCount/5 verified)"
                    }
                    _state.value = _state.value.copy(
                        documents = updated,
                        uploadingDocument = false,
                        documentError = null,
                        actionMessage = msg,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        uploadingDocument = false,
                        documentError = res.message,
                    )
                }
            }
        }
    }

    fun removeFarmerDocument(docId: String) {
        val target = _state.value.documents.find { it.id == docId } ?: return
        val updated = _state.value.documents.filterNot { it.id == docId }
        persistDocuments(updated)
        _state.value = _state.value.copy(
            documents = updated,
            actionMessage = "${target.label} removed.",
        )
    }

    suspend fun getFarmerDocumentDownloadUrl(fileId: String): ApiResult<NurseryBackendService.FileDownloadInfo> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return nurseryBackend.getFileDownloadUrl(token, fileId)
    }

    fun updateFarmerProfile(
        displayName: String,
        phoneNumber: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                val msg = "Session expired — please sign in again."
                onError(msg)
                return@launch
            }
            _state.value = _state.value.copy(profileSaving = true, errorMessage = null)
            when (val res = nurseryBackend.updateBasicUserProfile(token, displayName = displayName, phoneNumber = phoneNumber)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        farmerName = res.data.displayName.ifBlank { displayName.trim() },
                        phone = res.data.phoneNumber.ifBlank { phoneNumber.trim() },
                        emailVerified = res.data.emailVerified,
                        profileSaving = false,
                        actionMessage = "Profile updated!",
                    )
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(profileSaving = false, errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun uploadFarmerProfilePhoto(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                _state.value = _state.value.copy(errorMessage = "Session expired — please sign in again.")
                return@launch
            }
            _state.value = _state.value.copy(photoUploading = true, errorMessage = null)
            when (val up = nurseryBackend.uploadFile(token, "profile-images", fileName, mimeType, bytes)) {
                is ApiResult.Success -> {
                    val fileId = up.data
                    when (val patch = nurseryBackend.updateBasicUserProfile(token, photoFileId = fileId)) {
                        is ApiResult.Success -> {
                            val signedUrl = (nurseryBackend.getFileDownloadUrl(token, fileId) as? ApiResult.Success)
                                ?.data?.signedUrl.orEmpty()
                            _state.value = _state.value.copy(
                                photoFileId = fileId,
                                photoUrl = signedUrl,
                                photoUploading = false,
                                actionMessage = "Profile photo updated!",
                            )
                        }
                        is ApiResult.Error -> {
                            _state.value = _state.value.copy(photoUploading = false, errorMessage = patch.message)
                        }
                    }
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(photoUploading = false, errorMessage = up.message)
                }
            }
        }
    }

    fun sendEmailVerificationLink() {
        viewModelScope.launch {
            _state.value = _state.value.copy(sendingVerificationLink = true, errorMessage = null)
            when (val res = firebaseAuth.sendEmailVerification()) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        sendingVerificationLink = false,
                        actionMessage = res.data,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        sendingVerificationLink = false,
                        errorMessage = res.message,
                    )
                }
            }
        }
    }

    fun refreshEmailVerificationStatus() {
        viewModelScope.launch {
            val fbRes = firebaseAuth.reloadEmailVerified()
            val verifiedLocal = (fbRes as? ApiResult.Success)?.data
            val token = (firebaseAuth.getCurrentSession(forceRefresh = true) as? ApiResult.Success)?.data?.idToken
                ?: resolveToken()
            val profile = if (token != null) {
                (nurseryBackend.getBasicUserProfile(token) as? ApiResult.Success)?.data
            } else null
            val finalVerified = verifiedLocal ?: profile?.emailVerified ?: _state.value.emailVerified
            _state.value = _state.value.copy(
                emailVerified = finalVerified,
                email = profile?.email?.takeIf { it.isNotBlank() } ?: _state.value.email,
                actionMessage = if (finalVerified) "Email verified!" else "Still unverified — tap the link in your email inbox.",
            )
        }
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
                val profileDef = async { if (token != null) nurseryBackend.getBasicUserProfile(token) else ApiResult.Error("offline") }

                val fields = (fieldsDef.await() as? ApiResult.Success)?.data ?: _state.value.fields
                val firstPt = fields.firstOrNull()?.boundary?.firstOrNull()
                val weather = if (firstPt != null) api.fetchWeather(firstPt.lat, firstPt.lng) else api.fetchWeather(17.385, 78.4867)
                val profileData = (profileDef.await() as? ApiResult.Success)?.data
                val resolvedPhotoId = profileData?.photoFileId?.takeIf { it.isNotBlank() } ?: _state.value.photoFileId
                val resolvedPhotoUrl = when {
                    token != null && resolvedPhotoId.isNotBlank() -> {
                        (nurseryBackend.getFileDownloadUrl(token, resolvedPhotoId) as? ApiResult.Success)?.data?.signedUrl
                            ?: profileData?.photoUrl?.takeIf { it.isNotBlank() }
                            ?: _state.value.photoUrl
                    }
                    else -> profileData?.photoUrl?.takeIf { it.isNotBlank() } ?: _state.value.photoUrl
                }

                _state.value = _state.value.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    farmerName = profileData?.displayName?.takeIf { it.isNotBlank() } ?: _state.value.farmerName,
                    phone = profileData?.phoneNumber?.takeIf { it.isNotBlank() } ?: _state.value.phone,
                    email = profileData?.email?.takeIf { it.isNotBlank() } ?: _state.value.email,
                    emailVerified = profileData?.emailVerified ?: _state.value.emailVerified,
                    photoFileId = resolvedPhotoId,
                    photoUrl = resolvedPhotoUrl,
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
        upiId: String = "",
        onError: (String) -> Unit,
        onDone: (String) -> Unit,
        onOrderCreated: ((MarketplaceOrder) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            val expectedPrice = if (unit == "tray") (listing.pricePerTray ?: listing.pricePerPlant) else listing.pricePerPlant
            when (
                val res = farmerBackend.placeOrderReturning(
                    token, listing.id, quantity, unit, expectedPrice,
                    farmerName, phone, fulfilment, address, notes, paymentOption,
                )
            ) {
                is ApiResult.Success -> {
                    val created = res.data
                    _state.value = _state.value.copy(
                        actionMessage = if (paymentOption == "online") "Order created — complete payment to confirm." else "Order placed (Pay at nursery)!",
                    )
                    refresh(silent = true)
                    onOrderCreated?.invoke(created)
                    onDone(created.id)
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    suspend fun startDemoPayment(
        orderId: String,
        method: String,
        instrument: org.json.JSONObject,
    ): ApiResult<FarmerBackendService.DemoPaymentAttempt> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        return farmerBackend.startDemoPayment(token, orderId, method, instrument)
    }

    suspend fun authorizeDemoPayment(
        orderId: String,
        attemptId: String,
        step: String,
        value: String = "",
        userId: String = "",
        password: String = "",
    ): ApiResult<FarmerBackendService.DemoPaymentAuthResult> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = farmerBackend.authorizeDemoPayment(token, orderId, attemptId, step, value, userId, password)
        if (res is ApiResult.Success && res.data.completed) {
            _state.value = _state.value.copy(actionMessage = "Payment successful (${res.data.paymentReference})!")
            refresh(silent = true)
        }
        return res
    }

    suspend fun switchToPayAtNurserySuspending(orderId: String): ApiResult<Unit> {
        val token = resolveToken() ?: return ApiResult.Error("Session expired — please sign in again.")
        val res = farmerBackend.switchOrderToPayAtNursery(token, orderId)
        if (res is ApiResult.Success) {
            _state.value = _state.value.copy(actionMessage = "Switched to Pay at Nursery.")
            refresh(silent = true)
        }
        return res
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

    fun payOrderOnline(
        orderId: String,
        method: String,
        instrument: org.json.JSONObject,
        mpin: String = "",
        bankUserId: String = "",
        bankPassword: String = "",
        otp: String = "",
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            when (
                val res = farmerBackend.payOrderDemo(
                    token = token,
                    orderId = orderId,
                    method = method,
                    instrument = instrument,
                    mpin = mpin,
                    bankUserId = bankUserId,
                    bankPassword = bankPassword,
                    otp = otp,
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Payment confirmed (${res.data})!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> onError(res.message)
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

    fun submitReview(
        orderId: String,
        rating: Int,
        comment: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onError("Session expired — please sign in again.")
                return@launch
            }
            when (val res = farmerBackend.submitOrderReview(token, orderId, rating, comment)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Thank you for reviewing!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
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
        // Backend chat.py & files/service.py accept only "nursery-images" or "seedling-images" (JPEG/PNG/WebP)
        return nurseryBackend.uploadFile(token, "seedling-images", fileName, contentType, bytes)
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

    fun createPlot(
        landId: String,
        name: String,
        area: Double,
        unit: String,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            when (val res = farmerBackend.createPlot(token, landId, name, area, unit)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Plot added!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun updatePlot(
        plotId: String,
        landId: String,
        name: String,
        area: Double,
        unit: String,
        revision: Int,
        onError: (String) -> Unit = {},
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            when (val res = farmerBackend.updatePlot(token, plotId, landId, name, area, unit, revision)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Plot updated!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(errorMessage = res.message)
                    onError(res.message)
                }
            }
        }
    }

    fun deletePlot(plotId: String, revision: Int) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.deletePlot(token, plotId, revision)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Plot deleted.")
                    refresh(silent = true)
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
        stage: String? = null,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            when (
                val res = farmerBackend.createCrop(
                    token, landId, plotId, crop, variety, status,
                    plantingDate, expectedDate, quantity, unit, source, notes, stage,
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

    fun updateCrop(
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
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run { onError("Sign in required."); return@launch }
            when (
                val res = farmerBackend.updateCrop(
                    token, cropId, landId, plotId, crop, variety, status,
                    plantingDate, expectedDate, quantity, unit, source, stage, notes, revision,
                )
            ) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Crop updated!")
                    refresh(silent = true)
                    onDone()
                }
                is ApiResult.Error -> onError(res.message)
            }
        }
    }

    fun deleteCrop(cropId: String, revision: Int) {
        viewModelScope.launch {
            val token = resolveToken() ?: return@launch
            when (val res = farmerBackend.deleteCrop(token, cropId, revision)) {
                is ApiResult.Success -> {
                    _state.value = _state.value.copy(actionMessage = "Crop deleted.")
                    refresh(silent = true)
                }
                is ApiResult.Error -> _state.value = _state.value.copy(errorMessage = res.message)
            }
        }
    }

    fun importCropsCsv(
        landId: String,
        plotId: String,
        rows: List<ParsedFarmerCropRow>,
        onSummary: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            val token = resolveToken() ?: run {
                onSummary("Sign in required to import crops.")
                return@launch
            }
            var ok = 0
            var failed = 0
            rows.forEach { r ->
                val expected = if (r.status == "Planned") r.plantingDate else null
                val planting = if (r.status != "Planned") r.plantingDate else null
                when (
                    farmerBackend.createCrop(
                        token = token,
                        landId = landId,
                        plotId = plotId,
                        crop = r.crop,
                        variety = r.variety,
                        status = r.status,
                        plantingDate = planting,
                        expectedDate = expected,
                        quantity = r.quantity,
                        unit = "plants",
                        source = "own seed",
                        notes = "Imported via CSV",
                    )
                ) {
                    is ApiResult.Success -> ok++
                    is ApiResult.Error -> failed++
                }
            }
            val msg = if (failed == 0) "Imported $ok crop record(s)!" else "Imported $ok, failed $failed."
            _state.value = _state.value.copy(actionMessage = msg)
            onSummary(msg)
            refresh(silent = true)
        }
    }

    suspend fun loadCropTimeline(cropId: String): ApiResult<List<FarmerBackendService.CropTimelineItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return farmerBackend.listCropTimeline(token, cropId)
    }

    suspend fun loadCropHistory(cropId: String): ApiResult<List<FarmerBackendService.CropHistoryItem>> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        return farmerBackend.listCropHistory(token, cropId)
    }

    suspend fun addCropTimeline(
        cropId: String,
        kind: String,
        dateIso: String,
        notes: String,
        aliveCount: Int?,
        healthStatus: String?,
        revision: Int,
    ): ApiResult<Unit> {
        val token = resolveToken() ?: return ApiResult.Error("Sign in required.")
        val res = farmerBackend.addCropTimeline(token, cropId, kind, dateIso, notes, aliveCount, healthStatus, revision)
        if (res is ApiResult.Success) {
            refresh(silent = true)
        }
        return res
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
