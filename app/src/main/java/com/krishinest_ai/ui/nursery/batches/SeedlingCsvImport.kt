package com.krishinest_ai.ui.nursery.batches

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.theme.AccentGreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val COMBINED_CSV_TEMPLATE =
    "space,structure_type,capacity,section,batch_name,crop,variety,sowing_date,planting_date,expected_ready_date,seasonal_suitability,seed_quantity,germinated_count,plant_count,tray_count,plants_per_tray,growth_stage,status,notes\n" +
        "North Polyhouse,polyhouse,1000,Section A,Tomato Batch,Tomato,Arka Rakshak,2026-12-01,,2027-01-05,Rabi,100,85,80,2,40,seedling,active,\n" +
        "North Polyhouse,polyhouse,1000,Section A,Chilli Batch,Chilli,Guntur Teja,2026-12-02,,,,100,75,70,2,35,seedling,active,\n"

private const val SPACES_CSV_TEMPLATE =
    "name,structure_type,capacity,sections\n" +
        "North Polyhouse,polyhouse,5000,Bed A|Bed B|Bed C\n" +
        "Shade Net East,shade_net,2500,Zone 1|Zone 2\n"

private val FLEX_DATE_FORMATS = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE,
    DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.US),
    DateTimeFormatter.ofPattern("d-M-yyyy", Locale.US),
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
    DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
    DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
    DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.US),
    DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.US),
)

private fun normalizeIsoDate(raw: String): String? {
    val clean = raw.trim()
    if (clean.isBlank()) return null
    for (fmt in FLEX_DATE_FORMATS) {
        val parsed = runCatching { LocalDate.parse(clean, fmt) }.getOrNull()
        if (parsed != null) return parsed.toString()
    }
    return null
}

private fun normalizeStructureType(raw: String): String {
    val v = raw.trim().lowercase().replace(Regex("[\\s-]+"), "_")
    return when (v) {
        "", "polyhouse" -> "polyhouse"
        "shed", "shade_net" -> v
        "shadenet" -> "shade_net"
        else -> v
    }
}

private data class ParsedSpaceCreate(
    val key: String,
    val line: Int,
    val name: String,
    val capacity: Int,
    val structureType: String,
    val sections: List<String>,
)

private data class ParsedSpaceUpdate(
    val existing: NurseryShed,
    val line: Int,
    val name: String,
    val capacity: Int,
    val structureType: String,
    val sections: List<String>,
)

private data class ParsedBatchCreate(
    val line: Int,
    val spaceKey: String,
    val batchName: String,
    val crop: String,
    val variety: String,
    val section: String,
    val sowingDate: String,
    val plantingDate: String?,
    val expectedReadyDate: String?,
    val seasonalSuitability: String,
    val seedLotId: String?,
    val seedQty: Int,
    val germinatedCount: Int,
    val plantCount: Int,
    val trayCount: Int?,
    val plantsPerTray: Int?,
    val growthStage: String,
    val status: String,
    val notes: String,
)

private data class CsvParseOutcome(
    val newSpaces: List<ParsedSpaceCreate>,
    val updatedSpaces: List<ParsedSpaceUpdate>,
    val batches: List<ParsedBatchCreate>,
    val existingSpaceIdsByKey: Map<String, String>,
    val errors: List<String>,
    val rowCount: Int,
)

