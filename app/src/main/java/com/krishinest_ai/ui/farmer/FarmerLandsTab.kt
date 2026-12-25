package com.krishinest_ai.ui.farmer

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import androidx.core.content.ContextCompat
import com.krishinest_ai.backend.FarmerBackendService.CropHistoryItem
import com.krishinest_ai.backend.FarmerBackendService.CropTimelineItem
import com.krishinest_ai.backend.FarmerBackendService.FarmerCropData
import com.krishinest_ai.backend.FarmerBackendService.FarmerFieldData
import com.krishinest_ai.backend.FarmerBackendService.FarmerPlotData
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.backend.NurseryBackendService.MapPointData
import com.krishinest_ai.backend.NurseryBackendService.MapStructureData
import com.krishinest_ai.backend.NurseryBackendService.PlaceSearchResult
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.MapBaseLayer
import com.krishinest_ai.ui.nursery.NurserySlippyMapCanvas
import com.krishinest_ai.ui.nursery.PhotonPlaceSearchBox
import com.krishinest_ai.ui.nursery.computeBoundaryAreaSqMeters
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

// ─── Standards, Water & ISO Reference Catalog ───────────────────────────────

private data class StandardLink(
    val badge: String,
    val title: String,
    val description: String,
    val url: String,
    val accent: Color,
)

private val ISO_STANDARD_LINKS = listOf(
    StandardLink("ISO 19152", "Land Administration Domain Model (LADM)", "International standard for cadastral field boundaries, parcels & land rights.", "https://www.iso.org/standard/81263.html", Color(0xFF0A5030)),
    StandardLink("ISO 6709", "Standard Geographic Coordinates", "Standard format for latitude, longitude & altitude representation in farm records.", "https://www.iso.org/standard/75147.html", Color(0xFF0D9488)),
    StandardLink("ISO 9261", "Agricultural Drip & Micro-Irrigation", "Emitter uniformity, flow rate and efficiency rules for precision farm watering.", "https://www.iso.org/standard/65638.html", Color(0xFF0284C7)),
    StandardLink("ISO 16075", "Treated Water Reuse for Irrigation", "Safe water quality guidelines for crop irrigation & groundwater protection.", "https://www.iso.org/standard/75806.html", Color(0xFF0EA5E9)),
    StandardLink("ISO 10390", "Soil Quality & pH Determination", "Standardized soil pH measurement supporting crop & fertilizer planning.", "https://www.iso.org/standard/75243.html", Color(0xFFB45309)),
    StandardLink("ISO 22000", "Food Safety & Crop Traceability", "Farm-to-market crop handling, treatment logging & harvest traceability.", "https://www.iso.org/standard/65464.html", Color(0xFF15803D)),
)

private val WATER_AND_LAND_PORTALS = listOf(
    StandardLink("SHC", "Soil Health Card Portal", "Check district soil lab reports, pH, NPK & micronutrient advisories.", "https://soilhealth.dac.gov.in/", Color(0xFFB45309)),
    StandardLink("PMKSY", "PMKSY Micro-Irrigation Subsidy", "Up to 55–90% subsidy for drip & sprinkler irrigation systems.", "https://pmksy.gov.in/", Color(0xFF0284C7)),
    StandardLink("WRIS", "India-WRIS Water Info System", "Reservoir, canal, rainfall & groundwater levels across basins.", "https://indiawris.gov.in/", Color(0xFF0EA5E9)),
    StandardLink("DoLR", "Digital Land Records (Bhulekh)", "Official RoR, Patta / 1-B, Adangal & cadastral map verification.", "https://dolr.gov.in/", Color(0xFF0A5030)),
    StandardLink("ICAR", "ICAR Crop & Water Advisories", "Research-backed crop calendars, varieties & irrigation schedules.", "https://icar.org.in/", Color(0xFF15803D)),
    StandardLink("PMFBY", "Crop Insurance (PMFBY)", "Official portal for crop loss reporting & seasonal coverage.", "https://pmfby.gov.in/", Color(0xFF7C3AED)),
    StandardLink("MANDI", "AGMARKNET Market Prices", "Daily mandi rates by district, crop & variety before harvest.", "https://agmarknet.gov.in/", Color(0xFFEA580C)),
)

private val WATER_SOURCES = listOf("borewell", "canal", "rainfed", "other")
private val CROP_STATUSES = listOf("Planned", "Planted", "Harvested", "Failed/Removed")
private val CROP_STAGES = listOf("Planted", "Established", "Growing", "Flowering/Fruiting", "Harvesting", "Completed")
private val CROP_UNITS = listOf("plants", "seeds", "trays")
private val CROP_SOURCES = listOf("nursery batch", "other nursery", "own seed")
private val TIMELINE_KINDS = listOf("watering", "fertilizer", "growth", "survival", "issue", "treatment", "harvest", "planting")

private fun waterSourceLabel(raw: String): String = when (raw) {
    "borewell" -> "Borewell"
    "canal" -> "Canal"
    "rainfed" -> "Rainfed"
    else -> "Other"
}

private fun waterSourceColor(raw: String): Color = when (raw) {
    "borewell" -> Color(0xFF0284C7)
    "canal" -> Color(0xFF0D9488)
    "rainfed" -> Color(0xFF16A34A)
    else -> Color(0xFF6366F1)
}

private fun waterSourceMapKind(raw: String): String = when (raw) {
    "borewell" -> "water_tank"
    "canal" -> "shade_net"
    "rainfed" -> "polyhouse"
    else -> "storage"
}

private fun waterSourceAdvice(raw: String): String = when (raw) {
    "borewell" -> "Best paired with drip lines (ISO 9261) to cut groundwater pumping by ~40%."
    "canal" -> "Check India-WRIS canal release schedules and store overflow in farm ponds."
    "rainfed" -> "Use mulching, contour bunding & drought-tolerant varieties during dry spells."
    else -> "Test source water pH & EC seasonally before fertigation (ISO 16075)."
}

private fun cropStatusColor(status: String): Color = when (status) {
    "Planned" -> Color(0xFF2563EB)
    "Planted" -> AccentGreen
    "Harvested" -> EmeraldPrimary
    "Failed/Removed" -> ErrorLight
    else -> EmeraldPrimary
}

private fun timelineKindLabel(kind: String): String = when (kind) {
    "watering" -> "Watering"
    "fertilizer" -> "Fertilizer"
    "growth" -> "Growth"
    "survival" -> "Survival"
    "issue" -> "Issue"
    "treatment" -> "Treatment"
    "harvest" -> "Harvest"
    "planting" -> "Planting"
    else -> kind.replaceFirstChar(Char::uppercase)
}

// ─── Pure Validation & Standards Export Helpers ─────────────────────────────

