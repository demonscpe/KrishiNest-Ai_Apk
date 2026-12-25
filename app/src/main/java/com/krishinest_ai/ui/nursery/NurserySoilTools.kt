package com.krishinest_ai.ui.nursery

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.nursery.tools.ImageDataUriHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch

/**
 * 3-tab Horticulture Soil, Substrate & Tray Fertigation Sheet:
 *   Tab 0: Soil & Nursery Media Tests (cocopeat, vermiculite, perlite, potting_mix, red/black soil)
 *          + AI Lab Report Extraction + ICAR ratings (pH, EC, NPK, Porosity)
 *   Tab 1: Horticulture Crop Suitability (ICAR rules matched against saved soil/media test)
 *   Tab 2: Nursery Tray & Field Fertigation Calculator + Official PDF schedule
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurserySoilHubSheet(
    sheds: List<NurseryShed>,
    initialTab: Int = 0, // 0=Soil/Media, 1=Crop Fit, 2=Fertigation
    onLoadTests: suspend () -> ApiResult<List<NurseryBackendService.SoilTestRecord>>,
    onSaveTest: suspend (
        sampleKind: String,
        mediaType: String,
        label: String,
        shedId: String?,
        labName: String,
        ph: Double,
        ecDsM: Double?,
        organicCarbonPct: Double?,
        n: Double,
        p: Double,
        k: Double,
        porosityPct: Double?,
        notes: String,
    ) -> ApiResult<NurseryBackendService.SoilTestRecord>,
    onExtractReport: suspend (sampleKind: String, mediaType: String, dataUri: String) -> ApiResult<NurseryBackendService.SoilExtractedValues>,
    onDeleteTest: suspend (String) -> ApiResult<Unit>,
    onRecommendCrops: suspend (soilTestId: String?, ph: Double?, ec: Double?, season: String, water: String, protected: Boolean) -> ApiResult<List<NurseryBackendService.HorticultureCropRec>>,
    onCalculateFertigation: suspend (mode: String, crop: String, stage: String, trays: Int, perTray: Int, soilTestId: String?, ph: Double?, ec: Double?, organic: Boolean) -> ApiResult<NurseryBackendService.FertigationPlanResult>,
    onDownloadFertigationPdf: suspend (mode: String, crop: String, stage: String, trays: Int, perTray: Int, soilTestId: String?, ph: Double?, ec: Double?, organic: Boolean) -> ApiResult<ByteArray>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var tests by remember { mutableStateOf<List<NurseryBackendService.SoilTestRecord>>(emptyList()) }
    var loadingTests by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var noticeMsg by remember { mutableStateOf<String?>(null) }

    fun reloadTests() {
        scope.launch {
            loadingTests = true
            when (val res = onLoadTests()) {
                is ApiResult.Success -> tests = res.data
                is ApiResult.Error -> errorMsg = res.message
            }
            loadingTests = false
        }
    }

    LaunchedEffect(Unit) { reloadTests() }

    // Form state for adding a new Soil / Media test
    var showAddForm by remember { mutableStateOf(false) }
    var sampleKind by remember { mutableStateOf("nursery_media") }
    var mediaType by remember { mutableStateOf("cocopeat") }
    var label by remember { mutableStateOf("") }
    var selectedShedId by remember { mutableStateOf("") }
    var labName by remember { mutableStateOf("") }
    var phText by remember { mutableStateOf("6.2") }
    var ecText by remember { mutableStateOf("0.8") }
    var nText by remember { mutableStateOf("240") }
    var pText by remember { mutableStateOf("22") }
    var kText by remember { mutableStateOf("180") }
    var porosityText by remember { mutableStateOf("75") }
    var ocText by remember { mutableStateOf("0.8") }
    var notes by remember { mutableStateOf("") }
    var savingTest by remember { mutableStateOf(false) }
    var scanningReport by remember { mutableStateOf(false) }

    fun extractFromDataUri(dataUri: String?) {
        if (dataUri == null) {
            errorMsg = "Unable to read selected lab report image."
            return
        }
        scope.launch {
            scanningReport = true
            errorMsg = null
            when (val res = onExtractReport(sampleKind, mediaType, dataUri)) {
                is ApiResult.Success -> {
                    val f = res.data
                    f.ph?.let { phText = it.toString() }
                    f.ecDsM?.let { ecText = it.toString() }
                    f.nitrogenKgHa?.let { nText = it.toString() }
                    f.phosphorusKgHa?.let { pText = it.toString() }
                    f.potassiumKgHa?.let { kText = it.toString() }
                    f.porosityPct?.let { porosityText = it.toString() }
                    f.organicCarbonPct?.let { ocText = it.toString() }
                    if (f.labName.isNotBlank()) labName = f.labName
                    noticeMsg = f.message.ifBlank { "Values extracted — review numbers before saving." }
                    showAddForm = true
                }
                is ApiResult.Error -> errorMsg = res.message
            }
            scanningReport = false
        }
    }

    val reportVisualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { extractFromDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val reportContentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch { extractFromDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val reportDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch { extractFromDataUri(ImageDataUriHelper.uriToCompressedJpegDataUri(context, uri)) }
    }
    val reportCameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) scope.launch { extractFromDataUri(ImageDataUriHelper.bitmapToCompressedJpegDataUri(bmp)) }
    }

    // Tab 1 (Crop Suitability) state
    var cropSoilId by remember { mutableStateOf("") }
    var cropPhText by remember { mutableStateOf("6.2") }
    var cropEcText by remember { mutableStateOf("0.8") }
    var season by remember { mutableStateOf("rabi") }
    var waterSource by remember { mutableStateOf("drip") }
    var protectedPolyhouse by remember { mutableStateOf(true) }
    var cropRecs by remember { mutableStateOf<List<NurseryBackendService.HorticultureCropRec>>(emptyList()) }
    var loadingRecs by remember { mutableStateOf(false) }

    // Tab 2 (Fertigation) state
    var fertMode by remember { mutableStateOf("nursery_tray") }
    var fertCrop by remember { mutableStateOf("Tomato") }
    var fertStage by remember { mutableStateOf("seedling") }
    var fertTraysText by remember { mutableStateOf("100") }
    var fertPerTrayText by remember { mutableStateOf("98") }
    var fertSoilId by remember { mutableStateOf("") }
    var fertOrganic by remember { mutableStateOf(false) }
    var fertResult by remember { mutableStateOf<NurseryBackendService.FertigationPlanResult?>(null) }
    var loadingFert by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Science, null, tint = colors.primary, modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Horticulture Soil & Substrate",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = "Substrate pH/EC lab, crop match & ICAR fertigation",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0; errorMsg = null }, text = { Text("Soil & Media", maxLines = 1) })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1; errorMsg = null }, text = { Text("Crop Fit", maxLines = 1) })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2; errorMsg = null }, text = { Text("Fertigation", maxLines = 1) })
            }

            errorMsg?.let { err ->
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(err, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }
            noticeMsg?.let { msg ->
                Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(msg, color = colors.primary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(10.dp))
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tabIndex) {
                    // ─────────────────────────────────────────────────────
                    // TAB 0: SOIL & NURSERY MEDIA TESTS
                    // ─────────────────────────────────────────────────────
                    0 -> {
                        Surface(
                            color = colors.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.DocumentScanner, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("AI Lab Card Scanner", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                        Text("Auto-extract pH, EC & NPK from a soil/media report photo", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val err = ImageDataUriHelper.launchResilientImagePicker(
                                                visualMediaLauncher = reportVisualPicker,
                                                getContentLauncher = reportContentPicker,
                                                openDocumentLauncher = reportDocPicker,
                                                cameraLauncher = reportCameraPicker,
                                            )
                                            if (err != null) errorMsg = err
                                        },
                                        enabled = !scanningReport,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                    ) {
                                        if (scanningReport) {
                                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                            Text("  Scanning…")
                                        } else {
                                            Icon(Icons.Filled.DocumentScanner, null, Modifier.size(16.dp))
                                            Text("  Gallery")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { reportCameraPicker.launch(null) }.onFailure {
                                                errorMsg = "Camera is unavailable on this device."
                                            }
                                        },
                                        enabled = !scanningReport,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, null, Modifier.size(16.dp))
                                        Text("  Camera")
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showAddForm = !showAddForm; errorMsg = null },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                            Text(if (showAddForm) "  Hide Manual Test Form" else "  Enter Soil / Media Test Manually", fontWeight = FontWeight.SemiBold)
                        }

                        if (showAddForm) {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("1. Sample Source & Substrate", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = sampleKind == "nursery_media",
                                            onClick = { sampleKind = "nursery_media"; mediaType = "cocopeat" },
                                            label = { Text("Nursery Media", maxLines = 1) },
                                        )
                                        FilterChip(
                                            selected = sampleKind == "field_soil",
                                            onClick = { sampleKind = "field_soil"; mediaType = "red_soil" },
                                            label = { Text("Field Soil", maxLines = 1) },
                                        )
                                    }

                                    Text("Substrate Type", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    val mediaOptions = if (sampleKind == "nursery_media") {
                                        listOf("cocopeat" to "Cocopeat", "potting_mix" to "Potting Mix", "vermiculite" to "Vermiculite", "perlite" to "Perlite")
                                    } else {
                                        listOf("red_soil" to "Red Soil", "black_cotton" to "Black Cotton", "soil" to "Loam Soil")
                                    }
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        mediaOptions.forEach { (k, l) ->
                                            FilterChip(selected = mediaType == k, onClick = { mediaType = k }, label = { Text(l, maxLines = 1) })
                                        }
                                    }

                                    val realSheds = sheds.filter { !it.isSample }
                                    if (realSheds.isNotEmpty()) {
                                        Text("Growing Space", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(selected = selectedShedId.isBlank(), onClick = { selectedShedId = "" }, label = { Text("General", maxLines = 1) })
                                            realSheds.forEach { s ->
                                                FilterChip(selected = selectedShedId == s.id, onClick = { selectedShedId = s.id }, label = { Text(s.name, maxLines = 1) })
                                            }
                                        }
                                    }
                                    AppTextField(value = label, onValueChange = { label = it; errorMsg = null }, label = "Sample label (e.g., Cocopeat Batch A)")

                                    Text("2. Lab Metrics (2 fields per row — clear reading)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppTextField(value = phText, onValueChange = { phText = it }, label = "pH (0–14)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                        AppTextField(value = ecText, onValueChange = { ecText = it }, label = "EC (dS/m)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppTextField(value = porosityText, onValueChange = { porosityText = it }, label = "Porosity (%)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                        AppTextField(value = ocText, onValueChange = { ocText = it }, label = "Organic C (%)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppTextField(value = nText, onValueChange = { nText = it }, label = "Nitrogen (N)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                        AppTextField(value = pText, onValueChange = { pText = it }, label = "Phosphorus (P)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                    }
                                    AppTextField(value = kText, onValueChange = { kText = it }, label = "Potassium (K kg/ha)", keyboardType = KeyboardType.Decimal)
                                    AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes / observations (optional)")

                                    PrimaryButton(
                                        text = if (savingTest) "Saving…" else "Save Soil / Media Test",
                                        loading = savingTest,
                                        onClick = {
                                            val cleanLabel = label.trim().ifBlank { "${mediaType.replace("_", " ").replaceFirstChar(Char::uppercase)} Test" }
                                            val ph = phText.toDoubleOrNull()
                                            if (ph == null || ph !in 0.0..14.0) {
                                                errorMsg = "Enter a valid pH between 0.0 and 14.0."
                                                return@PrimaryButton
                                            }
                                            val ec = ecText.toDoubleOrNull()
                                            val n = nText.toDoubleOrNull() ?: 240.0
                                            val p = pText.toDoubleOrNull() ?: 20.0
                                            val k = kText.toDoubleOrNull() ?: 180.0
                                            val por = porosityText.toDoubleOrNull()
                                            val oc = ocText.toDoubleOrNull()
                                            scope.launch {
                                                savingTest = true
                                                errorMsg = null
                                                when (val res = onSaveTest(sampleKind, mediaType, cleanLabel, selectedShedId.ifBlank { null }, labName, ph, ec, oc, n, p, k, por, notes)) {
                                                    is ApiResult.Success -> {
                                                        tests = listOf(res.data) + tests
                                                        showAddForm = false
                                                        label = ""
                                                        noticeMsg = "Soil/media record saved with ICAR evaluation."
                                                    }
                                                    is ApiResult.Error -> errorMsg = res.message
                                                }
                                                savingTest = false
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (loadingTests) {
                            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        } else if (tests.isEmpty()) {
                            Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No soil or cocopeat substrate tests yet. Scan a lab report above or enter pH, EC, porosity, and NPK manually.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            Text("Saved Soil & Media Records (${tests.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            tests.forEach { t ->
                                val phStat = t.ratings["ph"] ?: "optimal"
                                val ecStat = t.ratings["ec_ds_m"] ?: "optimal"
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(t.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    text = t.mediaType.replace("_", " ").replaceFirstChar(Char::uppercase) +
                                                        "  ·  N ${t.nitrogenKgHa.toInt()} / P ${t.phosphorusKgHa.toInt()} / K ${t.potassiumKgHa.toInt()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        if (onDeleteTest(t.id) is ApiResult.Success) {
                                                            tests = tests.filterNot { it.id == t.id }
                                                        }
                                                    }
                                                },
                                            ) { Icon(Icons.Filled.Delete, "Delete", tint = colors.error, modifier = Modifier.size(18.dp)) }
                                        }
                                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                color = if (phStat == "optimal") AccentGreen.copy(alpha = 0.16f) else Sun.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = "pH ${t.ph} ($phStat)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (phStat == "optimal") colors.primary else colors.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                            t.ecDsM?.let { ecVal ->
                                                Surface(
                                                    color = if (ecStat == "optimal") AccentGreen.copy(alpha = 0.16f) else Sun.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(8.dp),
                                                ) {
                                                    Text(
                                                        text = "EC $ecVal dS/m ($ecStat)",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (ecStat == "optimal") colors.primary else colors.onSurface,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (t.advisorySummary.isNotBlank()) {
                                            Text(t.advisorySummary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // TAB 1: HORTICULTURE CROP SUITABILITY
                    // ─────────────────────────────────────────────────────
                    1 -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("1. Soil / Substrate & Growing Conditions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)

                                if (tests.isNotEmpty()) {
                                    Text("Use Saved Sample", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = cropSoilId.isBlank(), onClick = { cropSoilId = "" }, label = { Text("Manual pH / EC", maxLines = 1) })
                                        tests.forEach { t ->
                                            FilterChip(
                                                selected = cropSoilId == t.id,
                                                onClick = {
                                                    cropSoilId = t.id
                                                    cropPhText = t.ph.toString()
                                                    cropEcText = (t.ecDsM ?: 0.8).toString()
                                                },
                                                label = { Text(t.label, maxLines = 1) },
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AppTextField(value = cropPhText, onValueChange = { cropPhText = it }, label = "pH", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                    AppTextField(value = cropEcText, onValueChange = { cropEcText = it }, label = "EC (dS/m)", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                                }

                                Text("Season", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("rabi" to "Rabi (Winter)", "kharif" to "Kharif (Monsoon)", "zaid" to "Zaid (Summer)").forEach { (k, l) ->
                                        FilterChip(selected = season == k, onClick = { season = k }, label = { Text(l, maxLines = 1) })
                                    }
                                }

                                Text("Water / Irrigation Source", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("drip" to "Drip Irrigation", "borewell" to "Borewell", "canal" to "Canal / Surface").forEach { (k, l) ->
                                        FilterChip(selected = waterSource == k, onClick = { waterSource = k }, label = { Text(l, maxLines = 1) })
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Protected cultivation", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text("Polyhouse or shade-net microclimate", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                    Switch(checked = protectedPolyhouse, onCheckedChange = { protectedPolyhouse = it })
                                }
                            }
                        }

                        PrimaryButton(
                            text = if (loadingRecs) "Evaluating…" else "Find Suitable Horticulture Crops",
                            loading = loadingRecs,
                            onClick = {
                                scope.launch {
                                    loadingRecs = true
                                    errorMsg = null
                                    when (val res = onRecommendCrops(cropSoilId.ifBlank { null }, cropPhText.toDoubleOrNull(), cropEcText.toDoubleOrNull(), season, waterSource, protectedPolyhouse)) {
                                        is ApiResult.Success -> cropRecs = res.data
                                        is ApiResult.Error -> errorMsg = res.message
                                    }
                                    loadingRecs = false
                                }
                            },
                        )

                        if (cropRecs.isNotEmpty()) {
                            Text("Recommended Crops (${cropRecs.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            cropRecs.forEach { rec ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(rec.crop, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                                if (rec.cultivar.isNotBlank()) {
                                                    Text("Cultivar: ${rec.cultivar}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                }
                                            }
                                            Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                                Text(
                                                    text = "${rec.score}% · ${rec.suitability}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        if (rec.rootstock.isNotBlank()) {
                                            Text("Rootstock: ${rec.rootstock}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                                        }
                                        Text(rec.reasons, style = MaterialTheme.typography.bodySmall)
                                        if (rec.limitations.isNotBlank()) {
                                            Text("Note: ${rec.limitations}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // TAB 2: TRAY & FIELD FERTIGATION CALCULATOR
                    // ─────────────────────────────────────────────────────
                    else -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("1. Fertigation Setup", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)

                                Text("Mode", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = fertMode == "nursery_tray", onClick = { fertMode = "nursery_tray" }, label = { Text("Nursery Pro-Tray", maxLines = 1) })
                                    FilterChip(selected = fertMode == "field_crop", onClick = { fertMode = "field_crop" }, label = { Text("Field Crop (1 Acre)", maxLines = 1) })
                                }

                                Text("Crop", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Tomato", "Chilli", "Brinjal", "Marigold", "Papaya", "Capsicum").forEach { c ->
                                        FilterChip(selected = fertCrop.equals(c, true), onClick = { fertCrop = c }, label = { Text(c, maxLines = 1) })
                                    }
                                }

                                Text("Growth Stage", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("sown", "germination", "seedling", "hardening").forEach { st ->
                                        FilterChip(selected = fertStage == st, onClick = { fertStage = st }, label = { Text(st.replaceFirstChar(Char::uppercase), maxLines = 1) })
                                    }
                                }

                                if (fertMode == "nursery_tray") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AppTextField(value = fertTraysText, onValueChange = { fertTraysText = it.filter(Char::isDigit) }, label = "Tray count", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                                        AppTextField(value = fertPerTrayText, onValueChange = { fertPerTrayText = it.filter(Char::isDigit) }, label = "Cells / tray", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                                    }
                                }

                                if (tests.isNotEmpty()) {
                                    Text("Substrate / Soil Reference", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = fertSoilId.isBlank(), onClick = { fertSoilId = "" }, label = { Text("Default media", maxLines = 1) })
                                        tests.forEach { t ->
                                            FilterChip(selected = fertSoilId == t.id, onClick = { fertSoilId = t.id }, label = { Text(t.label, maxLines = 1) })
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Organic-first nutrient schedule", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text("Prioritize bio-inputs & vermicompost", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                    Switch(checked = fertOrganic, onCheckedChange = { fertOrganic = it })
                                }
                            }
                        }

                        PrimaryButton(
                            text = if (loadingFert) "Calculating…" else "Calculate Fertigation Balance",
                            loading = loadingFert,
                            onClick = {
                                val trays = (fertTraysText.toIntOrNull() ?: 50).coerceAtLeast(1)
                                val perTray = (fertPerTrayText.toIntOrNull() ?: 98).coerceIn(1, 512)
                                val linked = tests.find { it.id == fertSoilId }
                                scope.launch {
                                    loadingFert = true
                                    errorMsg = null
                                    when (val res = onCalculateFertigation(fertMode, fertCrop, fertStage, trays, perTray, fertSoilId.ifBlank { null }, linked?.ph, linked?.ecDsM, fertOrganic)) {
                                        is ApiResult.Success -> fertResult = res.data
                                        is ApiResult.Error -> errorMsg = res.message
                                    }
                                    loadingFert = false
                                }
                            },
                        )

                        fertResult?.let { plan ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${plan.crop} · ${plan.stage.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                        Surface(color = colors.surface, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                text = "Est. ₹${plan.estimatedCostInr.toInt()}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Recommended Nutrient Doses", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                            plan.summaryLines.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }

                                    if (plan.scheduleLines.isNotEmpty()) {
                                        Surface(color = colors.surface.copy(alpha = 0.85f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Split Application Schedule", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                                plan.scheduleLines.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                            }
                                        }
                                    }

                                    plan.warnings.forEach { w ->
                                        Text("⚠ $w", style = MaterialTheme.typography.labelSmall, color = colors.error)
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val trays = (fertTraysText.toIntOrNull() ?: 50).coerceAtLeast(1)
                                                val perTray = (fertPerTrayText.toIntOrNull() ?: 98).coerceIn(1, 512)
                                                val linked = tests.find { it.id == fertSoilId }
                                                scope.launch {
                                                    when (val pdfRes = onDownloadFertigationPdf(fertMode, fertCrop, fertStage, trays, perTray, fertSoilId.ifBlank { null }, linked?.ph, linked?.ecDsM, fertOrganic)) {
                                                        is ApiResult.Success -> PrintAndShareHelper.printPdfBytes(context, "Fertigation-${plan.crop}", pdfRes.data)
                                                        is ApiResult.Error -> errorMsg = pdfRes.message
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                        ) {
                                            Icon(Icons.Filled.Print, null, Modifier.size(16.dp))
                                            Text("  Print PDF")
                                        }
                                        Button(
                                            onClick = {
                                                val trays = (fertTraysText.toIntOrNull() ?: 50).coerceAtLeast(1)
                                                val perTray = (fertPerTrayText.toIntOrNull() ?: 98).coerceIn(1, 512)
                                                val linked = tests.find { it.id == fertSoilId }
                                                scope.launch {
                                                    when (val pdfRes = onDownloadFertigationPdf(fertMode, fertCrop, fertStage, trays, perTray, fertSoilId.ifBlank { null }, linked?.ph, linked?.ecDsM, fertOrganic)) {
                                                        is ApiResult.Success -> PrintAndShareHelper.shareBytes(context, "fertigation-${plan.crop.lowercase()}.pdf", "application/pdf", pdfRes.data, "Share Fertigation PDF")
                                                        is ApiResult.Error -> errorMsg = pdfRes.message
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                            Text("  Share PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