private fun parseSpacesOnlyCsv(
    headers: List<String>,
    dataRows: List<Pair<Int, List<String>>>,
    existingSpaces: List<NurseryShed>,
): CsvParseOutcome {
    val allowed = setOf("name", "capacity", "sections", "structure_type", "space")
    val missing = listOf("capacity", "sections").filter { it !in headers }
    if (missing.isNotEmpty() || ("name" !in headers && "space" !in headers)) {
        return CsvParseOutcome(
            emptyList(), emptyList(), emptyList(), emptyMap(),
            listOf("Spaces CSV requires columns: name, capacity, sections (and optional structure_type)."),
            0,
        )
    }
    val unknown = headers.firstOrNull { it !in allowed }
    if (unknown != null) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("Unknown column: $unknown."), 0)
    }

    val errors = mutableListOf<String>()
    val creates = mutableListOf<ParsedSpaceCreate>()
    val updates = mutableListOf<ParsedSpaceUpdate>()
    val seenNames = mutableSetOf<String>()
    var rowCount = 0

    for ((lineNo, cells) in dataRows) {
        if (cells.all { it.isBlank() }) continue
        rowCount++
        if (cells.size != headers.size) {
            errors.add("Row $lineNo: expected ${headers.size} columns, found ${cells.size}.")
            continue
        }
        val map = headers.mapIndexed { idx, k -> k to cells[idx].trim() }.toMap()
        val name = (map["name"] ?: map["space"]).orEmpty()
        if (name.isBlank() || name.length > 120) {
            errors.add("Row $lineNo: space name is required (1 to 120 chars).")
            continue
        }
        if (!seenNames.add(name.lowercase())) {
            errors.add("Row $lineNo: duplicate space '$name' in CSV.")
            continue
        }
        val cap = map["capacity"].orEmpty().toIntOrNull()
        if (cap == null || cap !in 1..10_000_000) {
            errors.add("Row $lineNo: capacity must be a whole number from 1 to 10,000,000.")
            continue
        }
        val structType = normalizeStructureType(map["structure_type"].orEmpty())
        if (structType !in setOf("polyhouse", "shed", "shade_net")) {
            errors.add("Row $lineNo: structure_type must be polyhouse, shed, or shade_net.")
            continue
        }
        val rawSections = map["sections"].orEmpty()
        val sep = when {
            rawSections.contains("|") -> "|"
            rawSections.contains(";") -> ";"
            else -> ","
        }
        val sections = rawSections.split(sep).map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        if (sections.isEmpty() || sections.size > 100 || sections.any { it.length > 80 }) {
            errors.add("Row $lineNo: provide 1 to 100 section names separated by | (e.g., Bed A|Bed B).")
            continue
        }

        val existing = existingSpaces.firstOrNull { it.name.equals(name, ignoreCase = true) || it.id == name }
        if (existing != null) {
            if (existing.isSample) {
                errors.add("Row $lineNo: '$name' is a sample space and cannot be modified.")
                continue
            }
            if (cap < existing.occupied) {
                errors.add("Row $lineNo: capacity ($cap) cannot be lower than current occupancy (${existing.occupied}) in '$name'.")
                continue
            }
            updates.add(ParsedSpaceUpdate(existing, lineNo, name, cap, structType, sections))
        } else {
            creates.add(ParsedSpaceCreate(name.lowercase(), lineNo, name, cap, structType, sections))
        }
    }

    return CsvParseOutcome(creates, updates, emptyList(), emptyMap(), errors, rowCount)
}