fun validateFieldBoundary(points: List<MapPointData>): String? {
    if (points.size < 3) return "Mark at least 3 corner points on the map or with GPS."
    if (points.map { it.lat to it.lng }.toSet().size != points.size) {
        return "Each corner must be distinct; do not repeat the first point."
    }
    val latSpan = points.maxOf { it.lat } - points.minOf { it.lat }
    val lngSpan = points.maxOf { it.lng } - points.minOf { it.lng }
    if (latSpan > 1.0 || lngSpan > 1.0) return "Boundary span is too large; check the marked corners."

    fun orient(a: MapPointData, b: MapPointData, c: MapPointData) =
        (b.lng - a.lng) * (c.lat - a.lat) - (b.lat - a.lat) * (c.lng - a.lng)

    fun onSeg(a: MapPointData, b: MapPointData, c: MapPointData) =
        c.lng in minOf(a.lng, b.lng)..maxOf(a.lng, b.lng) &&
            c.lat in minOf(a.lat, b.lat)..maxOf(a.lat, b.lat)

    fun crosses(a: MapPointData, b: MapPointData, c: MapPointData, d: MapPointData): Boolean {
        val x = orient(a, b, c)
        val y = orient(a, b, d)
        val z = orient(c, d, a)
        val w = orient(c, d, b)
        return (x * y < 0 && z * w < 0) ||
            (x == 0.0 && onSeg(a, b, c)) ||
            (y == 0.0 && onSeg(a, b, d)) ||
            (z == 0.0 && onSeg(c, d, a)) ||
            (w == 0.0 && onSeg(c, d, b))
    }

    val n = points.size
    for (i in 0 until n) {
        for (j in i + 1 until n) {
            if (j == i + 1 || (i == 0 && j == n - 1)) continue
            if (crosses(points[i], points[(i + 1) % n], points[j], points[(j + 1) % n])) {
                return "Boundary edges cross or overlap. Undo and mark corners in order around the field."
            }
        }
    }
    if (computeBoundaryAreaSqMeters(points) < 1.0) {
        return "Draw a field boundary with an area of at least 1 m²."
    }
    return null
}

fun formatIso6709(lat: Double, lng: Double): String {
    val latSign = if (lat >= 0) "+" else "-"
    val lngSign = if (lng >= 0) "+" else "-"
    return "$latSign${"%08.5f".format(abs(lat))}$lngSign${"%09.5f".format(abs(lng))}/"
}

private fun buildFieldsGeoJson(fields: List<FarmerFieldData>): String {
    val features = JSONArray()
    fields.forEach { f ->
        if (f.boundary.size < 3) return@forEach
        val ring = JSONArray()
        f.boundary.forEach { pt -> ring.put(JSONArray().put(pt.lng).put(pt.lat)) }
        val first = f.boundary.first()
        ring.put(JSONArray().put(first.lng).put(first.lat))
        val cLat = f.boundary.map { it.lat }.average()
        val cLng = f.boundary.map { it.lng }.average()
        val props = JSONObject()
            .put("id", f.id)
            .put("name", f.name)
            .put("location", f.location)
            .put("water_source", f.waterSource)
            .put("soil_notes", f.soilNotes)
            .put("area_m2", f.areaM2)
            .put("area_acres", "%.3f".format(f.areaM2 / 4046.8564).toDouble())
            .put("iso_6709", formatIso6709(cLat, cLng))
            .put("standard", "RFC 7946 / ISO 19152 LADM")
        features.put(
            JSONObject()
                .put("type", "Feature")
                .put("properties", props)
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))),
        )
    }
    return JSONObject()
        .put("type", "FeatureCollection")
        .put("name", "KrishiNest_Farmer_Fields")
        .put("features", features)
        .toString(2)
}

private fun csvEscape(raw: String): String {
    val safe = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r', '\n')) "'$raw" else raw
    return if (safe.contains(',') || safe.contains('"') || safe.contains('\n')) {
        "\"${safe.replace("\"", "\"\"")}\""
    } else safe
}

private fun buildCropsCsv(
    crops: List<FarmerCropData>,
    fields: List<FarmerFieldData>,
    plots: List<FarmerPlotData>,
): String {
    val fieldMap = fields.associateBy { it.id }
    val plotMap = plots.associateBy { it.id }
    val sb = StringBuilder()
    sb.appendLine("field,plot,crop,variety,status,stage,quantity,unit,alive_count,survival_percent,source,planting_date,expected_date,water_source,notes")
    crops.forEach { c ->
        val f = fieldMap[c.landId]
        val p = plotMap[c.plotId]
        sb.appendLine(
            listOf(
                f?.name.orEmpty(),
                p?.name.orEmpty(),
                c.crop,
                c.variety,
                c.status,
                c.stage.orEmpty(),
                c.quantity.toString(),
                c.unit,
                c.aliveCount?.toString().orEmpty(),
                c.survivalPercent?.toString().orEmpty(),
                c.source,
                c.plantingDate.orEmpty(),
                c.expectedDate.orEmpty(),
                f?.waterSource.orEmpty(),
                c.notes,
            ).joinToString(",") { csvEscape(it) },
        )
    }
    return sb.toString()
}

