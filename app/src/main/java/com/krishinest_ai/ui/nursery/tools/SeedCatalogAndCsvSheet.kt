package com.krishinest_ai.ui.nursery.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SeedCatalogEntry(
    val crop: String,
    val variety: String,
    val category: String,
    val germinationPct: Int,
    val daysToReady: Int,
)

data class ParsedSeedCsvRow(
    val crop: String,
    val variety: String,
    val category: String,
    val quantity: Double,
    val unit: String,
    val lowStockThreshold: Double?,
    val grade: String,
    val expiryDate: String?,
)

val ICAR_SEED_REFERENCE_CATALOG = listOf(
    SeedCatalogEntry("Tomato", "Arka Rakshak (F1 Triple Disease Resistant)", "vegetable", 92, 24),
    SeedCatalogEntry("Tomato", "Arka Samrat (High Yield Hybrid)", "vegetable", 90, 25),
    SeedCatalogEntry("Chilli", "Teja S-17 Hybrid", "spice", 86, 30),
    SeedCatalogEntry("Chilli", "Arka Meghana (F1 Hybrid)", "vegetable", 88, 28),
    SeedCatalogEntry("Brinjal", "Arka Anand (Bacterial Wilt Resistant)", "vegetable", 88, 26),
    SeedCatalogEntry("Marigold", "Pusa Narangi Gainda", "flower", 85, 21),
    SeedCatalogEntry("Papaya", "Red Lady 786", "fruit", 82, 42),
    SeedCatalogEntry("Cabbage", "Golden Acre", "vegetable", 90, 23),
    SeedCatalogEntry("Cauliflower", "Pusa Snowball K-1", "vegetable", 88, 25),
    SeedCatalogEntry("Okra", "Arka Anamika (YVMV Resistant)", "vegetable", 87, 18),
)

/**
 * Mirrors `frontend/src/features/nursery/seed-catalogue.js` (`SEED_TYPES`) reference crop catalog.
 */
val SEED_REFERENCE_TYPES_BY_CATEGORY: List<Pair<String, List<String>>> = listOf(
    "vegetable" to listOf(
        "Tomato", "Chilli", "Brinjal", "Okra", "Cucumber", "Bottle gourd", "Bitter gourd",
        "Ridge gourd", "Pumpkin", "Watermelon", "Muskmelon", "Cabbage", "Cauliflower",
        "Carrot", "Beetroot", "Radish", "Onion", "Spinach", "Amaranth", "Moringa",
    ),
    "fruit" to listOf(
        "Papaya", "Guava", "Mango", "Pomegranate", "Custard apple", "Sapota", "Citrus", "Jackfruit",
    ),
    "flower" to listOf(
        "Marigold", "Zinnia", "Sunflower", "Cosmos", "Gomphrena", "Petunia", "Balsam", "Celosia",
    ),
    "spice" to listOf(
        "Coriander", "Fenugreek", "Cumin", "Fennel", "Mustard", "Black pepper",
    ),
    "medicinal" to listOf(
        "Tulsi", "Ashwagandha", "Aloe vera", "Lemongrass", "Kalmegh",
    ),
    "forest" to listOf(
        "Neem", "Teak", "Tamarind", "Indian gooseberry", "Pongamia",
    ),
    "plantation" to listOf(
        "Coffee", "Cocoa", "Coconut", "Arecanut",
    ),
    "cereal" to listOf(
        "Rice", "Maize", "Sorghum", "Pearl millet", "Finger millet", "Wheat",
    ),
    "pulse" to listOf(
        "Pigeon pea", "Chickpea", "Green gram", "Black gram", "Cowpea", "Horse gram",
    ),
    "oilseed" to listOf(
        "Groundnut", "Sesame", "Castor", "Soybean", "Safflower",
    ),
)

/**
 * Pure unit-testable 100-row Seed CSV parser (Section 3.5).
 * Columns: crop,variety,category,quantity,unit,low_stock_threshold,grade,expiry_date
 */
