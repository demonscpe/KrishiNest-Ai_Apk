package com.krishinest_ai.ui.nursery.batches

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.BatchHistoryEntry
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.QualityAssessmentItem
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

/**
 * Screen D: Complete Batch Detail Screen (blocks [1] through [12] + sticky bottom bar)
 */
@Composable
fun BatchDetailScreen(
    batch: NurseryBatch,
    homeState: NurseryHomeState,
    defaultContact: String,
    busy: Boolean = false,
    actionError: String? = null,
    onClearError: () -> Unit = {},
    onBack: () -> Unit,
    onEditBatch: () -> Unit,
    onOpenTrays: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenQualityTool: () -> Unit,
    onScanTray: () -> Unit,
    onStageChange: (newStage: String, note: String) -> Unit,
    onCloseBatch: (reason: String) -> Unit,
    onReopenBatch: () -> Unit = {},
    onDeleteBatch: () -> Unit,
    onToggleListing: (published: Boolean) -> Unit,
    onCreateListing: (pricePerPlant: Double, pricePerTray: Double?, minPlants: Int, contact: String) -> Unit,
    onLoadHistory: suspend (String) -> ApiResult<List<BatchHistoryEntry>>,
    onLoadQuality: suspend (String) -> ApiResult<List<QualityAssessmentItem>>,
    onFetchPrediction: suspend (String) -> ApiResult<String>,
    onFetchOrIssuePassport: suspend (String, Boolean) -> ApiResult<NurseryBackendService.BatchPassportSummary>,
    onRevokePassport: suspend (String) -> ApiResult<Unit>,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    val scope = rememberCoroutineScope()

    val style = stageStyleFor(batch.growthStage, batch.status)
    val (trays, perTray) = resolvedTrays(batch)
    val germPct = if (batch.seedQuantity > 0) ((batch.germinatedCount * 100f) / batch.seedQuantity).toInt().coerceIn(0, 100) else 0
    val (timelineProg, readyText) = batchTimelineProgress(batch.sowingDate, batch.expectedReadyDate)
    val seedLot = remember(homeState.seeds, batch.seedLotId) { homeState.seeds.find { it.id == batch.seedLotId } }
    val listing: MyListing? = remember(homeState.listings, batch.id) { homeState.listings.find { it.batchId == batch.id } }
    val batchOrders = remember(homeState.allOrders, batch) {
        homeState.allOrders.filter { o ->
            val activeOrder = o.status.trim().lowercase() in setOf("requested", "confirmed", "ready")
            val matchesBatch = if (o.batchId.isNotBlank()) o.batchId == batch.id else o.crop.equals(batch.crop, true)
            activeOrder && matchesBatch
        }
    }

    var predictionText by remember { mutableStateOf<String?>(null) }
    var passport by remember { mutableStateOf<NurseryBackendService.BatchPassportSummary?>(null) }
    var history by remember { mutableStateOf<List<BatchHistoryEntry>>(emptyList()) }
    var qualityList by remember { mutableStateOf<List<QualityAssessmentItem>>(emptyList()) }
    var historyExpanded by remember { mutableStateOf(false) }

    var showStageSheet by remember { mutableStateOf(false) }
    var showCloseSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPassportSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showListingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(batch.id) {
        if (homeState.isOnline) {
            (onFetchPrediction(batch.id) as? ApiResult.Success)?.data?.let { predictionText = it }
            (onFetchOrIssuePassport(batch.id, false) as? ApiResult.Success)?.data?.let { passport = it }
            (onLoadHistory(batch.id) as? ApiResult.Success)?.data?.let { history = it }
            (onLoadQuality(batch.id) as? ApiResult.Success)?.data?.let { qualityList = it }
        }
    }

    val batchCode = batch.batchName.ifBlank { batch.id.take(6).uppercase() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Top Bar
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text(batchCode, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    IconButton(onClick = onEditBatch) { Icon(Icons.Filled.Edit, "Edit batch") }
                    if (batch.status.trim().lowercase() == "active") {
                        IconButton(onClick = { showCloseSheet = true }, enabled = !busy) { Icon(Icons.Filled.Archive, "Close batch") }
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, enabled = homeState.isOnline && !busy) {
                        Icon(Icons.Filled.Delete, "Delete batch", tint = colors.error)
                    }
                }
            }
        }

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        actionError?.let { err ->
            Surface(color = colors.errorContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(err, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearError) { Text("Dismiss", color = colors.error) }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // [1] HEADER CARD
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${batch.crop}${if (batch.variety.isNotBlank()) " - ${batch.variety}" else ""}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onPrimaryContainer,
                                )
                                Text("${batch.shedName} / ${batch.section}", style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer.copy(alpha = 0.85f))
                            }
                            Surface(color = style.badgeBg, shape = RoundedCornerShape(8.dp)) {
                                Text(style.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = style.badgeFg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            DetailMetric("Plants", nf.format(batch.plantCount))
                            DetailMetric("Trays", trays.toString())
                            DetailMetric("Germinated", "$germPct%")
                        }
                    }
                }
            }

            // [2] STAGE TRACKER
            item {
                val stages = listOf("sown" to "Sown", "germination" to "Germination", "seedling" to "Seedling", "ready" to "Ready")
                val currStage = batch.growthStage.trim().lowercase()
                val currStatus = batch.status.trim().lowercase()
                val currIdx = stages.indexOfFirst { it.first == currStage }.coerceAtLeast(0)
                val nextStage = nextStageAfter(currStage)
                DetailSectionCard("Growth stage") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        stages.forEachIndexed { idx, (_, lbl) ->
                            val reached = idx <= currIdx
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = if (reached) colors.primary else colors.outlineVariant,
                                    shape = CircleShape,
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (idx < currIdx) Icon(Icons.Filled.Check, null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                                        else Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = if (reached) colors.onPrimary else colors.onSurfaceVariant)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (idx == currIdx) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (currStatus == "active") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (nextStage != null) {
                                Button(
                                    onClick = { showStageSheet = true },
                                    enabled = !busy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    if (busy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Updating…", fontWeight = FontWeight.Bold)
                                    } else {
                                        Text("Move to ${nextStage.replaceFirstChar(Char::uppercase)}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showStageSheet = true },
                                    enabled = !busy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(if (busy) "Updating…" else "Change stage")
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onReopenBatch,
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(if (busy) "Reopening…" else "Reopen batch")
                        }
                    }
                }
            }

            // [3] DATES + FORECAST
            item {
                DetailSectionCard("Dates & ready forecast") {
                    Text("Sown: ${formatShortDate(batch.sowingDate)}  ·  Planted: ${formatShortDate(batch.plantingDate)}  ·  Ready: ${formatShortDate(batch.expectedReadyDate)}", style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress = { timelineProg }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                    Text(
                        text = predictionText ?: readyText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                    )
                }
            }

            // [4] SEED SOURCE
            item {
                DetailSectionCard("Seed source") {
                    if (seedLot != null) {
                        Text("${seedLot.crop} (${seedLot.variety}) · ${batch.seedQuantity} seeds sown", style = MaterialTheme.typography.bodyMedium)
                        Text("${seedLot.quantity} ${seedLot.unit} remaining", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    } else {
                        Text("${nf.format(batch.seedQuantity)} seeds sown (${nf.format(batch.germinatedCount)} germinated)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // [5] TRAYS CARD
            item {
                DetailSectionCard("Trays") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("$trays trays x $perTray plants", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onOpenTrays, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 44.dp)) {
                            Icon(Icons.Filled.GridView, null, modifier = Modifier.size(16.dp))
                            Text("  View trays & QR")
                        }
                    }
                }
            }

            // [6] PLANT PASSPORT CARD
            item {
                DetailSectionCard("Plant passport") {
                    if (passport == null) {
                        Text("Not issued yet. Generate a traceable QR passport for buyers.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        OutlinedButton(onClick = { showPassportSheet = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.QrCode2, null, modifier = Modifier.size(18.dp))
                            Text("  Issue passport")
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Grade: ${passport!!.grade}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Token: ${passport!!.token.take(14)}…", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            }
                            Surface(color = AccentGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text("Verified", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        OutlinedButton(onClick = { showPassportSheet = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Share / Rotate / Revoke")
                        }
                    }
                }
            }

            // [7] QUALITY CARD
            item {
                DetailSectionCard("Quality checks") {
                    val latest = qualityList.firstOrNull()
                    if (latest != null) {
                        Text("Last: ${latest.grade} (${latest.score.toInt()}%) · ${formatShortDate(latest.createdAt)}", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("No quality checks recorded for this batch yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onOpenQualityTool, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Text("  Quality & AI forecast")
                    }
                }
            }

            // [8] MARKETPLACE LISTING SHORTCUT
            item {
                DetailSectionCard("Marketplace") {
                    if (listing == null) {
                        Text("Not listed on the farmer marketplace yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Button(
                            onClick = { showListingDialog = true },
                            enabled = homeState.isOnline && batch.status == "active" && batch.plantCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Storefront, null, modifier = Modifier.size(18.dp))
                            Text("  Create listing")
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("₹${listing.pricePerPlant}/plant", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(if (listing.published) "Published on marketplace" else "Hidden draft", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            Switch(checked = listing.published, enabled = homeState.isOnline, onCheckedChange = onToggleListing)
                        }
                    }
                }
            }

            // [9] ORDERS ON THIS BATCH
            item {
                DetailSectionCard("Orders on this batch") {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenOrders).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${batchOrders.size} open related order${if (batchOrders.size != 1) "s" else ""}", style = MaterialTheme.typography.bodyMedium)
                        Text("Open Orders →", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                }
            }

            // [10] GROWTH HISTORY CHART
            item {
                DetailSectionCard("Growth curve (germinated vs plants)") {
                    GrowthMiniChart(
                        sown = batch.seedQuantity.coerceAtLeast(1),
                        germinated = batch.germinatedCount,
                        plants = batch.plantCount,
                    )
                }
            }

            // [11] NOTES + PHOTOS
            item {
                DetailSectionCard("Notes & photos") {
                    Text(batch.notes.ifBlank { "No notes recorded." }, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (batch.photoFileIds.isNotEmpty()) {
                        Text("${batch.photoFileIds.size} attached photo${if (batch.photoFileIds.size != 1) "s" else ""}", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                }
            }

            // [12] CHANGE HISTORY (collapsible + full sheet)
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { historyExpanded = !historyExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Change history (${history.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Icon(if (historyExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                        }
                        if (historyExpanded) {
                            Spacer(Modifier.height(8.dp))
                            if (history.isEmpty()) {
                                Text("Tap below to load full ledger.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            } else {
                                history.take(4).forEach { h ->
                                    Text("• ${h.summary} (${formatShortDate(h.changedAt)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                            TextButton(onClick = { showHistorySheet = true }) {
                                Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp))
                                Text("  View full audit log")
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom bar: [ Edit batch ]  [ Scan tray ]
        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onEditBatch, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                    Text("  Edit batch", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(onClick = onScanTray, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.QrCodeScanner, null, modifier = Modifier.size(18.dp))
                    Text("  Scan tray")
                }
            }
        }
    }

    if (showStageSheet) {
        StageChangeSheet(
            currentStage = batch.growthStage,
            onDismiss = { showStageSheet = false },
            onConfirm = { st, note ->
                showStageSheet = false
                onStageChange(st, note)
            },
        )
    }

    if (showCloseSheet) {
        CloseBatchSheet(
            hasOpenOrders = batchOrders.isNotEmpty(),
            onDismiss = { showCloseSheet = false },
            onConfirm = { reason ->
                showCloseSheet = false
                onCloseBatch(reason)
            },
        )
    }

    if (showPassportSheet) {
        PassportSheet(
            batch = batch,
            passport = passport,
            isOnline = homeState.isOnline,
            onIssueOrRotate = { onFetchOrIssuePassport(batch.id, true) },
            onRevoke = { onRevokePassport(batch.id) },
            onChanged = { passport = it },
            onDismiss = { showPassportSheet = false },
        )
    }

    if (showHistorySheet) {
        BatchHistorySheet(batchId = batch.id, onLoadHistory = onLoadHistory, onDismiss = { showHistorySheet = false })
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete batch $batchCode?") },
            text = { Text("This deletes the batch record permanently (blocked if orders exist).") },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false; onDeleteBatch() },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showListingDialog) {
        var priceText by remember { mutableStateOf("15") }
        var trayPriceText by remember { mutableStateOf("") }
        var minText by remember { mutableStateOf("10") }
        var contactText by remember { mutableStateOf(defaultContact) }
        AlertDialog(
            onDismissRequest = { showListingDialog = false },
            title = { Text("Publish ${batch.crop} listing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = priceText, onValueChange = { priceText = it }, label = "Price per plant (Rs)", keyboardType = KeyboardType.Decimal)
                    AppTextField(value = trayPriceText, onValueChange = { trayPriceText = it }, label = "Price per tray (optional)", keyboardType = KeyboardType.Decimal)
                    AppTextField(value = minText, onValueChange = { minText = it.filter(Char::isDigit) }, label = "Minimum plants", keyboardType = KeyboardType.Number)
                    AppTextField(value = contactText, onValueChange = { contactText = it }, label = "Contact phone", imeAction = ImeAction.Done)
                }
            },
            dismissButton = { TextButton(onClick = { showListingDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = {
                        val p = priceText.toDoubleOrNull() ?: return@TextButton
                        val tp = trayPriceText.toDoubleOrNull()
                        val min = minText.toIntOrNull() ?: 1
                        if (contactText.isBlank()) return@TextButton
                        showListingDialog = false
                        onCreateListing(p, tp, min, contactText)
                    },
                ) { Text("Publish", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun DetailMetric(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
    }
}

@Composable
private fun DetailSectionCard(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
            content()
        }
    }
}

@Composable
private fun GrowthMiniChart(sown: Int, germinated: Int, plants: Int) {
    val colors = MaterialTheme.colorScheme
    val maxVal = maxOf(sown, germinated, plants, 1).toFloat()
    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        val w = size.width
        val h = size.height
        val ySown = h - (sown / maxVal) * (h - 20f) - 10f
        val yGerm = h - (germinated / maxVal) * (h - 20f) - 10f
        val yPlants = h - (plants / maxVal) * (h - 20f) - 10f

        val path = Path().apply {
            moveTo(16f, ySown)
            lineTo(w * 0.5f, yGerm)
            lineTo(w - 16f, yPlants)
        }
        drawPath(path, color = Color(0xFF0A5030), style = Stroke(width = 6f, cap = StrokeCap.Round))
        listOf(Offset(16f, ySown), Offset(w * 0.5f, yGerm), Offset(w - 16f, yPlants)).forEach { pt ->
            drawCircle(color = AccentGreen, radius = 9f, center = pt)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Sown: $sown", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Text("Germ: $germinated", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Text("Current: $plants", style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Bold)
    }
}

/**
 * Screen E: 5-card Batch Editor (New & Edit) with inline validation, AI germination estimate,
 * 409 conflict Reload banner, offline queue support, and Discard changes confirmation.
 */
@Composable
fun BatchEditorScreen(
    existing: NurseryBatch?,
    prefillShedId: String?,
    sheds: List<NurseryShed>,
    seeds: List<SeedLot>,
    isOnline: Boolean,
    saving: Boolean = false,
    serverError: String? = null,
    onClearServerError: () -> Unit = {},
    hasConflict409: Boolean,
    onReloadLatest: () -> Unit,
    onEstimateGermination: suspend (crop: String, variety: String, seedLotId: String?, seedQty: Int, seasonal: String) -> ApiResult<String>,
    onBack: () -> Unit,
    onSave: (
        batchName: String,
        crop: String,
        variety: String,
        shedId: String,
        section: String,
        seedLotId: String?,
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        trayCount: Int?,
        plantsPerTray: Int?,
        sowingDate: String,
        plantingDate: String?,
        readyDate: String?,
        seasonal: String,
        stage: String,
        notes: String,
    ) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var crop by remember(existing) { mutableStateOf(existing?.crop.orEmpty()) }
    var variety by remember(existing) { mutableStateOf(existing?.variety.orEmpty()) }
    var batchName by remember(existing) { mutableStateOf(existing?.batchName.orEmpty()) }

    val initialShed = existing?.shedId?.takeIf { it.isNotBlank() } ?: prefillShedId ?: sheds.firstOrNull()?.id.orEmpty()
    var shedId by remember(existing) { mutableStateOf(initialShed) }
    val selectedShed = sheds.find { it.id == shedId }
    var section by remember(existing, selectedShed) {
        mutableStateOf(
            existing?.section?.takeIf { it in (selectedShed?.sections ?: emptyList()) }
                ?: selectedShed?.sections?.firstOrNull().orEmpty(),
        )
    }

    var seedLotId by remember(existing) { mutableStateOf(existing?.seedLotId.orEmpty()) }
    var seedQtyText by remember(existing) { mutableStateOf((existing?.seedQuantity ?: 500).toString()) }
    var germText by remember(existing) { mutableStateOf((existing?.germinatedCount ?: 450).toString()) }
    var plantText by remember(existing) { mutableStateOf((existing?.plantCount ?: 450).toString()) }
    var trayCountText by remember(existing) { mutableStateOf(existing?.trayCount?.toString().orEmpty()) }
    var perTrayText by remember(existing) { mutableStateOf(existing?.plantsPerTray?.toString().orEmpty()) }

    var sowingDate by remember(existing) { mutableStateOf(existing?.sowingDate ?: LocalDate.now().toString()) }
    var plantingDate by remember(existing) { mutableStateOf(existing?.plantingDate.orEmpty()) }
    var readyDate by remember(existing) { mutableStateOf(existing?.expectedReadyDate.orEmpty()) }
    var seasonal by remember(existing) { mutableStateOf(existing?.seasonalSuitability.orEmpty()) }
    var stage by remember(existing) { mutableStateOf(existing?.growthStage ?: "sown") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    var estimateBanner by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDiscard by remember { mutableStateOf(false) }

    val freeCapacity = selectedShed?.let { (it.capacity - it.occupied + (if (existing?.shedId == it.id && existing.status.trim().lowercase() == "active") existing.plantCount else 0)).coerceAtLeast(0) } ?: Int.MAX_VALUE
    val dirty = crop != (existing?.crop.orEmpty()) ||
        variety != (existing?.variety.orEmpty()) ||
        batchName != (existing?.batchName.orEmpty()) ||
        shedId != (existing?.shedId?.takeIf { it.isNotBlank() } ?: prefillShedId ?: sheds.firstOrNull()?.id.orEmpty()) ||
        section != (existing?.section?.takeIf { it in (selectedShed?.sections ?: emptyList()) } ?: selectedShed?.sections?.firstOrNull().orEmpty()) ||
        seedLotId != (existing?.seedLotId.orEmpty()) ||
        seedQtyText != (existing?.seedQuantity ?: 500).toString() ||
        germText != (existing?.germinatedCount ?: 450).toString() ||
        plantText != (existing?.plantCount ?: 450).toString() ||
        trayCountText != existing?.trayCount?.toString().orEmpty() ||
        perTrayText != existing?.plantsPerTray?.toString().orEmpty() ||
        sowingDate != (existing?.sowingDate ?: LocalDate.now().toString()) ||
        plantingDate != existing?.plantingDate.orEmpty() ||
        readyDate != existing?.expectedReadyDate.orEmpty() ||
        seasonal != existing?.seasonalSuitability.orEmpty() ||
        stage != (existing?.growthStage ?: "sown") ||
        notes != existing?.notes.orEmpty()

    fun tryBack() {
        if (saving) return
        if (dirty) showDiscard = true else onBack()
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = ::tryBack, enabled = !saving) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(if (existing == null) "Create Batch" else "Edit Batch", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
        if (saving) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (hasConflict409) {
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("This batch was changed on another device. Reload to continue.", style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = onReloadLatest) { Text("Reload", fontWeight = FontWeight.Bold, color = colors.error) }
                    }
                }
            }
            serverError?.let { srvErr ->
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(srvErr, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearServerError) { Text("Dismiss", color = colors.error) }
                    }
                }
            }

            // Card 1 - Crop
            EditorCard("1. Crop") {
                AppTextField(value = crop, onValueChange = { crop = it; error = null }, label = "Crop (e.g., Tomato)")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Tomato", "Chilli", "Brinjal", "Marigold", "Papaya").forEach { s ->
                        FilterChip(selected = crop.equals(s, true), onClick = { crop = s }, label = { Text(s) })
                    }
                }
                AppTextField(value = variety, onValueChange = { variety = it; error = null }, label = "Variety (required, e.g., Arka Rakshak)")
                AppTextField(value = batchName, onValueChange = { batchName = it }, label = "Batch name (optional, e.g., B-12)")
            }

            // Card 2 - Location
            EditorCard("2. Location") {
                if (sheds.isEmpty()) {
                    Text("No growing spaces available. Create a growing space first.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sheds.forEach { shed ->
                            FilterChip(
                                selected = shedId == shed.id,
                                onClick = { shedId = shed.id; section = shed.sections.firstOrNull().orEmpty() },
                                label = { Text(shed.name) },
                            )
                        }
                    }
                    if (selectedShed != null) {
                        Text("Free capacity: $freeCapacity plants", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedShed.sections.forEach { sec ->
                                FilterChip(selected = section == sec, onClick = { section = sec }, label = { Text(sec) })
                            }
                        }
                    }
                }
            }

            // Card 3 - Seed
            EditorCard("3. Seed & estimate") {
                if (seeds.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = seedLotId.isEmpty(), onClick = { seedLotId = "" }, label = { Text("No linked lot") })
                        seeds.forEach { lot ->
                            FilterChip(
                                selected = seedLotId == lot.id,
                                onClick = {
                                    seedLotId = lot.id
                                    if (crop.isBlank()) crop = lot.crop
                                    if (variety.isBlank()) variety = lot.variety
                                },
                                label = { Text("${lot.crop} (${lot.quantity.toInt()} ${lot.unit})") },
                            )
                        }
                    }
                }
                AppTextField(value = seedQtyText, onValueChange = { seedQtyText = it.filter(Char::isDigit) }, label = "Seed quantity", keyboardType = KeyboardType.Number)
                OutlinedButton(
                    enabled = isOnline && crop.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val qty = seedQtyText.toIntOrNull() ?: 100
                            when (val res = onEstimateGermination(crop, variety, seedLotId.ifBlank { null }, qty, seasonal)) {
                                is ApiResult.Success -> estimateBanner = res.data
                                is ApiResult.Error -> estimateBanner = res.message
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) { Text("Estimate expected germination") }
                estimateBanner?.let {
                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            // Card 4 - Counts
            EditorCard("4. Counts") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(value = germText, onValueChange = { germText = it.filter(Char::isDigit) }, label = "Germinated", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(value = plantText, onValueChange = { plantText = it.filter(Char::isDigit) }, label = "Plant count", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(value = trayCountText, onValueChange = { trayCountText = it.filter(Char::isDigit) }, label = "Tray count (opt)", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(value = perTrayText, onValueChange = { perTrayText = it.filter(Char::isDigit) }, label = "Plants / tray", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                val tc = trayCountText.toIntOrNull()
                val pt = perTrayText.toIntOrNull()
                if (tc != null && pt != null && tc > 0 && pt > 0) {
                    Text("$tc trays x $pt = ${tc * pt} tray capacity", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                }
            }

            // Card 5 - Dates, stage & notes
            EditorCard("5. Dates, stage & notes") {
                AppTextField(value = sowingDate, onValueChange = { sowingDate = it }, label = "Sowing date (YYYY-MM-DD)")
                AppTextField(value = plantingDate, onValueChange = { plantingDate = it }, label = "Planting date (optional)")
                AppTextField(value = readyDate, onValueChange = { readyDate = it }, label = "Expected ready date (optional)")
                Text("Season", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Kharif", "Rabi", "Zaid").forEach { s ->
                        FilterChip(selected = seasonal.equals(s, true), onClick = { seasonal = if (seasonal.equals(s, true)) "" else s }, label = { Text(s) })
                    }
                }
                Text("Growth stage", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("sown" to "Sown", "germination" to "Germination", "seedling" to "Seedling", "ready" to "Ready")
                        .forEach { (k, lbl) -> FilterChip(selected = stage == k, onClick = { stage = k }, label = { Text(lbl) }) }
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)", imeAction = ImeAction.Done)
            }

            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
        }

        // Sticky bottom Save button
        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        val sQty = seedQtyText.toIntOrNull() ?: 0
                        val gQty = germText.toIntOrNull() ?: 0
                        val pQty = plantText.toIntOrNull() ?: 0
                        val tc = trayCountText.toIntOrNull()?.takeIf { it > 0 }
                        val pt = perTrayText.toIntOrNull()?.takeIf { it > 0 }

                        if (crop.isBlank() || variety.isBlank()) {
                            error = "Crop and variety are required."
                            return@Button
                        }
                        if (shedId.isBlank() || section.isBlank()) {
                            error = "Choose a growing space and section."
                            return@Button
                        }
                        if (sQty <= 0) {
                            error = "Seed quantity must be greater than zero."
                            return@Button
                        }
                        if (gQty > sQty) {
                            error = "Germinated count cannot exceed seed quantity."
                            return@Button
                        }
                        if (pQty > gQty) {
                            error = "Plant count cannot exceed germinated count."
                            return@Button
                        }
                        if (pQty > freeCapacity) {
                            error = "Plant count exceeds free space ($freeCapacity left)."
                            return@Button
                        }
                        if ((tc == null) != (pt == null)) {
                            error = "Enter both tray count and plants per tray, or leave both blank."
                            return@Button
                        }
                        if (tc != null && pt != null && pQty > tc * pt) {
                            error = "Plant count cannot exceed total tray capacity (${tc * pt})."
                            return@Button
                        }
                        val parsedSow = runCatching { LocalDate.parse(sowingDate.trim()) }.getOrNull()
                        if (parsedSow == null) {
                            error = "Enter sowing date in YYYY-MM-DD format."
                            return@Button
                        }
                        if (plantingDate.isNotBlank() && runCatching { LocalDate.parse(plantingDate.trim()) }.isFailure) {
                            error = "Enter planting date in YYYY-MM-DD format."
                            return@Button
                        }
                        val parsedReady = if (readyDate.isNotBlank()) {
                            runCatching { LocalDate.parse(readyDate.trim()) }.getOrNull() ?: run {
                                error = "Enter ready date in YYYY-MM-DD format."
                                return@Button
                            }
                        } else null
                        if (parsedReady != null && parsedReady.isBefore(parsedSow)) {
                            error = "Ready date cannot be before sowing date."
                            return@Button
                        }
                        error = null
                        onSave(
                            batchName, crop, variety, shedId, section, seedLotId.ifBlank { null },
                            sQty, gQty, pQty, tc, pt, sowingDate.trim(),
                            plantingDate.trim().ifBlank { null }, readyDate.trim().ifBlank { null }, seasonal, stage, notes,
                        )
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Saving…", fontWeight = FontWeight.Bold)
                    } else {
                        Text(if (isOnline) "Save batch" else "Save offline (queued)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("Unsaved batch edits will be lost.") },
            dismissButton = { TextButton(onClick = { showDiscard = false }) { Text("Keep editing") } },
            confirmButton = { TextButton(onClick = { showDiscard = false; onBack() }) { Text("Discard") } },
        )
    }
}

@Composable
private fun EditorCard(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
            content()
        }
    }
}