/** Mirrors parseCsvRows + parseCombinedSeedlingCsv from frontend/src/features/nursery/seedling-csv.js */
private fun parseCombinedCsv(text: String, existingSpaces: List<NurseryShed>): CsvParseOutcome {
    val clean = text.removePrefix("\uFEFF")
    val rows = parseRfc4180Csv(clean)
    if (rows.isEmpty()) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("The CSV file is empty."), 0)
    }
    if (rows.size - 1 > 100) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("A CSV can contain at most 100 rows."), rows.size - 1)
    }

    val headers = rows.first().second.map { it.trim().lowercase().replace(Regex("[\\s-]+"), "_") }
    if (headers.toSet().size != headers.size) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("The CSV has duplicate column names."), 0)
    }

    // Auto-detect Spaces-only CSV (e.g., name,structure_type,capacity,sections)
    if (("name" in headers || "sections" in headers) && "crop" !in headers) {
        return parseSpacesOnlyCsv(headers, rows.drop(1), existingSpaces)
    }

    val requiredCols = listOf("space", "section")
    val batchRequiredCols = listOf("crop", "variety", "sowing_date", "seed_quantity")
    val optionalCols = listOf(
        "structure_type", "capacity", "batch_name", "seed_lot_id", "germinated_count",
        "plant_count", "tray_count", "plants_per_tray", "growth_stage", "status",
        "planting_date", "expected_ready_date", "seasonal_suitability", "notes",
    )
    val allowed = (requiredCols + batchRequiredCols + optionalCols).toSet()

    val missing = requiredCols.filter { it !in headers }
    if (missing.isNotEmpty()) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("Missing required columns: ${missing.joinToString(", ")}."), 0)
    }
    val unknown = headers.firstOrNull { it !in allowed }
    if (unknown != null) {
        return CsvParseOutcome(emptyList(), emptyList(), emptyList(), emptyMap(), listOf("Unknown column: $unknown."), 0)
    }

    val errors = mutableListOf<String>()
    val existingIds = mutableMapOf<String, String>()
    val groupSpaces = linkedMapOf<String, MutableList<Pair<Int, Map<String, String>>>>()
    var rowCount = 0

    for ((lineNo, cells) in rows.drop(1)) {
        if (cells.all { it.isBlank() }) continue
        rowCount++
        if (cells.size != headers.size) {
            errors.add("Row $lineNo: expected ${headers.size} columns, found ${cells.size}.")
            continue
        }
        val map = headers.mapIndexed { idx, key -> key to cells[idx].trim() }.toMap()
        val spaceInput = map["space"].orEmpty()
        val secInput = map["section"].orEmpty()
        if (spaceInput.isBlank() || spaceInput.length > 120 || secInput.isBlank() || secInput.length > 80) {
            errors.add("Row $lineNo: space and section are required.")
            continue
        }
        val matched = existingSpaces.filter { it.name.equals(spaceInput, ignoreCase = true) || it.id == spaceInput }
        if (matched.size > 1) {
            errors.add("Row $lineNo: space name '$spaceInput' is ambiguous.")
            continue
        }
        if (matched.firstOrNull()?.isSample == true) {
            errors.add("Row $lineNo: choose a live growing space; sample spaces cannot be imported into.")
            continue
        }
        val key = matched.firstOrNull()?.let { "id:${it.id}" } ?: spaceInput.lowercase()
        matched.firstOrNull()?.let { existingIds[key] = it.id }
        groupSpaces.getOrPut(key) { mutableListOf() }.add(lineNo to map)
    }

    val newSpaces = mutableListOf<ParsedSpaceCreate>()
    val updatedSpaces = mutableListOf<ParsedSpaceUpdate>()
    val batches = mutableListOf<ParsedBatchCreate>()

    for ((key, items) in groupSpaces) {
        val firstLine = items.first().first
        val firstMap = items.first().second
        val spaceName = existingSpaces.find { "id:${it.id}" == key }?.name ?: firstMap["space"].orEmpty()
        val existing = existingSpaces.find { "id:${it.id}" == key }

        val sections = items.map { it.second["section"].orEmpty() }.distinctBy { it.lowercase() }

        // Resolve structure_type & capacity across all rows in the group consistently
        val capValues = items.mapNotNull { (_, m) -> m["capacity"].orEmpty().trim().takeIf { it.isNotBlank() } }
        val structValues = items.mapNotNull { (_, m) -> m["structure_type"].orEmpty().trim().takeIf { it.isNotBlank() }?.let(::normalizeStructureType) }

        if (capValues.distinct().size > 1) {
            errors.add("Row $firstLine: inconsistent capacity values for '$spaceName'.")
        }
        if (structValues.distinct().size > 1) {
            errors.add("Row $firstLine: inconsistent structure_type values for '$spaceName'.")
        }

        val rawCap = capValues.firstOrNull().orEmpty()
        val structType = structValues.firstOrNull() ?: (existing?.structureType ?: "polyhouse")

        if (existing != null) {
            if (structType !in setOf("polyhouse", "shed", "shade_net")) {
                errors.add("Row $firstLine: structure_type must be polyhouse, shed, or shade_net.")
            }
            val parsedCap = if (rawCap.isNotBlank()) rawCap.toIntOrNull() else existing.capacity
            if (parsedCap == null || parsedCap < existing.occupied || parsedCap > 10_000_000) {
                errors.add("Row $firstLine: capacity for '${existing.name}' must be >= current occupancy (${existing.occupied}).")
            }
            val missingSecs = sections.filter { sec -> existing.sections.none { it.equals(sec, true) } }
            val needsMetaUpdate = (rawCap.isNotBlank() && parsedCap != null && parsedCap != existing.capacity) ||
                (structValues.isNotEmpty() && structType != existing.structureType)
            if (missingSecs.isNotEmpty() || needsMetaUpdate) {
                val mergedSections = (existing.sections + missingSecs).distinctBy { it.lowercase() }
                updatedSpaces.add(
                    ParsedSpaceUpdate(
                        existing = existing,
                        line = firstLine,
                        name = existing.name,
                        capacity = parsedCap ?: existing.capacity,
                        structureType = structType,
                        sections = mergedSections,
                    ),
                )
            }
        } else {
            val cap = rawCap.toIntOrNull()
            if (cap == null || cap !in 1..10_000_000) {
                errors.add("Row $firstLine: new space '$spaceName' needs capacity (1 to 10,000,000).")
            }
            if (structType !in setOf("polyhouse", "shed", "shade_net")) {
                errors.add("Row $firstLine: structure_type must be polyhouse, shed, or shade_net.")
            }
            newSpaces.add(
                ParsedSpaceCreate(
                    key = key,
                    line = firstLine,
                    name = spaceName,
                    capacity = cap ?: 1000,
                    structureType = structType,
                    sections = sections,
                ),
            )
        }

        var runningOccupancy = existing?.occupied ?: 0
        for ((lineNo, v) in items) {
            val crop = v["crop"].orEmpty()
            val variety = v["variety"].orEmpty()
            val sowRaw = v["sowing_date"].orEmpty()
            val seedQtyRaw = v["seed_quantity"].orEmpty()
            val hasAnyBatchField = listOf(crop, variety, sowRaw, seedQtyRaw).any { it.isNotBlank() }
            if (!hasAnyBatchField) continue

            if (crop.isBlank() || variety.isBlank()) {
                errors.add("Row $lineNo: crop and variety are required.")
                continue
            }
            val sowDate = normalizeIsoDate(sowRaw)
            if (sowDate == null) {
                errors.add("Row $lineNo: sowing_date '$sowRaw' must be YYYY-MM-DD (or DD-MM-YYYY).")
                continue
            }
            val seedQty = seedQtyRaw.toIntOrNull()
            if (seedQty == null || seedQty !in 1..10_000_000) {
                errors.add("Row $lineNo: seed_quantity must be >= 1.")
                continue
            }
            val germ = v["germinated_count"].orEmpty().ifBlank { seedQty.toString() }.toIntOrNull() ?: -1
            val plants = v["plant_count"].orEmpty().ifBlank { germ.toString() }.toIntOrNull() ?: -1
            if (germ !in 0..seedQty || plants !in 0..germ) {
                errors.add("Row $lineNo: plant_count ($plants) <= germinated_count ($germ) <= seed_quantity ($seedQty) violated.")
                continue
            }
            val tc = v["tray_count"].orEmpty().takeIf { it.isNotBlank() }?.toIntOrNull()
            val pt = v["plants_per_tray"].orEmpty().takeIf { it.isNotBlank() }?.toIntOrNull()
            if ((tc == null) != (pt == null)) {
                errors.add("Row $lineNo: provide both tray_count and plants_per_tray or leave both blank.")
                continue
            }
            if (tc != null && pt != null && plants > tc * pt) {
                errors.add("Row $lineNo: plant_count exceeds total tray capacity (${tc * pt}).")
                continue
            }
            val stage = v["growth_stage"].orEmpty().ifBlank { "sown" }.lowercase()
            if (stage !in setOf("sown", "germination", "seedling", "ready")) {
                errors.add("Row $lineNo: invalid growth_stage '$stage'.")
                continue
            }
            val status = v["status"].orEmpty().ifBlank { "active" }.lowercase()
            if (status !in setOf("active", "closed")) {
                errors.add("Row $lineNo: status must be active or closed.")
                continue
            }
            val plantRaw = v["planting_date"].orEmpty().trim()
            val readyRaw = v["expected_ready_date"].orEmpty().trim()
            val plantDate = if (plantRaw.isNotBlank()) {
                normalizeIsoDate(plantRaw) ?: run {
                    errors.add("Row $lineNo: planting_date '$plantRaw' must be YYYY-MM-DD (or DD-MM-YYYY).")
                    continue
                }
            } else null
            val readyDate = if (readyRaw.isNotBlank()) {
                normalizeIsoDate(readyRaw) ?: run {
                    errors.add("Row $lineNo: expected_ready_date '$readyRaw' must be YYYY-MM-DD (or DD-MM-YYYY).")
                    continue
                }
            } else null

            if (status == "active") runningOccupancy += plants
            val matchedSec = existing?.sections?.find { it.equals(v["section"].orEmpty(), true) } ?: v["section"].orEmpty()
            batches.add(
                ParsedBatchCreate(
                    line = lineNo,
                    spaceKey = key,
                    batchName = v["batch_name"].orEmpty(),
                    crop = crop,
                    variety = variety,
                    section = matchedSec,
                    sowingDate = sowDate,
                    plantingDate = plantDate,
                    expectedReadyDate = readyDate,
                    seasonalSuitability = v["seasonal_suitability"].orEmpty(),
                    seedLotId = v["seed_lot_id"].orEmpty().takeIf { it.isNotBlank() },
                    seedQty = seedQty,
                    germinatedCount = germ,
                    plantCount = plants,
                    trayCount = tc,
                    plantsPerTray = pt,
                    growthStage = stage,
                    status = status,
                    notes = v["notes"].orEmpty(),
                ),
            )
        }
        val capLimit = existing?.capacity ?: (rawCap.toIntOrNull() ?: 0)
        if (capLimit > 0 && runningOccupancy > capLimit) {
            errors.add("Row $firstLine: batches exceed the capacity of '$spaceName' ($runningOccupancy > $capLimit).")
        }
    }

    return CsvParseOutcome(newSpaces, updatedSpaces, batches, existingIds, errors, rowCount)
}

