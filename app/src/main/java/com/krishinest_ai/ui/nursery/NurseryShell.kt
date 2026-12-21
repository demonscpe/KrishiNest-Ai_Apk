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
import androidx.compose.ui.platform.LocalContext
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
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.SecondaryOutlinedButton
import com.krishinest_ai.ui.home.UnsupportedRoleScreen
import com.krishinest_ai.ui.nursery.home.NurseryHomeScreen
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
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(NurseryTab.HOME) }
    var ordersInitialTab by rememberSaveable { mutableIntStateOf(0) }

    var showAddBatchSheet by remember { mutableStateOf(false) }
    var showAddSeedSheet by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showSeedsSheet by remember { mutableStateOf(false) }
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

    // Initial load + 60-second foreground polling (matches web notification polling)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            nurseryVm.refresh(silent = false)
            while (true) {
                delay(60_000L)
                nurseryVm.refresh(silent = true)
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
        when (toolName) {
            "Seeds" -> showSeedsSheet = true
            else -> activeToolPreview = toolName
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Optional login / registration success banner on Home
            AnimatedVisibility(visible = sessionState.successBannerKind != null && currentTab == NurseryTab.HOME) {
                Surface(
                    color = AccentGreen.copy(alpha = if (isDark) 0.24f else 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(
                                if (sessionState.successBannerKind == "register") {
                                    R.string.register_success
                                } else {
                                    R.string.login_success
                                },
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismissSuccessBanner, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.dismiss),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    NurseryTab.HOME -> NurseryHomeScreen(
                        state = state,
                        applyTopInset = sessionState.successBannerKind == null,
                        onRefresh = { nurseryVm.refresh(silent = false) },
                        onOpenAlerts = { showAlertsSheet = true },
                        onOpenBatches = { currentTab = NurseryTab.BATCHES },
                        onOpenOrders = { tabIdx ->
                            ordersInitialTab = tabIdx
                            currentTab = NurseryTab.ORDERS
                        },
                        onOpenProfile = { currentTab = NurseryTab.PROFILE },
                        onOpenSeeds = { showSeedsSheet = true },
                        onOpenAddBatch = { showAddBatchSheet = true },
                        onOpenAddSeed = { showAddSeedSheet = true },
                        onOpenTool = ::openTool,
                        onAcceptOrder = nurseryVm::acceptOrder,
                        onDeclineOrder = nurseryVm::declineOrder,
                    )

                    NurseryTab.BATCHES -> NurseryBatchesTab(
                        state = state,
                        onAddBatch = { showAddBatchSheet = true },
                        onOpenTool = ::openTool,
                    )

                    NurseryTab.ORDERS -> NurseryOrdersTab(
                        state = state,
                        initialTab = ordersInitialTab,
                        onAccept = nurseryVm::acceptOrder,
                        onDecline = nurseryVm::declineOrder,
                        onMarkReady = nurseryVm::markOrderReady,
                        onCompleteHandover = nurseryVm::completeHandover,
                    )

                    NurseryTab.LISTINGS -> NurseryListingsTab(
                        state = state,
                        onTogglePublish = nurseryVm::toggleListing,
                    )

                    NurseryTab.PROFILE -> NurseryProfileTab(
                        state = state,
                        profile = sessionState.profile,
                        email = sessionState.email,
                        currentLanguage = sessionState.language,
                        isDark = isDark,
                        biometricEnabled = sessionState.biometricEnabled,
                        onSelectLanguage = onSelectLanguage,
                        onToggleTheme = onToggleTheme,
                        onToggleBiometric = onToggleBiometric,
                        onOpenTool = ::openTool,
                        onSignOut = onSignOut,
                    )
                }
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
            newOrdersCount = state.newOrdersCount,
            onSelectTab = { tab ->
                if (tab == NurseryTab.ORDERS && currentTab != NurseryTab.ORDERS) {
                    ordersInitialTab = 0
                }
                currentTab = tab
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }

    // Modal sheets
    if (showAddBatchSheet) {
        AddBatchSheet(
            sheds = state.sheds,
            onDismiss = { showAddBatchSheet = false },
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
        AlertsSheet(
            alerts = state.alerts,
            onDismiss = { showAlertsSheet = false },
            onMarkRead = nurseryVm::markAlertRead,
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
            AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety (optional)")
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

            if (sheds.isNotEmpty()) {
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
                    val seeds = seedQty.toIntOrNull() ?: 0
                    val plants = plantCount.toIntOrNull() ?: 0
                    if (trimmedCrop.isBlank()) {
                        error = "Please enter a crop name."
                        return@PrimaryButton
                    }
                    if (seeds <= 0) {
                        error = "Seed quantity must be greater than zero."
                        return@PrimaryButton
                    }
                    onSubmit(
                        trimmedCrop,
                        variety.trim(),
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
            AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety (optional)")

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("vegetable", "fruit", "ornamental", "medicinal", "forest", "plantation").forEach { cat ->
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
                    val qtyVal = quantity.toDoubleOrNull()
                    if (trimmedCrop.isBlank()) {
                        error = "Please enter a crop name."
                        return@PrimaryButton
                    }
                    if (qtyVal == null || qtyVal <= 0.0) {
                        error = "Please enter a valid quantity."
                        return@PrimaryButton
                    }
                    onSubmit(
                        trimmedCrop,
                        variety.trim(),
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
private fun AlertsSheet(
    alerts: List<AlertItem>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = colors.primary)
                Text(
                    text = "Alerts (${alerts.count { !it.read }} unread)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
            if (alerts.isEmpty()) {
                Text(
                    text = "You're all caught up — no alerts right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(alerts, key = { it.id }) { alert ->
                        Surface(
                            color = if (alert.read) colors.surface else colors.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !alert.read) { onMarkRead(alert.id) },
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = alert.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                    )
                                    if (!alert.read) {
                                        Box(Modifier.size(8.dp).background(AccentGreen, CircleShape))
                                    }
                                }
                                if (alert.body.isNotBlank()) {
                                    Text(
                                        text = alert.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
