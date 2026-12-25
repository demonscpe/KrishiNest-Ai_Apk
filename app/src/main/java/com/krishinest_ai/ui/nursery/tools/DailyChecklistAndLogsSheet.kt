package com.krishinest_ai.ui.nursery.tools

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.local.KrishiNestSqliteDb
import com.krishinest_ai.notifications.NotificationChannels
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class BatchEconomicsSummary(
    val totalCost: Double,
    val costPerPlant: Double,
    val suggestedPricePerPlant: Double,
    val projectedRevenue: Double,
    val projectedProfit: Double,
)

/** Pure unit-testable per-batch cost & profit calculation (Section 5.6). */
fun computeBatchEconomics(
    plantCount: Int,
    seedCost: Double,
    mediaCost: Double,
    labourCost: Double,
    waterFertCost: Double,
    targetMarginPct: Double,
): BatchEconomicsSummary {
    val safePlants = plantCount.coerceAtLeast(1)
    val total = (seedCost.coerceAtLeast(0.0) + mediaCost.coerceAtLeast(0.0) + labourCost.coerceAtLeast(0.0) + waterFertCost.coerceAtLeast(0.0))
    val unitCost = total / safePlants
    val clampedMargin = targetMarginPct.coerceIn(0.0, 90.0)
    val suggestedPrice = if (clampedMargin >= 90.0) unitCost * 2.0 else unitCost / (1.0 - clampedMargin / 100.0)
    val revenue = suggestedPrice * safePlants
    return BatchEconomicsSummary(
        totalCost = total,
        costPerPlant = unitCost,
        suggestedPricePerPlant = suggestedPrice,
        projectedRevenue = revenue,
        projectedProfit = revenue - total,
    )
}

private data class DailyOpsTabSpec(
    val label: String,
    val icon: ImageVector,
)

private val DAILY_OPS_TABS = listOf(
    DailyOpsTabSpec("Checklist", Icons.Filled.Checklist),
    DailyOpsTabSpec("Spray Log", Icons.Filled.Science),
    DailyOpsTabSpec("Cost", Icons.Filled.Calculate),
    DailyOpsTabSpec("Journal", Icons.Filled.CameraAlt),
)

private val SPRAY_PRESETS = listOf(
    "WSF 19:19:19" to "2.5 g / L",
    "Calcium Nitrate" to "2.0 g / L",
    "Potassium Nitrate" to "2.0 g / L",
    "Trichoderma Bio" to "5.0 g / L",
    "Neem Oil 1500ppm" to "3.0 ml / L",
)

private fun formatShortDate(iso: String): String =
    runCatching {
        LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.forLanguageTag("en-IN")))
    }.getOrDefault(iso)

