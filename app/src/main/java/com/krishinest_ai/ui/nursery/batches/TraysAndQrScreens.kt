package com.krishinest_ai.ui.nursery.batches

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.BatchHistoryEntry
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch

/**
 * Screen F: Trays Screen (3 columns, 24 per page, pagination, Tray Detail Sheet with QR, Scan Tray).
 */
@Composable
fun TraysScreen(
    batch: NurseryBatch,
    onBack: () -> Unit,
    onScanTray: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val (totalTrays, perTray) = resolvedTrays(batch)
    val style = stageStyleFor(batch.growthStage, batch.status)

    val allTrays = remember(batch.id, totalTrays, perTray, batch.plantCount) {
        buildTrayTiles(batch)
    }

    val pageSize = 24
    val pageCount = ((allTrays.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    var currentPage by remember { mutableIntStateOf(0) }
    val pageItems = remember(allTrays, currentPage) {
        val from = currentPage * pageSize
        val to = minOf(from + pageSize, allTrays.size)
        if (from < to) allTrays.subList(from, to) else emptyList()
    }
    var selectedTray by remember { mutableStateOf<TrayTile?>(null) }

    val batchCode = batch.batchName.ifBlank { batch.id.take(6).uppercase() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text("Trays - $batchCode", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "KrishiNest Trays ($batchCode): $totalTrays trays x $perTray plants (${batch.plantCount} total)")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share tray summary")) }
                    },
                ) { Icon(Icons.Filled.Share, "Share trays") }
            }
        }

        Surface(
            color = colors.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Text(
                text = "$totalTrays trays  |  $perTray plants each  |  ${batch.plantCount} total",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onPrimaryContainer,
                modifier = Modifier.padding(14.dp),
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(pageItems, key = { it.number }) { tray ->
                Card(
                    onClick = { selectedTray = tray },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = style.badgeBg),
                    border = BorderStroke(1.dp, style.badgeFg.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(tray.code, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = style.badgeFg)
                        Text("${tray.plantCount} plants", style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                    }
                }
            }
        }

        if (pageCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(enabled = currentPage > 0, onClick = { currentPage-- }) { Text("Previous") }
                Text("Page ${currentPage + 1} of $pageCount", style = MaterialTheme.typography.labelLarge)
                TextButton(enabled = currentPage < pageCount - 1, onClick = { currentPage++ }) { Text("Next") }
            }
        }

        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onScanTray,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.QrCodeScanner, null, modifier = Modifier.size(18.dp))
                    Text("  Scan a tray", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        val labels = allTrays.joinToString("\n") { "${batch.crop} ($batchCode) · ${it.code} · ${it.plantCount} plants" }
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, labels)
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Print / Share tray labels")) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Print all labels") }
            }
        }
    }

    selectedTray?.let { tray ->
        TrayDetailBottomSheet(
            tray = tray,
            batch = batch,
            onDismiss = { selectedTray = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrayDetailBottomSheet(
    tray: TrayTile,
    batch: NurseryBatch,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val style = stageStyleFor(batch.growthStage, batch.status)
    val qrPayload = "krishinest://tray/${batch.id}/${tray.code}"

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Tray ${tray.code}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text("${batch.crop}${if (batch.variety.isNotBlank()) " · ${batch.variety}" else ""}", style = MaterialTheme.typography.titleSmall)
            Text("${batch.shedName} / ${batch.section} · ${tray.plantCount} plants · ${style.label}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Text("Sown ${formatShortDate(batch.sowingDate)} · Ready ${formatShortDate(batch.expectedReadyDate)}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)

            // Offline crisp QR graphic
            Surface(color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 2.dp) {
                QrMatrixCanvas(payload = qrPayload, modifier = Modifier.padding(14.dp).size(168.dp))
            }

            Text(
                text = "QR opens tray info offline and links to batch provenance.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "KrishiNest Tray ${tray.code} (${batch.crop}): $qrPayload")
                    }
                    runCatching { context.startActivity(Intent.createChooser(share, "Share tray QR")) }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                Text("  Share QR label")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun QrMatrixCanvas(payload: String, modifier: Modifier = Modifier) {
    val matrix = remember(payload) { generateVisualQrMatrix(payload) }
    Canvas(modifier = modifier.aspectRatio(1f)) {
        val count = matrix.size
        val cell = size.width / count
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color(0xFF0A5030),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

/**
 * Scan / Enter tray or batch code sheet (supports manual entry & instant tray lookup).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanTraySheet(
    batches: List<NurseryBatch>,
    onOpenBatch: (NurseryBatch) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var code by remember { mutableStateOf("") }
    val matched = remember(code, batches) {
        val q = code.trim().lowercase()
        if (q.isBlank()) null
        else batches.firstOrNull {
            it.id.lowercase().contains(q) || it.batchName.lowercase().contains(q) || q.contains(it.id.lowercase())
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.QrCodeScanner, null, tint = colors.primary)
                Text("Scan or Enter Tray / Batch Code", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
            AppTextField(
                value = code,
                onValueChange = { code = it },
                label = "Enter tray QR, batch code, or crop",
                imeAction = ImeAction.Search,
            )
            if (matched != null) {
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${matched.crop} (${matched.variety})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${matched.shedName} / ${matched.section} · ${matched.plantCount} plants · ${matched.growthStage}", style = MaterialTheme.typography.bodySmall)
                        PrimaryButton(text = "Open batch", onClick = { onOpenBatch(matched) })
                    }
                }
            } else if (code.isNotBlank()) {
                Text("No batch found matching \"$code\".", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

// =========================================================================
// Screen G: SMALL SHEETS (Stage change, Close batch, Passport, History)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageChangeSheet(
    currentStage: String,
    onDismiss: () -> Unit,
    onConfirm: (newStage: String, note: String) -> Unit,
) {
    var selected by remember { mutableStateOf((nextStageAfter(currentStage) ?: currentStage).trim().lowercase()) }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Change Growth Stage", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("sown" to "Sown", "germination" to "Germination", "seedling" to "Seedling", "ready" to "Ready")
                    .forEach { (k, lbl) ->
                        FilterChip(selected = selected == k, onClick = { selected = k }, label = { Text(lbl, maxLines = 1, softWrap = false) })
                    }
            }
            AppTextField(value = note, onValueChange = { note = it }, label = "Optional observation note", imeAction = ImeAction.Done)
            PrimaryButton(text = "Update stage", onClick = { onConfirm(selected, note.trim()) })
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseBatchSheet(
    hasOpenOrders: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var reason by remember { mutableStateOf("All plants sold / distributed") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Close Batch", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (hasOpenOrders) {
                Surface(color = Sun.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WarningAmber, null, tint = Color(0xFF8C5A00))
                        Text("Cannot close a batch while open marketplace orders exist.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                Text("Closing archives this batch and unpublishes any active marketplace listing.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            AppTextField(value = reason, onValueChange = { reason = it }, label = "Closure reason", imeAction = ImeAction.Done)
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = !hasOpenOrders,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text("Confirm close batch", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportSheet(
    batch: NurseryBatch,
    passport: NurseryBackendService.BatchPassportSummary?,
    isOnline: Boolean,
    onIssueOrRotate: suspend () -> ApiResult<NurseryBackendService.BatchPassportSummary>,
    onRevoke: suspend () -> ApiResult<Unit>,
    onChanged: (NurseryBackendService.BatchPassportSummary?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Verified, null, tint = AccentGreen)
                Text("Plant Passport", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
            if (passport != null) {
                Surface(color = Color.White, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
                    QrMatrixCanvas(payload = "krishinest://passport/${passport.token}", modifier = Modifier.padding(12.dp).size(152.dp))
                }
                Text("Token: ${passport.token}", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                Surface(color = Sun.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Rotating or revoking will permanently invalidate the current QR.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "KrishiNest Passport (${passport.grade}) for ${batch.crop}: ${passport.token}")
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share passport")) }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text("Share") }
                    OutlinedButton(
                        enabled = isOnline && !loading,
                        onClick = {
                            scope.launch {
                                loading = true; error = null
                                when (val res = onIssueOrRotate()) {
                                    is ApiResult.Success -> onChanged(res.data)
                                    is ApiResult.Error -> error = res.message
                                }
                                loading = false
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { Text("Rotate") }
                    TextButton(
                        enabled = isOnline && !loading,
                        onClick = {
                            scope.launch {
                                loading = true; error = null
                                when (val res = onRevoke()) {
                                    is ApiResult.Success -> onChanged(null)
                                    is ApiResult.Error -> error = res.message
                                }
                                loading = false
                            }
                        },
                    ) { Text("Revoke", color = colors.error) }
                }
            } else {
                Text("Issue a cryptographic plant passport QR so farmers can verify seed provenance and batch history.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                PrimaryButton(
                    text = if (loading) "Issuing…" else "Issue passport",
                    onClick = {
                        if (!isOnline || loading) return@PrimaryButton
                        scope.launch {
                            loading = true; error = null
                            when (val res = onIssueOrRotate()) {
                                is ApiResult.Success -> onChanged(res.data)
                                is ApiResult.Error -> error = res.message
                            }
                            loading = false
                        }
                    },
                )
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchHistorySheet(
    batchId: String,
    onLoadHistory: suspend (String) -> ApiResult<List<BatchHistoryEntry>>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var loading by remember { mutableStateOf(true) }
    var entries by remember { mutableStateOf<List<BatchHistoryEntry>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(batchId) {
        loading = true
        when (val res = onLoadHistory(batchId)) {
            is ApiResult.Success -> entries = res.data
            is ApiResult.Error -> error = res.message
        }
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.History, null, tint = colors.primary)
                    Text("Change History", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close") }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (error != null) {
                Text(error.orEmpty(), color = colors.error)
            } else if (entries.isEmpty()) {
                Text("No changes recorded yet.", color = colors.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(entries, key = { it.id }) { e ->
                        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(e.summary, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                            Text(e.changedAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