fun parseSeedCsvRows(csvText: String): Result<List<ParsedSeedCsvRow>> {
    val clean = csvText.removePrefix("\uFEFF").trim()
    if (clean.isBlank()) return Result.failure(IllegalArgumentException("CSV file is empty."))
    val lines = clean.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.size < 2) return Result.failure(IllegalArgumentException("CSV must contain a header row and at least 1 seed lot."))
    val dataLines = lines.drop(1)
    if (dataLines.size > 100) {
        return Result.failure(IllegalArgumentException("Seed CSV import supports up to 100 rows per upload (found ${dataLines.size})."))
    }
    val parsed = mutableListOf<ParsedSeedCsvRow>()
    dataLines.forEachIndexed { idx, line ->
        val cols = line.split(',').map { it.trim().trim('"') }
        val crop = cols.getOrNull(0).orEmpty()
        val variety = cols.getOrNull(1).orEmpty()
        if (crop.isBlank() || variety.isBlank()) {
            return Result.failure(IllegalArgumentException("Row ${idx + 2}: crop and variety are required."))
        }
        val rawCat = cols.getOrNull(2)?.lowercase().orEmpty()
        val cat = if (rawCat in NurseryBackendService.ALLOWED_SEED_CATEGORIES) rawCat else "vegetable"
        val qty = cols.getOrNull(3)?.toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("Row ${idx + 2}: invalid quantity."))
        if (qty <= 0.0) return Result.failure(IllegalArgumentException("Row ${idx + 2}: quantity must be positive."))
        val unit = cols.getOrNull(4)?.lowercase()?.takeIf { it in setOf("seeds", "kg", "g", "packets") } ?: "seeds"
        val threshold = cols.getOrNull(5)?.toDoubleOrNull()
        val grade = cols.getOrNull(6)?.ifBlank { "A" } ?: "A"
        val expiry = cols.getOrNull(7)?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
        parsed.add(ParsedSeedCsvRow(crop, variety, cat, qty, unit, threshold, grade, expiry))
    }
    return Result.success(parsed)
}

