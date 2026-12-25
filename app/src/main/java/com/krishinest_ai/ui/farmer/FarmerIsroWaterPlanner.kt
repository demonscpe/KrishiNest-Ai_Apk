package com.krishinest_ai.ui.farmer

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.FarmerFieldData
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlin.math.roundToInt

// ─── Verified Official ISRO / NRSC / CGWB / IMD Service Links ────────────────

data class IsroPortalLink(
    val badge: String,
    val title: String,
    val description: String,
    val url: String,
    val accent: Color,
)

val ISRO_GROUNDWATER_AND_SAT_LINKS = listOf(
    IsroPortalLink(
        badge = "BHUVAN GW",
        title = "ISRO Bhuvan-Bhujal (Groundwater & Borewell)",
        description = "1:50,000 hydrogeomorphology maps, fracture zones, borewell prospects, expected depth & yield.",
        url = "https://bhuvan-app1.nrsc.gov.in/gwis/",
        accent = Color(0xFF0284C7),
    ),
    IsroPortalLink(
        badge = "IN-GRES",
        title = "CGWB / IIT-H Aquifer & Borewell Safety",
        description = "Check whether your mandal/block groundwater is Safe, Semi-critical, Critical or Over-exploited.",
        url = "https://ingres.iith.ac.in",
        accent = Color(0xFF0369A1),
    ),
    IsroPortalLink(
        badge = "BHUVAN",
        title = "ISRO Bhuvan Land Use & Crop Maps",
        description = "Satellite village maps, soil/wasteland layers & crop sown area monitoring from NRSC.",
        url = "https://bhuvan.nrsc.gov.in",
        accent = Color(0xFF0A5030),
    ),
    IsroPortalLink(
        badge = "VEDAS",
        title = "ISRO VEDAS Crop & Soil Moisture",
        description = "Earth observation analytics for crop health (NDVI), drought watch & soil moisture.",
        url = "https://vedas.sac.gov.in",
        accent = Color(0xFF15803D),
    ),
    IsroPortalLink(
        badge = "MOSDAC",
        title = "ISRO MOSDAC Satellite Weather & Rain",
        description = "Satellite monsoon tracking, heavy-rain alerts, solar & agro-meteorology products.",
        url = "https://www.mosdac.gov.in",
        accent = Color(0xFF0D9488),
    ),
    IsroPortalLink(
        badge = "BHOONIDHI",
        title = "ISRO Bhoonidhi Satellite Imagery",
        description = "Browse multi-date Resourcesat / Cartosat imagery for long-term land & plot planning.",
        url = "https://bhoonidhi.nrsc.gov.in",
        accent = Color(0xFF4F46E5),
    ),
)

val AGRO_WATER_PORTAL_LINKS = listOf(
    IsroPortalLink("CGWB", "Central Ground Water Board", "National borehole water levels, recharge guides & aquifer reports.", "https://cgwb.gov.in", Color(0xFF0284C7)),
    IsroPortalLink("WRIS", "India-WRIS Water Info System", "Reservoir storage, canal releases, rainfall & groundwater trends.", "https://indiawris.gov.in", Color(0xFF0EA5E9)),
    IsroPortalLink("IMD AG", "IMD Agromet Crop Advisories", "District-level bi-weekly weather-based crop & irrigation advisories.", "https://imdagrimet.gov.in", Color(0xFF0D9488)),
    IsroPortalLink("MAUSAM", "IMD Mausam Live Forecasts", "Radar, district rainfall warnings, heatwave & cyclone alerts.", "https://mausam.imd.gov.in", Color(0xFF2563EB)),
    IsroPortalLink("SHC", "Soil Health Card Portal", "Soil lab testing, pH, NPK & micronutrient recommendations.", "https://soilhealth.dac.gov.in/", Color(0xFFB45309)),
    IsroPortalLink("PMKSY", "PMKSY Drip & Sprinkler Subsidy", "Apply for up to 55–90% micro-irrigation subsidy.", "https://pmksy.gov.in/", Color(0xFF0284C7)),
    IsroPortalLink("DoLR", "Digital Land Records (Bhulekh)", "Verify RoR, Patta / 1-B, Adangal & cadastral survey maps.", "https://dolr.gov.in/", Color(0xFF0A5030)),
    IsroPortalLink("ICAR", "ICAR Crop Advisories", "Research-backed seasonal crop calendars & high-yield varieties.", "https://icar.org.in/", Color(0xFF15803D)),
    IsroPortalLink("PMFBY", "Crop Insurance (PMFBY)", "Seasonal insurance & crop loss reporting portal.", "https://pmfby.gov.in/", Color(0xFF7C3AED)),
    IsroPortalLink("MANDI", "AGMARKNET Mandi Prices", "Daily market prices by district, crop & variety.", "https://agmarknet.gov.in/", Color(0xFFEA580C)),
)

