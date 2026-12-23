package com.krishinest_ai.ui.nursery.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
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
    SeedCatalogEntry("Chilli", "Teja S-17 Hybrid", "spice", 86, 30),
    SeedCatalogEntry("Brinjal", "Arka Anand", "vegetable", 88, 26),
    SeedCatalogEntry("Marigold", "Pusa Narangi Gainda", "flower", 85, 21),
    SeedCatalogEntry("Papaya", "Red Lady 786", "fruit", 82, 42),
    SeedCatalogEntry("Cabbage", "Golden Acre", "vegetable", 90, 23),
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
 * Seed Catalog, Grade/Inspection & 100-Row CSV Import Sheet (Section 3.5).
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    var crop by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("vegetable") }
    var quantity by remember { mutableStateOf("1000") }
    var unit by remember { mutableStateOf("seeds") }
    var threshold by remember { mutableStateOf("200") }
    var grade by remember { mutableStateOf("A+ Certified") }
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Seed Reference Catalog, Grading & CSV Import", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val tpl = "crop,variety,category,quantity,unit,low_stock_threshold,grade,expiry_date\n" +
                            "Tomato,Arka Rakshak,vegetable,5000,seeds,500,A+,2027-06-30\n" +
                            "Chilli,Teja S-17,spice,3000,seeds,400,A,2027-05-15\n"
                        PrintAndShareHelper.shareBytes(
                            context,
                            "seed-lots-template.csv",
                            "text/csv",
                            NurseryBackendService.toUtf8BomCsvBytes(tpl),
                            "Seed CSV Template",
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                    Text(" Template")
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.UploadFile, null, Modifier.size(16.dp))
                    Text(" Import CSV (≤100)")
                }
            }

            statusMsg?.let { Text(it, color = EmeraldPrimary, fontWeight = FontWeight.Bold) }
            errMsg?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }

            HorizontalDivider()
            Text("ICAR Reference Seed Catalog (tap to pre-fill)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ICAR_SEED_REFERENCE_CATALOG.forEach { entry ->
                    Card(
                        onClick = {
                            crop = entry.crop
                            variety = entry.variety
                            category = entry.category
                            inspectionNotes = "Expected germ ${entry.germinationPct}% · Ready ~${entry.daysToReady}d"
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(entry.crop, fontWeight = FontWeight.Bold)
                            Text(entry.variety, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            Text("${entry.germinationPct}% germ · ${entry.daysToReady}d", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                }
            }

            AppTextField(value = crop, onValueChange = { crop = it }, label = "Crop")
            AppTextField(value = variety, onValueChange = { variety = it }, label = "Variety")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("A+ Certified", "Truthfully Labelled", "Grade B").forEach { g ->
                    FilterChip(selected = grade == g, onClick = { grade = g }, label = { Text(g) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = quantity, onValueChange = { quantity = it }, label = "Quantity", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                AppTextField(value = threshold, onValueChange = { threshold = it }, label = "Low-stock alert", keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = inspectionDate, onValueChange = { inspectionDate = it }, label = "Inspection date (YYYY-MM-DD)", modifier = Modifier.weight(1f))
                AppTextField(value = expiryDate, onValueChange = { expiryDate = it }, label = "Expiry (YYYY-MM-DD, opt)", modifier = Modifier.weight(1f))
            }
            AppTextField(value = inspectionNotes, onValueChange = { inspectionNotes = it }, label = "Inspection & germination notes")

            Button(
                enabled = crop.isNotBlank() && variety.isNotBlank() && (quantity.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val safeDate = inspectionDate.trim().takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: LocalDate.now().toString()
                    onImportSeedLot(
                        crop.trim(),
                        variety.trim(),
                        category,
                        quantity.toDoubleOrNull() ?: 100.0,
                        unit,
                        threshold.toDoubleOrNull(),
                        expiryDate.trim().ifBlank { null },
                        grade,
                        safeDate,
                        inspectionNotes.trim().ifBlank { "Inspected ($grade) on $safeDate" },
                    )
                    statusMsg = "Saved graded seed lot for $crop!"
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save Graded Seed Lot") }
            Spacer(Modifier.height(16.dp))
        }
    }
}