private fun detectCsvDelimiter(text: String): Char {
    val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
    val commas = firstLine.count { it == ',' }
    val semis = firstLine.count { it == ';' }
    return if (semis > 0 && commas == 0) ';' else ','
}

private fun parseRfc4180Csv(text: String): List<Pair<Int, List<String>>> {
    val delimiter = detectCsvDelimiter(text)
    val result = mutableListOf<Pair<Int, List<String>>>()
    val currentRow = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var lineNo = 1
    var rowStartLine = 1
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        if (inQuotes) {
            if (ch == '"') {
                if (i + 1 < text.length && text[i + 1] == '"') {
                    cell.append('"')
                    i++
                } else {
                    inQuotes = false
                }
            } else {
                if (ch == '\n') lineNo++
                cell.append(ch)
            }
        } else {
            when (ch) {
                '"' -> inQuotes = true
                delimiter -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                }
                '\r', '\n' -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(cell.toString())
                    cell.clear()
                    if (currentRow.isNotEmpty()) result.add(rowStartLine to currentRow.toList())
                    currentRow.clear()
                    lineNo++
                    rowStartLine = lineNo
                }
                else -> cell.append(ch)
            }
        }
        i++
    }
    if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
        currentRow.add(cell.toString())
        result.add(rowStartLine to currentRow.toList())
    }
    return result
}