// ─── Borewell & Water Requirement Calculation Engine ─────────────────────────

private data class CropWaterSpec(
    val name: String,
    val baseLitersPerAcreDay: Double, // under flood/standard reference
    val spacing: String,
    val daysToHarvest: String,
    val seasons: Set<String>,
    val soils: Set<String>,
    val waterLevel: String, // Low | Medium | High
    val tip: String,
)

private val CROP_WATER_SPECS = listOf(
    CropWaterSpec("Tomato", 18_000.0, "90×60 cm", "70–90 d", setOf("Kharif", "Rabi", "Zaid"), setOf("Red Loam", "Black Cotton", "Alluvial"), "Medium", "Drip + silver mulch cuts water use ~45% and prevents leaf blight."),
    CropWaterSpec("Chilli", 15_000.0, "60×45 cm", "90–120 d", setOf("Kharif", "Rabi"), setOf("Black Cotton", "Red Loam", "Alluvial"), "Medium", "Avoid waterlogging at flowering; use raised beds on heavy clay."),
    CropWaterSpec("Brinjal", 16_000.0, "75×60 cm", "75–100 d", setOf("Kharif", "Rabi", "Zaid"), setOf("Red Loam", "Alluvial", "Black Cotton"), "Medium", "Uniform drip moisture prevents fruit cracking and bitterness."),
    CropWaterSpec("Onion", 13_000.0, "15×10 cm", "100–130 d", setOf("Rabi", "Kharif"), setOf("Red Loam", "Sandy", "Alluvial"), "Low", "Light, frequent irrigation; stop watering 15 days before harvest."),
    CropWaterSpec("Groundnut", 11_000.0, "30×10 cm", "100–120 d", setOf("Kharif", "Rabi", "Zaid"), setOf("Sandy", "Red Loam"), "Low", "Critical irrigation at flowering & pod-filling stages only."),
    CropWaterSpec("Pulses (Red/Green Gram)", 8_500.0, "45×15 cm", "75–110 d", setOf("Kharif", "Rabi"), setOf("Red Loam", "Black Cotton", "Sandy"), "Low", "Ideal for low-borewell / rainfed fields; builds soil nitrogen."),
    CropWaterSpec("Maize", 19_000.0, "60×20 cm", "95–115 d", setOf("Kharif", "Rabi"), setOf("Red Loam", "Alluvial", "Black Cotton"), "Medium", "Critical water at tasseling & silking stages."),
    CropWaterSpec("Cotton", 17_000.0, "90×60 cm", "150–180 d", setOf("Kharif"), setOf("Black Cotton", "Red Loam"), "Medium", "Deep black soils retain moisture well; pair with drip for boll set."),
    CropWaterSpec("Banana", 32_000.0, "180×180 cm", "300–360 d", setOf("Kharif", "Rabi", "Zaid"), setOf("Alluvial", "Black Cotton", "Red Loam"), "High", "Requires steady borewell or canal supply; drip saves 50% water."),
    CropWaterSpec("Mango / Orchard", 22_000.0, "8×8 m", "Perennial", setOf("Kharif", "Rabi", "Zaid"), setOf("Red Loam", "Sandy", "Alluvial"), "Low", "Ring/drip irrigation saves borewell water; withhold pre-flowering."),
    CropWaterSpec("Rice (Paddy)", 42_000.0, "20×15 cm", "120–150 d", setOf("Kharif", "Rabi"), setOf("Alluvial", "Black Cotton"), "High", "Best for canal or high-yield borewell. Use AWD/SRI to save ~30%."),
    CropWaterSpec("Watermelon / Cucurbits", 12_500.0, "200×60 cm", "75–95 d", setOf("Zaid", "Rabi"), setOf("Sandy", "Red Loam"), "Low", "Great summer Zaid crop with plastic mulch & drip."),
)

private data class BoreYieldOption(val label: String, val lph: Int)

private val BORE_YIELD_OPTIONS = listOf(
    BoreYieldOption("0.5\" (1.5k LPH)", 1_500),
    BoreYieldOption("1\" (4.5k LPH)", 4_500),
    BoreYieldOption("1.5\" (9k LPH)", 9_000),
    BoreYieldOption("2\" (15k LPH)", 15_000),
    BoreYieldOption("3\" (28k LPH)", 28_000),
)

private fun irrigationEfficiencyFactor(method: String): Double = when (method) {
    "Drip" -> 0.55
    "Sprinkler" -> 0.72
    else -> 1.0 // Flood / Furrow
}

