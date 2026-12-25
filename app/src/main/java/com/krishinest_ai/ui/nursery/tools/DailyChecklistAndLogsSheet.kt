package com.krishinest_ai.ui.nursery.tools

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.local.KrishiNestSqliteDb
import com.krishinest_ai.notifications.NotificationChannels
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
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
    val realBatches = remember(batches) { batches.filter { !it.isSample } }

    var tab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Daily Operations & Batch Ledger",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Checklist") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Spray Log") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Cost/Profit") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Journal") })
            }

            when (tab) {
                0 -> {
                    var items by remember { mutableStateOf(db.getOrInitChecklistForDate(today)) }
                    val doneCount = items.count { it.completed }
                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Today ($today): $doneCount / ${items.size} complete", fontWeight = FontWeight.Bold)
                                Text("Saved on this device — works 100% offline", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val pending = items.count { !it.completed }
                                    NotificationChannels.postDeepLinkNotification(
                                        context = context,
                                        channelId = NotificationChannels.CHANNEL_STOCK,
                                        title = "Daily Nursery Checklist ($pending remaining)",
                                        body = items.firstOrNull { !it.completed }?.label ?: "All tasks completed for today!",
                                        deepLinkUri = null,
                                    )
                                },
                            ) {
                                Icon(Icons.Filled.NotificationsActive, null, Modifier.size(16.dp))
                                Text(" Remind")
                            }
                        }
                    }
                    items.forEach { row ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = row.completed,
                                    onCheckedChange = { checked ->
                                        db.setChecklistCompleted(row.id, checked)
                                        items = db.getOrInitChecklistForDate(today)
                                    },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(row.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("Scheduled: ${row.reminderTime}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                if (row.completed) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    var logs by remember { mutableStateOf(db.listSprayLogs()) }
                    var selectedBatchId by remember(realBatches) { mutableStateOf(realBatches.firstOrNull()?.id.orEmpty()) }
                    var product by remember { mutableStateOf("WSF 19:19:19") }
                    var dosage by remember { mutableStateOf("2.5 g / L") }
                    var notes by remember { mutableStateOf("") }

                    OutlinedButton(onClick = onOpenFertigationTool, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Science, null, Modifier.size(18.dp))
                        Text("  Open Tray Fertigation Calculator & PDF")
                    }

                    if (realBatches.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            realBatches.take(4).forEach { b ->
                                FilterChip(
                                    selected = selectedBatchId == b.id,
                                    onClick = { selectedBatchId = b.id },
                                    label = { Text(b.crop) },
                                )
                            }
                        }
                    }
                    AppTextField(value = product, onValueChange = { product = it }, label = "Product / Fertilizer / Bio-agent")
                    AppTextField(value = dosage, onValueChange = { dosage = it }, label = "Quantity / Dosage (e.g. 2.5 g/L, 40 L)")
                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                    Button(
                        enabled = product.isNotBlank() && dosage.isNotBlank(),
                        onClick = {
                            val b = realBatches.firstOrNull { it.id == selectedBatchId }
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
                            logs = db.listSprayLogs()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Spray / Fertigation Entry") }

                    HorizontalDivider()
                    logs.take(12).forEach { l ->
                        Text("• ${l.dateIso} · ${l.batchLabel}: ${l.product} (${l.dosage}) ${l.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                2 -> {
                    var selectedBatch by remember(realBatches) { mutableStateOf(realBatches.firstOrNull()) }
                    val existing = remember(selectedBatch?.id) { selectedBatch?.id?.let(db::getBatchCost) }
                    var seedCost by remember(existing) { mutableStateOf((existing?.seedCost ?: 650.0).toString()) }
                    var mediaCost by remember(existing) { mutableStateOf((existing?.mediaCost ?: 450.0).toString()) }
                    var labourCost by remember(existing) { mutableStateOf((existing?.labourCost ?: 500.0).toString()) }
                    var waterCost by remember(existing) { mutableStateOf((existing?.waterFertCost ?: 220.0).toString()) }
                    var marginPct by remember(existing) { mutableStateOf((existing?.targetMarginPct ?: 35.0).toString()) }
                    var savedToast by remember { mutableStateOf(false) }

                    if (realBatches.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            realBatches.take(4).forEach { b ->
                                FilterChip(
                                    selected = selectedBatch?.id == b.id,
                                    onClick = { selectedBatch = b; savedToast = false },
                                    label = { Text("${b.crop} (${b.plantCount})") },
                                )
                            }
                        }
                    }

                    val plantCount = selectedBatch?.plantCount ?: 1000
                    val econ = computeBatchEconomics(
                        plantCount = plantCount,
                        seedCost = seedCost.toDoubleOrNull() ?: 0.0,
                        mediaCost = mediaCost.toDoubleOrNull() ?: 0.0,
                        labourCost = labourCost.toDoubleOrNull() ?: 0.0,
                        waterFertCost = waterCost.toDoubleOrNull() ?: 0.0,
                        targetMarginPct = marginPct.toDoubleOrNull() ?: 35.0,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = seedCost, onValueChange = { seedCost = it }, label = "Seed cost (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = mediaCost, onValueChange = { mediaCost = it }, label = "Media/Trays (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = labourCost, onValueChange = { labourCost = it }, label = "Labour (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = waterCost, onValueChange = { waterCost = it }, label = "Water & Fert (₹)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    AppTextField(value = marginPct, onValueChange = { marginPct = it }, label = "Target profit margin (%)", keyboardType = KeyboardType.Decimal)

                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Calculate, null, tint = EmeraldPrimary)
                                Text("Economics for $plantCount plants", fontWeight = FontWeight.Bold)
                            }
                            Text("Total batch cost: ₹${econ.totalCost.roundToInt()}  (₹${"%.2f".format(econ.costPerPlant)} / plant)")
                            Text(
                                text = "Suggested selling price: ₹${"%.2f".format(econ.suggestedPricePerPlant)} / plant",
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary,
                            )
                            Text("Projected profit: ₹${econ.projectedProfit.roundToInt()} on ₹${econ.projectedRevenue.roundToInt()} revenue", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        enabled = selectedBatch != null,
                        onClick = {
                            val b = selectedBatch ?: return@Button
                            db.saveBatchCost(
                                KrishiNestSqliteDb.BatchCostRow(
                                    batchId = b.id,
                                    seedCost = seedCost.toDoubleOrNull() ?: 0.0,
                                    mediaCost = mediaCost.toDoubleOrNull() ?: 0.0,
                                    labourCost = labourCost.toDoubleOrNull() ?: 0.0,
                                    waterFertCost = waterCost.toDoubleOrNull() ?: 0.0,
                                    targetMarginPct = marginPct.toDoubleOrNull() ?: 35.0,
                                ),
                            )
                            savedToast = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (savedToast) "Saved to Batch Ledger ✓" else "Save Batch Cost Sheet") }
                }

                3 -> {
                    val activeBatch = realBatches.firstOrNull()
                    var batchId by remember(realBatches) { mutableStateOf(activeBatch?.id.orEmpty()) }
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
                        val stage = realBatches.firstOrNull { it.id == batchId }?.growthStage ?: "seedling"
                        db.addPhotoJournal(
                            KrishiNestSqliteDb.PhotoJournalRow(
                                id = UUID.randomUUID().toString(),
                                batchId = batchId,
                                dateIso = today,
                                stage = stage,
                                caption = caption.ifBlank { "Growth checkpoint ($stage)" },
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

                    if (realBatches.isEmpty()) {
                        Text("Create a batch first to record dated growth photos.", color = colors.onSurfaceVariant)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            realBatches.take(4).forEach { b ->
                                FilterChip(
                                    selected = batchId == b.id,
                                    onClick = {
                                        batchId = b.id
                                        entries = db.listPhotoJournal(b.id)
                                    },
                                    label = { Text(b.crop) },
                                )
                            }
                        }
                        AppTextField(value = caption, onValueChange = { caption = it }, label = "Checkpoint note (e.g. Day 14 true-leaf emergence)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    ImageDataUriHelper.launchResilientImagePicker(
                                        visualMediaLauncher = visualPicker,
                                        getContentLauncher = contentPicker,
                                        openDocumentLauncher = docPicker,
                                        cameraLauncher = cameraPicker,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp))
                                Text("  Gallery")
                            }
                            OutlinedButton(
                                onClick = { runCatching { cameraPicker.launch(null) } },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                                Text("  Camera")
                            }
                        }

                        if (entries.size >= 2) {
                            val newest = entries.first()
                            val oldest = entries.last()
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Side-by-Side Date Comparison", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            JournalThumbnail(oldest.imageUri, width = 120.dp, height = 90.dp, modifier = Modifier.fillMaxWidth())
                                            Text("Start · ${oldest.dateIso}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                            Text("${oldest.stage}: ${oldest.caption}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            JournalThumbnail(newest.imageUri, width = 120.dp, height = 90.dp, modifier = Modifier.fillMaxWidth())
                                            Text("Latest · ${newest.dateIso}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                            Text("${newest.stage}: ${newest.caption}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        entries.forEach { e ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    JournalThumbnail(e.imageUri, width = 64.dp, height = 64.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text("${e.dateIso} · Stage: ${e.stage.uppercase()}", fontWeight = FontWeight.Bold)
                                        Text(e.caption, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                    }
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

@Composable
private fun JournalThumbnail(
    uriString: String,
    width: Dp,
    height: Dp,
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
            modifier = modifier
                .height(height)
                .then(if (modifier == Modifier) Modifier.size(width, height) else Modifier)
                .clip(RoundedCornerShape(10.dp)),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .height(height)
                .then(if (modifier == Modifier) Modifier.size(width, height) else Modifier)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceVariant),
        ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
