package com.krishinest_ai.ui.farmer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krishinest_ai.notifications.DeepLinkRouter
import com.krishinest_ai.notifications.PendingDeepLink
import com.krishinest_ai.security.SecureScreenEffect
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.home.UnsupportedRoleScreen
import com.krishinest_ai.ui.nursery.PlantScanSheet
import com.krishinest_ai.ui.nursery.RagChatOnlyScreenDialog
import com.krishinest_ai.ui.nursery.RagConfettiFloatingIconButton
import com.krishinest_ai.ui.nursery.schemes.NurserySchemesSheet
import com.krishinest_ai.ui.nursery.tools.AccountPrivacyAndDeleteSheet
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.session.SessionUiState
import kotlinx.coroutines.delay

/**
 * Full 5-tab RBAC-guarded shell for the Farmer role:
 * [ Home | Market | Requests | Lands | Profile ]
 */
@Composable
fun FarmerShell(
    sessionState: SessionUiState,
    isOnline: Boolean,
    isDark: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onTriggerBiometricUnlock: () -> Unit,
    onDismissSuccessBanner: () -> Unit,
    onSignOut: () -> Unit,
    farmerVm: FarmerViewModel = viewModel(),
) {
    val normalizedRole = sessionState.role?.lowercase()?.trim().orEmpty()
    if (normalizedRole.isNotEmpty() && normalizedRole != "farmer" && normalizedRole != "user") {
        UnsupportedRoleScreen(role = normalizedRole, onSignOut = onSignOut)
        return
    }

    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticate(context) }

    if (sessionState.requiresBiometricUnlock && biometricAvailable) {
        SecureScreenEffect(enabled = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(color = colors.primaryContainer, shape = CircleShape, modifier = Modifier.size(88.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.primary, modifier = Modifier.padding(22.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("KrishiNest AI is Locked", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Unlock with your device fingerprint or face to open your farmer dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(text = "Unlock with biometrics", onClick = onTriggerBiometricUnlock)
        }
        return
    }

    val state by farmerVm.state.collectAsState()
    val pendingDeepLink by DeepLinkRouter.pending.collectAsState()
    val isTabletWidth = LocalConfiguration.current.screenWidthDp >= 600
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(sessionState.displayName, sessionState.email, sessionState.profile?.phoneNumber, isOnline) {
        farmerVm.seedUser(
            name = sessionState.displayName ?: sessionState.profile?.displayName,
            phone = sessionState.profile?.phoneNumber,
            email = sessionState.email ?: sessionState.profile?.email,
            isOnline = isOnline,
        )
    }

    LaunchedEffect(Unit) {
        farmerVm.refresh()
    }

    LaunchedEffect(isOnline) {
        while (true) {
            delay(60_000L)
            if (isOnline) {
                farmerVm.refresh(silent = true)
            }
        }
    }

    LaunchedEffect(sessionState.successBannerKind) {
        if (sessionState.successBannerKind != null) {
            snackbarHostState.showSnackbar("Signed in as ${state.farmerName}")
            onDismissSuccessBanner()
        }
    }

    LaunchedEffect(state.actionMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            farmerVm.clearMessages()
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(FarmerTab.HOME) }
    var showRagChat by remember { mutableStateOf(false) }
    var showPassportVerify by remember { mutableStateOf(false) }
    var initialPassportToken by remember { mutableStateOf("") }
    var showPlantScan by remember { mutableStateOf(false) }
    var showSchemes by remember { mutableStateOf(false) }
    var showPrivacyAccount by remember { mutableStateOf(false) }

    LaunchedEffect(pendingDeepLink) {
        when (val dl = pendingDeepLink) {
            is PendingDeepLink.OrderDetail, is PendingDeepLink.PlantRequestDetail, PendingDeepLink.ShortcutOrders -> {
                currentTab = FarmerTab.REQUESTS
                DeepLinkRouter.consume()
            }
            is PendingDeepLink.PublicNursery -> {
                currentTab = FarmerTab.MARKET
                DeepLinkRouter.consume()
            }
            is PendingDeepLink.PassportVerify -> {
                initialPassportToken = dl.token
                showPassportVerify = true
                DeepLinkRouter.consume()
            }
            PendingDeepLink.ShortcutScanQr -> {
                initialPassportToken = ""
                showPassportVerify = true
                DeepLinkRouter.consume()
            }
            PendingDeepLink.SeedsInventory, PendingDeepLink.ShortcutAddBatch -> {
                currentTab = FarmerTab.LANDS
                DeepLinkRouter.consume()
            }
            null -> Unit
        }
    }

    val openCount = state.orders.count { it.status !in setOf("delivered", "cancelled", "rejected") } +
        state.plantRequests.count { it.status !in setOf("delivered", "rejected", "cancelled") }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 86.dp)) },
        containerColor = colors.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTabletWidth) {
                    NavigationRail(
                        containerColor = colors.surface,
                        modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
                    ) {
                        FarmerTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            when (currentTab) {
                FarmerTab.HOME -> FarmerHomeScreen(
                    state = state,
                    isDark = isDark,
                    onToggleTheme = onToggleTheme,
                    onRefresh = { farmerVm.refresh() },
                    onNavigateTab = { currentTab = it },
                    onOpenPassportVerify = { showPassportVerify = true },
                    onOpenPlantScan = { showPlantScan = true },
                    onOpenSchemes = { showSchemes = true },
                    onOpenRagChat = { showRagChat = true },
                )

                FarmerTab.MARKET -> FarmerMarketTab(
                    state = state,
                    onRefresh = { farmerVm.refresh() },
                    onPlaceOrder = farmerVm::placeOrder,
                    onCreatePlantRequest = farmerVm::createPlantRequest,
                    onAddWishlist = farmerVm::addWishlist,
                    onDeleteWishlist = farmerVm::removeWishlist,
                )

                FarmerTab.REQUESTS -> FarmerRequestsTab(
                    state = state,
                    onRefresh = { farmerVm.refresh() },
                    onPayOnline = { id, upi -> farmerVm.payOrderDemoUpi(id, upi) },
                    onSwitchToPayAtNursery = farmerVm::switchToPayAtNursery,
                    onCancelOrder = farmerVm::cancelOrder,
                    onDownloadReceipt = farmerVm::downloadOrderReceiptPdf,
                    onDownloadInvoice = farmerVm::downloadOrderInvoicePdf,
                    onSubmitReview = farmerVm::submitReview,
                    onLoadMessages = farmerVm::loadMessages,
                    onSendMessage = farmerVm::sendMessage,
                    onUploadChatPhoto = farmerVm::uploadChatPhoto,
                )

                FarmerTab.LANDS -> FarmerLandsTab(
                    state = state,
                    lowDataMode = false,
                    onRefresh = { farmerVm.refresh() },
                    onSearchPlaces = farmerVm::searchPlaces,
                    onSaveField = farmerVm::saveField,
                    onCreatePlot = farmerVm::createPlot,
                    onCreateCrop = farmerVm::createCrop,
                    onLoadTimeline = farmerVm::loadCropTimeline,
                    onAddTimeline = farmerVm::addCropTimeline,
                )

                FarmerTab.PROFILE -> FarmerProfileTab(
                    state = state,
                    currentLanguage = sessionState.language,
                    isDark = isDark,
                    biometricEnabled = sessionState.biometricEnabled,
                    onSelectLanguage = onSelectLanguage,
                    onToggleTheme = onToggleTheme,
                    onToggleBiometric = onToggleBiometric,
                    onOpenPassportVerify = { initialPassportToken = ""; showPassportVerify = true },
                    onOpenPlantScan = { showPlantScan = true },
                    onOpenSchemes = { showSchemes = true },
                    onOpenPrivacyAccount = { showPrivacyAccount = true },
                    onChangeEmail = farmerVm::changeAccountEmail,
                    onChangePassword = farmerVm::changeAccountPassword,
                    onSendReset = farmerVm::sendPasswordReset,
                    onSignOut = onSignOut,
                )
            }
                }
            }

            if (currentTab == FarmerTab.HOME) {
                RagConfettiFloatingIconButton(
                    onClick = { showRagChat = true },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 14.dp, bottom = if (isTabletWidth) 24.dp else 92.dp),
                )
            }

            if (!isTabletWidth) {
                FarmerFloatingPillNavBar(
                    currentTab = currentTab,
                    requestsBadgeCount = openCount,
                    onSelectTab = { currentTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                )
            }
        }
    }

    if (showRagChat) {
        RagChatOnlyScreenDialog(
            language = sessionState.language,
            isOnline = isOnline,
            onAskFull = farmerVm::askAssistantFull,
            onDismiss = { showRagChat = false },
        )
    }

    if (showPassportVerify) {
        PassportTrustSheet(
            initialToken = initialPassportToken,
            onVerify = farmerVm::verifyPassport,
            onDismiss = { showPassportVerify = false; initialPassportToken = "" },
        )
    }

    if (showPrivacyAccount) {
        AccountPrivacyAndDeleteSheet(
            isOnline = isOnline,
            onExportData = farmerVm::exportMyAccountJson,
            onDeleteAccount = farmerVm::deleteMyAccountPermanent,
            onAccountDeletedSignOut = onSignOut,
            onDismiss = { showPrivacyAccount = false },
        )
    }

    if (showPlantScan) {
        PlantScanSheet(
            onRunScan = farmerVm::runPlantScan,
            onDismiss = { showPlantScan = false },
        )
    }

    if (showSchemes) {
        NurserySchemesSheet(
            evaluation = state.schemes,
            onDismiss = { showSchemes = false },
        )
    }
}