data class WaterCheckResult(
    val dailyLiters: Double,
    val weeklyLiters: Double,
    val runtimeHoursPerDay: Double,
    val status: String, // OK | TIGHT | LOW
    val headline: String,
    val weatherNote: String,
)

fun computeBorewellWaterCheck(
    acres: Double,
    baseLitersPerAcreDay: Double,
    irrigationMethod: String,
    boreLph: Int,
    rainChancePercent: Int?,
    tempC: Int?,
): WaterCheckResult {
    val safeAcres = acres.coerceAtLeast(0.05)
    val eff = irrigationEfficiencyFactor(irrigationMethod)
    val heatFactor = when {
        (tempC ?: 28) >= 38 -> 1.22
        (tempC ?: 28) >= 34 -> 1.12
        else -> 1.0
    }
    val rainFactor = when {
        (rainChancePercent ?: 0) >= 70 -> 0.25
        (rainChancePercent ?: 0) >= 50 -> 0.55
        else -> 1.0
    }
    val daily = safeAcres * baseLitersPerAcreDay * eff * heatFactor * rainFactor
    val weekly = safeAcres * baseLitersPerAcreDay * eff * heatFactor * 7.0
    val runtimeHrs = daily / boreLph.coerceAtLeast(500).toDouble()
    val (status, headline) = when {
        runtimeHrs <= 5.5 -> "OK" to "Borewell sufficient (${"%.1f".format(runtimeHrs)} hrs/day)"
        runtimeHrs <= 9.5 -> "TIGHT" to "Tight load (${"%.1f".format(runtimeHrs)} hrs/day) — use Drip & split plots"
        else -> "LOW" to "High demand (${"%.1f".format(runtimeHrs)} hrs/day) — check Bhuvan GW & add recharge pit"
    }
    val wNote = when {
        (rainChancePercent ?: 0) >= 50 -> "Weather adjusted for $rainChancePercent% rain chance."
        (tempC ?: 28) >= 34 -> "Weather adjusted +${((heatFactor - 1.0) * 100).roundToInt()}% for $tempC°C heat."
        else -> "Normal evaporative demand assumed."
    }
    return WaterCheckResult(daily, weekly, runtimeHrs, status, headline, wNote)
}

// ─── Interactive Composable Cards ───────────────────────────────────────────