/**
 * Clean 3-tab Seed Reference Catalog, Graded Seed Entry & 100-Row CSV Import Sheet:
 *   Tab 0: Catalog   — Searchable ICAR/IIHR hybrids + categorized crop chips (tap to pre-fill)
 *   Tab 1: Add/Grade — Spacious card-based graded seed lot editor (zero overlapping labels/chips)
 *   Tab 2: CSV       — Dedicated template download & 100-row UTF-8 CSV bulk importer
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SeedCatalogAndCsvSheet(
    onImportSeedLot: (
        crop: String,
        variety: String,
        category: String,
        qty: Double,
        unit: String,
        threshold: Double?,
        expiryDate: String?,
        grade: String,
        gradeCheckedOn: String?,
        gradeNotes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Catalog, 1 = Add & Grade, 2 = CSV Import

    // Catalog filter state
    var searchQuery by remember { mutableStateOf("") }
    var selectedCatalogCategory by remember { mutableStateOf("all") }

    // Graded seed form state
    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("vegetable") }
    var quantity by remember { mutableStateOf("1000") }
    var unit by remember { mutableStateOf("seeds") }
    var threshold by remember { mutableStateOf("200") }
    var grade by remember { mutableStateOf("A") } // "A" | "B" | "C" | "ungraded"
    var inspectionDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var expiryDate by remember { mutableStateOf("") }
    var inspectionNotes by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    fun handleSeedCsvUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                errMsg = "Could not read selected CSV file."
                return@launch
            }
            parseSeedCsvRows(raw).fold(
                onSuccess = { rows ->
                    val todayIso = LocalDate.now().toString()
                    rows.forEach { r ->
                        onImportSeedLot(
                            r.crop,
                            r.variety,
                            r.category,
                            r.quantity,
                            if (r.unit == "kg") "kg" else "seeds",
                            r.lowStockThreshold,
                            r.expiryDate,
                            r.grade,
                            todayIso,
                            "CSV import (${r.grade})",
                        )
                    }
                    errMsg = null
                    statusMsg = "Imported ${rows.size} seed lot(s) cleanly!"
                },
                onFailure = { e ->
                    errMsg = e.message ?: "Invalid seed CSV."
                },
            )
        }
    }

    val csvOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        handleSeedCsvUri(uri)
    }
    val csvFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        handleSeedCsvUri(uri)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            // Fixed clean header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Seed Reference & Catalog",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Browse varieties, grade seed lots, or import CSV",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0; errMsg = null },
                    text = { Text("Catalog", maxLines = 1) },
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1; errMsg = null },
                    text = { Text("Add & Grade", maxLines = 1) },
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2; errMsg = null },
                    text = { Text("CSV Import", maxLines = 1) },
                )
            }

            statusMsg?.let { msg ->
                Surface(
                    color = AccentGreen.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                        Text(msg, color = colors.primary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }

            errMsg?.let { err ->
                Surface(
                    color = colors.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = err,
                        color = colors.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    // ─────────────────────────────────────────────────────
                    // TAB 0: SEED REFERENCE CATALOG
                    // ─────────────────────────────────────────────────────
                    0 -> {
                        AppTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Search crop or variety",
                            leadingIcon = Icons.Filled.Search,
                            imeAction = ImeAction.Search,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedCatalogCategory == "all",
                                onClick = { selectedCatalogCategory = "all" },
                                label = { Text("All") },
                            )
                            SEED_REFERENCE_TYPES_BY_CATEGORY.forEach { (catKey, _) ->
                                FilterChip(
                                    selected = selectedCatalogCategory == catKey,
                                    onClick = { selectedCatalogCategory = catKey },
                                    label = { Text(catKey.replaceFirstChar(Char::uppercase)) },
                                )
                            }
                        }

                        val q = searchQuery.trim().lowercase()
                        val matchingHybrids = remember(q, selectedCatalogCategory) {
                            ICAR_SEED_REFERENCE_CATALOG.filter { item ->
                                (selectedCatalogCategory == "all" || item.category == selectedCatalogCategory) &&
                                    (q.isEmpty() || "${item.crop} ${item.variety} ${item.category}".lowercase().contains(q))
                            }
                        }

                        if (matchingHybrids.isNotEmpty()) {
                            Text(
                                text = "ICAR / IIHR Reference Varieties (tap to pre-fill)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            matchingHybrids.forEach { entry ->
                                Card(
                                    onClick = {
                                        crop = entry.crop
                                        variety = entry.variety
                                        category = entry.category
                                        inspectionNotes = "Expected germination ~${entry.germinationPct}% · Nursery ready ~${entry.daysToReady} days"
                                        statusMsg = null
                                        errMsg = null
                                        activeTab = 1
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = entry.crop,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.onSurface,
                                                )
                                                Surface(
                                                    color = colors.primaryContainer,
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = entry.category.replaceFirstChar(Char::uppercase),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = entry.variety,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            Text(
                                                text = "~${entry.germinationPct}% germination  ·  Ready in ~${entry.daysToReady} days",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = EmeraldPrimary,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = "Select variety",
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Categorized standard crop catalog matching web SEED_TYPES
                        val matchingGroups = remember(q, selectedCatalogCategory) {
                            SEED_REFERENCE_TYPES_BY_CATEGORY.mapNotNull { (catKey, crops) ->
                                if (selectedCatalogCategory != "all" && selectedCatalogCategory != catKey) {
                                    null
                                } else {
                                    val filteredCrops = if (q.isEmpty()) crops else crops.filter {
                                        it.lowercase().contains(q) || catKey.lowercase().contains(q)
                                    }
                                    if (filteredCrops.isEmpty()) null else catKey to filteredCrops
                                }
                            }
                        }

                        if (matchingGroups.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Crop Reference Catalog by Category",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            matchingGroups.forEach { (catKey, crops) ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "${catKey.replaceFirstChar(Char::uppercase)} (${crops.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.primary,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            crops.forEach { cropName ->
                                                AssistChip(
                                                    onClick = {
                                                        crop = cropName
                                                        if (category != catKey) category = catKey
                                                        statusMsg = null
                                                        errMsg = null
                                                        activeTab = 1
                                                    },
                                                    label = { Text(cropName) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (matchingHybrids.isEmpty() && matchingGroups.isEmpty()) {
                            Text(
                                text = "No matching crops found. You can enter any custom crop in the 'Add & Grade' tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }

                    // ─────────────────────────────────────────────────────
                    // TAB 1: ADD & GRADE SEED LOT
                    // ─────────────────────────────────────────────────────
                    1 -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "1. Seed & Stock Details",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.primary,
                                )
                                AppTextField(
                                    value = crop,
                                    onValueChange = { crop = it; errMsg = null; statusMsg = null },
                                    label = "Crop (e.g., Tomato)",
                                )
                                AppTextField(
                                    value = variety,
                                    onValueChange = { variety = it; errMsg = null; statusMsg = null },
                                    label = "Variety (e.g., Arka Rakshak)",
                                )

                                Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    NurseryBackendService.ALLOWED_SEED_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = category == cat,
                                            onClick = { category = cat },
                                            label = { Text(cat.replaceFirstChar(Char::uppercase)) },
                                        )
                                    }
                                }

                                Text("Unit", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf("seeds" to "Seeds (count)", "kg" to "Kilograms (kg)").forEach { (uKey, uLabel) ->
                                        FilterChip(
                                            selected = unit == uKey,
                                            onClick = { unit = uKey },
                                            label = { Text(uLabel) },
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AppTextField(
                                        value = quantity,
                                        onValueChange = { quantity = it; errMsg = null },
                                        label = "Quantity",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AppTextField(
                                        value = threshold,
                                        onValueChange = { threshold = it; errMsg = null },
                                        label = "Low-stock alert",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "2. Quality Grade & Expiry",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.primary,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        "A" to "Grade A (Certified)",
                                        "B" to "Grade B (Truthful)",
                                        "C" to "Grade C",
                                        "ungraded" to "Ungraded",
                                    ).forEach { (gKey, gLabel) ->
                                        FilterChip(
                                            selected = grade == gKey,
                                            onClick = { grade = gKey; errMsg = null },
                                            label = { Text(gLabel, maxLines = 1) },
                                        )
                                    }
                                }

                                if (grade != "ungraded") {
                                    AppTextField(
                                        value = inspectionDate,
                                        onValueChange = { inspectionDate = it; errMsg = null },
                                        label = "Inspection date (YYYY-MM-DD)",
                                    )
                                    AppTextField(
                                        value = inspectionNotes,
                                        onValueChange = { inspectionNotes = it; errMsg = null },
                                        label = "Inspection & germination notes",
                                    )
                                }

                                AppTextField(
                                    value = expiryDate,
                                    onValueChange = { expiryDate = it; errMsg = null },
                                    label = "Expiry date (YYYY-MM-DD, optional)",
                                    imeAction = ImeAction.Done,
                                )
                            }
                        }

                        PrimaryButton(
                            text = "Save Graded Seed Lot",
                            onClick = {
                                val trimmedCrop = crop.trim()
                                val trimmedVariety = variety.trim()
                                val qtyVal = quantity.toDoubleOrNull()
                                if (trimmedCrop.isBlank() || trimmedVariety.isBlank()) {
                                    errMsg = "Please enter both crop and variety (or pick one from the Catalog tab)."
                                    return@PrimaryButton
                                }
                                if (qtyVal == null || qtyVal <= 0.0) {
                                    errMsg = "Enter a quantity greater than zero."
                                    return@PrimaryButton
                                }
                                val cleanExp = expiryDate.trim()
                                if (cleanExp.isNotBlank() && !cleanExp.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                                    errMsg = "Enter expiry date as YYYY-MM-DD or leave blank."
                                    return@PrimaryButton
                                }
                                val safeInspectionDate = inspectionDate.trim()
                                    .takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
                                    ?: LocalDate.now().toString()
                                errMsg = null
                                onImportSeedLot(
                                    trimmedCrop,
                                    trimmedVariety,
                                    category,
                                    qtyVal,
                                    unit,
                                    threshold.toDoubleOrNull(),
                                    cleanExp.ifBlank { null },
                                    grade,
                                    if (grade == "ungraded") null else safeInspectionDate,
                                    if (grade == "ungraded") "" else inspectionNotes.trim().ifBlank { "Grade $grade inspected on $safeInspectionDate" },
                                )
                                statusMsg = "Saved seed lot for $trimmedCrop ($trimmedVariety)!"
                            },
                        )
                    }

                    // ─────────────────────────────────────────────────────
                    // TAB 2: BULK CSV IMPORT (UP TO 100 ROWS)
                    // ─────────────────────────────────────────────────────
                    else -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Bulk Seed Lot CSV Import",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.primary,
                                )
                                Text(
                                    text = "Import up to 100 seed lots at once from Excel or Google Sheets (UTF-8 CSV).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                Surface(
                                    color = colors.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "crop,variety,category,quantity,unit,low_stock_threshold,grade,expiry_date",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = "Tomato,Arka Rakshak,vegetable,5000,seeds,500,A,2027-06-30",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val tpl = "crop,variety,category,quantity,unit,low_stock_threshold,grade,expiry_date\n" +
                                            "Tomato,Arka Rakshak,vegetable,5000,seeds,500,A,2027-06-30\n" +
                                            "Chilli,Teja S-17,spice,3000,seeds,400,A,2027-05-15\n"
                                        PrintAndShareHelper.shareBytes(
                                            context,
                                            "seed-lots-template.csv",
                                            "text/csv",
                                            NurseryBackendService.toUtf8BomCsvBytes(tpl),
                                            "Seed CSV Template",
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Download CSV Template", fontWeight = FontWeight.SemiBold)
                                }

                                Button(
                                    onClick = {
                                        var lastErr: Throwable? = null
                                        val opened = runCatching {
                                            csvOpenLauncher.launch(
                                                arrayOf(
                                                    "text/csv",
                                                    "text/comma-separated-values",
                                                    "application/csv",
                                                    "application/vnd.ms-excel",
                                                    "text/plain",
                                                    "application/octet-stream",
                                                ),
                                            )
                                        }.onFailure { lastErr = it }.isSuccess || runCatching {
                                            csvFallbackLauncher.launch("*/*")
                                        }.onFailure { lastErr = it }.isSuccess
                                        if (!opened) {
                                            errMsg = lastErr?.localizedMessage ?: "No file picker available."
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp),
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Choose CSV File (Up to 100 Lots)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