/**
 * Step 7: CSV Import sheet (Download template, Upload .csv or Paste CSV text,
 * supports both Combined Spaces+Batches CSV and Spaces-only CSV).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeedlingCsvImportSheet(
    existingSpaces: List<NurseryShed>,
    isOnline: Boolean,
    onCreateSpace: suspend (name: String, cap: Int, type: String, sections: List<String>) -> ApiResult<NurseryShed>,
    onUpdateSpace: suspend (shedId: String, name: String, cap: Int, type: String, sections: List<String>, photoIds: List<String>) -> ApiResult<NurseryShed>,
    onCreateBatch: suspend (
        shedId: String,
        section: String,
        batchName: String,
        crop: String,
        variety: String,
        sowingDate: String,
        plantingDate: String?,
        readyDate: String?,
        seasonal: String,
        seedLotId: String?,
        seedQty: Int,
        germ: Int,
        plants: Int,
        trays: Int?,
        perTray: Int?,
        stage: String,
        status: String,
        notes: String,
    ) -> ApiResult<Unit>,
    onCompletedRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var templateKind by remember { mutableIntStateOf(0) } // 0 = Spaces + Batches, 1 = Spaces only
    var busy by remember { mutableStateOf(false) }
    var showGuide by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pastedText by remember { mutableStateOf("") }
    var progressText by remember { mutableStateOf("") }
    var reportSummary by remember { mutableStateOf<String?>(null) }
    var reportErrors by remember { mutableStateOf<List<String>>(emptyList()) }

    val activeTemplate = if (templateKind == 0) COMBINED_CSV_TEMPLATE else SPACES_CSV_TEMPLATE
    val activeFileName = if (templateKind == 0) "polyhouses-and-batches.csv" else "growing-spaces.csv"

    suspend fun runCsvImport(csvText: String) {
        busy = true
        reportSummary = null
        reportErrors = emptyList()
        progressText = "Validating CSV..."

        val parsed = parseCombinedCsv(csvText, existingSpaces)
        if (parsed.errors.isNotEmpty()) {
            reportSummary = "Nothing imported. Correct these rows and try again."
            reportErrors = parsed.errors
            busy = false
            progressText = ""
            return
        }
        if (parsed.rowCount == 0) {
            reportSummary = "The CSV does not contain any data rows."
            busy = false
            progressText = ""
            return
        }

        val resolvedIds = parsed.existingSpaceIdsByKey.toMutableMap()
        val failures = mutableListOf<String>()
        var spacesCreated = 0
        var spacesUpdated = 0
        var batchesCreated = 0

        for ((idx, sp) in parsed.newSpaces.withIndex()) {
            progressText = "Creating space ${idx + 1} of ${parsed.newSpaces.size}..."
            when (val res = onCreateSpace(sp.name, sp.capacity, sp.structureType, sp.sections)) {
                is ApiResult.Success -> {
                    resolvedIds[sp.key] = res.data.id
                    spacesCreated++
                }
                is ApiResult.Error -> {
                    failures.add("Row ${sp.line}: Could not create '${sp.name}' (${res.message}).")
                }
            }
        }

        for ((idx, up) in parsed.updatedSpaces.withIndex()) {
            progressText = "Updating space ${idx + 1} of ${parsed.updatedSpaces.size}..."
            when (
                val res = onUpdateSpace(
                    up.existing.id,
                    up.name,
                    up.capacity,
                    up.structureType,
                    up.sections,
                    up.existing.photoFileIds,
                )
            ) {
                is ApiResult.Success -> {
                    resolvedIds["id:${up.existing.id}"] = res.data.id
                    spacesUpdated++
                }
                is ApiResult.Error -> {
                    failures.add("Row ${up.line}: Could not update '${up.name}' (${res.message}).")
                }
            }
        }

        parsed.batches.forEachIndexed { idx, b ->
            progressText = "Importing batch ${idx + 1} of ${parsed.batches.size}..."
            val shedId = resolvedIds[b.spaceKey]
            if (shedId.isNullOrBlank()) {
                failures.add("Row ${b.line}: Batch skipped because its space was not created.")
            } else {
                when (
                    val res = onCreateBatch(
                        shedId, b.section, b.batchName, b.crop, b.variety,
                        b.sowingDate, b.plantingDate, b.expectedReadyDate,
                        b.seasonalSuitability, b.seedLotId, b.seedQty,
                        b.germinatedCount, b.plantCount, b.trayCount, b.plantsPerTray,
                        b.growthStage, b.status, b.notes,
                    )
                ) {
                    is ApiResult.Success -> batchesCreated++
                    is ApiResult.Error -> failures.add("Row ${b.line}: ${res.message}")
                }
            }
        }

        if (spacesCreated > 0 || spacesUpdated > 0 || batchesCreated > 0) {
            onCompletedRefresh()
        }
        val parts = buildList {
            if (spacesCreated > 0 || parsed.newSpaces.isNotEmpty()) add("created $spacesCreated space${if (spacesCreated != 1) "s" else ""}")
            if (spacesUpdated > 0) add("updated $spacesUpdated space${if (spacesUpdated != 1) "s" else ""}")
            if (parsed.batches.isNotEmpty() || batchesCreated > 0) add("imported $batchesCreated/${parsed.batches.size} batch${if (parsed.batches.size != 1) "es" else ""}")
        }
        reportSummary = if (parts.isEmpty()) "Import finished." else parts.joinToString(", ").replaceFirstChar(Char::uppercase) + "."
        reportErrors = failures
        busy = false
        progressText = ""
    }

    val saveTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(activeTemplate.toByteArray(Charsets.UTF_8))
            }
            reportSummary = "Template saved as $activeFileName"
            reportErrors = emptyList()
        }.onFailure {
            reportSummary = "Could not save template file."
            reportErrors = listOf(it.message ?: "Write failed")
        }
    }

    fun handlePickedCsvUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val fileName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else "import.csv"
                }
            }.getOrNull() ?: "import.csv"

            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null || bytes.isEmpty() || bytes.size > 2 * 1024 * 1024) {
                reportSummary = "Choose a non-empty CSV file under 2 MB ($fileName)."
                reportErrors = listOf("Unable to read '$fileName' or file is empty/too large.")
                return@launch
            }
            runCsvImport(bytes.toString(Charsets.UTF_8))
        }
    }

    val uploadCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? -> handlePickedCsvUri(uri) }

    val uploadCsvFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri: Uri? -> handlePickedCsvUri(uri) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Import Spaces & Batches (CSV)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Import Spaces-only CSV or combined Spaces + Batches CSV (up to 100 rows). New spaces and sections are created or updated automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = templateKind == 0,
                    onClick = { templateKind = 0 },
                    label = { Text("Spaces + Batches") },
                )
                FilterChip(
                    selected = templateKind == 1,
                    onClick = { templateKind = 1 },
                    label = { Text("Spaces only") },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        runCatching { saveTemplateLauncher.launch(activeFileName) }
                            .onFailure {
                                reportSummary = "Could not open file saver."
                                reportErrors = listOf(it.message ?: "No document saver app found. Use Share or Paste CSV below.")
                            }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                    Text(" Template", maxLines = 1)
                }
                Button(
                    onClick = {
                        var lastErr: Throwable? = null
                        val opened = runCatching {
                            uploadCsvLauncher.launch(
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
                            uploadCsvFallbackLauncher.launch("*/*")
                        }.onFailure { lastErr = it }.isSuccess
                        if (!opened) {
                            reportSummary = "Could not open file picker."
                            reportErrors = listOf(lastErr?.localizedMessage ?: "No file picker found. Use Paste CSV text below.")
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Filled.UploadFile, null, modifier = Modifier.size(18.dp))
                        Text(" Upload CSV", maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = {
                        pastedText = activeTemplate
                        showPasteDialog = true
                    },
                    enabled = !busy,
                ) {
                    Icon(Icons.Filled.ContentPaste, null, modifier = Modifier.size(16.dp))
                    Text(" Paste CSV text")
                }
                TextButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_TEXT, activeTemplate)
                            putExtra(Intent.EXTRA_SUBJECT, activeFileName)
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share CSV template")) }
                    },
                ) {
                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                    Text(" Share template")
                }
            }

            if (!isOnline) {
                Text(
                    "Note: Device network monitor shows offline — CSV import still attempts your configured backend URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            if (progressText.isNotBlank()) {
                Text(progressText, style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }

            TextButton(onClick = { showGuide = !showGuide }) {
                Text(if (showGuide) "Hide CSV column guide" else "View CSV column requirements")
            }
            if (showGuide) {
                Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "1) Combined CSV: space, section (required) + crop, variety, sowing_date, seed_quantity + optional structure_type, capacity, batch_name, trays, etc.\n" +
                            "2) Spaces-only CSV: name, capacity, sections (separated by |), optional structure_type (creates or updates matching spaces).\n" +
                            "Dates accept YYYY-MM-DD or Excel DD-MM-YYYY / DD/MM/YYYY.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            reportSummary?.let { summary ->
                Surface(
                    color = if (reportErrors.isEmpty()) AccentGreen.copy(alpha = 0.16f) else colors.errorContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (reportErrors.isEmpty()) AccentGreen.copy(alpha = 0.45f) else colors.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(summary, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                        reportErrors.forEach { err ->
                            Text("• $err", style = MaterialTheme.typography.bodySmall, color = colors.error)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste or edit CSV") },
            text = {
                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text("CSV content") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    enabled = pastedText.isNotBlank() && !busy,
                    onClick = {
                        showPasteDialog = false
                        val text = pastedText
                        scope.launch { runCsvImport(text) }
                    },
                ) { Text("Import now", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