/**
 * Modular Nursery Operations Workbook (Sections 5.4, 5.5, 5.6, 5.7):
 * - Tab 0: Daily Checklist & Local Reminders
 * - Tab 1: Spray & Fertigation Log (linked to Fertigation PDF)
 * - Tab 2: Cost & Profit per Batch
 * - Tab 3: Batch Photo Journal (dated entries + side-by-side comparison)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyChecklistAndLogsSheet(
    initialTab: Int = 0,
    batches: List<NurseryBatch>,
    onOpenFertigationTool: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val db = remember(context) { KrishiNestSqliteDb.getInstance(context) }
    val today = remember { LocalDate.now().toString() }
    val todayFormatted = remember(today) { formatShortDate(today) }
    val realBatches = remember(batches) { batches.filter { !it.isSample } }

    var tab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Pinned Header & Segmented Tab Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            color = colors.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = DAILY_OPS_TABS[tab].icon,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Daily Operations & Ledger",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$todayFormatted · Works offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        color = colors.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = "Offline ready",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                // Clean Pill Segmented Tabs (single-line, zero wrapping/clipping)
                Surface(
                    color = colors.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DAILY_OPS_TABS.forEachIndexed { idx, spec ->
                            val selected = tab == idx
                            Surface(
                                color = if (selected) EmeraldPrimary else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { tab = idx },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = spec.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) Color.White else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Scrollable Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tab) {
                    0 -> DailyChecklistTab(
                        today = today,
                        todayFormatted = todayFormatted,
                        db = db,
                    )

                    1 -> SprayFertigationLogTab(
                        today = today,
                        batches = realBatches,
                        db = db,
                        onOpenFertigationTool = onOpenFertigationTool,
                    )

                    2 -> BatchCostLedgerTab(
                        batches = realBatches,
                        db = db,
                    )

                    3 -> BatchPhotoJournalTab(
                        today = today,
                        batches = realBatches,
                        db = db,
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun DailyChecklistTab(
    today: String,
    todayFormatted: String,
    db: KrishiNestSqliteDb,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var items by remember(today) { mutableStateOf(db.getOrInitChecklistForDate(today)) }
    val doneCount = items.count { it.completed }
    val totalCount = items.size.coerceAtLeast(1)
    val progress = doneCount.toFloat() / totalCount.toFloat()
    val pct = (progress * 100f).roundToInt()
    val allDone = doneCount == items.size && items.isNotEmpty()
    var reminderSentNote by remember { mutableStateOf<String?>(null) }

    // Hero Progress Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (allDone) "All tasks complete!" else "Daily Nursery Routine",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "$doneCount of ${items.size} completed · $todayFormatted",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = AccentGreen,
                trackColor = Color.White.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = {
                        val pending = items.count { !it.completed }
                        NotificationChannels.postDeepLinkNotification(
                            context = context,
                            channelId = NotificationChannels.CHANNEL_STOCK,
                            title = "Daily Nursery Checklist ($pending remaining)",
                            body = items.firstOrNull { !it.completed }?.label ?: "All tasks completed for today!",
                            deepLinkUri = null,
                        )
                        reminderSentNote = if (pending > 0) "Reminder sent for $pending pending task(s)." else "Reminder sent!"
                    },
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remind", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    }
                }
                Surface(
                    onClick = {
                        val nextState = !allDone
                        items.forEach { db.setChecklistCompleted(it.id, nextState) }
                        items = db.getOrInitChecklistForDate(today)
                        reminderSentNote = null
                    },
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (allDone) Icons.Filled.RestartAlt else Icons.Filled.DoneAll,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (allDone) "Reset day" else "Mark all done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }

    reminderSentNote?.let { note ->
        Surface(
            color = AccentGreen.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = note,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }

    Text(
        text = "Today's Tasks (${items.size})",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = colors.onBackground,
    )

    items.forEach { row ->
        val done = row.completed
        Card(
            onClick = {
                db.setChecklistCompleted(row.id, !done)
                items = db.getOrInitChecklistForDate(today)
            },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (done) colors.primaryContainer.copy(alpha = 0.45f) else colors.surface,
            ),
            border = BorderStroke(
                1.dp,
                if (done) AccentGreen.copy(alpha = 0.5f) else colors.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = if (done) AccentGreen else colors.surfaceVariant,
                    shape = CircleShape,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (done) "Completed" else "Pending",
                            tint = if (done) Color.White else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (done) FontWeight.Medium else FontWeight.SemiBold,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (done) colors.onSurfaceVariant else colors.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            color = if (done) AccentGreen.copy(alpha = 0.16f) else colors.surfaceVariant,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Schedule,
                                    null,
                                    tint = if (done) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = row.reminderTime,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (done) colors.primary else colors.onSurfaceVariant,
                                )
                            }
                        }
                        if (done) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SprayFertigationLogTab(
    today: String,
    batches: List<NurseryBatch>,
    db: KrishiNestSqliteDb,
    onOpenFertigationTool: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var logs by remember { mutableStateOf(db.listSprayLogs()) }
    var selectedBatchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id.orEmpty()) }
    var product by remember { mutableStateOf("WSF 19:19:19") }
    var dosage by remember { mutableStateOf("2.5 g / L") }
    var notes by remember { mutableStateOf("") }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    OutlinedButton(
        onClick = onOpenFertigationTool,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Filled.Science, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Open Tray Fertigation Calculator & PDF", fontWeight = FontWeight.SemiBold)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Log New Spray / Feed", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

            if (batches.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    batches.forEach { b ->
                        FilterChip(
                            selected = selectedBatchId == b.id,
                            onClick = { selectedBatchId = b.id },
                            label = { Text(b.crop, maxLines = 1) },
                        )
                    }
                }
            }

            // Quick 1-tap product presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SPRAY_PRESETS.forEach { (presetName, presetDose) ->
                    FilterChip(
                        selected = product.equals(presetName, ignoreCase = true),
                        onClick = { product = presetName; dosage = presetDose; savedMsg = null },
                        label = { Text(presetName, maxLines = 1) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = product,
                    onValueChange = { product = it; savedMsg = null },
                    label = "Product / Bio-agent",
                    modifier = Modifier.weight(1.1f),
                )
                AppTextField(
                    value = dosage,
                    onValueChange = { dosage = it; savedMsg = null },
                    label = "Dosage / Qty",
                    modifier = Modifier.weight(0.9f),
                )
            }
            AppTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional, e.g. evening spray on Beds A–B)",
            )

            Button(
                enabled = product.isNotBlank() && dosage.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                onClick = {
                    val b = batches.firstOrNull { it.id == selectedBatchId }
                    val label = b?.let { "${it.crop} (${it.batchName.ifBlank { it.id.take(6) }})" } ?: "All Spaces"
                    db.addSprayLog(
                        KrishiNestSqliteDb.SprayLogRow(
                            id = UUID.randomUUID().toString(),
                            dateIso = today,
                            batchId = selectedBatchId,
                            batchLabel = label,
                            product = product.trim(),
                            dosage = dosage.trim(),
                            notes = notes.trim(),
                        ),
                    )
                    notes = ""
                    savedMsg = "Logged ${product.trim()} for $label."
                    logs = db.listSprayLogs()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Save Spray / Fertigation Entry", fontWeight = FontWeight.Bold)
            }

            savedMsg?.let { msg ->
                Text(msg, style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Recent Applications", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        Text("${logs.size} logged", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }

    if (logs.isEmpty()) {
        Surface(
            color = colors.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "No spray or fertigation entries yet. Use a preset chip above to log your first application.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    } else {
        logs.take(15).forEach { entry ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = entry.product,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = colors.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = entry.dosage,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "${formatShortDate(entry.dateIso)} · ${entry.batchLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchCostLedgerTab(
    batches: List<NurseryBatch>,
    db: KrishiNestSqliteDb,
) {
    val colors = MaterialTheme.colorScheme
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()) }
    val existing = remember(selectedBatch?.id) { selectedBatch?.id?.let(db::getBatchCost) }
    var seedCost by remember(existing) { mutableStateOf((existing?.seedCost ?: 650.0).let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }) }
    var mediaCost by remember(existing) { mutableStateOf((existing?.mediaCost ?: 450.0).let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }) }
    var labourCost by remember(existing) { mutableStateOf((existing?.labourCost ?: 500.0).let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }) }
    var waterCost by remember(existing) { mutableStateOf((existing?.waterFertCost ?: 220.0).let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }) }
    var marginPct by remember(existing) { mutableStateOf((existing?.targetMarginPct ?: 35.0).let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }) }
    var savedToast by remember { mutableStateOf(false) }

    if (batches.isNotEmpty()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            batches.forEach { b ->
                FilterChip(
                    selected = selectedBatch?.id == b.id,
                    onClick = { selectedBatch = b; savedToast = false },
                    label = { Text("${b.crop} (${b.plantCount})", maxLines = 1) },
                )
            }
        }
    } else {
        Surface(
            color = Sun.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Preview mode for 1,000 plants. Create a batch to save its cost sheet.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface,
                modifier = Modifier.padding(12.dp),
            )
        }
    }

    val plantCount = selectedBatch?.plantCount ?: 1000
    val seedVal = seedCost.toDoubleOrNull() ?: 0.0
    val mediaVal = mediaCost.toDoubleOrNull() ?: 0.0
    val labourVal = labourCost.toDoubleOrNull() ?: 0.0
    val waterVal = waterCost.toDoubleOrNull() ?: 0.0
    val marginVal = marginPct.toDoubleOrNull() ?: 35.0

    val econ = computeBatchEconomics(
        plantCount = plantCount,
        seedCost = seedVal,
        mediaCost = mediaVal,
        labourCost = labourVal,
        waterFertCost = waterVal,
        targetMarginPct = marginVal,
    )

    // Highlighted Suggested Selling Price Hero Card
    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Suggested Selling Price ($plantCount plants)",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f),
            )
            Text(
                text = "₹${"%.2f".format(econ.suggestedPricePerPlant)} / plant",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
            )
            Text(
                text = "Target margin ${marginVal.roundToInt()}% · Break-even ₹${"%.2f".format(econ.costPerPlant)} / plant",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }

    // 2x2 Economics KPI Grid
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        LedgerMetricCard("Total Cost", "₹${econ.totalCost.roundToInt()}", "All inputs", modifier = Modifier.weight(1f))
        LedgerMetricCard("Unit Cost", "₹${"%.2f".format(econ.costPerPlant)}", "Per seedling", modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        LedgerMetricCard("Est. Revenue", "₹${econ.projectedRevenue.roundToInt()}", "$plantCount plants", modifier = Modifier.weight(1f))
        LedgerMetricCard("Est. Profit", "₹${econ.projectedProfit.roundToInt()}", "Net margin", accent = true, modifier = Modifier.weight(1f))
    }

    // Cost Breakdown Card
    val denom = econ.totalCost.coerceAtLeast(1.0)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Input Costs & Target Margin", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(value = seedCost, onValueChange = { seedCost = it; savedToast = false }, label = "Seed cost (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                AppTextField(value = mediaCost, onValueChange = { mediaCost = it; savedToast = false }, label = "Media/Trays (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(value = labourCost, onValueChange = { labourCost = it; savedToast = false }, label = "Labour (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                AppTextField(value = waterCost, onValueChange = { waterCost = it; savedToast = false }, label = "Water & Fert (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
            }
            AppTextField(value = marginPct, onValueChange = { marginPct = it; savedToast = false }, label = "Target profit margin (%)", keyboardType = KeyboardType.Decimal)

            // Quick Cost Share Summary
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = "Share: Seed ${((seedVal / denom) * 100).roundToInt()}% · Media ${((mediaVal / denom) * 100).roundToInt()}% · Labour ${((labourVal / denom) * 100).roundToInt()}% · Water/Fert ${((waterVal / denom) * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )

            Button(
                enabled = selectedBatch != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                onClick = {
                    val b = selectedBatch ?: return@Button
                    db.saveBatchCost(
                        KrishiNestSqliteDb.BatchCostRow(
                            batchId = b.id,
                            seedCost = seedVal,
                            mediaCost = mediaVal,
                            labourCost = labourVal,
                            waterFertCost = waterVal,
                            targetMarginPct = marginVal,
                        ),
                    )
                    savedToast = true
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                if (savedToast) {
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Saved to Batch Ledger", fontWeight = FontWeight.Bold)
                } else {
                    Text("Save Batch Cost Sheet", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LedgerMetricCard(
    label: String,
    value: String,
    hint: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (accent) colors.primaryContainer.copy(alpha = 0.7f) else colors.surface,
        ),
        border = BorderStroke(
            1.dp,
            if (accent) EmeraldPrimary.copy(alpha = 0.35f) else colors.outlineVariant,
        ),
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (accent) EmeraldPrimary else colors.onSurface,
            )
            Text(hint, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun BatchPhotoJournalTab(
    today: String,
    batches: List<NurseryBatch>,
    db: KrishiNestSqliteDb,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var batchId by remember(batches) { mutableStateOf(batches.firstOrNull()?.id.orEmpty()) }
    var entries by remember(batchId) { mutableStateOf(if (batchId.isNotBlank()) db.listPhotoJournal(batchId) else emptyList()) }
    var caption by remember { mutableStateOf("") }

    fun recordJournalUri(uri: Uri?) {
        if (uri == null || batchId.isBlank()) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val stage = batches.firstOrNull { it.id == batchId }?.growthStage ?: "seedling"
        db.addPhotoJournal(
            KrishiNestSqliteDb.PhotoJournalRow(
                id = UUID.randomUUID().toString(),
                batchId = batchId,
                dateIso = today,
                stage = stage,
                caption = caption.trim().ifBlank { "Growth checkpoint ($stage)" },
                imageUri = uri.toString(),
            ),
        )
        caption = ""
        entries = db.listPhotoJournal(batchId)
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { recordJournalUri(it) }
    val contentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { recordJournalUri(it) }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { recordJournalUri(it) }
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp == null || batchId.isBlank()) return@rememberLauncherForActivityResult
        val outFile = File(context.filesDir, "journal_${System.currentTimeMillis()}.jpg")
        val saved = runCatching {
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
        }.isSuccess
        if (saved) {
            recordJournalUri(Uri.fromFile(outFile))
        }
    }

    if (batches.isEmpty()) {
        Surface(
            color = colors.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Create a batch first to record dated growth photos and compare progress over time.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        batches.forEach { b ->
            FilterChip(
                selected = batchId == b.id,
                onClick = {
                    batchId = b.id
                    entries = db.listPhotoJournal(b.id)
                },
                label = { Text(b.crop, maxLines = 1) },
            )
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add Growth Checkpoint", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            AppTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Checkpoint note (e.g. Day 14 true-leaf emergence)",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    onClick = {
                        ImageDataUriHelper.launchResilientImagePicker(
                            visualMediaLauncher = visualPicker,
                            getContentLauncher = contentPicker,
                            openDocumentLauncher = docPicker,
                            cameraLauncher = cameraPicker,
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    shape = RoundedCornerShape(12.dp),
                    onClick = { runCatching { cameraPicker.launch(null) } },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (entries.size >= 2) {
        val newest = entries.first()
        val oldest = entries.last()
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer.copy(alpha = 0.7f)),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Side-by-Side Comparison", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalThumbnail(
                            uriString = oldest.imageUri,
                            modifier = Modifier.fillMaxWidth().height(104.dp),
                        )
                        Text("Start · ${formatShortDate(oldest.dateIso)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        Text("${oldest.stage.replaceFirstChar(Char::uppercase)}: ${oldest.caption}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalThumbnail(
                            uriString = newest.imageUri,
                            modifier = Modifier.fillMaxWidth().height(104.dp),
                        )
                        Text("Latest · ${formatShortDate(newest.dateIso)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                        Text("${newest.stage.replaceFirstChar(Char::uppercase)}: ${newest.caption}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (entries.isEmpty()) {
        Surface(
            color = colors.surfaceVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "No dated photos saved for this batch yet. Take a camera snapshot or pick from gallery above.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    } else {
        Text("Photo Timeline (${entries.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        entries.forEach { e ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    JournalThumbnail(
                        uriString = e.imageUri,
                        modifier = Modifier.size(68.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(formatShortDate(e.dateIso), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = e.stage.replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(e.caption, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalThumbnail(
    uriString: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uriString) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDataUriHelper.uriToScaledBitmap(context, Uri.parse(uriString), maxSidePx = 480)
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Batch journal photo",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(12.dp)),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant),
        ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
    }
}
