package com.krishinest_ai.ui.nursery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krishinest_ai.R
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.SecondaryOutlinedButton
import com.krishinest_ai.ui.home.UnsupportedRoleScreen
import com.krishinest_ai.ui.nursery.batches.BatchesRouteHost
import com.krishinest_ai.ui.nursery.home.NurseryHomeScreen
import com.krishinest_ai.ui.nursery.market.MarketRouteHost
import com.krishinest_ai.ui.nursery.profile.EditNurseryDetailsDialog
import com.krishinest_ai.ui.nursery.profile.FullNurseryProfile
import com.krishinest_ai.ui.nursery.profile.NurseryProfileScreen
import com.krishinest_ai.ui.nursery.qr.QrCenterScreen
import com.krishinest_ai.ui.nursery.schemes.NurserySchemesSheet
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.session.SessionUiState
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * RBAC-guarded shell for the Nursery role.
 * Hosts the 5 tabs (Home, Batches, Orders, Listings, Profile) with the floating dark pill navbar,
 * 60-second foreground auto-refresh, biometric unlock gate, and quick-action modal sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseryShell(
    sessionState: SessionUiState,
    isOnline: Boolean,
    isDark: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onTriggerBiometricUnlock: () -> Unit,
    onDismissSuccessBanner: () -> Unit,
    onSignOut: () -> Unit,
    nurseryVm: NurseryViewModel = viewModel(),
) {
    // RBAC guard: strictly allow nursery / nursery_owner roles
    val normalizedRole = sessionState.role?.lowercase()?.trim().orEmpty()
    if (normalizedRole.isNotEmpty() && normalizedRole != "nursery" && normalizedRole != "nursery_owner") {
        UnsupportedRoleScreen(role = normalizedRole, onSignOut = onSignOut)
        return
    }

    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticate(context) }

    if (sessionState.requiresBiometricUnlock && biometricAvailable) {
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
            Surface(
                color = colors.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(88.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(22.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.biometric_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.biometric_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            PrimaryButton(
                text = stringResource(R.string.unlock_biometric),
                onClick = onTriggerBiometricUnlock,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryOutlinedButton(
                text = stringResource(R.string.sign_out),
                onClick = onSignOut,
            )
        }
        return
    }

    val state by nurseryVm.state.collectAsState()
    val schemeEvaluation by nurseryVm.schemeEvaluation.collectAsState()
    val fullProfile by nurseryVm.fullProfile.collectAsState()
    val profileSaving by nurseryVm.profileSaving.collectAsState()
    val documentNames by nurseryVm.documentNames.collectAsState()
    val uploadError by nurseryVm.uploadError.collectAsState()
    val spaceSaving by nurseryVm.spaceSaving.collectAsState()
    val profileSettings by nurseryVm.settings.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(NurseryTab.HOME) }
    var marketSegment by rememberSaveable { mutableIntStateOf(0) } // 0=Insights, 1=Orders, 2=Requests, 3=Listings, 4=Reviews
    var marketNavCounter by rememberSaveable { mutableIntStateOf(0) }
    var ordersInitialStatus by rememberSaveable { mutableStateOf("requested") }
    var showQrCenter by remember { mutableStateOf(false) }
    var qrInitialTab by remember { mutableIntStateOf(0) }

    val haptics = LocalHapticFeedback.current
    var prevIncomingTotal by remember { mutableIntStateOf(-1) }
    var showNewOrderBanner by remember { mutableStateOf(false) }
    LaunchedEffect(state.newOrdersCount, state.newPlantRequestsCount) {
        val incoming = state.newOrdersCount + state.newPlantRequestsCount
        if (prevIncomingTotal >= 0 && incoming > prevIncomingTotal) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showNewOrderBanner = true
        }
        prevIncomingTotal = incoming
    }

    var showAddBatchSheet by remember { mutableStateOf(false) }
    var showAddShedSheet by remember { mutableStateOf(false) }
    var showAddSeedSheet by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showSeedsSheet by remember { mutableStateOf(false) }
    var showSchemesSheet by remember { mutableStateOf(false) }
    var showIssuesSheet by remember { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var showRagChatOnly by remember { mutableStateOf(false) }
    var showWeatherSheet by remember { mutableStateOf(false) }
    var showStockUpdateSheet by remember { mutableStateOf(false) }
    var showPlantScanSheet by remember { mutableStateOf(false) }
    var showDemandForecastSheet by remember { mutableStateOf(false) }
    var showIrrigationSheet by remember { mutableStateOf(false) }
    var irrigationOptimizerMode by remember { mutableStateOf(false) }
    var showManualOrdersSheet by remember { mutableStateOf(false) }
    var showReportsSheet by remember { mutableStateOf(false) }
    var showDigitalTwinSheet by remember { mutableStateOf(false) }
    var showSoilHubSheet by remember { mutableStateOf(false) }
    var soilHubInitialTab by remember { mutableIntStateOf(0) }
    var activeBatchToolTitle by remember { mutableStateOf<String?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var selectedSchemeId by remember { mutableStateOf<String?>(null) }
    var activeToolPreview by remember { mutableStateOf<String?>(null) }

    // Seed header from SessionViewModel profile immediately (zero-flicker before network refresh)
    LaunchedEffect(
        sessionState.profile?.nurseryName,
        sessionState.displayName,
        sessionState.profile?.verified,
        sessionState.profile?.verificationStatus,
        isOnline,
    ) {
        val status = when {
            sessionState.profile != null -> sessionState.profile.verificationStatus
            sessionState.nurseryPendingReview -> "pending"
            else -> ""
        }
        nurseryVm.seedHeader(
            nurseryName = sessionState.profile?.nurseryName,
            ownerName = sessionState.profile?.displayName ?: sessionState.displayName,
            verified = sessionState.profile?.verified == true,
            verificationStatus = status,
            isOnline = isOnline,
        )
    }

    // Keep ViewModel online status synced & automatically refresh when connectivity returns
    var wasOnline by remember { mutableStateOf(isOnline) }
    LaunchedEffect(isOnline) {
        nurseryVm.setOnline(isOnline)
        if (!wasOnline && isOnline) {
            nurseryVm.refresh(silent = true)
        }
        wasOnline = isOnline
    }

    // Initial load + 60-second foreground polling (paused automatically in Low-data mode)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, profileSettings.lowDataMode) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            nurseryVm.refresh(silent = false)
            if (!profileSettings.lowDataMode) {
                while (true) {
                    delay(60_000L)
                    nurseryVm.refresh(silent = true)
                }
            }
        }
    }

    // Show snackbar feedback for actions and errors
    LaunchedEffect(state.actionMessage, state.errorMessage) {
        val msg = state.actionMessage ?: state.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            nurseryVm.clearActionMessage()
        }
    }

    fun openTool(toolName: String) {
        when {
            toolName == "Seeds" -> showSeedsSheet = true
            toolName == "Schemes" -> {
                selectedSchemeId = null
                showSchemesSheet = true
            }
            toolName == "Issues & Tasks" -> showIssuesSheet = true
            toolName == "Weather" -> showWeatherSheet = true
            toolName == "Stock update" -> showStockUpdateSheet = true
            toolName == "Plant scan" || toolName == "AI Plant Scan" -> showPlantScanSheet = true
            toolName == "Demand forecast" -> showDemandForecastSheet = true
            toolName == "Irrigation" -> {
                irrigationOptimizerMode = false
                showIrrigationSheet = true
            }
            toolName == "Irrigation optimizer" -> {
                irrigationOptimizerMode = true
                showIrrigationSheet = true
            }
            toolName == "Manual orders" -> showManualOrdersSheet = true
            toolName == "Reports and exports" -> showReportsSheet = true
            toolName == "Digital twin" -> showDigitalTwinSheet = true
            toolName == "Soil & Media" -> {
                soilHubInitialTab = 0
                showSoilHubSheet = true
            }
            toolName == "Horticulture crops" -> {
                soilHubInitialTab = 1
                showSoilHubSheet = true
            }
            toolName == "Tray fertigation" -> {
                soilHubInitialTab = 2
                showSoilHubSheet = true
            }
            toolName == "Print labels" -> {
                qrInitialTab = 2
                showQrCenter = true
            }
            toolName == "QR Center" -> {
                qrInitialTab = 0
                showQrCenter = true
            }
            toolName.contains("Assistant", ignoreCase = true) -> showAssistantSheet = true
            toolName.contains("QR", ignoreCase = true) ||
                toolName.contains("Passport", ignoreCase = true) ||
                toolName.contains("Quality", ignoreCase = true) ||
                toolName.contains("Growth", ignoreCase = true) -> {
                activeBatchToolTitle = toolName
            }
            else -> activeToolPreview = toolName
        }
    }

    if (showQrCenter) {
        QrCenterScreen(
            state = state,
            initialTab = qrInitialTab,
            onBack = { showQrCenter = false },
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentTab) {
                NurseryTab.HOME -> NurseryHomeScreen(
                    state = state,
                    schemeEvaluation = schemeEvaluation,
                    successBannerKind = sessionState.successBannerKind,
                    isDark = isDark,
                    onDismissSuccessBanner = onDismissSuccessBanner,
                    onRefresh = { nurseryVm.refresh(silent = false) },
                        onOpenAlerts = { showAlertsSheet = true },
                        onOpenBatches = { currentTab = NurseryTab.BATCHES },
                        onOpenOrders = { tabIdx ->
                            marketSegment = 1
                            ordersInitialStatus = when (tabIdx) {
                                1 -> "confirmed"
                                2 -> "ready"
                                3 -> "delivered"
                                else -> "requested"
                            }
                            marketNavCounter++
                            currentTab = NurseryTab.MARKET
                        },
                        onOpenListings = {
                            marketSegment = 3
                            marketNavCounter++
                            currentTab = NurseryTab.MARKET
                        },
                        onOpenProfile = { currentTab = NurseryTab.PROFILE },
                        onOpenSeeds = { showSeedsSheet = true },
                        onOpenIssues = { showIssuesSheet = true },
                        onOpenSchemes = { schemeId ->
                            selectedSchemeId = schemeId
                            showSchemesSheet = true
                        },
                        onOpenAddSpace = { showAddShedSheet = true },
                        onOpenAddBatch = { showAddBatchSheet = true },
                        onOpenAddSeed = { showAddSeedSheet = true },
                        onOpenTool = ::openTool,
                        onAcceptOrder = nurseryVm::acceptOrder,
                        onDeclineOrder = nurseryVm::declineOrder,
                    )

                    NurseryTab.BATCHES -> BatchesRouteHost(
                        state = state,
                        vm = nurseryVm,
                        defaultContact = fullProfile?.phoneNumber
                            ?: sessionState.profile?.phoneNumber
                            ?: "",
                        onOpenAlerts = { showAlertsSheet = true },
                        onOpenOrders = {
                            marketSegment = 1
                            ordersInitialStatus = "requested"
                            marketNavCounter++
                            currentTab = NurseryTab.MARKET
                        },
                        onOpenQualityTool = { activeBatchToolTitle = "AI Quality" },
                    )

                    NurseryTab.MARKET -> MarketRouteHost(
                        state = state,
                        vm = nurseryVm,
                        defaultContact = fullProfile?.phoneNumber
                            ?: sessionState.profile?.phoneNumber
                            ?: "",
                        initialSegment = marketSegment,
                        initialOrderStatus = ordersInitialStatus,
                        navCounter = marketNavCounter,
                        onOpenAlerts = { showAlertsSheet = true },
                        onCreateBatchFromRequest = { currentTab = NurseryTab.BATCHES },
                    )

                    NurseryTab.NURSERY -> NurseryManageTab(
                        state = state,
                        schemeEvaluation = schemeEvaluation,
                        onOpenAlerts = { showAlertsSheet = true },
                        onAddSpace = { showAddShedSheet = true },
                        onAddBatch = { showAddBatchSheet = true },
                        onAddSeed = { showAddSeedSheet = true },
                        onOpenSeeds = { showSeedsSheet = true },
                        onOpenBatches = { currentTab = NurseryTab.BATCHES },
                        onOpenSchemes = {
                            selectedSchemeId = null
                            showSchemesSheet = true
                        },
                        onOpenTool = ::openTool,
                    )

                    NurseryTab.PROFILE -> NurseryProfileScreen(
                        homeState = state,
                        fullProfile = fullProfile,
                        fallbackProfile = sessionState.profile,
                        email = sessionState.email,
                        currentLanguage = sessionState.language,
                        isDark = isDark,
                        biometricEnabled = sessionState.biometricEnabled,
                        settings = profileSettings,
                        onOpenAlerts = { showAlertsSheet = true },
                        onEditDetails = { showEditProfileDialog = true },
                        onSelectLanguage = onSelectLanguage,
                        onToggleTheme = onToggleTheme,
                        onToggleBiometric = onToggleBiometric,
                        onToggleLowData = nurseryVm::setLowDataMode,
                        onUpdateNotif = nurseryVm::updateNotificationPrefs,
                        onChangePassword = nurseryVm::sendPasswordReset,
                        onOpenTool = ::openTool,
                        profileBusy = profileSaving,
                        uploadErrorMessage = uploadError,
                        documentNames = documentNames,
                        onRemoveDocument = nurseryVm::removeVerificationDocument,
                        onUploadDocument = nurseryVm::uploadVerificationDocument,
                        onUploadPhoto = nurseryVm::uploadNurseryPhoto,
                        onRemovePhoto = nurseryVm::removeNurseryPhoto,
                        onResolveFileUrl = nurseryVm::getFileSignedUrl,
                        customServerUrl = nurseryVm.getCustomServerUrl(),
                        onSaveServerUrl = nurseryVm::setCustomServerUrl,
                    onSignOut = onSignOut,
                )
            }
        }

        // Snackbar positioned above floating pill navbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
        )

        // Floating dark pill bottom navigation bar
        NurseryFloatingPillNavBar(
            currentTab = currentTab,
            marketBadgeCount = state.newOrdersCount + state.newPlantRequestsCount,
            onSelectTab = { tab ->
                if (tab == NurseryTab.MARKET && currentTab != NurseryTab.MARKET) {
                    marketNavCounter++
                }
                currentTab = tab
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )

        // Bottom-right icon-only RAG trigger with confetti sparkles on Home
        if (currentTab == NurseryTab.HOME) {
            RagConfettiFloatingIconButton(
                onClick = { showRagChatOnly = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 10.dp, bottom = 84.dp),
            )
        }

        // In-app "New order" banner when new incoming orders arrive while open
        AnimatedVisibility(
            visible = showNewOrderBanner,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp),
        ) {
            Surface(
                onClick = {
                    showNewOrderBanner = false
                    marketSegment = 1
                    ordersInitialStatus = "requested"
                    marketNavCounter++
                    currentTab = NurseryTab.MARKET
                },
                color = AccentGreen,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Notifications, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = "New incoming order / request — tap to review",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showNewOrderBanner = false }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Filled.Close, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    // Modal sheets
    if (showAddBatchSheet) {
        AddBatchSheet(
            sheds = state.sheds,
            onDismiss = { showAddBatchSheet = false },
            onAddSpace = {
                showAddBatchSheet = false
                showAddShedSheet = true
            },
            onSubmit = { crop, variety, sowingDate, seedQty, plantCount, stage, shedId, section ->
                nurseryVm.createBatch(
                    crop = crop,
                    variety = variety,
                    sowingDate = sowingDate,
                    seedQty = seedQty,
                    plantCount = plantCount,
                    stage = stage,
                    shedId = shedId,
                    section = section,
                    onDone = { showAddBatchSheet = false },
                )
            },
        )
    }

    if (showAddShedSheet) {
        var addShedError by remember { mutableStateOf<String?>(null) }
        AddShedSheet(
            saving = spaceSaving,
            serverError = addShedError,
            onClearServerError = { addShedError = null },
            onDismiss = { showAddShedSheet = false },
            onSubmit = { name, capacity, structureType, sections ->
                addShedError = null
                nurseryVm.createShed(
                    name = name,
                    capacity = capacity,
                    structureType = structureType,
                    sections = sections,
                    onError = { addShedError = it },
                    onDone = { showAddShedSheet = false },
                )
            },
        )
    }

    if (showAddSeedSheet) {
        AddSeedLotSheet(
            onDismiss = { showAddSeedSheet = false },
            onSubmit = { crop, variety, category, qty, unit, threshold ->
                nurseryVm.createSeedLot(
                    crop = crop,
                    variety = variety,
                    category = category,
                    quantity = qty,
                    unit = unit,
                    lowStockThreshold = threshold,
                    onDone = { showAddSeedSheet = false },
                )
            },
        )
    }

    if (showAlertsSheet) {
        NurseryNotificationsSheet(
            alerts = state.alerts,
            onDismiss = { showAlertsSheet = false },
            onMarkRead = nurseryVm::markAlertRead,
            onMarkAllRead = nurseryVm::markAllAlertsRead,
            onDeleteAlert = nurseryVm::deleteAlert,
            onClearAll = nurseryVm::clearAllAlerts,
        )
    }

    if (showSeedsSheet) {
        SeedsListSheet(
            seeds = state.seeds,
            onDismiss = { showSeedsSheet = false },
            onAddSeed = {
                showSeedsSheet = false
                showAddSeedSheet = true
            },
        )
    }

    if (showSchemesSheet) {
        NurserySchemesSheet(
            evaluation = schemeEvaluation,
            initialSchemeId = selectedSchemeId,
            onDismiss = {
                showSchemesSheet = false
                selectedSchemeId = null
            },
        )
    }

    if (showRagChatOnly) {
        RagChatOnlyScreenDialog(
            language = sessionState.language,
            isOnline = state.isOnline,
            onAskFull = nurseryVm::askAssistantFull,
            onDismiss = { showRagChatOnly = false },
        )
    }

    if (showAssistantSheet) {
        AssistantToolSheet(
            language = sessionState.language,
            isOnline = state.isOnline,
            onAskFull = nurseryVm::askAssistantFull,
            onPrepareAction = nurseryVm::prepareAssistantAction,
            onExecuteAction = nurseryVm::executePreparedAssistantAction,
            onSynthesizeSpeech = nurseryVm::synthesizeAssistantSpeech,
            onDismiss = { showAssistantSheet = false },
        )
    }

    activeBatchToolTitle?.let { toolTitle ->
        BatchToolsSheet(
            title = toolTitle,
            batches = state.batches,
            isOnline = state.isOnline,
            onFetchPassport = nurseryVm::fetchOrIssuePassport,
            onFetchPrediction = nurseryVm::fetchBatchPrediction,
            onDismiss = { activeBatchToolTitle = null },
        )
    }

    if (showIssuesSheet) {
        IssuesToolSheet(
            issues = state.issues,
            defaultOwner = state.ownerName,
            isOnline = state.isOnline,
            onCreateIssue = nurseryVm::createIssue,
            onResolveIssue = { issue -> nurseryVm.resolveIssue(issue.id, issue.title, issue.owner) },
            onDismiss = { showIssuesSheet = false },
        )
    }

    if (showWeatherSheet) {
        WeatherDetailSheet(
            weather = state.weather,
            latitude = state.latitude,
            longitude = state.longitude,
            onDismiss = { showWeatherSheet = false },
        )
    }

    if (showStockUpdateSheet) {
        StockUpdateSheet(
            batches = state.batches,
            isOnline = state.isOnline,
            onUpdateBatchStock = { batch, newPlantCount, note, done ->
                nurseryVm.saveBatchFull(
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
                    plantCount = newPlantCount,
                    trayCount = batch.trayCount,
                    plantsPerTray = batch.plantsPerTray,
                    stage = batch.growthStage,
                    shedId = batch.shedId,
                    section = batch.section,
                    status = batch.status,
                    seedLotId = batch.seedLotId,
                    photoFileIds = batch.photoFileIds,
                    notes = if (note.isBlank()) batch.notes else "${batch.notes}\nStock adjust: $note".trim(),
                    revision = batch.revision,
                    onConflict409 = { nurseryVm.refresh(silent = false) },
                    onDone = done,
                )
            },
            onDismiss = { showStockUpdateSheet = false },
        )
    }

    if (showPlantScanSheet) {
        PlantScanSheet(
            onRunScan = nurseryVm::runPlantScan,
            onDismiss = { showPlantScanSheet = false },
        )
    }

    if (showDemandForecastSheet) {
        DemandForecastSheet(
            onFetch = nurseryVm::fetchDemandForecast,
            onDismiss = { showDemandForecastSheet = false },
        )
    }

    if (showIrrigationSheet) {
        IrrigationPlannerSheet(
            state = state,
            showOptimizerFirst = irrigationOptimizerMode,
            onLoadLines = nurseryVm::loadIrrigationLines,
            onSaveLines = nurseryVm::saveIrrigationLines,
            onDismiss = { showIrrigationSheet = false },
        )
    }

    if (showManualOrdersSheet) {
        ManualOrdersSheet(
            batches = state.batches,
            isOnline = state.isOnline,
            onLoad = nurseryVm::loadManualOrders,
            onCreate = nurseryVm::createManualOrder,
            onFulfill = nurseryVm::fulfillManualOrder,
            onDismiss = { showManualOrdersSheet = false },
        )
    }

    if (showReportsSheet) {
        ReportsExportSheet(
            state = state,
            onDismiss = { showReportsSheet = false },
        )
    }

    if (showDigitalTwinSheet) {
        DigitalTwinFullScreenDialog(
            state = state,
            lowDataMode = profileSettings.lowDataMode,
            onLoadLayout = nurseryVm::loadNurseryLayout,
            onSaveLayout = nurseryVm::saveNurseryLayout,
            onSearchPlaces = nurseryVm::searchPlaces,
            onDismiss = { showDigitalTwinSheet = false },
        )
    }

    if (showSoilHubSheet) {
        NurserySoilHubSheet(
            sheds = state.sheds,
            initialTab = soilHubInitialTab,
            onLoadTests = nurseryVm::loadSoilTests,
            onSaveTest = nurseryVm::saveSoilTest,
            onExtractReport = nurseryVm::extractSoilReport,
            onDeleteTest = nurseryVm::deleteSoilTest,
            onRecommendCrops = nurseryVm::recommendHorticultureCrops,
            onCalculateFertigation = nurseryVm::calculateFertigation,
            onDownloadFertigationPdf = nurseryVm::downloadFertigationPdf,
            onDismiss = { showSoilHubSheet = false },
        )
    }

    if (showEditProfileDialog) {
        val seed = fullProfile ?: FullNurseryProfile(
            email = sessionState.email.orEmpty(),
            nurseryName = state.nurseryName,
            ownerName = state.ownerName,
            phoneNumber = sessionState.profile?.phoneNumber.orEmpty(),
            verified = state.verified,
            verificationStatus = state.verificationStatus,
            latitude = state.latitude,
            longitude = state.longitude,
        )
        EditNurseryDetailsDialog(
            initial = seed,
            saving = profileSaving,
            isOnline = state.isOnline,
            lowDataMode = profileSettings.lowDataMode,
            onSearchPlaces = nurseryVm::searchPlaces,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                nurseryVm.saveFullProfile(updated) {
                    showEditProfileDialog = false
                }
            },
        )
    }

    activeToolPreview?.let { toolName ->
        AlertDialog(
            onDismissRequest = { activeToolPreview = null },
            title = { Text(toolName) },
            text = {
                Text(
                    text = "This native module connects to your KrishiNest FastAPI backend and AI pipeline. " +
                        "You can use it on the KrishiNest web app right now while the in-app screen is being finalized.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { activeToolPreview = null }) {
                    Text("Got it")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBatchSheet(
    sheds: List<NurseryShed>,
    onDismiss: () -> Unit,
    onAddSpace: () -> Unit,
    onSubmit: (
        crop: String,
        variety: String,
        sowingDate: String,
        seedQty: Int,
        plantCount: Int,
        stage: String,
        shedId: String,
        section: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var sowingDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var seedQty by remember { mutableStateOf("500") }
    var plantCount by remember { mutableStateOf("450") }
    var stage by remember { mutableStateOf("sown") }
    var selectedShedId by remember { mutableStateOf(sheds.firstOrNull()?.id.orEmpty()) }
    var section by remember { mutableStateOf(sheds.firstOrNull()?.sections?.firstOrNull().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedShed = sheds.find { it.id == selectedShedId }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Create New Batch",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            AppTextField(value = crop, onValueChange = { crop = it; error = null }, label = "Crop (e.g., Tomato)")
            AppTextField(value = variety, onValueChange = { variety = it; error = null }, label = "Variety (required, e.g., Arka Rakshak)")
            AppTextField(value = sowingDate, onValueChange = { sowingDate = it }, label = "Sowing date (YYYY-MM-DD)")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = seedQty,
                    onValueChange = { seedQty = it.filter(Char::isDigit) },
                    label = "Seed qty",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = plantCount,
                    onValueChange = { plantCount = it.filter(Char::isDigit) },
                    label = "Plant count",
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Growth stage", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("sown" to "Sown", "germination" to "Germination", "seedling" to "Seedling", "ready" to "Ready")
                    .forEach { (key, label) ->
                        FilterChip(
                            selected = stage == key,
                            onClick = { stage = key },
                            label = { Text(label) },
                        )
                    }
            }

            if (sheds.isEmpty()) {
                Text(
                    text = "Add a growing space first so batches can be stored in the backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                SecondaryOutlinedButton(text = "+ Add growing space", onClick = onAddSpace)
            } else {
                Text("Growing space", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sheds.forEach { shed ->
                        FilterChip(
                            selected = selectedShedId == shed.id,
                            onClick = {
                                selectedShedId = shed.id
                                section = shed.sections.firstOrNull().orEmpty()
                            },
                            label = { Text(shed.name) },
                        )
                    }
                }
                if (selectedShed != null && selectedShed.sections.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectedShed.sections.forEach { sec ->
                            FilterChip(
                                selected = section == sec,
                                onClick = { section = sec },
                                label = { Text(sec) },
                            )
                        }
                    }
                }
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            PrimaryButton(
                text = "Create batch",
                onClick = {
                    val trimmedCrop = crop.trim()
                    val trimmedVariety = variety.trim()
                    val seeds = seedQty.toIntOrNull() ?: 0
                    val plants = plantCount.toIntOrNull() ?: 0
                    if (trimmedCrop.isBlank() || trimmedVariety.isBlank()) {
                        error = "Please enter both crop and variety."
                        return@PrimaryButton
                    }
                    if (selectedShedId.isBlank() || section.isBlank()) {
                        error = "Please add/select a growing space and section first."
                        return@PrimaryButton
                    }
                    if (seeds <= 0) {
                        error = "Seed quantity must be greater than zero."
                        return@PrimaryButton
                    }
                    if (plants > seeds) {
                        error = "Plant count cannot exceed seeds sown."
                        return@PrimaryButton
                    }
                    onSubmit(
                        trimmedCrop,
                        trimmedVariety,
                        sowingDate.trim().ifBlank { LocalDate.now().toString() },
                        seeds,
                        plants,
                        stage,
                        selectedShedId,
                        section,
                    )
                },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSeedLotSheet(
    onDismiss: () -> Unit,
    onSubmit: (
        crop: String,
        variety: String,
        category: String,
        qty: Double,
        unit: String,
        lowStockThreshold: Double?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("vegetable") }
    var quantity by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("seeds") }
    var threshold by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Add Seed Lot",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            AppTextField(value = crop, onValueChange = { crop = it; error = null }, label = "Crop (e.g., Chilli)")
            AppTextField(value = variety, onValueChange = { variety = it; error = null }, label = "Variety (required, e.g., Guntur Teja)")

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NurseryBackendService.ALLOWED_SEED_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.replaceFirstChar(Char::uppercase)) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = "Quantity",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = threshold,
                    onValueChange = { threshold = it },
                    label = "Low-stock alert",
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("seeds", "kg").forEach { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u) },
                    )
                }
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            PrimaryButton(
                text = "Save seed lot",
                onClick = {
                    val trimmedCrop = crop.trim()
                    val trimmedVariety = variety.trim()
                    val qtyVal = quantity.toDoubleOrNull()
                    if (trimmedCrop.isBlank() || trimmedVariety.isBlank()) {
                        error = "Please enter both crop and variety."
                        return@PrimaryButton
                    }
                    if (qtyVal == null || qtyVal <= 0.0) {
                        error = "Please enter a valid quantity."
                        return@PrimaryButton
                    }
                    onSubmit(
                        trimmedCrop,
                        trimmedVariety,
                        category,
                        qtyVal,
                        unit,
                        threshold.toDoubleOrNull(),
                    )
                },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeedsListSheet(
    seeds: List<SeedLot>,
    onDismiss: () -> Unit,
    onAddSeed: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = remember { LocalDate.now() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = colors.primary)
                    Text(
                        text = "Seed Inventory",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                TextButton(onClick = onAddSeed) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Add lot")
                }
            }

            if (seeds.isEmpty()) {
                Text(
                    text = "No seed lots tracked yet. Add your first seed lot to get low-stock alerts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                ) {
                    items(seeds, key = { it.id }) { lot ->
                        val expired = lot.expiryDate?.let {
                            runCatching { LocalDate.parse(it).isBefore(today) }.getOrDefault(false)
                        } == true
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${lot.crop}${if (lot.variety.isNotBlank()) " · ${lot.variety}" else ""}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = "${lot.quantity} ${lot.unit}" +
                                        lot.expiryDate?.let { " · Exp $it" }.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            if (expired || lot.isLowStock) {
                                Surface(
                                    color = if (expired) colors.errorContainer else Sun.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = if (expired) colors.error else Sun,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (expired) "Expired" else "Low stock",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (expired) colors.error else colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddShedSheet(
    saving: Boolean,
    serverError: String?,
    onClearServerError: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (name: String, capacity: Int, structureType: String, sections: List<String>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("5000") }
    var structureType by remember { mutableStateOf("polyhouse") }
    var sectionsText by remember { mutableStateOf("Section A, Section B") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Add Growing Space",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            AppTextField(value = name, onValueChange = { name = it; error = null; onClearServerError() }, label = "Name (e.g., Polyhouse 1)")
            AppTextField(
                value = capacity,
                onValueChange = { capacity = it.filter(Char::isDigit); error = null; onClearServerError() },
                label = "Capacity (plants)",
                keyboardType = KeyboardType.Number,
            )
            Text("Structure type", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("polyhouse" to "Polyhouse", "shade_net" to "Shade net", "shed" to "Shed").forEach { (key, label) ->
                    FilterChip(
                        selected = structureType == key,
                        onClick = { structureType = key; error = null; onClearServerError() },
                        label = { Text(label) },
                    )
                }
            }
            AppTextField(
                value = sectionsText,
                onValueChange = { sectionsText = it; error = null; onClearServerError() },
                label = "Sections (comma-separated)",
                imeAction = ImeAction.Done,
            )
            val displayError = error ?: serverError
            displayError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            PrimaryButton(
                text = if (saving) "Saving…" else "Save growing space",
                loading = saving,
                enabled = !saving,
                onClick = {
                    val trimmedName = name.trim()
                    val cap = capacity.toIntOrNull() ?: 0
                    val sections = sectionsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    if (trimmedName.isBlank()) {
                        error = "Please enter a space name."
                        return@PrimaryButton
                    }
                    if (cap <= 0) {
                        error = "Capacity must be greater than zero."
                        return@PrimaryButton
                    }
                    if (sections.isEmpty()) {
                        error = "Add at least one section name."
                        return@PrimaryButton
                    }
                    if (sections.distinctBy { it.lowercase() }.size != sections.size) {
                        error = "Section names must be unique."
                        return@PrimaryButton
                    }
                    onSubmit(trimmedName, cap, structureType, sections)
                },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
