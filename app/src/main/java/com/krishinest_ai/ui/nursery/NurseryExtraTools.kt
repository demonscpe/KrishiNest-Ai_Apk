package com.krishinest_ai.ui.nursery

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.nursery.tools.ImageDataUriHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 1. Fast Stock Update Sheet: update plant count on any active batch with a reason.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockUpdateSheet(
    batches: List<NurseryBatch>,
    isOnline: Boolean,
    onUpdateBatchStock: (batch: NurseryBatch, newPlantCount: Int, note: String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val activeBatches = remember(batches) { batches.filter { !it.isSample && it.status == "active" } }

    var selectedId by remember(activeBatches) { mutableStateOf(activeBatches.firstOrNull()?.id.orEmpty()) }
    val selected = activeBatches.find { it.id == selectedId }
    var countText by remember(selectedId) { mutableStateOf(selected?.plantCount?.toString() ?: "0") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Quick Stock Update", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (activeBatches.isEmpty()) {
                Text("No active batches to update.", color = colors.onSurfaceVariant)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeBatches.forEach { b ->
                        FilterChip(
                            selected = b.id == selectedId,
                            onClick = { selectedId = b.id; countText = b.plantCount.toString(); error = null },
                            label = { Text("${b.crop} (${b.plantCount})") },
                        )
                    }
                }
                if (selected != null) {
                    val maxAllowed = maxOf(selected.germinatedCount, selected.seedQuantity).coerceAtLeast(selected.plantCount)
                    Text(
                        "Current: ${selected.plantCount} plants · Germinated: ${selected.germinatedCount} · Sown: ${selected.seedQuantity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    AppTextField(
                        value = countText,
                        onValueChange = { countText = it.filter(Char::isDigit); error = null },
                        label = "Updated plant count",
                        keyboardType = KeyboardType.Number,
                    )
                    AppTextField(value = reason, onValueChange = { reason = it; error = null }, label = "Reason (e.g., Walk-in sale, damage)")
                    error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                    PrimaryButton(
                        text = if (isOnline) "Save stock count" else "Queue offline stock update",
                        onClick = {
                            val newCount = countText.toIntOrNull()
                            if (newCount == null || newCount < 0 || newCount > maxAllowed) {
                                error = "Plant count must be between 0 and $maxAllowed."
                                return@PrimaryButton
                            }
                            onUpdateBatchStock(selected, newCount, reason.ifBlank { "Stock count adjusted" }, onDismiss)
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * 2. AI Plant Scan Sheet: calls POST /api/v1/plant-scan with plant/disease/pest vision analysis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantScanSheet(
    onRunScan: suspend (scanType: String, dataUri: String) -> ApiResult<NurseryBackendService.PlantScanSummary>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scanType by remember { mutableStateOf("plant") }
    var scanning by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<NurseryBackendService.PlantScanSummary?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun runScanWithDataUri(dataUri: String?) {
        if (dataUri == null) {
            error = "Unable to read selected plant photo."
            return
        }
        scope.launch {
            scanning = true
            error = null
            result = null
            when (val res = onRunScan(scanType, dataUri)) {
                is ApiResult.Success -> result = res.data
                is ApiResult.Error -> error = res.message
            }
            scanning = false
        }
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { runScanWithDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val contentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch { runScanWithDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch { runScanWithDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) scope.launch { runScanWithDataUri(ImageDataUriHelper.bitmapToCompressedJpegDataUri(bmp)) }
    }

    val modeDescription = when (scanType) {
        "disease" -> "Inspects leaves and stems for foliar spots, curl, blight, or damping-off signs."
        "pest" -> "Inspects foliage for thrips, mites, aphids, leaf miners, or chewing damage."
        else -> "Evaluates overall seedling vigour, chlorosis, canopy colour, and leaf health."
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.DocumentScanner, null, tint = colors.primary, modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Plant & Leaf Scan", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    Text("Cautious visual triage for seedling health, disease & pests", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Inspection Focus", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "plant" to "Plant Health",
                            "disease" to "Disease Triage",
                            "pest" to "Pest Check",
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = scanType == k,
                                onClick = { scanType = k },
                                label = { Text(lbl, maxLines = 1) },
                            )
                        }
                    }
                    Text(modeDescription, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Select or Capture Photo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Text(
                        text = "Take a clear close-up of affected leaves or seedlings in natural light.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val err = ImageDataUriHelper.launchResilientImagePicker(
                                    visualMediaLauncher = visualPicker,
                                    getContentLauncher = contentPicker,
                                    openDocumentLauncher = docPicker,
                                    cameraLauncher = cameraPicker,
                                )
                                if (err != null) error = err
                            },
                            enabled = !scanning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        ) {
                            if (scanning) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Text("  Scanning…")
                            } else {
                                Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp))
                                Text("  Gallery", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { cameraPicker.launch(null) }.onFailure {
                                    error = "Camera is unavailable on this device."
                                }
                            },
                            enabled = !scanning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        ) {
                            Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                            Text("  Camera", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            error?.let {
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            result?.let { r ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = when (scanType) {
                                    "disease" -> "Disease Triage Result"
                                    "pest" -> "Pest Inspection Result"
                                    else -> "Plant Health Result"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(r.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Text(r.assessment, style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                        if (r.observations.isNotEmpty()) {
                            Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Visible Observations", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    r.observations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                        if (r.nextSteps.isNotEmpty()) {
                            Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Suggested Field Checks", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    r.nextSteps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                        if (r.uncertainty.isNotBlank()) {
                            Text("Advisory note: ${r.uncertainty}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * 3. Demand Forecast Sheet: calls GET /api/v1/ml/demand-forecast
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemandForecastSheet(
    onFetchReport: (suspend () -> ApiResult<NurseryBackendService.DemandForecastReport>)? = null,
    onFetch: (suspend () -> ApiResult<List<NurseryBackendService.DemandForecastEntry>>)? = null,
    onSowCrop: ((crop: String, suggestedPlants: Int) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var loading by remember { mutableStateOf(true) }
    var rawReport by remember { mutableStateOf<NurseryBackendService.DemandForecastReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedSeason by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        loading = true
        when {
            onFetchReport != null -> {
                when (val res = onFetchReport()) {
                    is ApiResult.Success -> rawReport = res.data
                    is ApiResult.Error -> error = res.message
                }
            }
            onFetch != null -> {
                when (val res = onFetch()) {
                    is ApiResult.Success -> rawReport = NurseryBackendService.DemandForecastReport(entries = res.data)
                    is ApiResult.Error -> error = res.message
                }
            }
            else -> error = "Demand forecast service unavailable."
        }
        loading = false
    }

    val report = remember(rawReport, selectedSeason) {
        rawReport?.let { NurseryBackendService.applySeasonalDemandAdjustment(it, selectedSeason) }
    }
    val entries = report?.entries.orEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Horticulture Demand Forecast", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Kharif", "Rabi", "Zaid").forEach { s ->
                    FilterChip(selected = selectedSeason == s, onClick = { selectedSeason = s }, label = { Text(s) })
                }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (error != null) {
                Text(error.orEmpty(), color = colors.error)
            } else if (entries.isEmpty()) {
                Text("Record batches and orders to generate crop demand projections.", color = colors.onSurfaceVariant)
            } else if (report != null) {
                val totalDemand = entries.sumOf { it.forecastedDemand }
                val totalSupply = entries.sumOf { it.activeSupply }
                val totalTrays = entries.sumOf {
                    if (it.recommendedTrays98Cell > 0) it.recommendedTrays98Cell else ((it.gap.coerceAtLeast(0) + 97) / 98)
                }
                val confidenceText = when {
                    report.mapePct != null -> "MAPE ${"%.1f".format(report.mapePct)}%"
                    report.weeksOfHistory > 0 -> "${report.weeksOfHistory}w history"
                    else -> "Baseline + Regional"
                }

                // 2x2 Summary KPI grid
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DemandKpiBox("4-Wk Demand", "$totalDemand", "$selectedSeason window", Modifier.weight(1f))
                    DemandKpiBox("Active Stock", "$totalSupply", "Ready + growing", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DemandKpiBox("Trays to Sow", "$totalTrays", "98-cell pro-trays", Modifier.weight(1f))
                    DemandKpiBox("Confidence", confidenceText, report.modelVersion, Modifier.weight(1f))
                }

                // 4-Week Demand Horizon Band Card
                if (report.weeklyForecast.isNotEmpty()) {
                    val maxPeak = report.weeklyForecast.maxOf { it.upperBound }.coerceAtLeast(1)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.7f)),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("4-Week Demand Horizon ($selectedSeason)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            report.weeklyForecast.forEach { pt ->
                                val barFrac = (pt.expectedPlants.toFloat() / maxPeak.toFloat()).coerceIn(0.05f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${pt.week} (${pt.weekStart})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        Text("${pt.expectedPlants} plants (${pt.lowerBound}–${pt.upperBound})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(colors.outlineVariant.copy(alpha = 0.45f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFrac)
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(EmeraldPrimary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text("Crop Sowing Plan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                entries.forEach { e ->
                    val suggestedTrays = if (e.recommendedTrays98Cell > 0) e.recommendedTrays98Cell else ((e.gap.coerceAtLeast(0) + 97) / 98)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(e.crop, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("4-wk demand: ${e.forecastedDemand} · Active stock: ${e.activeSupply}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                    val sowLabel = if (e.targetSowBy.isNotBlank()) "Sow by ${e.targetSowBy}" else "Ahead of peak window"
                                    Text("Cycle: ~${e.leadDays}d · $sowLabel", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                }
                                Surface(color = if (e.gap > 0) Sun.copy(alpha = 0.2f) else AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = if (e.gap > 0) "+${e.gap} gap" else "Covered",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (e.gap > 0 && onSowCrop != null) {
                                OutlinedButton(
                                    onClick = { onSowCrop(e.crop, maxOf(e.gap, suggestedTrays * 98)) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                                ) {
                                    Text("+ Sow $suggestedTrays Trays (98-cell) for ${e.crop}", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (report.disclaimer.isNotBlank()) {
                    Text(report.disclaimer, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun DemandKpiBox(
    label: String,
    value: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

/**
 * 4. Irrigation Planner & Weather Rule Optimizer (GET / PUT /nursery/sheds/{id}/irrigation)
 */
internal fun computeScheduleTimes(line: NurseryBackendService.IrrigationLineData): List<String> {
    val parts = line.startTime.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: return emptyList()
    val minute = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: return emptyList()
    val cycles = line.cyclesPerDay.coerceIn(1, 24)
    val interval = (line.intervalMinutes ?: 240).coerceAtLeast(1)
    val startMin = hour * 60 + minute
    return List(cycles) { idx ->
        val totalMin = startMin + idx * if (cycles > 1) interval else 0
        if (totalMin >= 1440) return emptyList()
        "%02d:%02d".format(totalMin / 60, totalMin % 60)
    }
}

internal fun computeWaterLitersPerCycle(line: NurseryBackendService.IrrigationLineData): Double =
    (line.emitterCount * line.flowLph * line.minutesPerCycle) / 60.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrrigationPlannerSheet(
    state: NurseryHomeState,
    showOptimizerFirst: Boolean = false,
    onLoadLines: suspend (shedId: String) -> ApiResult<List<NurseryBackendService.IrrigationLineData>>,
    onSaveLines: suspend (shedId: String, List<NurseryBackendService.IrrigationLineData>) -> ApiResult<List<NurseryBackendService.IrrigationLineData>>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val sheds = remember(state.sheds) { state.sheds.filter { !it.isSample } }

    var selectedShedId by remember(sheds) { mutableStateOf(sheds.firstOrNull()?.id.orEmpty()) }
    var lines by remember { mutableStateOf<List<NurseryBackendService.IrrigationLineData>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var lineName by remember { mutableStateOf("") }
    var emitters by remember { mutableStateOf("30") }
    var flowLph by remember { mutableStateOf("2.0") }
    var minutes by remember { mutableStateOf("15") }
    var cycles by remember { mutableStateOf("2") }
    var startTime by remember { mutableStateOf("07:00") }
    var intervalMin by remember { mutableStateOf("240") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedShedId) {
        if (selectedShedId.isBlank()) return@LaunchedEffect
        loading = true
        when (val res = onLoadLines(selectedShedId)) {
            is ApiResult.Success -> lines = res.data
            is ApiResult.Error -> statusMsg = res.message
        }
        loading = false
    }

    val totalWaterDay = lines.sumOf { computeWaterLitersPerCycle(it) * it.cyclesPerDay }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.WaterDrop, null, tint = colors.primary)
                Column {
                    Text(if (showOptimizerFirst) "Irrigation Schedule & Optimizer" else "Irrigation Schedule Planner", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text("Total daily output: ${totalWaterDay.roundToInt()} L/day across ${lines.size} drip lines", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            // Weather-aware rule recommendation (manual confirm, never automatic)
            val rain = state.weather?.rainChancePercent ?: 0
            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Text("Weather Suggestion", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    }
                    Text(
                        text = if (rain >= 50) "Rain chance is $rain%. Reduce cycles to 1/day (10 min) after checking media moisture." else "Low rain chance ($rain%). Recommended 2 cycles/day at 07:00 & 16:00.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = {
                            if (rain >= 50) {
                                cycles = "1"; minutes = "10"; startTime = "07:00"
                            } else {
                                cycles = "2"; minutes = "15"; startTime = "07:00"; intervalMin = "540"
                            }
                        },
                    ) { Text("Apply suggestion to form") }
                }
            }

            if (sheds.isEmpty()) {
                Text("Add a growing space first to configure drip schedules.", color = colors.onSurfaceVariant)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sheds.forEach { s ->
                        FilterChip(selected = s.id == selectedShedId, onClick = { selectedShedId = s.id; statusMsg = null }, label = { Text(s.name) })
                    }
                }

                // 2D/3D schematic drip lines preview matching irrigation-3d.jsx
                if (lines.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE7F1E8))
                            .padding(10.dp),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val n = lines.size
                            lines.forEachIndexed { idx, l ->
                                val y = size.height * ((idx + 1).toFloat() / (n + 1).toFloat())
                                drawLine(Color(0xFF1175A3), Offset(12f, y), Offset(size.width - 12f, y), strokeWidth = 5f)
                                val dots = l.emitterCount.coerceIn(4, 16)
                                for (d in 0 until dots) {
                                    val x = 18f + (size.width - 36f) * (d.toFloat() / (dots - 1).coerceAtLeast(1))
                                    drawCircle(Color(0xFF075985), radius = 4.5f, center = Offset(x, y))
                                }
                            }
                        }
                    }
                }

                if (loading) {
                    CircularProgressIndicator(Modifier.size(22.dp))
                } else {
                    lines.forEach { l ->
                        val times = computeScheduleTimes(l)
                        val lPerCycle = computeWaterLitersPerCycle(l)
                        val lPerDay = lPerCycle * l.cyclesPerDay
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(l.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = "${l.emitterCount} emitters · ${l.flowLph} L/h · ${l.minutesPerCycle.toInt()} min/cycle · ${lPerCycle.roundToInt()} L/cycle (${lPerDay.roundToInt()} L/day)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        enabled = !saving,
                                        onClick = {
                                            val next = lines.filterNot { it.id == l.id }
                                            scope.launch {
                                                saving = true
                                                when (val res = onSaveLines(selectedShedId, next)) {
                                                    is ApiResult.Success -> { lines = res.data; statusMsg = "Removed ${l.name}." }
                                                    is ApiResult.Error -> statusMsg = res.message
                                                }
                                                saving = false
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete schedule line", tint = ErrorLight)
                                    }
                                }
                                if (times.isNotEmpty()) {
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        times.forEach { tm ->
                                            Surface(color = EmeraldPrimary.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                                                Text(
                                                    text = tm,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = EmeraldPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Add New Drip Line", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        AppTextField(value = lineName, onValueChange = { lineName = it }, label = "Drip line name (e.g., Drip Bed A)")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppTextField(value = emitters, onValueChange = { emitters = it.filter(Char::isDigit) }, label = "Emitters", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                            AppTextField(value = flowLph, onValueChange = { flowLph = it }, label = "Flow (L/h)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppTextField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit) }, label = "Minutes / cycle", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                            AppTextField(value = cycles, onValueChange = { cycles = it.filter(Char::isDigit) }, label = "Cycles / day", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppTextField(value = startTime, onValueChange = { startTime = it }, label = "Start HH:MM", modifier = Modifier.weight(1f))
                            AppTextField(value = intervalMin, onValueChange = { intervalMin = it.filter(Char::isDigit) }, label = "Gap (min)", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        }
                    }
                }
                statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.primary) }
                PrimaryButton(
                    text = if (saving) "Saving…" else "Add & save drip schedule",
                    loading = saving,
                    enabled = !saving && lineName.isNotBlank() && selectedShedId.isNotBlank(),
                    onClick = {
                        val cyc = (cycles.toIntOrNull() ?: 1).coerceIn(1, 24)
                        val min = (minutes.toDoubleOrNull() ?: 15.0).coerceIn(1.0, 1440.0)
                        val gap = (intervalMin.toIntOrNull() ?: 240).coerceIn(1, 1439)
                        val em = (emitters.toIntOrNull() ?: 30).coerceIn(1, 5000)
                        val fl = (flowLph.toDoubleOrNull() ?: 2.0).coerceIn(0.1, 200.0)
                        val newLine = NurseryBackendService.IrrigationLineData(
                            id = "line_${System.currentTimeMillis()}",
                            name = lineName.trim(),
                            emitterCount = em,
                            flowLph = fl,
                            minutesPerCycle = min,
                            cyclesPerDay = cyc,
                            startTime = startTime.trim().ifBlank { "07:00" },
                            intervalMinutes = if (cyc > 1) gap else null,
                        )
                        if (computeScheduleTimes(newLine).isEmpty()) {
                            statusMsg = "Check Start HH:MM (e.g. 07:00) and ensure all $cyc cycles fit before 23:59."
                            return@PrimaryButton
                        }
                        val next = lines + newLine
                        scope.launch {
                            saving = true
                            when (val res = onSaveLines(selectedShedId, next)) {
                                is ApiResult.Success -> {
                                    lines = res.data
                                    lineName = ""
                                    statusMsg = "Irrigation schedule saved!"
                                }
                                is ApiResult.Error -> statusMsg = res.message
                            }
                            saving = false
                        }
                    },
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/**
 * 5. Manual Walk-in Orders Sheet (GET / POST /nursery/orders + fulfill)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualOrdersSheet(
    batches: List<NurseryBatch>,
    isOnline: Boolean,
    onLoad: suspend () -> ApiResult<List<NurseryBackendService.ManualOrderRecord>>,
    onCreate: suspend (batchId: String, customer: String, qty: Int, notes: String) -> ApiResult<Unit>,
    onFulfill: suspend (orderId: String) -> ApiResult<Unit>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val activeBatches = remember(batches) { batches.filter { !it.isSample && it.status == "active" } }

    var orders by remember { mutableStateOf<List<NurseryBackendService.ManualOrderRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var customer by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("100") }
    var batchId by remember(activeBatches) { mutableStateOf(activeBatches.firstOrNull()?.id.orEmpty()) }
    var msg by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            loading = true
            when (val res = onLoad()) {
                is ApiResult.Success -> orders = res.data
                is ApiResult.Error -> msg = res.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Manual / Walk-in Orders", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (activeBatches.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeBatches.forEach { b ->
                        FilterChip(selected = b.id == batchId, onClick = { batchId = b.id }, label = { Text("${b.crop} (${b.plantCount})") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = customer, onValueChange = { customer = it }, label = "Customer name", modifier = Modifier.weight(1f))
                    AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = "Plants", keyboardType = KeyboardType.Number, modifier = Modifier.weight(0.7f))
                }
                PrimaryButton(
                    text = "Record order",
                    enabled = customer.isNotBlank() && batchId.isNotBlank(),
                    onClick = {
                        val q = qty.toIntOrNull() ?: 0
                        if (q <= 0) return@PrimaryButton
                        scope.launch {
                            when (val res = onCreate(batchId, customer.trim(), q, "")) {
                                is ApiResult.Success -> {
                                    customer = ""
                                    msg = "Manual order saved!"
                                    reload()
                                }
                                is ApiResult.Error -> msg = res.message
                            }
                        }
                    },
                )
            }
            msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.primary) }
            HorizontalDivider()
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(orders, key = { it.id }) { o ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(o.customerName, style = MaterialTheme.typography.titleSmall)
                                Text("${o.quantity} plants · ${o.status}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            if (o.status == "pending") {
                                OutlinedButton(onClick = { scope.launch { if (onFulfill(o.id) is ApiResult.Success) reload() } }) {
                                    Text("Fulfill")
                                }
                            } else {
                                Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen)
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

/**
 * 6. Reports & CSV Exports Sheet + Digital Twin 2D/3D Overview Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsExportSheet(
    state: NurseryHomeState,
    onDownloadReportPdf: suspend (slug: String) -> ApiResult<ByteArray> = { ApiResult.Error("PDF download unavailable.") },
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var pdfBusy by remember { mutableStateOf(false) }
    var pdfErr by remember { mutableStateOf<String?>(null) }

    fun esc(v: Any?): String = NurseryBackendService.escapeCsvCell(v)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Assessment, null, tint = colors.primary)
                Text("Reports & Exports (7 CSVs + PDF)", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }

            Button(
                enabled = state.isOnline && !pdfBusy,
                onClick = {
                    scope.launch {
                        pdfBusy = true; pdfErr = null
                        when (val res = onDownloadReportPdf("nursery-summary.pdf")) {
                            is ApiResult.Success -> PrintAndShareHelper.shareBytes(context, "nursery-summary.pdf", "application/pdf", res.data, "Nursery Executive Summary PDF")
                            is ApiResult.Error -> pdfErr = res.message
                        }
                        pdfBusy = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text(if (pdfBusy) "  Generating PDF…" else "  Download Branded Nursery Summary PDF") }

            OutlinedButton(
                enabled = state.isOnline && !pdfBusy,
                onClick = {
                    scope.launch {
                        pdfBusy = true; pdfErr = null
                        when (val res = onDownloadReportPdf("carbon-estimate.pdf")) {
                            is ApiResult.Success -> PrintAndShareHelper.shareBytes(context, "carbon-estimate.pdf", "application/pdf", res.data, "Carbon Estimate PDF")
                            is ApiResult.Error -> pdfErr = res.message
                        }
                        pdfBusy = false
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Download Carbon Estimate PDF") }

            pdfErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
            HorizontalDivider()

            fun buildBatchesCsv() = buildString {
                appendLine("crop,variety,batch_name,space,section,plant_count,growth_stage,status,sowing_date,expected_ready_date")
                state.batches.filter { !it.isSample }.forEach { b ->
                    appendLine("${esc(b.crop)},${esc(b.variety)},${esc(b.batchName)},${esc(b.shedName)},${esc(b.section)},${b.plantCount},${esc(b.growthStage)},${esc(b.status)},${esc(b.sowingDate)},${esc(b.expectedReadyDate)}")
                }
            }
            fun buildSpacesCsv() = buildString {
                appendLine("name,structure_type,capacity,occupied,sections")
                state.sheds.filter { !it.isSample }.forEach { s ->
                    appendLine("${esc(s.name)},${esc(s.structureType)},${s.capacity},${s.occupied},${esc(s.sections.joinToString("|"))}")
                }
            }
            fun buildSeedsCsv() = buildString {
                appendLine("crop,variety,category,quantity,unit,low_stock_threshold,expiry_date")
                state.seeds.forEach { s ->
                    appendLine("${esc(s.crop)},${esc(s.variety)},${esc(s.category)},${s.quantity},${esc(s.unit)},${s.lowStockThreshold ?: ""},${esc(s.expiryDate)}")
                }
            }
            fun buildOrdersCsv() = buildString {
                appendLine("req_id,farmer,crop,plants,subtotal,status,payment_status,created_at")
                state.allOrders.forEach { o ->
                    appendLine("${esc(o.requestCode)},${esc(o.farmerName)},${esc(o.crop)},${o.plants},${o.totalAmount},${esc(o.status)},${esc(o.paymentStatus)},${esc(o.createdAt)}")
                }
            }
            fun buildPlantRequestsCsv() = buildString {
                appendLine("id,farmer,crop,variety,quantity,needed_within_days,status,created_at")
                state.plantRequests.forEach { p ->
                    appendLine("${esc(p.id)},${esc(p.farmerName)},${esc(p.crop)},${esc(p.variety)},${p.quantity},${p.neededWithinDays},${esc(p.status)},${esc(p.createdAt)}")
                }
            }
            fun buildListingsCsv() = buildString {
                appendLine("batch_id,crop,price_per_plant,price_per_tray,min_plants,published,stock")
                state.listings.forEach { l ->
                    appendLine("${esc(l.batchId)},${esc(l.crop)},${l.pricePerPlant},${l.pricePerTray ?: ""},${l.minimumPlants},${l.published},${l.plantCount}")
                }
            }
            fun buildIssuesCsv() = buildString {
                appendLine("id,title,owner,status")
                state.issues.forEach { iss ->
                    appendLine("${esc(iss.id)},${esc(iss.title)},${esc(iss.owner)},${esc(iss.status)}")
                }
            }

            Button(
                onClick = {
                    val zipBytes = java.io.ByteArrayOutputStream().use { bos ->
                        java.util.zip.ZipOutputStream(bos).use { zos ->
                            val entries = listOf(
                                "nursery-batches.csv" to buildBatchesCsv(),
                                "nursery-spaces.csv" to buildSpacesCsv(),
                                "nursery-seeds.csv" to buildSeedsCsv(),
                                "nursery-orders.csv" to buildOrdersCsv(),
                                "nursery-plant-requests.csv" to buildPlantRequestsCsv(),
                                "nursery-listings.csv" to buildListingsCsv(),
                                "nursery-issues.csv" to buildIssuesCsv(),
                            )
                            entries.forEach { (name, content) ->
                                zos.putNextEntry(java.util.zip.ZipEntry(name))
                                zos.write(NurseryBackendService.toUtf8BomCsvBytes(content))
                                zos.closeEntry()
                            }
                        }
                        bos.toByteArray()
                    }
                    PrintAndShareHelper.shareBytes(context, "krishinest-complete-bundle.zip", "application/zip", zipBytes, "Export Complete 7-CSV Bundle")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Complete Bundle (All 7 UTF-8 BOM CSVs)") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-batches.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildBatchesCsv()), "Export Batches CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Batches (${state.batches.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-spaces.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildSpacesCsv()), "Export Spaces CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Growing Spaces (${state.sheds.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-seeds.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildSeedsCsv()), "Export Seeds CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Seed Inventory (${state.seeds.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-orders.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildOrdersCsv()), "Export Orders CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Orders (${state.allOrders.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-plant-requests.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildPlantRequestsCsv()), "Export Plant Requests CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Plant Requests (${state.plantRequests.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-listings.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildListingsCsv()), "Export Listings CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Listings (${state.listings.size})") }

            OutlinedButton(
                onClick = {
                    PrintAndShareHelper.shareBytes(context, "nursery-issues.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(buildIssuesCsv()), "Export Issues CSV")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) { Icon(Icons.Filled.Download, null, Modifier.size(18.dp)); Text("  Export Issues (${state.issues.size})") }
            Spacer(Modifier.height(14.dp))
        }
    }
}
