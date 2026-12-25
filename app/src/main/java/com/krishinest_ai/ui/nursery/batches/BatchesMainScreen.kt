package com.krishinest_ai.ui.nursery.batches

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WbShade
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.AccentGreen
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

/**
 * Screen A: Batches main screen (Segments: Spaces | Batches)
 * Includes search bar, extra filter/sort sheet, expandable + FAB, bulk select on spaces,
 * offline chip, and error retry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchesMainScreen(
    state: NurseryHomeState,
    updatingBatchId: String? = null,
    actionError: String? = null,
    onDismissError: () -> Unit = {},
    onQuickStageAdvance: (batch: NurseryBatch, nextStage: String) -> Unit = { _, _ -> },
    onRefresh: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenSpaceDetail: (NurseryShed) -> Unit,
    onOpenSpaceEditor: (NurseryShed?) -> Unit,
    onOpenBatchDetail: (NurseryBatch) -> Unit,
    onOpenBatchEditor: (prefillShedId: String?) -> Unit,
    onOpenCsvImport: () -> Unit = {},
    onBulkDeleteSpaces: (targets: List<NurseryShed>, deleteBatches: Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    var segment by rememberSaveable { mutableIntStateOf(1) } // 0 = Spaces, 1 = Batches
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStage by rememberSaveable { mutableStateOf("all") }
    var filterShedId by rememberSaveable { mutableStateOf("all") }
    var filterSection by rememberSaveable { mutableStateOf("all") }
    var filterCrop by rememberSaveable { mutableStateOf("all") }
    var sortBy by rememberSaveable { mutableStateOf(BatchSort.READY_DATE) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }
    var selectedSpaceIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var bulkDeleteWithBatches by remember { mutableStateOf(false) }

    val realSheds = state.sheds.filter { !it.isSample }
    val realBatches = state.batches.filter { !it.isSample }
    val listedBatchIds = remember(state.listings) {
        state.listings.filter { it.published && it.plantCount > 0 }.map { it.batchId }.toSet()
    }

    val filteredSheds = remember(realSheds, searchQuery) {
        val term = searchQuery.trim().lowercase()
        if (term.isEmpty()) realSheds
        else realSheds.filter {
            it.name.lowercase().contains(term) ||
                it.structureType.lowercase().contains(term) ||
                it.sections.any { sec -> sec.lowercase().contains(term) }
        }
    }

    val filteredBatches = remember(realBatches, searchQuery, selectedStage, filterShedId, filterSection, filterCrop, sortBy) {
        val term = searchQuery.trim().lowercase()
        val list = realBatches.filter { b ->
            val st = b.status.trim().lowercase()
            val gr = b.growthStage.trim().lowercase()
            val stageMatch = when (selectedStage) {
                "all" -> st == "active"
                "closed" -> st == "closed"
                else -> st == "active" && gr == selectedStage
            }
            val shedMatch = filterShedId == "all" || b.shedId == filterShedId
            val secMatch = filterSection == "all" || b.section == filterSection
            val cropMatch = filterCrop == "all" || b.crop.equals(filterCrop, ignoreCase = true)
            val searchMatch = term.isEmpty() ||
                "${b.crop} ${b.variety} ${b.batchName} ${b.shedName} ${b.section}".lowercase().contains(term)
            stageMatch && shedMatch && secMatch && cropMatch && searchMatch
        }
        when (sortBy) {
            BatchSort.READY_DATE -> list.sortedBy { it.expectedReadyDate ?: "9999-12-31" }
            BatchSort.NEWEST -> list.sortedByDescending { it.sowingDate ?: "" }
            BatchSort.CROP_AZ -> list.sortedBy { it.crop.lowercase() }
            BatchSort.PLANT_COUNT -> list.sortedByDescending { it.plantCount }
        }
    }
    val activeBatchesOnly = remember(realBatches) { realBatches.filter { it.status.trim().lowercase() == "active" } }
    val readyBatchesCount = remember(activeBatchesOnly) { activeBatchesOnly.count { it.growthStage.trim().lowercase() == "ready" } }
    val activePlantsTotal = remember(activeBatchesOnly) { activeBatchesOnly.sumOf { it.plantCount } }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed Top Bar
            Surface(color = colors.background, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .heightIn(min = 56.dp)
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (selectedSpaceIds.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { selectedSpaceIds = emptySet() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
                                }
                                Text(
                                    text = "${selectedSpaceIds.size} selected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectedSpaceIds.size == 1) {
                                    val onlyShed = realSheds.find { it.id in selectedSpaceIds }
                                    if (onlyShed != null) {
                                        TextButton(
                                            onClick = {
                                                selectedSpaceIds = emptySet()
                                                onOpenSpaceEditor(onlyShed)
                                            },
                                        ) {
                                            Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                                            Text(" Edit")
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        bulkDeleteWithBatches = false
                                        showBulkDeleteDialog = true
                                    },
                                ) {
                                    Icon(Icons.Filled.Delete, null, tint = colors.error, modifier = Modifier.size(18.dp))
                                    Text(" Delete", color = colors.error)
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Batches",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onBackground,
                                )
                                if (!state.isOnline) {
                                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Filled.CloudOff, null, modifier = Modifier.size(12.dp), tint = colors.onSurfaceVariant)
                                            Text("Offline", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onOpenCsvImport) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = "Import CSV", tint = colors.onBackground)
                                }
                                IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }) {
                                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.onBackground)
                                }
                                IconButton(onClick = { showFilterSheet = true }) {
                                    Icon(Icons.Filled.FilterList, contentDescription = "Filters & Sort", tint = colors.onBackground)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenAlerts),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = colors.onBackground)
                                    if (state.unreadAlertsCount > 0) {
                                        Surface(
                                            color = colors.error,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = (-5).dp, y = 7.dp)
                                                .widthIn(min = 18.dp)
                                                .height(18.dp),
                                        ) {
                                            Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (state.unreadAlertsCount > 99) "99+" else state.unreadAlertsCount.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.onError,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearch) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            AppTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = if (segment == 0) "Search spaces or sections…" else "Search crop, variety, batch or space…",
                                leadingIcon = Icons.Filled.Search,
                                imeAction = ImeAction.Search,
                            )
                        }
                    }

                    if (state.queuedCount > 0) {
                        Surface(
                            color = AccentGreen.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${state.queuedCount} offline edit${if (state.queuedCount > 1) "s" else ""} queued — will sync automatically",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = segment) {
                        Tab(
                            selected = segment == 0,
                            onClick = { segment = 0; selectedSpaceIds = emptySet() },
                            text = { Text("Spaces (${realSheds.size})", fontWeight = if (segment == 0) FontWeight.Bold else FontWeight.Medium) },
                        )
                        Tab(
                            selected = segment == 1,
                            onClick = { segment = 1; selectedSpaceIds = emptySet() },
                            text = { Text("Batches (${activeBatchesOnly.size})", fontWeight = if (segment == 1) FontWeight.Bold else FontWeight.Medium) },
                        )
                    }
                    if (updatingBatchId != null) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    actionError?.let { err ->
                        Surface(color = colors.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
                                TextButton(onClick = onDismissError) { Text("Dismiss", color = colors.error) }
                            }
                        }
                    }
                }
            }

            // Content Area
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (state.isInitialLoading && realSheds.isEmpty() && realBatches.isEmpty()) {
                    CardListSkeletonLayout()
                } else if (segment == 0) {
                    val totalCap = realSheds.sumOf { it.capacity }.coerceAtLeast(1)
                    val totalOcc = realSheds.sumOf { it.occupied }
                    val fullPct = ((totalOcc.toFloat() / totalCap) * 100).toInt().coerceIn(0, 100)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.shedsError != null) {
                            item { ErrorRetryCard(state.shedsError, onRefresh) }
                        }
                        if (realSheds.isNotEmpty()) {
                            item {
                                Surface(
                                    color = colors.primaryContainer,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${realSheds.size} space${if (realSheds.size != 1) "s" else ""}  |  ${nf.format(totalOcc)} plants  |  $fullPct% full",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    )
                                }
                            }
                        }
                        if (filteredSheds.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(Icons.Filled.Yard, null, tint = colors.primary, modifier = Modifier.size(34.dp))
                                        Text(
                                            text = if (realSheds.isEmpty()) "Add your first growing space" else "No matching spaces found",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        )
                                        PrimaryButton(text = "+ Add space", onClick = { onOpenSpaceEditor(null) })
                                    }
                                }
                            }
                        } else {
                            items(filteredSheds, key = { it.id }) { shed ->
                                val activeInShed = realBatches.count { it.shedId == shed.id && it.status == "active" }
                                val isSelected = shed.id in selectedSpaceIds
                                SpaceListCard(
                                    shed = shed,
                                    activeBatchCount = activeInShed,
                                    selected = isSelected,
                                    onClick = {
                                        if (selectedSpaceIds.isNotEmpty()) {
                                            selectedSpaceIds = if (isSelected) selectedSpaceIds - shed.id else selectedSpaceIds + shed.id
                                        } else {
                                            onOpenSpaceDetail(shed)
                                        }
                                    },
                                    onLongClick = {
                                        selectedSpaceIds = if (isSelected) selectedSpaceIds - shed.id else selectedSpaceIds + shed.id
                                    },
                                    onEditClick = { onOpenSpaceEditor(shed) },
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "all" to "All",
                                "sown" to "Sown",
                                "germination" to "Germination",
                                "seedling" to "Seedling",
                                "ready" to "Ready",
                                "closed" to "Closed",
                            ).forEach { (key, label) ->
                                val cnt = when (key) {
                                    "all" -> activeBatchesOnly.size
                                    "closed" -> realBatches.count { it.status.trim().lowercase() == "closed" }
                                    else -> activeBatchesOnly.count { it.growthStage.trim().lowercase() == key }
                                }
                                FilterChip(
                                    selected = selectedStage == key,
                                    onClick = { selectedStage = key },
                                    label = { Text(if (cnt > 0) "$label ($cnt)" else label) },
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (activeBatchesOnly.isNotEmpty()) {
                                item {
                                    Surface(
                                        color = colors.primaryContainer,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "${activeBatchesOnly.size} active  |  ${nf.format(activePlantsTotal)} plants  |  $readyBatchesCount ready",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }
                            if (state.batchesError != null) {
                                item { ErrorRetryCard(state.batchesError, onRefresh) }
                            }
                            if (filteredBatches.isEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Filled.Grass, null, tint = colors.primary, modifier = Modifier.size(32.dp))
                                            Text(
                                                text = if (realBatches.isEmpty()) "No batches yet. Create your first batch" else "No matching batches",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            PrimaryButton(
                                                text = if (realSheds.isEmpty()) "+ Add space first" else "+ Create batch",
                                                onClick = {
                                                    if (realSheds.isEmpty()) onOpenSpaceEditor(null)
                                                    else onOpenBatchEditor(null)
                                                },
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(filteredBatches, key = { it.id }) { batch ->
                                    RichBatchCard(
                                        batch = batch,
                                        isListed = batch.id in listedBatchIds,
                                        updating = updatingBatchId == batch.id,
                                        isOnline = state.isOnline,
                                        onClick = { onOpenBatchDetail(batch) },
                                        onQuickAdvanceStage = { nextStage -> onQuickStageAdvance(batch, nextStage) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expandable Floating Action Button (+ Batch / + Space)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(visible = fabExpanded) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = colors.surface, shape = RoundedCornerShape(10.dp), shadowElevation = 4.dp) {
                            Text("Import CSV", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        SmallFloatingActionButton(
                            onClick = { fabExpanded = false; onOpenCsvImport() },
                            containerColor = colors.primaryContainer,
                            contentColor = colors.primary,
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = "Import CSV")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = colors.surface, shape = RoundedCornerShape(10.dp), shadowElevation = 4.dp) {
                            Text("+ Space", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        SmallFloatingActionButton(
                            onClick = { fabExpanded = false; onOpenSpaceEditor(null) },
                            containerColor = colors.primaryContainer,
                            contentColor = colors.primary,
                        ) {
                            Icon(Icons.Filled.Yard, contentDescription = "Add space")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = colors.surface, shape = RoundedCornerShape(10.dp), shadowElevation = 4.dp) {
                            Text("+ Batch", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        SmallFloatingActionButton(
                            onClick = { fabExpanded = false; onOpenBatchEditor(null) },
                            containerColor = colors.primaryContainer,
                            contentColor = colors.primary,
                        ) {
                            Icon(Icons.Filled.Grass, contentDescription = "Add batch")
                        }
                    }
                }
            }
            ExtendedFloatingActionButton(
                onClick = { fabExpanded = !fabExpanded },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ) {
                Icon(if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add, contentDescription = "Create")
                if (!fabExpanded) {
                    Spacer(Modifier.width(6.dp))
                    Text("New", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showFilterSheet) {
        val crops = remember(realBatches) { realBatches.map { it.crop }.distinct().sorted() }
        val sections = remember(realSheds, filterShedId) {
            if (filterShedId == "all") realSheds.flatMap { it.sections }.distinct()
            else realSheds.find { it.id == filterShedId }?.sections.orEmpty()
        }
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Filter & Sort Batches", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    TextButton(
                        onClick = {
                            filterShedId = "all"; filterSection = "all"; filterCrop = "all"; sortBy = BatchSort.READY_DATE
                        },
                    ) { Text("Reset") }
                }
                Text("Sort by", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatchSort.entries.forEach { s ->
                        FilterChip(selected = sortBy == s, onClick = { sortBy = s }, label = { Text(s.label) })
                    }
                }
                if (realSheds.isNotEmpty()) {
                    Text("Growing space", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filterShedId == "all", onClick = { filterShedId = "all"; filterSection = "all" }, label = { Text("All") })
                        realSheds.forEach { shed ->
                            FilterChip(selected = filterShedId == shed.id, onClick = { filterShedId = shed.id; filterSection = "all" }, label = { Text(shed.name) })
                        }
                    }
                }
                if (sections.isNotEmpty()) {
                    Text("Section", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filterSection == "all", onClick = { filterSection = "all" }, label = { Text("All") })
                        sections.forEach { sec ->
                            FilterChip(selected = filterSection == sec, onClick = { filterSection = sec }, label = { Text(sec) })
                        }
                    }
                }
                if (crops.isNotEmpty()) {
                    Text("Crop", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = filterCrop == "all", onClick = { filterCrop = "all" }, label = { Text("All") })
                        crops.forEach { c ->
                            FilterChip(selected = filterCrop.equals(c, true), onClick = { filterCrop = c }, label = { Text(c) })
                        }
                    }
                }
                PrimaryButton(text = "Apply", onClick = { showFilterSheet = false })
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showBulkDeleteDialog) {
        val targets = realSheds.filter { it.id in selectedSpaceIds }
        val targetsWithBatches = targets.count { s -> realBatches.any { it.shedId == s.id } }
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            title = { Text("Delete ${targets.size} growing space${if (targets.size > 1) "s" else ""}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (targetsWithBatches == 0) {
                            "The selected growing spaces have no batches and will be permanently deleted."
                        } else {
                            "$targetsWithBatches of the selected spaces currently contain batches."
                        },
                    )
                    if (targetsWithBatches > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bulkDeleteWithBatches,
                                onCheckedChange = { bulkDeleteWithBatches = it },
                            )
                            Text(
                                text = "Also delete their batches (unless linked to open orders)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkDeleteDialog = false
                        selectedSpaceIds = emptySet()
                        onBulkDeleteSpaces(targets, bulkDeleteWithBatches)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpaceListCard(
    shed: NurseryShed,
    activeBatchCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    val frac = (shed.occupied.toFloat() / shed.capacity.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val pct = (frac * 100).toInt()
    val barColor = occupancyBarColor(pct)
    val (typeLabel, typeIcon) = when (shed.structureType.lowercase()) {
        "polyhouse" -> "Polyhouse" to Icons.Filled.Yard
        "shade_net" -> "Shade net" to Icons.Filled.WbShade
        else -> "Shed" to Icons.Filled.Warehouse
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) colors.primaryContainer else colors.surface),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SpaceStructurePreview(structureType = shed.structureType)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.CheckCircle else typeIcon,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        text = shed.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit space", modifier = Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(6.dp)),
                    color = barColor,
                    trackColor = colors.outlineVariant,
                )
                Text("$pct%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = barColor)
            }

            Text(
                text = "${nf.format(shed.occupied)} / ${nf.format(shed.capacity)} plants",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface,
            )
            if (shed.sections.isNotEmpty()) {
                Text(
                    text = "Sections: ${shed.sections.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "$activeBatchCount active batch${if (activeBatchCount != 1) "es" else ""}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
            )
        }
    }
}

@Composable
internal fun RichBatchCard(
    batch: NurseryBatch,
    isListed: Boolean,
    updating: Boolean = false,
    isOnline: Boolean = true,
    onClick: () -> Unit,
    onQuickAdvanceStage: ((String) -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    val style = stageStyleFor(batch.growthStage, batch.status)
    val isActive = batch.status.trim().lowercase() == "active"
    val nextStage = if (isActive) nextStageAfter(batch.growthStage) else null
    val (trays, _) = resolvedTrays(batch)
    val (progress, readyLabel) = batchTimelineProgress(batch.sowingDate, batch.expectedReadyDate)
    val barColor = when {
        !isActive -> colors.outline
        batch.growthStage.trim().lowercase() == "ready" -> colors.primary
        else -> style.badgeFg
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${batch.crop}${if (batch.variety.isNotBlank()) " - ${batch.variety}" else ""}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Surface(color = style.badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = style.badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            val metaParts = listOfNotNull(
                batch.batchName.takeIf { it.isNotBlank() },
                listOf(batch.shedName, batch.section).filter { it.isNotBlank() }.joinToString(" / ").takeIf { it.isNotBlank() },
            )
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString("  |  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = "${nf.format(batch.plantCount)} plants  |  $trays trays",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )

            // Progress line from sowing date to expected ready date
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = colors.outlineVariant,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sown ${formatShortDate(batch.sowingDate)}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(readyLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
                }
            }

            if (isListed || (onQuickAdvanceStage != null && nextStage != null)) {
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isListed) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(8.dp).background(AccentGreen, CircleShape))
                            Text("Listed", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.primary)
                        }
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    if (onQuickAdvanceStage != null && nextStage != null) {
                        Surface(
                            onClick = { if (!updating) onQuickAdvanceStage(nextStage) },
                            enabled = !updating,
                            shape = RoundedCornerShape(99.dp),
                            color = colors.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (updating) {
                                    CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 2.dp, color = colors.primary)
                                    Text("Updating…", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                } else {
                                    val nextLabel = if (isOnline) "Move → ${nextStage.replaceFirstChar(Char::uppercase)}" else "Queue → ${nextStage.replaceFirstChar(Char::uppercase)}"
                                    Text(
                                        text = nextLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorRetryCard(message: String, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.errorContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Retry", color = colors.error, fontWeight = FontWeight.Bold) }
        }
    }
}
