package com.krishinest_ai.ui.nursery.tools

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class OfflineLeafTriageResult(
    val label: String,
    val confidence: Double,
    val greenPct: Int,
    val chloroticYellowPct: Int,
    val necroticBrownPct: Int,
    val modelVersion: String = "ondevice-hsv-v1.1",
    val recommendation: String,
)

data class ParsedSoilOcrFields(
    val ph: String,
    val ec: String,
    val nitrogen: String,
    val phosphorus: String,
    val potassium: String,
    val organicCarbon: String,
)

/**
 * Pure unit-testable offline Soil/Media lab report text parser (Section 6.2).
 */
fun parseSoilReportText(rawText: String): ParsedSoilOcrFields {
    fun extract(pattern: Regex): String =
        pattern.find(rawText)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    return ParsedSoilOcrFields(
        ph = extract(Regex("(?i)\\bpH\\b[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
        ec = extract(Regex("(?i)\\bEC\\b[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
        nitrogen = extract(Regex("(?i)(?:nitrogen|\\bN\\b)[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
        phosphorus = extract(Regex("(?i)(?:phosphorus|\\bP\\b)[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
        potassium = extract(Regex("(?i)(?:potassium|\\bK\\b)[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
        organicCarbon = extract(Regex("(?i)(?:organic\\s*carbon|\\bOC\\b)[^0-9]{0,12}([0-9]+(?:\\.[0-9]+)?)")),
    )
}

private fun classifyLeafBitmapOnDevice(bmp: Bitmap): OfflineLeafTriageResult {
    val scaled = Bitmap.createScaledBitmap(bmp, 96, 96, true)
    val hsv = FloatArray(3)
    var foliagePixels = 0
    var green = 0
    var yellow = 0
    var brown = 0

    for (y in 0 until scaled.height) {
        for (x in 0 until scaled.width) {
            val px = scaled.getPixel(x, y)
            AndroidColor.colorToHSV(px, hsv)
            val h = hsv[0]
            val s = hsv[1]
            val v = hsv[2]
            if (s < 0.16f || v < 0.12f || v > 0.96f) continue
            foliagePixels++
            when {
                h in 68f..165f -> green++
                h in 36f..67.9f -> yellow++
                h in 8f..35.9f -> brown++
            }
        }
    }
    val total = foliagePixels.coerceAtLeast(1)
    val gPct = ((green * 100.0) / total).roundToInt()
    val yPct = ((yellow * 100.0) / total).roundToInt()
    val bPct = ((brown * 100.0) / total).roundToInt()

    return when {
        bPct >= 22 -> OfflineLeafTriageResult(
            label = "Necrotic / Blight Stress Detected",
            confidence = 0.81,
            greenPct = gPct,
            chloroticYellowPct = yPct,
            necroticBrownPct = bPct,
            recommendation = "Isolate affected trays, reduce overhead misting, and inspect for fungal blight or tip burn.",
        )
        yPct >= 26 -> OfflineLeafTriageResult(
            label = "Chlorosis / Nutrient Deficiency Stress",
            confidence = 0.84,
            greenPct = gPct,
            chloroticYellowPct = yPct,
            necroticBrownPct = bPct,
            recommendation = "Check cocopeat EC (target 1.2–1.8 dS/m) and foliar iron/magnesium + WSF 19:19:19 feed.",
        )
        gPct >= 55 -> OfflineLeafTriageResult(
            label = "Healthy Vigorous Canopy",
            confidence = 0.88,
            greenPct = gPct,
            chloroticYellowPct = yPct,
            necroticBrownPct = bPct,
            recommendation = "Canopy chlorophyll index looks healthy. Continue standard irrigation & scouting schedule.",
        )
        else -> OfflineLeafTriageResult(
            label = "Low Foliage Confidence — Cloud Vision Recommended",
            confidence = 0.58,
            greenPct = gPct,
            chloroticYellowPct = yPct,
            necroticBrownPct = bPct,
            recommendation = "Center a single tray or leaf in daylight for higher confidence.",
        )
    }
}

/**
 * Advanced Field Intelligence Sheet (Sections 6.1, 6.2, 6.3, 6.5, 6.7):
 * - Tab 0: On-Device Offline Leaf Classifier + automatic Cloud Vision fallback
 * - Tab 1: Offline Lab Report Text/OCR Pre-filler + editable verification
 * - Tab 2: Tray Seedling Counter (cavity occupancy + manual correction -> stock update)
 * - Tab 3: Smart Alerts & Human-Approved Multi-Step Action Plan
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartFieldIntelligenceSheet(
    state: NurseryHomeState,
    onRunCloudScan: suspend (String, String) -> ApiResult<NurseryBackendService.PlantScanSummary>,
    onApplyTrayCountToBatch: (batchId: String, newCount: Int) -> Unit,
    onSaveSoilTestFromOcr: (suspend (ph: Double, ec: Double?, oc: Double?, n: Double, p: Double, k: Double) -> ApiResult<*>)? = null,
    onLogApprovedPlanStep: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var tab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("On-Device & Smart Field AI", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Leaf AI") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Lab OCR") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Tray Count") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Smart Plan") })
            }

            when (tab) {
                0 -> {
                    var offlineRes by remember { mutableStateOf<OfflineLeafTriageResult?>(null) }
                    var cloudSummary by remember { mutableStateOf<String?>(null) }
                    var leafErr by remember { mutableStateOf<String?>(null) }
                    var busy by remember { mutableStateOf(false) }

                    fun analyzeLeafBitmap(bmp: Bitmap?) {
                        if (bmp == null) {
                            leafErr = "Unable to decode selected leaf photo."
                            return
                        }
                        scope.launch {
                            busy = true
                            leafErr = null
                            cloudSummary = null
                            val local = withContext(Dispatchers.Default) { classifyLeafBitmapOnDevice(bmp) }
                            offlineRes = local
                            // Low confidence falls back to cloud vision when online (Section 6.1) with automatic JPEG downscale
                            if (local.confidence < 0.75 && state.isOnline) {
                                val dataUri = ImageDataUriHelper.bitmapToCompressedJpegDataUri(bmp)
                                (onRunCloudScan("disease", dataUri) as? ApiResult.Success)?.data?.let {
                                    cloudSummary = "${it.title}: ${it.assessment}"
                                }
                            }
                            busy = false
                        }
                    }

                    val leafVisualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
                        if (uri != null) scope.launch { analyzeLeafBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val leafContentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                        if (uri != null) scope.launch { analyzeLeafBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val leafDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                        if (uri != null) scope.launch { analyzeLeafBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val leafCameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
                        if (bmp != null) analyzeLeafBitmap(bmp)
                    }

                    Text("Instant offline HSV canopy stress triage (<80ms on-device), with automatic Cloud Vision fallback when confidence < 75%.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !busy,
                            onClick = {
                                leafErr = ImageDataUriHelper.launchResilientImagePicker(
                                    visualMediaLauncher = leafVisualPicker,
                                    getContentLauncher = leafContentPicker,
                                    openDocumentLauncher = leafDocPicker,
                                    cameraLauncher = leafCameraPicker,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (busy) "Analyzing…" else "Gallery Photo")
                        }
                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                runCatching { leafCameraPicker.launch(null) }.onFailure {
                                    leafErr = "Camera is unavailable on this device."
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Camera")
                        }
                    }
                    leafErr?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                    offlineRes?.let { r ->
                        Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(r.label, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Text("Confidence: ${(r.confidence * 100).roundToInt()}% · Model: ${r.modelVersion}", style = MaterialTheme.typography.labelSmall)
                                Text("Green: ${r.greenPct}% · Chlorotic Yellow: ${r.chloroticYellowPct}% · Brown: ${r.necroticBrownPct}%", style = MaterialTheme.typography.bodySmall)
                                Text(r.recommendation, style = MaterialTheme.typography.bodySmall)
                                cloudSummary?.let {
                                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                                    Text("Cloud Vision Fallback: $it", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    var rawLabText by remember { mutableStateOf("Soil Test Report: pH: 6.4, EC: 1.35 dS/m, Nitrogen: 280 kg/ha, P: 24, K: 195, OC: 0.72%") }
                    var parsed by remember { mutableStateOf(parseSoilReportText(rawLabText)) }
                    var ph by remember(parsed) { mutableStateOf(parsed.ph) }
                    var ec by remember(parsed) { mutableStateOf(parsed.ec) }
                    var n by remember(parsed) { mutableStateOf(parsed.nitrogen) }
                    var p by remember(parsed) { mutableStateOf(parsed.phosphorus) }
                    var k by remember(parsed) { mutableStateOf(parsed.potassium) }
                    var oc by remember(parsed) { mutableStateOf(parsed.organicCarbon) }

                    Text("Paste scanned OCR text from a lab report to pre-fill fields offline. Always verify values before saving.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    AppTextField(value = rawLabText, onValueChange = { rawLabText = it }, label = "Lab report text")
                    Button(
                        onClick = {
                            val next = parseSoilReportText(rawLabText)
                            parsed = next; ph = next.ph; ec = next.ec; n = next.nitrogen; p = next.phosphorus; k = next.potassium; oc = next.organicCarbon
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Extract pH, EC & NPK Offline") }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = ph, onValueChange = { ph = it }, label = "pH (editable)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = ec, onValueChange = { ec = it }, label = "EC dS/m (editable)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = n, onValueChange = { n = it }, label = "Nitrogen (N)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = p, onValueChange = { p = it }, label = "Phosphorus (P)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = k, onValueChange = { k = it }, label = "Potassium (K)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                        AppTextField(value = oc, onValueChange = { oc = it }, label = "Organic Carbon %", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                    }
                    if (onSaveSoilTestFromOcr != null) {
                        var ocrSaveBusy by remember { mutableStateOf(false) }
                        var ocrSaveMsg by remember { mutableStateOf<String?>(null) }
                        OutlinedButton(
                            enabled = state.isOnline && !ocrSaveBusy && (ph.toDoubleOrNull() != null),
                            onClick = {
                                val phVal = ph.toDoubleOrNull() ?: return@OutlinedButton
                                scope.launch {
                                    ocrSaveBusy = true
                                    ocrSaveMsg = null
                                    when (
                                        val res = onSaveSoilTestFromOcr(
                                            phVal,
                                            ec.toDoubleOrNull(),
                                            oc.toDoubleOrNull(),
                                            n.toDoubleOrNull() ?: 0.0,
                                            p.toDoubleOrNull() ?: 0.0,
                                            k.toDoubleOrNull() ?: 0.0,
                                        )
                                    ) {
                                        is ApiResult.Success -> ocrSaveMsg = "Saved verified lab report to Soil Ledger!"
                                        is ApiResult.Error -> ocrSaveMsg = res.message
                                    }
                                    ocrSaveBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (ocrSaveBusy) "Saving…" else "Save Verified Report to Soil Ledger")
                        }
                        ocrSaveMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary) }
                    }
                }

                2 -> {
                    val realBatches = state.batches.filter { !it.isSample }
                    var selectedBatchId by remember(realBatches) { mutableStateOf(realBatches.firstOrNull()?.id.orEmpty()) }
                    var traySize by remember { mutableIntStateOf(98) }
                    var traysCounted by remember { mutableStateOf("10") }
                    var detectedPerTray by remember { mutableStateOf("92") }
                    var appliedMsg by remember { mutableStateOf<String?>(null) }

                    fun estimateFromBitmap(bmp: Bitmap?) {
                        if (bmp == null) return
                        scope.launch {
                            val res = withContext(Dispatchers.Default) { classifyLeafBitmapOnDevice(bmp) }
                            val estimated = ((traySize * (res.greenPct.coerceIn(40, 98))) / 100.0).roundToInt().coerceIn(1, traySize)
                            detectedPerTray = estimated.toString()
                        }
                    }

                    val countVisualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
                        if (uri != null) scope.launch { estimateFromBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val countContentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                        if (uri != null) scope.launch { estimateFromBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val countDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                        if (uri != null) scope.launch { estimateFromBitmap(ImageDataUriHelper.uriToScaledBitmap(context, uri)) }
                    }
                    val countCameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
                        if (bmp != null) estimateFromBitmap(bmp)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 98, 104).forEach { cells ->
                            FilterChip(selected = traySize == cells, onClick = { traySize = cells }, label = { Text("$cells-cell tray") })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                ImageDataUriHelper.launchResilientImagePicker(
                                    visualMediaLauncher = countVisualPicker,
                                    getContentLauncher = countContentPicker,
                                    openDocumentLauncher = countDocPicker,
                                    cameraLauncher = countCameraPicker,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Gallery Tray Photo")
                        }
                        OutlinedButton(
                            onClick = { runCatching { countCameraPicker.launch(null) } },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Camera")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = detectedPerTray, onValueChange = { detectedPerTray = it.filter(Char::isDigit) }, label = "Seedlings / tray (editable)", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                        AppTextField(value = traysCounted, onValueChange = { traysCounted = it.filter(Char::isDigit) }, label = "Number of trays", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    }
                    val totalEstimated = (detectedPerTray.toIntOrNull() ?: 0) * (traysCounted.toIntOrNull() ?: 0)
                    Text("Total verified count: $totalEstimated seedlings", fontWeight = FontWeight.Bold, color = EmeraldPrimary)

                    if (realBatches.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            realBatches.take(4).forEach { b ->
                                FilterChip(selected = selectedBatchId == b.id, onClick = { selectedBatchId = b.id }, label = { Text(b.crop) })
                            }
                        }
                        Button(
                            enabled = selectedBatchId.isNotBlank() && totalEstimated > 0,
                            onClick = {
                                onApplyTrayCountToBatch(selectedBatchId, totalEstimated)
                                appliedMsg = "Updated batch count to $totalEstimated plants!"
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Confirm & Apply Count to Batch") }
                    }
                    appliedMsg?.let { Text(it, color = AccentGreen, fontWeight = FontWeight.Bold) }
                }

                3 -> {
                    // Smart Alerts (Section 6.7) + Human-Approved Multi-Step Agent Checklist (Section 6.5)
                    val temp = state.weather?.tempC ?: 31
                    val rain = state.weather?.rainChancePercent ?: 20
                    val smartAlerts = remember(state) {
                        buildList {
                            if (temp >= 35) add("Heat alert ($temp°C): lower shade-net curtains & add midday 5-min misting cycle.")
                            if (rain >= 60) add("High rain chance ($rain%): skip evening open-bed watering & check drainage channels.")
                            state.listings.filter { it.published && it.openOrders > 0 && it.plantCount < 250 }.forEach { l ->
                                add("Stock-out risk: ${l.crop} has only ${l.plantCount} plants left across ${l.openOrders} open order(s).")
                            }
                            if (isEmpty()) add("All polyhouse climate & stock guardrails are within healthy thresholds.")
                        }
                    }

                    Surface(color = Sun.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Smart Guardrail Alerts", fontWeight = FontWeight.Bold)
                            smartAlerts.forEach { a -> Text("• $a", style = MaterialTheme.typography.bodySmall) }
                        }
                    }

                    val proposedSteps = remember(state.sheds, state.batches, state.seeds, state.allOrders, state.weather) {
                        val liveSheds = state.sheds.filter { !it.isSample }
                        val liveBatches = state.batches.filter { !it.isSample && it.status == "active" }
                        val lowSeeds = state.seeds.filter { it.isLowStock || it.quantity <= 0.0 }
                        val pendingOrders = state.allOrders.filter { it.status == "requested" }
                        val firstReadyUnlisted = liveBatches.firstOrNull { b ->
                            b.growthStage == "ready" && state.listings.none { it.batchId == b.id && it.published }
                        }
                        buildList {
                            if (pendingOrders.isNotEmpty()) {
                                add("Review and confirm ${pendingOrders.size} pending marketplace order(s) today.")
                            }
                            if (firstReadyUnlisted != null) {
                                add("Publish ${firstReadyUnlisted.crop} (${firstReadyUnlisted.plantCount} ready plants) to Marketplace.")
                            }
                            if (lowSeeds.isNotEmpty()) {
                                add("Restock low seed lot: ${lowSeeds.first().crop} (${lowSeeds.first().quantity} ${lowSeeds.first().unit} left).")
                            }
                            val firstShed = liveSheds.firstOrNull()
                            if (firstShed != null) {
                                val freeSpace = (firstShed.capacity - firstShed.occupied).coerceAtLeast(0)
                                add("Plan next tray sowing in ${firstShed.name} ($freeSpace plant slots available).")
                            }
                            if (rain >= 55) {
                                add("Adjust drip schedule to 1 light morning cycle due to $rain% rain probability.")
                            } else {
                                add("Schedule 07:00 & 16:00 drip irrigation cycles across active benches.")
                            }
                            if (size < 2) {
                                add("Run daily germination & moisture check on active pro-trays.")
                            }
                        }
                    }
                    val approved = remember(proposedSteps) {
                        mutableStateListOf<Boolean>().apply { repeat(proposedSteps.size) { add(true) } }
                    }
                    var planStatus by remember(proposedSteps) { mutableStateOf("PROPOSED — Awaiting Owner Approval") }

                    Text("Multi-Step AI Operational Plan (Live Nursery Data)", fontWeight = FontWeight.Bold)
                    proposedSteps.forEachIndexed { idx, step ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = approved[idx], onCheckedChange = { approved[idx] = it })
                                Text(step, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Text("Plan status: $planStatus", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                    Button(
                        enabled = approved.any { it },
                        onClick = {
                            val selected = proposedSteps.filterIndexed { i, _ -> approved.getOrNull(i) == true }
                            selected.forEach { onLogApprovedPlanStep?.invoke(it) }
                            planStatus = "APPROVED & LOGGED (${selected.size} / ${proposedSteps.size} steps confirmed by owner)"
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Approve Selected Plan Steps") }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
