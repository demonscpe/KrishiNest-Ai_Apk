package com.krishinest_ai.ui.nursery.batches

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.WbShade
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

/**
 * Screen B: Space Detail Screen (photos carousel, info card, sections filter, batches inside,
 * + Batch in this space, Edit space, and order/cascade-aware Delete dialog).
 */
@Composable
fun SpaceDetailScreen(
    shed: NurseryShed,
    batches: List<NurseryBatch>,
    orders: List<MarketplaceOrder>,
    listedBatchIds: Set<String>,
    saving: Boolean = false,
    actionError: String? = null,
    isOnline: Boolean,
    onBack: () -> Unit,
    onEditSpace: () -> Unit,
    onAddBatchInSpace: () -> Unit,
    onOpenBatch: (NurseryBatch) -> Unit,
    onDeleteSpace: (deleteBatches: Boolean, batchIds: List<String>) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    var selectedSection by remember(shed.id) { mutableStateOf("all") }
    var photoIndex by remember(shed.id) { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteBatchesChecked by remember { mutableStateOf(false) }

    val spaceBatches = remember(batches, shed.id) { batches.filter { !it.isSample && it.shedId == shed.id } }
    val filtered = remember(spaceBatches, selectedSection) {
        if (selectedSection == "all") spaceBatches else spaceBatches.filter { it.section == selectedSection }
    }
    val hasOpenOrders = remember(spaceBatches, orders) {
        val bIds = spaceBatches.map { it.id }.toSet()
        // Check if orders reference batches or match crop/open status
        orders.any { it.status in setOf("requested", "confirmed", "ready") && bIds.isNotEmpty() && spaceBatches.any { b -> b.crop.equals(it.crop, true) } }
    }

    val frac = (shed.occupied.toFloat() / shed.capacity.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val pct = (frac * 100).toInt()
    val barColor = occupancyBarColor(pct)
    val free = (shed.capacity - shed.occupied).coerceAtLeast(0)
    val (typeLabel, typeIcon) = when (shed.structureType.lowercase()) {
        "polyhouse" -> "Polyhouse" to Icons.Filled.Yard
        "shade_net" -> "Shade net" to Icons.Filled.WbShade
        else -> "Shed" to Icons.Filled.Warehouse
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Top bar
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text(shed.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
                Row {
                    IconButton(onClick = onEditSpace) { Icon(Icons.Filled.Edit, "Edit space") }
                    IconButton(
                        onClick = {
                            deleteBatchesChecked = false
                            showDeleteDialog = true
                        },
                        enabled = !saving,
                    ) { Icon(Icons.Filled.Delete, "Delete space", tint = colors.error) }
                }
            }
            if (saving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
            }
        }

        if (!actionError.isNullOrBlank()) {
            Surface(
                color = colors.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.ErrorOutline, null, tint = colors.onErrorContainer, modifier = Modifier.size(18.dp))
                    Text(actionError, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Interactive 3D Space & Polyhouse Model (drag to rotate, open door, see inside, tap batches)
            item {
                PolyhouseInteractive3DCard(
                    shed = shed,
                    batches = spaceBatches,
                    onSelectBatch = onOpenBatch,
                )
            }

            // [1] Photo carousel (up to 5 photos with dots)
            if (shed.photoFileIds.isNotEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.PhotoLibrary, null, tint = colors.primary, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text("Photo ${photoIndex + 1} of ${shed.photoFileIds.size}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            shed.photoFileIds.indices.forEach { idx ->
                                Surface(
                                    onClick = { photoIndex = idx },
                                    color = if (idx == photoIndex) colors.primary else colors.outlineVariant,
                                    shape = CircleShape,
                                    modifier = Modifier.size(8.dp),
                                ) {}
                            }
                        }
                    }
                }
            }

            // [2] Info card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(typeIcon, null, tint = colors.primary)
                                Text(typeLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            }
                            Text("$pct% occupied", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = barColor)
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                            color = barColor,
                            trackColor = colors.outlineVariant,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Occupied: ${nf.format(shed.occupied)}", style = MaterialTheme.typography.bodySmall)
                            Text("Free: ${nf.format(free)}", style = MaterialTheme.typography.bodySmall, color = colors.primary, fontWeight = FontWeight.SemiBold)
                            Text("Cap: ${nf.format(shed.capacity)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            // [3] Sections tabs
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedSection == "all", onClick = { selectedSection = "all" }, label = { Text("All (${spaceBatches.size})") })
                    shed.sections.forEach { sec ->
                        val cnt = spaceBatches.count { it.section == sec }
                        FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text("$sec ($cnt)") })
                    }
                }
            }

            // [4] Batches in this space
            if (filtered.isEmpty()) {
                item {
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No batches in ${if (selectedSection == "all") "this space" else selectedSection} yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { batch ->
                    RichBatchCard(
                        batch = batch,
                        isListed = batch.id in listedBatchIds,
                        onClick = { onOpenBatch(batch) },
                    )
                }
            }

            // [5] Bottom CTA buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(text = "+ Batch in this space", onClick = onAddBatchInSpace)
                    OutlinedButton(
                        onClick = onEditSpace,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Edit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit space", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${shed.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (spaceBatches.isEmpty()) {
                        Text("This growing space has no batches and will be permanently deleted.")
                    } else {
                        Text("Delete this space and its ${spaceBatches.size} batch${if (spaceBatches.size != 1) "es" else ""}?")
                        if (hasOpenOrders) {
                            Text(
                                text = "Warning: Batches linked to open or historical orders cannot be cascade-deleted by the server.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = deleteBatchesChecked, onCheckedChange = { deleteBatchesChecked = it })
                            Text("Also delete all ${spaceBatches.size} batches", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                val canConfirm = spaceBatches.isEmpty() || deleteBatchesChecked
                TextButton(
                    enabled = canConfirm,
                    onClick = {
                        showDeleteDialog = false
                        onDeleteSpace(deleteBatchesChecked, spaceBatches.map { it.id })
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

/**
 * Screen C: Space Editor (New & Edit)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceEditorScreen(
    existing: NurseryShed?,
    batchesInSpace: List<NurseryBatch>,
    isOnline: Boolean,
    saving: Boolean = false,
    serverError: String? = null,
    onClearServerError: () -> Unit = {},
    onUploadPhoto: suspend (String, String, ByteArray) -> ApiResult<String>,
    onBack: () -> Unit,
    onSave: (name: String, capacity: Int, structureType: String, sections: List<String>, photoIds: List<String>) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialSections = remember(existing?.id, existing?.sections) {
        existing?.sections?.ifEmpty { listOf("Bed A", "Bed B") } ?: listOf("Bed A", "Bed B")
    }

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var structureType by remember(existing?.id) { mutableStateOf(existing?.structureType ?: "polyhouse") }
    var capacityText by remember(existing?.id) { mutableStateOf(existing?.capacity?.toString() ?: "5000") }
    var sections by remember(existing?.id) { mutableStateOf(initialSections) }
    var newSectionInput by remember(existing?.id) { mutableStateOf("") }
    var photoIds by remember(existing?.id) { mutableStateOf(existing?.photoFileIds.orEmpty()) }
    var uploading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDiscard by remember { mutableStateOf(false) }
    var renamingSection by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }

    val usedSections = remember(batchesInSpace) {
        batchesInSpace.map { it.section.trim() }.filter { it.isNotBlank() }.toSet()
    }
    val occupied = existing?.occupied ?: 0
    val hasChanges = name != (existing?.name.orEmpty()) ||
        structureType != (existing?.structureType ?: "polyhouse") ||
        capacityText != (existing?.capacity?.toString() ?: "5000") ||
        sections != initialSections ||
        photoIds != (existing?.photoFileIds.orEmpty()) ||
        newSectionInput.isNotBlank()

    fun clearErrors() {
        error = null
        if (serverError != null) onClearServerError()
    }

    fun appendPendingSections(raw: String, current: List<String>): Pair<List<String>, String?> {
        val parts = raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return current to null
        val updated = current.toMutableList()
        for (p in parts) {
            if (p.length > 80) {
                return current to "Section name \"$p\" must be at most 80 characters."
            }
            if (updated.any { it.equals(p, ignoreCase = true) }) {
                return current to "Section \"$p\" already exists."
            }
            updated.add(p)
        }
        return updated to null
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploading = true
            clearErrors()
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val fileName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else "space.jpg"
                }
            }.getOrNull() ?: "space.jpg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null && bytes.isNotEmpty()) {
                when (val res = onUploadPhoto(fileName, mime, bytes)) {
                    is ApiResult.Success -> photoIds = (photoIds + res.data).distinct().take(5)
                    is ApiResult.Error -> error = res.message
                }
            } else {
                error = "Could not read selected image."
            }
            uploading = false
        }
    }

    fun tryBack() {
        if (hasChanges && !saving) showDiscard = true else if (!saving) onBack()
    }

    BackHandler(enabled = !saving) { tryBack() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = ::tryBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(
                    text = if (existing == null) "New growing space" else "Edit ${existing.name}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Card 1: Basic
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Basic", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    AppTextField(value = name, onValueChange = { name = it; clearErrors() }, label = "Space name (e.g., Polyhouse 1)")
                    Text("Structure type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("shed" to "Shed", "polyhouse" to "Polyhouse", "shade_net" to "Shade net").forEach { (key, label) ->
                            FilterChip(selected = structureType == key, onClick = { structureType = key; clearErrors() }, label = { Text(label) })
                        }
                    }
                    AppTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it.filter(Char::isDigit); clearErrors() },
                        label = "Capacity (plants)",
                        keyboardType = KeyboardType.Number,
                    )
                    if (occupied > 0) {
                        Text("Currently occupied: $occupied plants (minimum allowed capacity)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }

            // Card 2: Sections
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sections", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        sections.forEach { sec ->
                            val inUse = usedSections.any { it.equals(sec, ignoreCase = true) }
                            InputChip(
                                selected = true,
                                onClick = {
                                    if (!inUse) {
                                        renamingSection = sec
                                        renameText = sec
                                    } else {
                                        error = "\"$sec\" has active batches and cannot be renamed or removed."
                                    }
                                },
                                label = { Text(sec) },
                                trailingIcon = {
                                    if (!inUse && sections.size > 1) {
                                        IconButton(
                                            onClick = { sections = sections.filterNot { it == sec }; clearErrors() },
                                            modifier = Modifier.size(18.dp),
                                        ) { Icon(Icons.Filled.Close, "Remove", modifier = Modifier.size(14.dp)) }
                                    }
                                },
                            )
                        }
                    }
                    Text("Tap any unused section chip to rename it.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(
                            value = newSectionInput,
                            onValueChange = { newSectionInput = it; clearErrors() },
                            label = "Add section(s) (comma-separated)",
                            imeAction = ImeAction.Done,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                val (next, err) = appendPendingSections(newSectionInput, sections)
                                if (err != null) {
                                    error = err
                                } else if (next.size > sections.size) {
                                    sections = next
                                    newSectionInput = ""
                                    clearErrors()
                                }
                            },
                            modifier = Modifier.heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Text("Add")
                        }
                    }
                    if (usedSections.isNotEmpty()) {
                        Text("Sections with active batches (${usedSections.joinToString(", ")}) cannot be removed or renamed.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
            }

            // Card 3: Photos (up to 5)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Photos (${photoIds.size}/5)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        photoIds.forEachIndexed { idx, pid ->
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Photo ${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                    IconButton(onClick = { photoIds = photoIds.filterNot { it == pid }; clearErrors() }, modifier = Modifier.size(20.dp)) {
                                        Icon(Icons.Filled.Close, null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                        if (photoIds.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    runCatching { photoPicker.launch("image/*") }
                                        .onFailure { error = it.localizedMessage ?: "Could not open image picker." }
                                },
                                enabled = !uploading && !saving,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                if (uploading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else {
                                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                    Text(" Add photo")
                                }
                            }
                        }
                    }
                }
            }

            val displayError = error ?: serverError
            if (!displayError.isNullOrBlank()) {
                Surface(
                    color = colors.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.ErrorOutline, null, tint = colors.onErrorContainer, modifier = Modifier.size(18.dp))
                        Text(displayError, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                    }
                }
            }
        }

        // Sticky bottom Save button
        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (!isOnline) {
                    Text(
                        text = "Offline mode — changes will save locally and sync automatically once connected.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Button(
                    onClick = {
                        clearErrors()
                        val trimmed = name.trim()
                        val cap = capacityText.toIntOrNull() ?: 0
                        if (trimmed.isBlank()) {
                            error = "Space name is required."
                            return@Button
                        }
                        if (trimmed.length > 120) {
                            error = "Space name must be 120 characters or fewer."
                            return@Button
                        }
                        if (cap <= 0 || cap < occupied) {
                            error = "Capacity cannot be lower than $occupied plants already in this space."
                            return@Button
                        }
                        var finalSections = sections
                        if (newSectionInput.isNotBlank()) {
                            val (merged, addErr) = appendPendingSections(newSectionInput, sections)
                            if (addErr != null) {
                                error = addErr
                                return@Button
                            }
                            finalSections = merged
                            sections = merged
                            newSectionInput = ""
                        }
                        if (finalSections.isEmpty()) {
                            error = "Add at least one section."
                            return@Button
                        }
                        onSave(trimmed, cap, structureType, finalSections, photoIds)
                    },
                    enabled = !uploading && !saving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Saving…", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Save space", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    renamingSection?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingSection = null },
            title = { Text("Rename section") },
            text = {
                AppTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = "Section name",
                )
            },
            dismissButton = {
                TextButton(onClick = { renamingSection = null }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = renameText.trim()
                        if (cleaned.isBlank() || cleaned.length > 80) {
                            error = "Section name must be 1 to 80 characters."
                            renamingSection = null
                        } else if (sections.any { it != target && it.equals(cleaned, ignoreCase = true) }) {
                            error = "Section \"$cleaned\" already exists."
                            renamingSection = null
                        } else {
                            sections = sections.map { if (it == target) cleaned else it }
                            clearErrors()
                            renamingSection = null
                        }
                    },
                ) { Text("Rename", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text("Discard changes?") },
            text = { Text("Unsaved edits to this growing space will be lost.") },
            dismissButton = { TextButton(onClick = { showDiscard = false }) { Text("Keep editing") } },
            confirmButton = { TextButton(onClick = { showDiscard = false; onBack() }) { Text("Discard") } },
        )
    }
}
