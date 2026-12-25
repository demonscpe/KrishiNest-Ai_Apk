package com.krishinest_ai.ui.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishinest_ai.backend.BackendHttpClient
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.Dest
import com.krishinest_ai.data.FirebaseAuthClient
import com.krishinest_ai.data.FirebaseSessionData
import com.krishinest_ai.data.KrishiNestApi
import com.krishinest_ai.data.NetworkMonitor
import com.krishinest_ai.data.NurseryDetailsPayload
import com.krishinest_ai.data.PublicListing
import com.krishinest_ai.data.PublicNursery
import com.krishinest_ai.data.SessionStore
import com.krishinest_ai.data.StoredSession
import com.krishinest_ai.data.UserProfile
import com.krishinest_ai.notifications.KrishiNestMessagingService
import com.krishinest_ai.security.DeviceSecurityGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SessionUiState(
    val language: String = "en",
    val themeMode: String = "system", // "system" | "light" | "dark"
    val isLoading: Boolean = false,
    val profileRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val errorCode: String? = null,
    val infoMessage: String? = null,
    val successBannerKind: String? = null, // "login" | "register" | null
    val email: String? = null,
    val displayName: String? = null,
    val role: String? = null,
    val uid: String? = null,
    val profile: UserProfile? = null,
    val biometricEnabled: Boolean = false,
    val hasStoredSession: Boolean = false,
    val requiresBiometricUnlock: Boolean = false,
    val nurseryPendingReview: Boolean = false,
    val listingsLoading: Boolean = false,
    val listingsError: String? = null,
    val listings: List<PublicListing> = emptyList(),
    val nurseries: List<PublicNursery> = emptyList(),
)

/**
 * Authenticates directly with Firebase Auth (using app/google-services.json, project: krishinest-ai)
 * so login, registration, and password reset work directly inside the APK WITHOUT needing the local
 * FastAPI backend running. When FastAPI IS reachable, profile/role/nursery data is automatically
 * synced with Firestore via /api/v1/users/me and /api/v1/auth/me.
 */
class SessionViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SessionStore(application)
    private val firebaseAuth = FirebaseAuthClient()
    private val api = KrishiNestApi()
    private val networkMonitor = NetworkMonitor(application)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    private val _uiState = MutableStateFlow(
        SessionUiState(
            language = store.preferredLanguage,
            themeMode = store.themeMode,
            biometricEnabled = store.biometricEnabled,
            hasStoredSession = store.getSession() != null,
            nurseryPendingReview = store.nurseryPendingReview,
        ),
    )
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    init {
        // Section 3.9: auto-refetch /users/me when server returns 403 role mismatch
        BackendHttpClient.onRoleMismatchDetected = { refreshProfile() }
    }

    override fun onCleared() {
        if (BackendHttpClient.onRoleMismatchDetected != null) {
            BackendHttpClient.onRoleMismatchDetected = null
        }
        networkMonitor.unregister()
        super.onCleared()
    }

    fun setLanguage(code: String) {
        if (code !in SUPPORTED_LANGUAGE_CODES) return
        store.preferredLanguage = code
        _uiState.value = _uiState.value.copy(language = code)
        viewModelScope.launch {
            val token = (firebaseAuth.getCurrentSession(forceRefresh = false) as? ApiResult.Success)?.data?.idToken
                ?: store.getSession()?.idToken
            if (!token.isNullOrBlank()) {
                api.patchProfile(token, preferredLanguage = code)
            }
        }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) "light" else "dark"
        store.themeMode = next
        _uiState.value = _uiState.value.copy(themeMode = next)
    }

    fun completeOnboarding() {
        store.onboardingCompleted = true
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            errorCode = null,
            infoMessage = null,
        )
    }

    fun dismissSuccessBanner() {
        _uiState.value = _uiState.value.copy(successBannerKind = null)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        store.biometricEnabled = enabled
        _uiState.value = _uiState.value.copy(biometricEnabled = enabled)
    }

    fun markBiometricUnlocked() {
        _uiState.value = _uiState.value.copy(requiresBiometricUnlock = false)
    }

    /**
     * Checks first-launch flag, verifies the live Firebase Auth session (with cached fallback
     * when offline), optionally enriches profile from FastAPI if reachable, and resolves destination.
     */
    suspend fun resolveStartDestination(): Dest {
        if (!store.onboardingCompleted) return Dest.Onboarding

        val fbResult = firebaseAuth.getCurrentSession(forceRefresh = false)
        if (fbResult is ApiResult.Success && fbResult.data != null) {
            val fb = fbResult.data
            val profile = (api.getMyProfile(fb.idToken) as? ApiResult.Success)?.data
            val role = normalizeRole(profile?.role ?: fb.role)
            applyAuthenticatedState(
                fb = fb,
                role = role,
                profile = profile,
                requiresBiometric = store.biometricEnabled,
                bannerKind = null,
            )
            return destForRole(role)
        }

        // Offline fallback using encrypted stored session if Firebase network check failed
        val cached = store.getSession()
        if (fbResult is ApiResult.Error && fbResult.isNetworkError && cached != null && cached.role.isNotBlank()) {
            val role = normalizeRole(cached.role)
            _uiState.value = _uiState.value.copy(
                uid = cached.uid,
                email = cached.email,
                displayName = cached.displayName,
                role = role,
                hasStoredSession = true,
                requiresBiometricUnlock = store.biometricEnabled,
            )
            return destForRole(role)
        }

        store.clearSession()
        _uiState.value = _uiState.value.copy(hasStoredSession = false, profile = null)
        return Dest.Welcome
    }

    fun login(
        email: String,
        password: String,
        onResult: (Dest) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                errorCode = null,
                infoMessage = null,
            )
            when (val fbRes = firebaseAuth.login(email, password)) {
                is ApiResult.Success -> {
                    val fb = fbRes.data
                    // Best-effort Firestore profile sync via FastAPI (does NOT block login if backend is offline)
                    val profile = (api.getMyProfile(fb.idToken) as? ApiResult.Success)?.data
                    val meRole = (api.me(fb.idToken) as? ApiResult.Success)?.data?.role
                    val role = normalizeRole(profile?.role ?: meRole ?: fb.role)
                    if (profile?.status != null && profile.status != "active") {
                        firebaseAuth.signOut()
                        store.clearSession()
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = "This account is disabled. Contact support for help.",
                            errorCode = "account_disabled",
                        )
                        return@launch
                    }
                    profile?.preferredLanguage?.takeIf { it in SUPPORTED_LANGUAGE_CODES }?.let { serverLang ->
                        if (serverLang != "en" || store.preferredLanguage == "en") {
                            store.preferredLanguage = serverLang
                        } else {
                            api.patchProfile(fb.idToken, preferredLanguage = store.preferredLanguage)
                        }
                    }
                    applyAuthenticatedState(
                        fb = fb,
                        role = role,
                        profile = profile,
                        requiresBiometric = false,
                        bannerKind = "login",
                    )
                    onResult(destForRole(role))
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = fbRes.message,
                        errorCode = fbRes.code,
                    )
                }
            }
        }
    }

    fun registerFarmer(
        name: String,
        phone: String,
        email: String,
        password: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                errorCode = null,
                infoMessage = null,
            )
            // Authenticate & create account directly in Firebase Auth (works even without local server)
            when (val fbRes = firebaseAuth.register(name, email, password)) {
                is ApiResult.Success -> {
                    val fb = fbRes.data
                    // Best-effort save to Firestore via FastAPI if running
                    val profile = (
                        api.createMyProfile(
                            idToken = fb.idToken,
                            displayName = name.trim(),
                            phoneNumber = phone.takeIf { it.isNotBlank() },
                            preferredLanguage = store.preferredLanguage,
                        ) as? ApiResult.Success
                        )?.data ?: fallbackProfile(fb, "farmer", name.trim(), phone.trim().ifBlank { null })

                    applyAuthenticatedState(
                        fb = fb,
                        role = "farmer",
                        profile = profile,
                        requiresBiometric = false,
                        bannerKind = "register",
                    )
                    onSuccess()
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = fbRes.message,
                        errorCode = fbRes.code,
                    )
                }
            }
        }
    }

    fun registerNursery(
        accountName: String,
        email: String,
        password: String,
        details: NurseryDetailsPayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                errorCode = null,
                infoMessage = null,
            )
            // Try FastAPI first when reachable so server sets the Firebase custom claim role="nursery" immediately.
            when (val apiRes = api.registerNursery(accountName, email, password, details)) {
                is ApiResult.Success -> {
                    val tokens = apiRes.data
                    api.patchProfile(tokens.idToken, preferredLanguage = store.preferredLanguage)
                    val fb = (firebaseAuth.login(email, password) as? ApiResult.Success)?.data
                        ?: FirebaseSessionData(
                            uid = tokens.uid,
                            email = tokens.email,
                            displayName = accountName.trim(),
                            emailVerified = false,
                            role = "nursery",
                            idToken = tokens.idToken,
                            expiresAtMillis = System.currentTimeMillis() + tokens.expiresInSeconds * 1000L,
                        )
                    val profile = (api.getMyProfile(tokens.idToken) as? ApiResult.Success)?.data
                        ?: fallbackNurseryProfile(fb, accountName.trim(), details)
                    applyAuthenticatedState(
                        fb = fb,
                        role = "nursery",
                        profile = profile,
                        requiresBiometric = false,
                        bannerKind = "register",
                        forcePendingReview = true,
                    )
                    onSuccess()
                }
                is ApiResult.Error -> {
                    if (!apiRes.isNetworkError) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = apiRes.message,
                            errorCode = apiRes.code,
                        )
                        return@launch
                    }
                    // Fallback: create directly in Firebase Auth so registration never blocks when backend is offline
                    when (val fbRes = firebaseAuth.register(accountName, email, password)) {
                        is ApiResult.Success -> {
                            val fb = fbRes.data
                            val profile = fallbackNurseryProfile(fb, accountName.trim(), details)
                            applyAuthenticatedState(
                                fb = fb,
                                role = "nursery",
                                profile = profile,
                                requiresBiometric = false,
                                bannerKind = "register",
                                forcePendingReview = true,
                            )
                            onSuccess()
                        }
                        is ApiResult.Error -> {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = fbRes.message,
                                errorCode = fbRes.code,
                            )
                        }
                    }
                }
            }
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(profileRefreshing = true)
            val fb = (firebaseAuth.getCurrentSession(forceRefresh = true) as? ApiResult.Success)?.data
            if (fb == null) {
                _uiState.value = _uiState.value.copy(profileRefreshing = false)
                return@launch
            }
            val apiProfileRes = api.getMyProfile(fb.idToken)
            val profile = (apiProfileRes as? ApiResult.Success)?.data ?: _uiState.value.profile
            val role = normalizeRole(profile?.role ?: fb.role)
            val pending = role == "nursery" && profile != null &&
                !profile.verified && profile.verificationStatus == "pending"
            store.nurseryPendingReview = pending
            store.saveSession(
                StoredSession(
                    uid = fb.uid,
                    email = profile?.email ?: fb.email,
                    role = role,
                    idToken = fb.idToken,
                    refreshToken = store.getSession()?.refreshToken ?: "firebase_managed",
                    expiresAtMillis = fb.expiresAtMillis,
                    displayName = profile?.displayName ?: fb.displayName,
                ),
            )
            _uiState.value = _uiState.value.copy(
                profileRefreshing = false,
                profile = profile,
                email = profile?.email ?: fb.email,
                displayName = profile?.displayName ?: fb.displayName,
                role = role,
                nurseryPendingReview = pending,
            )
        }
    }

    private fun applyAuthenticatedState(
        fb: FirebaseSessionData,
        role: String,
        profile: UserProfile?,
        requiresBiometric: Boolean,
        bannerKind: String?,
        forcePendingReview: Boolean = false,
    ) {
        val pending = forcePendingReview || (
            role == "nursery" &&
                profile != null &&
                !profile.verified &&
                profile.verificationStatus == "pending"
            )
        val displayName = profile?.displayName ?: fb.displayName
        store.saveSession(
            StoredSession(
                uid = fb.uid,
                email = profile?.email ?: fb.email,
                role = role,
                idToken = fb.idToken,
                refreshToken = store.getSession()?.refreshToken ?: "firebase_managed",
                expiresAtMillis = fb.expiresAtMillis,
                displayName = displayName,
            ),
        )
        store.nurseryPendingReview = pending
        KrishiNestMessagingService.syncTokenOnLogin(getApplication(), fb.idToken)
        _uiState.value = _uiState.value.copy(
            language = store.preferredLanguage,
            isLoading = false,
            errorMessage = null,
            errorCode = null,
            successBannerKind = bannerKind,
            uid = fb.uid,
            email = profile?.email ?: fb.email,
            displayName = displayName,
            role = role,
            profile = profile ?: fallbackProfile(fb, role, displayName, null),
            hasStoredSession = true,
            requiresBiometricUnlock = requiresBiometric,
            nurseryPendingReview = pending,
        )
    }

    private fun fallbackProfile(
        fb: FirebaseSessionData,
        role: String,
        name: String?,
        phone: String?,
    ): UserProfile = UserProfile(
        uid = fb.uid,
        email = fb.email,
        emailVerified = fb.emailVerified,
        role = role,
        status = "active",
        displayName = name,
        phoneNumber = phone,
        preferredLanguage = store.preferredLanguage,
        verified = false,
        verificationStatus = "unverified",
        verificationReason = null,
        nurseryName = null,
        nurseryLocation = null,
        nurseryType = null,
        nurseryCategories = emptyList(),
        deliveryAvailable = false,
    )

    private fun fallbackNurseryProfile(
        fb: FirebaseSessionData,
        name: String,
        details: NurseryDetailsPayload,
    ): UserProfile = UserProfile(
        uid = fb.uid,
        email = fb.email,
        emailVerified = fb.emailVerified,
        role = "nursery",
        status = "active",
        displayName = name,
        phoneNumber = details.phoneNumber,
        preferredLanguage = store.preferredLanguage,
        verified = false,
        verificationStatus = "pending",
        verificationReason = null,
        nurseryName = details.nurseryName,
        nurseryLocation = listOf(details.villageTown, details.district, details.state)
            .filter { it.isNotBlank() }.distinct().joinToString(", "),
        nurseryType = details.nurseryType,
        nurseryCategories = details.categories,
        deliveryAvailable = details.deliveryAvailable,
    )

    fun sendPasswordReset(email: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, infoMessage = null)
            when (val res = firebaseAuth.sendPasswordReset(email)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, infoMessage = res.data)
                    onComplete(res.data)
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun loadMarketplace(search: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(listingsLoading = true, listingsError = null)
            val listingsRes = api.getPublicListings(search)
            val nurseriesRes = api.getPublicNurseries()

            val listings = (listingsRes as? ApiResult.Success)?.data ?: _uiState.value.listings
            val nurseries = (nurseriesRes as? ApiResult.Success)?.data ?: _uiState.value.nurseries
            val error = when {
                listingsRes is ApiResult.Error -> listingsRes.message
                nurseriesRes is ApiResult.Error -> nurseriesRes.message
                else -> null
            }

            _uiState.value = _uiState.value.copy(
                listingsLoading = false,
                listings = listings,
                nurseries = nurseries,
                listingsError = error,
            )
        }
    }

    fun logout() {
        val prevToken = store.getSession()?.idToken
        viewModelScope.launch {
            KrishiNestMessagingService.unregisterOnLogout(getApplication(), prevToken)
        }
        DeviceSecurityGuard.clearClipboardIfTokenPresent(getApplication())
        BackendHttpClient.clearCachedAuthState()
        firebaseAuth.signOut()
        store.clearSession()
        store.nurseryPendingReview = false
        _uiState.value = _uiState.value.copy(
            uid = null,
            email = null,
            displayName = null,
            role = null,
            profile = null,
            hasStoredSession = false,
            requiresBiometricUnlock = false,
            nurseryPendingReview = false,
            successBannerKind = null,
            errorMessage = null,
            errorCode = null,
            infoMessage = null,
        )
    }

    private fun normalizeRole(raw: String): String =
        if (raw.equals("nursery_owner", ignoreCase = true)) "nursery" else raw.lowercase()

    private fun destForRole(role: String): Dest = when (role) {
        "farmer" -> Dest.FarmerHome
        "nursery" -> Dest.NurseryHome
        else -> Dest.Unsupported
    }
}