private fun openExternalUrl(context: Context, url: String, onError: (String) -> Unit) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        onError("No browser app available to open this link.")
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ─── Main Screen ────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerLandsTab(
    state: FarmerUiState,
    lowDataMode: Boolean,
    onRefresh: () -> Unit,
    onSearchPlaces: suspend (String) -> ApiResult<List<PlaceSearchResult>>,
    onSaveField: (
        existingId: String?,
        name: String,
        location: String,
        boundary: List<MapPointData>,
        waterSource: String,
        soilNotes: String,
        notes: String,
        revision: Int,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) -> Unit,
    onCreatePlot: (landId: String, name: String, area: Double, unit: String, onError: (String) -> Unit, onDone: () -> Unit) -> Unit,
    onUpdatePlot: (plotId: String, landId: String, name: String, area: Double, unit: String, revision: Int, onError: (String) -> Unit, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeletePlot: (plotId: String, revision: Int) -> Unit = { _, _ -> },
    onCreateCrop: (
        landId: String,
        plotId: String,
        crop: String,
        variety: String,
        status: String,
        plantingDate: String?,
        expectedDate: String?,
        quantity: Int,
        unit: String,
        source: String,
        notes: String,
        onError: (String) -> Unit,
        onDone: () -> Unit,
        stage: String?,
    ) -> Unit,
    onUpdateCrop: (
        cropId: String,
        landId: String,
        plotId: String,
        crop: String,
        variety: String,
        status: String,
        plantingDate: String?,
        expectedDate: String?,
        quantity: Int,
        unit: String,
        source: String,
        stage: String?,
        notes: String,
        revision: Int,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteCrop: (cropId: String, revision: Int) -> Unit = { _, _ -> },
    onImportCropsCsv: (landId: String, plotId: String, rows: List<ParsedFarmerCropRow>, onSummary: (String) -> Unit) -> Unit = { _, _, _, _ -> },
    onLoadTimeline: suspend (cropId: String) -> ApiResult<List<CropTimelineItem>>,
    onLoadHistory: suspend (cropId: String) -> ApiResult<List<CropHistoryItem>> = { ApiResult.Success(emptyList()) },
    onAddTimeline: suspend (cropId: String, kind: String, dateIso: String, notes: String, alive: Int?, health: String?, revision: Int) -> ApiResult<Unit>,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Fields & Map, 1=Plots & Crops, 2=Water & ISO

    // Map / Field Marking State
    var searchQuery by remember { mutableStateOf("") }
    var mapCenter by remember { mutableStateOf(MapPointData(17.385, 78.4867)) }
    var mapZoom by remember { mutableIntStateOf(16) }
    var mapLayer by remember { mutableStateOf(MapBaseLayer.SATELLITE) }
    var markMode by remember { mutableStateOf(true) } // true=tap adds corner, false=tap selects saved field
    var selectedFieldId by remember { mutableStateOf<String?>(null) }
    var editingFieldId by remember { mutableStateOf<String?>(null) }
    var editingFieldRevision by remember { mutableIntStateOf(0) }
    val draftBoundary = remember { mutableStateListOf<MapPointData>() }
    var fieldName by remember { mutableStateOf("") }
    var fieldLocation by remember { mutableStateOf("") }
    var soilNotes by remember { mutableStateOf("") }
    var fieldNotes by remember { mutableStateOf("") }
    var waterSource by remember { mutableStateOf("borewell") }
    var fieldErr by remember { mutableStateOf<String?>(null) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var savingField by remember { mutableStateOf(false) }

    // Plots & Crops Filter / Dialog State
    var cropStatusFilter by rememberSaveable { mutableStateOf("All") }
    var cropFieldFilter by rememberSaveable { mutableStateOf("ALL") }
    var csvNotice by remember { mutableStateOf<String?>(null) }
    var showPlotDialog by remember { mutableStateOf(false) }
    var editingPlot by remember { mutableStateOf<FarmerPlotData?>(null) }
    var deletePlotConfirm by remember { mutableStateOf<FarmerPlotData?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }
    var editingCrop by remember { mutableStateOf<FarmerCropData?>(null) }
    var prefillCropName by remember { mutableStateOf("") }
    var prefillCropNote by remember { mutableStateOf("") }
    var deleteCropConfirm by remember { mutableStateOf<FarmerCropData?>(null) }
    var timelineCrop by remember { mutableStateOf<FarmerCropData?>(null) }
    var timelineInitialKind by remember { mutableStateOf("watering") }
    var linkNotice by remember { mutableStateOf<String?>(null) }

    // Center map on first saved field once loaded
    LaunchedEffect(state.fields.size) {
        if (draftBoundary.isEmpty() && editingFieldId == null) {
            state.fields.firstOrNull()?.boundary?.takeIf { it.isNotEmpty() }?.let { pts ->
                mapCenter = MapPointData(pts.map { it.lat }.average(), pts.map { it.lng }.average())
            }
        }
    }

    fun clearFieldEditor() {
        editingFieldId = null
        editingFieldRevision = 0
        fieldName = ""
        fieldLocation = ""
        soilNotes = ""
        fieldNotes = ""
        waterSource = "borewell"
        draftBoundary.clear()
        fieldErr = null
        gpsStatus = null
    }

    fun loadFieldForEdit(f: FarmerFieldData) {
        editingFieldId = f.id
        editingFieldRevision = f.revision
        selectedFieldId = f.id
        fieldName = f.name
        fieldLocation = f.location
        soilNotes = f.soilNotes
        fieldNotes = f.notes
        waterSource = f.waterSource
        draftBoundary.clear()
        draftBoundary.addAll(f.boundary)
        markMode = true
        fieldErr = null
        if (f.boundary.isNotEmpty()) {
            mapCenter = MapPointData(f.boundary.map { it.lat }.average(), f.boundary.map { it.lng }.average())
            mapZoom = 17
        }
        segment = 0
    }

    fun zoomToField(f: FarmerFieldData) {
        selectedFieldId = f.id
        if (f.boundary.isNotEmpty()) {
            mapCenter = MapPointData(f.boundary.map { it.lat }.average(), f.boundary.map { it.lng }.average())
            mapZoom = 17
        }
        markMode = false
        segment = 0
    }

    @SuppressLint("MissingPermission")
    fun captureGpsCorner() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .firstNotNullOfOrNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
        if (loc != null) {
            val pt = MapPointData(loc.latitude, loc.longitude)
            draftBoundary.add(pt)
            mapCenter = pt
            mapZoom = 18
            val acc = if (loc.hasAccuracy()) " ±${loc.accuracy.roundToInt()}m" else ""
            gpsStatus = "Corner #${draftBoundary.size} marked$acc · ISO ${formatIso6709(pt.lat, pt.lng)}"
            fieldErr = null
        } else {
            gpsStatus = "No GPS fix yet — step outdoors or tap corners directly on the satellite map."
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) captureGpsCorner() else fieldErr = "Location permission is required for GPS boundary marking."
    }

    fun handleCropCsvUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                csvNotice = "Could not read CSV file. Save it as UTF-8 CSV and try again."
                return@launch
            }
            val targetPlot = if (cropFieldFilter != "ALL") {
                state.plots.firstOrNull { it.landId == cropFieldFilter } ?: state.plots.firstOrNull()
            } else state.plots.firstOrNull()
            val targetLand = targetPlot?.let { p -> state.fields.firstOrNull { it.id == p.landId } }
                ?: state.fields.firstOrNull()
            if (targetPlot == null || targetLand == null) {
                csvNotice = "Create at least 1 Field and 1 Plot before importing a Crop CSV."
                return@launch
            }
            parseFarmerCropCsvRows(raw)
                .onSuccess { rows ->
                    onImportCropsCsv(targetLand.id, targetPlot.id, rows) { summary ->
                        csvNotice = "$summary → ${targetLand.name} / ${targetPlot.name}"
                    }
                }
                .onFailure { err ->
                    csvNotice = err.message ?: "Invalid CSV format."
                }
        }
    }

    val cropCsvOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handleCropCsvUri(uri)
    }
    val cropCsvFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handleCropCsvUri(uri)
    }

    val existingPolygons = remember(state.fields) {
        state.fields.mapNotNull { f ->
            if (f.boundary.size < 3) null
            else MapStructureData(
                id = f.id,
                name = "${f.name} (${"%.2f".format(f.areaM2 / 4046.8564)} ac)",
                kind = waterSourceMapKind(f.waterSource),
                lat = f.boundary.map { it.lat }.average(),
                lng = f.boundary.map { it.lng }.average(),
                corners = f.boundary,
            )
        }
    }

    val totalAreaAcres = remember(state.fields) {
        state.fields.sumOf { it.areaM2 } / 4046.8564
    }
    val activeCropsCount = remember(state.crops) {
        state.crops.count { it.status in setOf("Planned", "Planted") }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Header + KPI summary + 3 Segments
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.fl_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = stringResource(R.string.fl_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { segment = 2 }) {
                        Icon(Icons.Filled.Link, contentDescription = "Water & ISRO Services", tint = EmeraldPrimary)
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = colors.primary)
                    }
                }

                // Compact 4-KPI strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LandKpiChip(value = "${"%.2f".format(totalAreaAcres)}", label = "Acres", modifier = Modifier.weight(1f))
                    LandKpiChip(value = "${state.fields.size}", label = "Fields", modifier = Modifier.weight(1f))
                    LandKpiChip(value = "${state.plots.size}", label = "Plots", modifier = Modifier.weight(1f))
                    LandKpiChip(value = "$activeCropsCount", label = "Active", modifier = Modifier.weight(1f))
                }

                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(selected = segment == 0, onClick = { segment = 0 }, text = { Text(stringResource(R.string.fl_tab_fields), maxLines = 1) })
                    Tab(selected = segment == 1, onClick = { segment = 1 }, text = { Text(stringResource(R.string.fl_tab_crops, state.crops.size), maxLines = 1) })
                    Tab(selected = segment == 2, onClick = { segment = 2 }, text = { Text(stringResource(R.string.fl_tab_isro), maxLines = 1) })
                }
            }
        }

        // Live Weather & Irrigation Advisory Strip
        state.weather?.let { w ->
            val holdWater = w.rainChancePercent >= 50
            val highHeat = w.tempC >= 35
            val bgColor = when {
                holdWater -> Color(0xFF0284C7).copy(alpha = 0.12f)
                highHeat -> Sun.copy(alpha = 0.16f)
                else -> AccentGreen.copy(alpha = 0.12f)
            }
            val fgColor = when {
                holdWater -> Color(0xFF0369A1)
                highHeat -> Color(0xFF92400E)
                else -> EmeraldPrimary
            }
            val advisory = when {
                holdWater -> "Rain likely (${w.rainChancePercent}%) · Pause irrigation & check drainage channels."
                highHeat -> "High heat (${w.tempC}°C) · Irrigate early morning or after 5 PM."
                else -> "${w.tempC}°C · Rain ${w.rainChancePercent}% · Ideal for scheduled watering & GPS marking."
            }
            Surface(color = bgColor, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(if (holdWater) Icons.Filled.WaterDrop else Icons.Filled.WbSunny, null, tint = fgColor, modifier = Modifier.size(16.dp))
                    Text(advisory, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = fgColor, maxLines = 2)
                }
            }
        }

        when (segment) {
            // ── SEGMENT 0: FIELDS & MAP ──
            0 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        PhotonPlaceSearchBox(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = onSearchPlaces,
                            onSelectPlace = { p ->
                                mapCenter = MapPointData(p.latitude, p.longitude)
                                mapZoom = 17
                                if (fieldLocation.isBlank()) fieldLocation = p.label.ifBlank { p.name }.take(120)
                            },
                        )
                    }

                    // Mode Toggle Chips (prevents stray corners while panning)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = markMode,
                                onClick = { markMode = true },
                                leadingIcon = { Icon(Icons.Filled.EditLocationAlt, null, Modifier.size(16.dp)) },
                                label = { Text(stringResource(R.string.fl_mode_mark)) },
                            )
                            FilterChip(
                                selected = !markMode,
                                onClick = { markMode = false },
                                leadingIcon = { Icon(Icons.Filled.PanTool, null, Modifier.size(16.dp)) },
                                label = { Text(stringResource(R.string.fl_mode_pan)) },
                            )
                            FilterChip(
                                selected = mapLayer == MapBaseLayer.SATELLITE,
                                onClick = {
                                    mapLayer = if (mapLayer == MapBaseLayer.SATELLITE) MapBaseLayer.STREET else MapBaseLayer.SATELLITE
                                },
                                leadingIcon = { Icon(Icons.Filled.Layers, null, Modifier.size(16.dp)) },
                                label = { Text(mapLayer.label) },
                            )
                        }
                    }

                    // Interactive Slippy Satellite / Street Map
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth().height(320.dp),
                        ) {
                            Box(Modifier.fillMaxSize()) {
                                NurserySlippyMapCanvas(
                                    center = mapCenter,
                                    zoom = mapZoom,
                                    layer = mapLayer,
                                    lowDataMode = lowDataMode,
                                    boundary = draftBoundary,
                                    structures = existingPolygons,
                                    selectedStructureId = selectedFieldId,
                                    markerPoint = draftBoundary.lastOrNull(),
                                    onCenterChanged = { mapCenter = it },
                                    onZoomChanged = { z, c -> mapZoom = z; mapCenter = c },
                                    onLayerChanged = { mapLayer = it },
                                    onMapTap = { pt, tapped ->
                                        if (!markMode && tapped != null) {
                                            selectedFieldId = tapped.id
                                            val match = state.fields.firstOrNull { it.id == tapped.id }
                                            gpsStatus = match?.let { "${it.name} · ${waterSourceLabel(it.waterSource)} · ${"%.2f".format(it.areaM2 / 4046.8564)} ac" }
                                        } else if (markMode) {
                                            draftBoundary.add(pt)
                                            fieldErr = null
                                            gpsStatus = "Corner #${draftBoundary.size} marked · ISO ${formatIso6709(pt.lat, pt.lng)}"
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                                ) {
                                    Text(
                                        text = if (markMode) "Tap map to mark corner #${draftBoundary.size + 1}" else "Tap field polygon to inspect",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    // GPS Boundary & Live Area Readout + Add/Edit Field Card
                    item {
                        val areaSqM = computeBoundaryAreaSqMeters(draftBoundary)
                        val isEditing = editingFieldId != null
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, if (isEditing) EmeraldPrimary else colors.outlineVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isEditing) "Edit Farm Field" else "Mark & Save New Field",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    if (isEditing || draftBoundary.isNotEmpty()) {
                                        TextButton(onClick = ::clearFieldEditor) { Text("Reset") }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        if (ok) captureGpsCorner() else runCatching { gpsPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                                ) {
                                    Icon(Icons.Filled.MyLocation, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.fl_walk_gps))
                                }

                                gpsStatus?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                }

                                Surface(color = colors.primaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = if (areaSqM >= 1.0) {
                                                    "${draftBoundary.size} corners · ${"%.2f".format(areaSqM / 4046.8564)} ac (${"%.3f".format(areaSqM / 10000.0)} ha)"
                                                } else {
                                                    "${draftBoundary.size} corner(s) — mark 3+ corners"
                                                },
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldPrimary,
                                            )
                                            if (areaSqM >= 1.0) {
                                                Text(
                                                    text = "${areaSqM.roundToInt()} m² · ISO 6709 centroid ready",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(enabled = draftBoundary.isNotEmpty(), onClick = { draftBoundary.removeAt(draftBoundary.lastIndex); fieldErr = null }) {
                                                Icon(Icons.AutoMirrored.Filled.Undo, "Undo corner", tint = EmeraldPrimary)
                                            }
                                            IconButton(enabled = draftBoundary.isNotEmpty(), onClick = { draftBoundary.clear(); fieldErr = null }) {
                                                Icon(Icons.Filled.Delete, "Clear corners", tint = ErrorLight)
                                            }
                                        }
                                    }
                                }

                                AppTextField(value = fieldName, onValueChange = { fieldName = it; fieldErr = null }, label = "Field name (e.g., East Plot)")
                                AppTextField(value = fieldLocation, onValueChange = { fieldLocation = it }, label = "Village / Survey No. (optional)")
                                Text("Water Source", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WATER_SOURCES.forEach { src ->
                                        FilterChip(
                                            selected = waterSource == src,
                                            onClick = { waterSource = src },
                                            leadingIcon = { Icon(Icons.Filled.WaterDrop, null, tint = waterSourceColor(src), modifier = Modifier.size(14.dp)) },
                                            label = { Text(waterSourceLabel(src)) },
                                        )
                                    }
                                }
                                Text(waterSourceAdvice(waterSource), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                AppTextField(value = soilNotes, onValueChange = { soilNotes = it }, label = "Soil notes (e.g., Red loam, pH 6.5, EC 0.4)")
                                AppTextField(value = fieldNotes, onValueChange = { fieldNotes = it }, label = "Irrigation / boundary notes (optional)")

                                fieldErr?.let {
                                    Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(10.dp))
                                    }
                                }

                                Button(
                                    enabled = state.isOnline && !savingField && fieldName.isNotBlank() && draftBoundary.size >= 3,
                                    onClick = {
                                        val boundaryErr = validateFieldBoundary(draftBoundary)
                                        if (boundaryErr != null) {
                                            fieldErr = boundaryErr
                                            return@Button
                                        }
                                        savingField = true
                                        fieldErr = null
                                        onSaveField(
                                            editingFieldId,
                                            fieldName.trim(),
                                            fieldLocation.trim(),
                                            draftBoundary.toList(),
                                            waterSource,
                                            soilNotes.trim(),
                                            fieldNotes.trim(),
                                            editingFieldRevision,
                                            { err -> savingField = false; fieldErr = err },
                                            { savingField = false; clearFieldEditor() },
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    if (savingField) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = when {
                                            savingField -> "Saving field…"
                                            !state.isOnline -> "Offline — Connect to save"
                                            isEditing -> stringResource(R.string.fl_update_field)
                                            else -> stringResource(R.string.fl_save_field)
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // Saved Fields Directory
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.fl_saved_fields, state.fields.size), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (state.fields.isNotEmpty()) {
                                TextButton(onClick = {
                                    val geo = buildFieldsGeoJson(state.fields)
                                    PrintAndShareHelper.shareBytes(context, "krishinest-fields.geojson", "application/geo+json", geo.toByteArray(Charsets.UTF_8), "Farmer Fields GeoJSON")
                                }) {
                                    Icon(Icons.Filled.Share, null, Modifier.size(16.dp))
                                    Text(" Export GeoJSON")
                                }
                            }
                        }
                    }

                    if (state.fields.isEmpty()) {
                        item {
                            Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No saved fields yet. Tap 3+ corners on the satellite map above or walk your GPS boundary to register your first field.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(state.fields, key = { it.id }) { f ->
                            val isSelected = selectedFieldId == f.id
                            val plotCount = state.plots.count { it.landId == f.id }
                            val cropCount = state.crops.count { it.landId == f.id }
                            val wColor = waterSourceColor(f.waterSource)
                            val cLat = if (f.boundary.isNotEmpty()) f.boundary.map { it.lat }.average() else 0.0
                            val cLng = if (f.boundary.isNotEmpty()) f.boundary.map { it.lng }.average() else 0.0
                            val isoCoord = formatIso6709(cLat, cLng)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = colors.surface),
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) EmeraldPrimary else colors.outlineVariant),
                                modifier = Modifier.fillMaxWidth().clickable { zoomToField(f) },
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(f.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (f.location.isNotBlank()) Text(f.location, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Surface(color = wColor.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                                            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Filled.WaterDrop, null, tint = wColor, modifier = Modifier.size(12.dp))
                                                Text(waterSourceLabel(f.waterSource), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = wColor)
                                            }
                                        }
                                    }
                                    Text(
                                        "${"%.2f".format(f.areaM2 / 4046.8564)} ac · ${f.areaM2.roundToInt()} m² · $plotCount plot(s) · $cropCount crop(s)",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldPrimary,
                                    )
                                    if (f.soilNotes.isNotBlank()) {
                                        Text("Soil: ${f.soilNotes}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                    }
                                    Text("ISO 6709: $isoCoord · ${f.boundary.size} corners", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { zoomToField(f) }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                            Icon(Icons.Filled.LocationOn, null, Modifier.size(15.dp)); Text(" Zoom")
                                        }
                                        OutlinedButton(onClick = { loadFieldForEdit(f) }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                            Icon(Icons.Filled.Edit, null, Modifier.size(15.dp)); Text(" Edit")
                                        }
                                        OutlinedButton(onClick = {
                                            copyToClipboard(context, f.name, isoCoord)
                                            gpsStatus = "Copied ISO 6709 coordinates: $isoCoord"
                                        }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(15.dp)); Text(" Coords")
                                        }
                                        OutlinedButton(onClick = {
                                            val geo = buildFieldsGeoJson(listOf(f))
                                            val slug = f.name.lowercase().replace(Regex("[^a-z0-9]+"), "-")
                                            PrintAndShareHelper.shareBytes(context, "$slug.geojson", "application/geo+json", geo.toByteArray(Charsets.UTF_8), "${f.name} GeoJSON")
                                        }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                            Icon(Icons.Filled.Share, null, Modifier.size(15.dp)); Text(" GeoJSON")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── SEGMENT 1: PLOTS & CROPS ──
            1 -> {
                val fieldMap = remember(state.fields) { state.fields.associateBy { it.id } }
                val plotMap = remember(state.plots) { state.plots.associateBy { it.id } }
                val filteredPlots = remember(state.plots, cropFieldFilter) {
                    if (cropFieldFilter == "ALL") state.plots else state.plots.filter { it.landId == cropFieldFilter }
                }
                val filteredCrops = remember(state.crops, cropFieldFilter, cropStatusFilter) {
                    state.crops.filter { c ->
                        (cropFieldFilter == "ALL" || c.landId == cropFieldFilter) &&
                            (cropStatusFilter == "All" || c.status == cropStatusFilter)
                    }
                }

                PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Actions + CSV Controls
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        enabled = state.fields.isNotEmpty() && state.isOnline,
                                        onClick = { editingPlot = null; showPlotDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(" " + stringResource(R.string.fl_add_plot))
                                    }
                                    Button(
                                        enabled = state.fields.isNotEmpty() && state.plots.isNotEmpty() && state.isOnline,
                                        onClick = {
                                            editingCrop = null
                                            prefillCropName = ""
                                            prefillCropNote = ""
                                            showCropDialog = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Eco, null, Modifier.size(16.dp)); Text(" " + stringResource(R.string.fl_add_crop))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                    OutlinedButton(
                                        onClick = {
                                            val tpl = "crop,variety,quantity,status,planting_date\nTomato,Arka Rakshak,500,Planted,${LocalDate.now()}\nChilli,Teja S-17,800,Planned,${LocalDate.now().plusDays(14)}\n"
                                            PrintAndShareHelper.shareBytes(context, "farmer-crops-template.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(tpl), "Farmer Crop CSV Template")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) { Icon(Icons.Filled.Download, null, Modifier.size(15.dp)); Text(" Template") }
                                    OutlinedButton(
                                        enabled = state.fields.isNotEmpty() && state.plots.isNotEmpty() && state.isOnline,
                                        onClick = {
                                            val ok = runCatching {
                                                cropCsvOpenLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/csv", "application/vnd.ms-excel", "text/plain", "application/octet-stream"))
                                            }.isSuccess || runCatching { cropCsvFallbackLauncher.launch("*/*") }.isSuccess
                                            if (!ok) csvNotice = "No file picker app available on this device."
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) { Icon(Icons.Filled.UploadFile, null, Modifier.size(15.dp)); Text(" Import CSV") }
                                    OutlinedButton(
                                        enabled = state.crops.isNotEmpty(),
                                        onClick = {
                                            val csv = buildCropsCsv(state.crops, state.fields, state.plots)
                                            PrintAndShareHelper.shareBytes(context, "krishinest-crops-ledger.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(csv), "Crops Ledger CSV")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) { Icon(Icons.Filled.Share, null, Modifier.size(15.dp)); Text(" Export CSV") }
                                }
                                csvNotice?.let { msg ->
                                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(msg, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { csvNotice = null }) { Text("OK") }
                                        }
                                    }
                                }
                                if (state.fields.isEmpty()) {
                                    Surface(color = Sun.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("Start in the Fields & Map tab to save your first field boundary before adding plots and crops.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF8C5A00), modifier = Modifier.padding(12.dp))
                                    }
                                }
                            }
                        }

                        // Field filter chips
                        if (state.fields.isNotEmpty()) {
                            item {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(selected = cropFieldFilter == "ALL", onClick = { cropFieldFilter = "ALL" }, label = { Text("All Fields") })
                                    state.fields.forEach { f ->
                                        FilterChip(selected = cropFieldFilter == f.id, onClick = { cropFieldFilter = f.id }, label = { Text(f.name, maxLines = 1) })
                                    }
                                }
                            }
                        }

                        // Plots strip (Edit & Delete plots!)
                        if (filteredPlots.isNotEmpty()) {
                            item {
                                Text("Plots (${filteredPlots.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredPlots.forEach { p ->
                                        val parent = fieldMap[p.landId]?.name ?: "Field"
                                        val cCount = state.crops.count { it.plotId == p.id }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.surface,
                                            border = BorderStroke(1.dp, colors.outlineVariant),
                                            modifier = Modifier.width(190.dp),
                                        ) {
                                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Text(p.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                    IconButton(onClick = { editingPlot = p; showPlotDialog = true }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Filled.Edit, "Edit plot", tint = colors.primary, modifier = Modifier.size(15.dp))
                                                    }
                                                    IconButton(onClick = { deletePlotConfirm = p }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Filled.Delete, "Delete plot", tint = ErrorLight, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                                Text("$parent · ${p.area} ${p.unit}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
                                                Text("$cCount crop record(s)", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Crop status filters
                        item {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (listOf("All") + CROP_STATUSES).forEach { st ->
                                    FilterChip(selected = cropStatusFilter == st, onClick = { cropStatusFilter = st }, label = { Text(st, maxLines = 1) })
                                }
                            }
                        }

                        if (filteredCrops.isEmpty()) {
                            item {
                                Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (state.crops.isEmpty()) "No crop records yet. Add a plot and tap + Add Crop (or import a CSV)."
                                        else "No crops match the selected filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            items(filteredCrops, key = { it.id }) { c ->
                                val f = fieldMap[c.landId]
                                val p = plotMap[c.plotId]
                                val stColor = cropStatusColor(c.status)
                                val survivalPct = c.survivalPercent?.toFloat()
                                val survColor = when {
                                    survivalPct == null -> AccentGreen
                                    survivalPct >= 80f -> AccentGreen
                                    survivalPct >= 50f -> Sun
                                    else -> ErrorLight
                                }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    "${c.crop}${if (c.variety.isNotBlank()) " · ${c.variety}" else ""}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                )
                                                Text(
                                                    "${f?.name ?: "Field"} › ${p?.name ?: "Plot"} · ${c.quantity} ${c.unit} · ${c.source}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                                                Text(c.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = stColor, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            c.stage?.takeIf { it.isNotBlank() }?.let { st ->
                                                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                    Text("Stage: $st", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                                }
                                            }
                                            val dateText = c.plantingDate?.let { "Planted $it" }
                                                ?: c.expectedDate?.let { "Expected $it" }
                                                ?: ""
                                            if (dateText.isNotBlank()) Text(dateText, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }

                                        // Survival Bar when logged
                                        if (survivalPct != null && c.aliveCount != null) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Survival: ${c.aliveCount} / ${c.quantity} ${c.unit}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = survColor)
                                                    Text("${"%.1f".format(survivalPct)}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = survColor)
                                                }
                                                LinearProgressIndicator(
                                                    progress = { (survivalPct / 100f).coerceIn(0f, 1f) },
                                                    color = survColor,
                                                    trackColor = colors.outlineVariant.copy(alpha = 0.45f),
                                                    strokeCap = StrokeCap.Round,
                                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                                                )
                                            }
                                        }

                                        if (c.notes.isNotBlank()) {
                                            Text(c.notes, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }

                                        // Quick Actions Row
                                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (c.status != "Planned") {
                                                OutlinedButton(
                                                    onClick = { timelineInitialKind = "watering"; timelineCrop = c },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                ) {
                                                    Icon(Icons.Filled.WaterDrop, null, tint = Color(0xFF0284C7), modifier = Modifier.size(14.dp))
                                                    Text(" Water", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { timelineInitialKind = "survival"; timelineCrop = c },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                ) {
                                                    Icon(Icons.Filled.Timeline, null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                                    Text(" Timeline", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { editingCrop = c; showCropDialog = true },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Filled.Edit, null, Modifier.size(14.dp))
                                                Text(" Edit", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = { deleteCropConfirm = c },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Filled.Delete, null, tint = ErrorLight, modifier = Modifier.size(14.dp))
                                                Text(" Delete", color = ErrorLight, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── SEGMENT 2: WATER, BOREWELL, ISRO & CROP PLANNING ──
            2 -> {
                val waterCounts = remember(state.fields) {
                    WATER_SOURCES.associate { src -> waterSourceLabel(src) to state.fields.count { it.waterSource == src } }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        IsroHeroBanner(
                            fieldsCount = state.fields.size,
                            totalAcres = totalAreaAcres,
                            waterCounts = waterCounts,
                        )
                    }

                    linkNotice?.let { msg ->
                        item {
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { linkNotice = null }) { Text("OK") }
                                }
                            }
                        }
                    }

                    // Interactive Borewell & Water Check Planner
                    item {
                        BorewellWaterCheckCard(
                            fields = state.fields,
                            weather = state.weather,
                            onCopyCoords = { txt ->
                                copyToClipboard(context, "Field Coordinates", txt)
                                linkNotice = "Copied coordinates ($txt) — paste in ISRO Bhuvan search."
                            },
                            onOpenUrl = { url -> openExternalUrl(context, url) { linkNotice = it } },
                        )
                    }

                    // Interactive Land & Crop Planning Guide
                    item {
                        CropAndLandPlannerCard(
                            canAddPlannedCrop = state.fields.isNotEmpty() && state.plots.isNotEmpty() && state.isOnline,
                            onPlanCrop = { name, note ->
                                editingCrop = null
                                prefillCropName = name
                                prefillCropNote = note
                                segment = 1
                                showCropDialog = true
                            },
                        )
                    }

                    // ISRO Satellite & Groundwater Services
                    item {
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(R.string.fl_sec_isro_services), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    items(ISRO_GROUNDWATER_AND_SAT_LINKS, key = { it.badge }) { item ->
                        IsroReferenceLinkCard(item = item, onOpen = { openExternalUrl(context, item.url) { linkNotice = it } })
                    }

                    // Official India Water, Weather & Land Portals
                    item {
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(R.string.fl_sec_portals), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    items(AGRO_WATER_PORTAL_LINKS, key = { it.badge }) { item ->
                        IsroReferenceLinkCard(item = item, onOpen = { openExternalUrl(context, item.url) { linkNotice = it } })
                    }

                    // Standards Data Exports
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Spatial & Crop Data Exports", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Export GPS polygons (GeoJSON for Bhuvan/QGIS) or crops ledger (ISO-8601 CSV).", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        enabled = state.fields.isNotEmpty(),
                                        onClick = {
                                            val geo = buildFieldsGeoJson(state.fields)
                                            PrintAndShareHelper.shareBytes(context, "krishinest-fields.geojson", "application/geo+json", geo.toByteArray(Charsets.UTF_8), "Fields GeoJSON")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Share, null, Modifier.size(16.dp))
                                        Text(" GeoJSON")
                                    }
                                    OutlinedButton(
                                        enabled = state.crops.isNotEmpty(),
                                        onClick = {
                                            val csv = buildCropsCsv(state.crops, state.fields, state.plots)
                                            PrintAndShareHelper.shareBytes(context, "krishinest-crops-ledger.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(csv), "Crops Ledger CSV")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                                        Text(" Crops CSV")
                                    }
                                }
                            }
                        }
                    }

                    // ISO Standards Reference Section
                    item {
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(R.string.fl_sec_iso_standards), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    items(ISO_STANDARD_LINKS, key = { it.badge }) { item ->
                        ReferenceLinkCard(item = item, onOpen = { openExternalUrl(context, item.url) { linkNotice = it } })
                    }
                }
            }
        }
    }

    // ─── Dialogs & Sheets ───────────────────────────────────────────────────

    if (showPlotDialog) {
        PlotEditorDialog(
            fields = state.fields,
            existing = editingPlot,
            defaultLandId = if (cropFieldFilter != "ALL") cropFieldFilter else state.fields.firstOrNull()?.id.orEmpty(),
            onDismiss = { showPlotDialog = false; editingPlot = null },
            onSave = { landId, name, area, unit, onErr, onDone ->
                val ex = editingPlot
                if (ex == null) onCreatePlot(landId, name, area, unit, onErr, onDone)
                else onUpdatePlot(ex.id, ex.landId, name, area, unit, ex.revision, onErr, onDone)
            },
        )
    }

    deletePlotConfirm?.let { p ->
        AlertDialog(
            onDismissRequest = { deletePlotConfirm = null },
            title = { Text("Delete plot \"${p.name}\"?") },
            text = { Text("A plot can only be deleted if no active crop records remain inside it.") },
            dismissButton = { TextButton(onClick = { deletePlotConfirm = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlot(p.id, p.revision)
                        deletePlotConfirm = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = ErrorLight),
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showCropDialog) {
        CropEditorDialog(
            fields = state.fields,
            plots = state.plots,
            existing = editingCrop,
            defaultLandId = if (cropFieldFilter != "ALL") cropFieldFilter else state.fields.firstOrNull()?.id.orEmpty(),
            initialCropName = prefillCropName,
            initialNotes = prefillCropNote,
            initialStatus = if (prefillCropName.isNotBlank()) "Planned" else "Planted",
            onDismiss = {
                showCropDialog = false
                editingCrop = null
                prefillCropName = ""
                prefillCropNote = ""
            },
            onSave = { landId, plotId, crop, variety, status, plantDate, expDate, qty, unit, source, stage, notes, onErr, onDone ->
                val ex = editingCrop
                if (ex == null) {
                    onCreateCrop(landId, plotId, crop, variety, status, plantDate, expDate, qty, unit, source, notes, onErr, onDone, stage)
                } else {
                    onUpdateCrop(ex.id, landId, plotId, crop, variety, status, plantDate, expDate, qty, unit, source, stage, notes, ex.revision, onErr, onDone)
                }
            },
        )
    }

    deleteCropConfirm?.let { c ->
        AlertDialog(
            onDismissRequest = { deleteCropConfirm = null },
            title = { Text("Delete \"${c.crop}\"?") },
            text = { Text("This marks the crop record as deleted in your farm history.") },
            dismissButton = { TextButton(onClick = { deleteCropConfirm = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCrop(c.id, c.revision)
                        deleteCropConfirm = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = ErrorLight),
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
        )
    }

    timelineCrop?.let { rawCrop ->
        val liveCrop = state.crops.firstOrNull { it.id == rawCrop.id } ?: rawCrop
        CropTimelineAndHistorySheet(
            crop = liveCrop,
            initialKind = timelineInitialKind,
            onLoadTimeline = onLoadTimeline,
            onLoadHistory = onLoadHistory,
            onAddTimeline = onAddTimeline,
            onRefresh = onRefresh,
            onDismiss = { timelineCrop = null },
        )
    }
}

@Composable
private fun LandKpiChip(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.primaryContainer.copy(alpha = 0.7f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldPrimary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ReferenceLinkCard(item: StandardLink, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = item.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = item.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.description, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 2)
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open link", tint = colors.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PlotEditorDialog(
    fields: List<FarmerFieldData>,
    existing: FarmerPlotData?,
    defaultLandId: String,
    onDismiss: () -> Unit,
    onSave: (landId: String, name: String, area: Double, unit: String, onErr: (String) -> Unit, onDone: () -> Unit) -> Unit,
) {
    var landId by remember { mutableStateOf(existing?.landId ?: defaultLandId.ifBlank { fields.firstOrNull()?.id.orEmpty() }) }
    var pName by remember { mutableStateOf(existing?.name.orEmpty()) }
    var pArea by remember { mutableStateOf(existing?.area?.toString() ?: "500") }
    var pUnit by remember { mutableStateOf(existing?.unit ?: "sqm") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (existing == null) "Add Plot" else "Edit Plot") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (existing == null) {
                    Text("Field", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fields.forEach { f ->
                            FilterChip(selected = landId == f.id, onClick = { landId = f.id }, label = { Text(f.name) })
                        }
                    }
                }
                AppTextField(value = pName, onValueChange = { pName = it; err = null }, label = "Plot name (e.g., Block A)")
                AppTextField(value = pArea, onValueChange = { pArea = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = "Area", keyboardType = KeyboardType.Decimal)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("sqm", "acre", "hectare").forEach { u ->
                        FilterChip(selected = pUnit == u, onClick = { pUnit = u }, label = { Text(u) })
                    }
                }
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            TextButton(
                enabled = !busy && pName.isNotBlank() && (pArea.toDoubleOrNull() ?: 0.0) > 0 && landId.isNotBlank(),
                onClick = {
                    busy = true
                    err = null
                    onSave(landId, pName.trim(), pArea.toDoubleOrNull() ?: 100.0, pUnit,
                        { e -> busy = false; err = e },
                        { busy = false; onDismiss() },
                    )
                },
            ) { Text(if (busy) "Saving…" else "Save", fontWeight = FontWeight.Bold) }
        },
    )
}

@Composable
private fun CropEditorDialog(
    fields: List<FarmerFieldData>,
    plots: List<FarmerPlotData>,
    existing: FarmerCropData?,
    defaultLandId: String,
    initialCropName: String = "",
    initialNotes: String = "",
    initialStatus: String = "Planted",
    onDismiss: () -> Unit,
    onSave: (
        landId: String,
        plotId: String,
        crop: String,
        variety: String,
        status: String,
        plantDate: String?,
        expDate: String?,
        qty: Int,
        unit: String,
        source: String,
        stage: String?,
        notes: String,
        onErr: (String) -> Unit,
        onDone: () -> Unit,
    ) -> Unit,
) {
    var selectedPlotId by remember {
        mutableStateOf(
            existing?.plotId
                ?: plots.firstOrNull { it.landId == defaultLandId }?.id
                ?: plots.firstOrNull()?.id.orEmpty(),
        )
    }
    val selectedLandId = plots.firstOrNull { it.id == selectedPlotId }?.landId
        ?: existing?.landId
        ?: fields.firstOrNull()?.id.orEmpty()
    var cropName by remember { mutableStateOf(existing?.crop ?: initialCropName) }
    var variety by remember { mutableStateOf(existing?.variety.orEmpty()) }
    var status by remember { mutableStateOf(existing?.status ?: initialStatus) }
    var stage by remember { mutableStateOf(existing?.stage ?: "Planted") }
    var qty by remember { mutableStateOf(existing?.quantity?.toString() ?: "200") }
    var unit by remember { mutableStateOf(existing?.unit ?: "plants") }
    var source by remember { mutableStateOf(existing?.source ?: "nursery batch") }
    var dateIso by remember {
        mutableStateOf(
            when {
                existing?.status == "Planned" -> existing.expectedDate ?: LocalDate.now().plusDays(14).toString()
                existing != null -> existing.plantingDate ?: LocalDate.now().toString()
                initialStatus == "Planned" -> LocalDate.now().plusDays(14).toString()
                else -> LocalDate.now().toString()
            },
        )
    }
    var notes by remember { mutableStateOf(existing?.notes ?: initialNotes) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val availableStatuses = remember(existing) {
        when {
            existing == null -> CROP_STATUSES
            existing.status != "Planned" -> CROP_STATUSES.filterNot { it == "Planned" }
            else -> CROP_STATUSES
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (existing == null) "Add Crop Record" else "Edit Crop Record") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Plot", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    plots.forEach { p ->
                        FilterChip(selected = selectedPlotId == p.id, onClick = { selectedPlotId = p.id }, label = { Text(p.name) })
                    }
                }
                AppTextField(value = cropName, onValueChange = { cropName = it; err = null }, label = "Crop name (e.g., Chilli)")
                AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety (optional)")
                Text("Status", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableStatuses.forEach { st ->
                        FilterChip(selected = status == st, onClick = {
                            status = st
                            if (st == "Planned" && dateIso <= LocalDate.now().toString()) {
                                dateIso = LocalDate.now().plusDays(14).toString()
                            } else if (st != "Planned" && dateIso > LocalDate.now().toString()) {
                                dateIso = LocalDate.now().toString()
                            }
                        }, label = { Text(st) })
                    }
                }
                AppTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it; err = null },
                    label = if (status == "Planned") "Expected planting date (YYYY-MM-DD)" else "Planting date (YYYY-MM-DD)",
                )
                AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = "Quantity", keyboardType = KeyboardType.Number)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CROP_UNITS.forEach { u ->
                        FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                    }
                }
                Text("Seed / Plant Source", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CROP_SOURCES.forEach { s ->
                        FilterChip(selected = source == s, onClick = { source = s }, label = { Text(s.replaceFirstChar(Char::uppercase)) })
                    }
                }
                if (status != "Planned") {
                    Text("Growth Stage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CROP_STAGES.forEach { sg ->
                            FilterChip(selected = stage == sg, onClick = { stage = sg }, label = { Text(sg) })
                        }
                    }
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (spacing, irrigation, etc.)")
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            TextButton(
                enabled = !busy && cropName.isNotBlank() && selectedPlotId.isNotBlank() && (qty.toIntOrNull() ?: 0) > 0,
                onClick = {
                    val dateOk = dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
                    if (!dateOk) {
                        err = "Use YYYY-MM-DD date format."
                        return@TextButton
                    }
                    if (status != "Planned" && dateIso > LocalDate.now().toString()) {
                        err = "Planting date cannot be in the future."
                        return@TextButton
                    }
                    busy = true
                    err = null
                    onSave(
                        selectedLandId,
                        selectedPlotId,
                        cropName.trim(),
                        variety.trim(),
                        status,
                        if (status != "Planned") dateIso else null,
                        if (status == "Planned") dateIso else null,
                        qty.toIntOrNull() ?: 100,
                        unit,
                        source,
                        if (status == "Planned") null else stage,
                        notes.trim(),
                        { e -> busy = false; err = e },
                        { busy = false; onDismiss() },
                    )
                },
            ) { Text(if (busy) "Saving…" else "Save", fontWeight = FontWeight.Bold) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CropTimelineAndHistorySheet(
    crop: FarmerCropData,
    initialKind: String,
    onLoadTimeline: suspend (cropId: String) -> ApiResult<List<CropTimelineItem>>,
    onLoadHistory: suspend (cropId: String) -> ApiResult<List<CropHistoryItem>>,
    onAddTimeline: suspend (cropId: String, kind: String, dateIso: String, notes: String, alive: Int?, health: String?, revision: Int) -> ApiResult<Unit>,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var sheetTab by remember { mutableIntStateOf(0) } // 0=Timeline, 1=History
    var events by remember { mutableStateOf<List<CropTimelineItem>>(emptyList()) }
    var history by remember { mutableStateOf<List<CropHistoryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    var kind by remember(initialKind) { mutableStateOf(initialKind) }
    var dateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var aliveCount by remember(crop.aliveCount, crop.quantity) { mutableStateOf((crop.aliveCount ?: crop.quantity).toString()) }
    var healthStatus by remember { mutableStateOf("healthy") }
    var notes by remember { mutableStateOf("") }

    suspend fun reloadAll() {
        loading = true
        (onLoadTimeline(crop.id) as? ApiResult.Success)?.data?.let { events = it }
        (onLoadHistory(crop.id) as? ApiResult.Success)?.data?.let { history = it }
        loading = false
    }

    LaunchedEffect(crop.id) { reloadAll() }

    val lastWatered = remember(events) { events.firstOrNull { it.kind == "watering" }?.date }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("${crop.crop} — Water, Survival & Logs", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text("Rev ${crop.revision}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                lastWatered?.let {
                    Surface(color = Color(0xFF0284C7).copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                        Text("Last watered: $it", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0284C7), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                crop.survivalPercent?.let { pct ->
                    Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text("Survival: ${"%.1f".format(pct)}%", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            PrimaryTabRow(selectedTabIndex = sheetTab) {
                Tab(selected = sheetTab == 0, onClick = { sheetTab = 0 }, text = { Text("Log & Timeline (${events.size})") })
                Tab(selected = sheetTab == 1, onClick = { sheetTab = 1 }, text = { Text("History (${history.size})") })
            }

            if (sheetTab == 0) {
                Text("Event Type", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TIMELINE_KINDS.forEach { k ->
                        FilterChip(selected = kind == k, onClick = { kind = k; err = null }, label = { Text(timelineKindLabel(k)) })
                    }
                }
                AppTextField(value = dateIso, onValueChange = { dateIso = it; err = null }, label = "Date (YYYY-MM-DD, today or earlier)")
                if (kind == "survival") {
                    AppTextField(value = aliveCount, onValueChange = { aliveCount = it.filter(Char::isDigit); err = null }, label = "Alive count (max ${crop.quantity})", keyboardType = KeyboardType.Number)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("healthy", "stressed", "diseased").forEach { hs ->
                            FilterChip(selected = healthStatus == hs, onClick = { healthStatus = hs }, label = { Text(hs.replaceFirstChar(Char::uppercase)) })
                        }
                    }
                }
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Notes (e.g., 2h drip, neem spray, leaf curl)")
                err?.let {
                    Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                            if (it.contains("changed", ignoreCase = true) || it.contains("409")) {
                                TextButton(onClick = { onRefresh(); scope.launch { reloadAll() } }) { Text("Reload latest revision") }
                            }
                        }
                    }
                }
                Button(
                    enabled = !saving && crop.status != "Planned",
                    onClick = {
                        if (!dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) || dateIso > LocalDate.now().toString()) {
                            err = "Enter a valid YYYY-MM-DD date (not in the future)."
                            return@Button
                        }
                        val aliveVal = if (kind == "survival") aliveCount.toIntOrNull() else null
                        if (kind == "survival" && (aliveVal == null || aliveVal > crop.quantity)) {
                            err = "Alive count must be between 0 and ${crop.quantity}."
                            return@Button
                        }
                        scope.launch {
                            saving = true
                            err = null
                            when (
                                val res = onAddTimeline(
                                    crop.id,
                                    kind,
                                    dateIso,
                                    notes.trim(),
                                    aliveVal,
                                    if (kind == "survival") healthStatus else null,
                                    crop.revision,
                                )
                            ) {
                                is ApiResult.Success -> {
                                    notes = ""
                                    reloadAll()
                                }
                                is ApiResult.Error -> err = res.message
                            }
                            saving = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(if (saving) "Saving…" else "Log ${timelineKindLabel(kind)}", fontWeight = FontWeight.Bold)
                }

                HorizontalDivider()
                if (loading && events.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp)) }
                } else if (events.isEmpty()) {
                    Text("No field observations logged yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    events.forEach { ev ->
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(timelineKindLabel(ev.kind), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    Text(ev.date, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                ev.aliveCount?.let {
                                    Text("$it alive · ${ev.healthStatus.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                                }
                                if (ev.notes.isNotBlank()) Text(ev.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            } else {
                if (loading && history.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(22.dp)) }
                } else if (history.isEmpty()) {
                    Text("No change history yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    history.forEach { h ->
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(h.summary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(h.changedAt.take(19).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