@Composable
fun BorewellWaterCheckCard(
    fields: List<FarmerFieldData>,
    weather: WeatherSummary?,
    onCopyCoords: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var selectedFieldId by remember(fields) { mutableStateOf(fields.firstOrNull()?.id.orEmpty()) }
    val selectedField = fields.firstOrNull { it.id == selectedFieldId }
    var areaInput by remember(selectedFieldId, fields.size) {
        mutableStateOf(
            selectedField?.let { "%.2f".format(it.areaM2 / 4046.8564) } ?: "1.0",
        )
    }
    var cropIdx by remember { mutableIntStateOf(0) }
    var method by remember { mutableStateOf("Drip") }
    var boreIdx by remember { mutableIntStateOf(1) } // 1" (4,500 LPH)

    val cropSpec = CROP_WATER_SPECS[cropIdx.coerceIn(CROP_WATER_SPECS.indices)]
    val boreOpt = BORE_YIELD_OPTIONS[boreIdx.coerceIn(BORE_YIELD_OPTIONS.indices)]
    val acres = (areaInput.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.05)

    val check = remember(acres, cropSpec, method, boreOpt, weather?.rainChancePercent, weather?.tempC) {
        computeBorewellWaterCheck(
            acres = acres,
            baseLitersPerAcreDay = cropSpec.baseLitersPerAcreDay,
            irrigationMethod = method,
            boreLph = boreOpt.lph,
            rainChancePercent = weather?.rainChancePercent,
            tempC = weather?.tempC,
        )
    }

    val statusColor = when (check.status) {
        "OK" -> AccentGreen
        "TIGHT" -> Color(0xFFB45309)
        else -> ErrorLight
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = Color(0xFF0284C7).copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Filled.WaterDrop, null, tint = Color(0xFF0284C7), modifier = Modifier.padding(7.dp).size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fl_borewell_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Estimate pump runtime, daily liters & check Bhuvan groundwater", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            if (fields.isNotEmpty()) {
                Text("Select Saved Field", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fields.forEach { f ->
                        FilterChip(selected = selectedFieldId == f.id, onClick = { selectedFieldId = f.id }, label = { Text(f.name) })
                    }
                }
            }

            AppTextField(
                value = areaInput,
                onValueChange = { areaInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = "Area to irrigate (acres)",
                keyboardType = KeyboardType.Decimal,
            )

            Text("Crop", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CROP_WATER_SPECS.forEachIndexed { idx, spec ->
                    FilterChip(selected = cropIdx == idx, onClick = { cropIdx = idx }, label = { Text(spec.name, maxLines = 1) })
                }
            }

            Text("Irrigation Method", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Drip", "Sprinkler", "Flood").forEach { m ->
                    FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                }
            }

            Text("Borewell Output / Pipe Yield", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BORE_YIELD_OPTIONS.forEachIndexed { idx, b ->
                    FilterChip(selected = boreIdx == idx, onClick = { boreIdx = idx }, label = { Text(b.label, maxLines = 1) })
                }
            }

            // Live Result Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (check.status == "OK") Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(check.headline, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = statusColor)
                    }
                    Text(
                        "Daily need: ${"%,d".format(check.dailyLiters.roundToInt())} L · Weekly: ${"%,d".format(check.weeklyLiters.roundToInt())} L",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(check.weatherNote, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedField?.boundary?.takeIf { it.isNotEmpty() }?.let { pts ->
                    val lat = pts.map { it.lat }.average()
                    val lng = pts.map { it.lng }.average()
                    val txt = "${"%.5f".format(lat)}, ${"%.5f".format(lng)}"
                    OutlinedButton(
                        onClick = { onCopyCoords(txt) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, Modifier.size(14.dp))
                        Text(" Copy Lat/Lng", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = { onOpenUrl("https://bhuvan-app1.nrsc.gov.in/gwis/") },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.SatelliteAlt, null, Modifier.size(15.dp))
                    Text(" Bhuvan Borewell Map", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onOpenUrl("https://ingres.iith.ac.in") },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Filled.Public, null, Modifier.size(14.dp))
                    Text(" IN-GRES Aquifer", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun CropAndLandPlannerCard(
    canAddPlannedCrop: Boolean,
    onPlanCrop: (cropName: String, note: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var season by remember { mutableStateOf("Kharif") }
    var water by remember { mutableStateOf("Medium") }
    var soil by remember { mutableStateOf("Red Loam") }

    val matches = remember(season, water, soil) {
        val allowedWater = when (water) {
            "Low" -> setOf("Low")
            "Medium" -> setOf("Low", "Medium")
            else -> setOf("Low", "Medium", "High")
        }
        CROP_WATER_SPECS.filter { spec ->
            season in spec.seasons && soil in spec.soils && spec.waterLevel in allowedWater
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Filled.Eco, null, tint = EmeraldPrimary, modifier = Modifier.padding(7.dp).size(18.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fl_crop_planner_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Pick season, soil & water availability to plan your next crop", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }

            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Kharif", "Rabi", "Zaid").forEach { s ->
                    FilterChip(selected = season == s, onClick = { season = s }, label = { Text(s) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Low", "Medium", "High").forEach { w ->
                    FilterChip(selected = water == w, onClick = { water = w }, label = { Text("$w Water") })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Red Loam", "Black Cotton", "Sandy", "Alluvial").forEach { s ->
                    FilterChip(selected = soil == s, onClick = { soil = s }, label = { Text(s) })
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            if (matches.isEmpty()) {
                Text("No exact match — try selecting Medium/High water or another soil type.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            } else {
                matches.forEachIndexed { idx, spec ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(spec.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text("${spec.waterLevel} water", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                            }
                            Text("Spacing: ${spec.spacing} · Harvest: ${spec.daysToHarvest}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            Text(spec.tip, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                        OutlinedButton(
                            enabled = canAddPlannedCrop,
                            onClick = { onPlanCrop(spec.name, "Planned for $season ($soil, ${spec.spacing}). ${spec.tip}") },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("+ Plan", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (idx < matches.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
                if (!canAddPlannedCrop) {
                    Text("Save a field and plot first to add a planned crop directly.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8C5A00))
                }
            }
        }
    }
}

@Composable
fun IsroReferenceLinkCard(item: IsroPortalLink, onOpen: () -> Unit) {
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
            Surface(color = item.accent.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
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
fun IsroHeroBanner(fieldsCount: Int, totalAcres: Double, waterCounts: Map<String, Int>) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(EmeraldDeep, Color(0xFF0B5D3B), Color(0xFF0284C7)))),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SatelliteAlt, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.fl_isro_hero_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }
            Text(
                "$fieldsCount mapped field(s) · ${"%.2f".format(totalAcres)} acres · Official NRSC Bhuvan, CGWB, VEDAS & MOSDAC tools",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f),
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                waterCounts.forEach { (label, count) ->
                    Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(99.dp)) {
                        Text(
                            "$label: $count",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
