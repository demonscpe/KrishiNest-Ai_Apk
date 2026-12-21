package com.krishinest_ai.ui.nursery.qr

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.nursery.batches.QrMatrixCanvas
import com.krishinest_ai.ui.nursery.batches.TrayTile
import com.krishinest_ai.ui.nursery.batches.buildTrayTiles
import com.krishinest_ai.ui.nursery.batches.generateVisualQrMatrix
import com.krishinest_ai.ui.theme.AccentGreen
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

enum class TrayLabelSize(val label: String, val colsPerPage: Int, val cellHeightPt: Int) {
    SMALL("Small tag", 3, 180),
    MEDIUM("Medium", 2, 260),
    A4_SHEET("A4 sheet", 1, 360),
}

object PrintAndShareHelper {
    private fun writeSharedFile(context: Context, fileName: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val target = File(dir, fileName)
        target.writeBytes(bytes)
        return target
    }

    fun shareBytes(context: Context, fileName: String, mimeType: String, bytes: ByteArray, title: String) {
        val file = writeSharedFile(context, fileName, bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, title)) }
    }

    fun printPdfBytes(context: Context, jobName: String, pdfBytes: ByteArray) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                try {
                    FileOutputStream(destination?.fileDescriptor).use { it.write(pdfBytes) }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        manager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun renderQrPng(payload: String, title: String, subtitle: String): ByteArray {
        val bmp = Bitmap.createBitmap(720, 880, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(AndroidColor.WHITE)

        val paintDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#0A5030") }
        val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#17251D")
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val paintSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#4F6357")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }

        val matrix = generateVisualQrMatrix(payload)
        val qrSize = 520f
        val startX = (720f - qrSize) / 2f
        val startY = 80f
        val cell = qrSize / matrix.size
        for (r in matrix.indices) {
            for (c in matrix.indices) {
                if (matrix[r][c]) {
                    canvas.drawRect(
                        startX + c * cell,
                        startY + r * cell,
                        startX + (c + 1) * cell,
                        startY + (r + 1) * cell,
                        paintDark,
                    )
                }
            }
        }
        canvas.drawText(title.take(32), 360f, 680f, paintText)
        canvas.drawText(subtitle.take(48), 360f, 730f, paintSub)
        canvas.drawText("KrishiNest AI · Verified Traceability", 360f, 800f, paintSub)

        return ByteArrayOutputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            bmp.recycle()
            out.toByteArray()
        }
    }

    fun buildPosterOrLabelPdf(title: String, subtitle: String, payload: String, footer: String): ByteArray {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val green = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#0A5030") }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0A5030")
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#33443A")
            textSize = 16f
            textAlign = Paint.Align.CENTER
        }

        c.drawText("KrishiNest AI", 297.5f, 90f, body)
        c.drawText(title.take(34), 297.5f, 130f, head)
        c.drawText(subtitle.take(55), 297.5f, 162f, body)

        val matrix = generateVisualQrMatrix(payload)
        val qrSize = 310f
        val left = (595f - qrSize) / 2f
        val top = 210f
        val cell = qrSize / matrix.size
        for (r in matrix.indices) {
            for (col in matrix.indices) {
                if (matrix[r][col]) {
                    c.drawRect(left + col * cell, top + r * cell, left + (col + 1) * cell, top + (r + 1) * cell, green)
                }
            }
        }
        c.drawText(footer.take(56), 297.5f, 590f, body)
        doc.finishPage(page)
        return ByteArrayOutputStream().use { out ->
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }

    fun buildTrayLabelsPdf(batch: NurseryBatch, trays: List<TrayTile>, sizeMode: TrayLabelSize): ByteArray {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28
        val cols = sizeMode.colsPerPage
        val cellW = (pageWidth - margin * 2) / cols
        val cellH = sizeMode.cellHeightPt
        val rowsPerPage = ((pageHeight - margin * 2) / cellH).coerceAtLeast(1)
        val perPage = cols * rowsPerPage

        val qrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#0A5030") }
        val borderPaint = Paint().apply {
            color = AndroidColor.parseColor("#CBD5CE")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#17251D")
            textSize = if (cols == 3) 11f else 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#53685B")
            textSize = if (cols == 3) 9f else 11f
        }

        val chunks = trays.ifEmpty { listOf(TrayTile(1, "T-01", batch.plantCount)) }.chunked(perPage)
        chunks.forEachIndexed { pageIndex, pageItems ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create())
            val canvas = page.canvas
            pageItems.forEachIndexed { idx, tray ->
                val r = idx / cols
                val col = idx % cols
                val x = margin + col * cellW
                val y = margin + r * cellH
                canvas.drawRect(x.toFloat() + 4f, y.toFloat() + 4f, (x + cellW - 4).toFloat(), (y + cellH - 4).toFloat(), borderPaint)

                val payload = "krishinest://tray/${batch.id}/${tray.code}"
                val matrix = generateVisualQrMatrix(payload)
                val qrSize = (minOf(cellW, cellH) * 0.56f)
                val qx = x + (cellW - qrSize) / 2f
                val qy = y + 14f
                val cell = qrSize / matrix.size
                for (mr in matrix.indices) {
                    for (mc in matrix.indices) {
                        if (matrix[mr][mc]) {
                            canvas.drawRect(qx + mc * cell, qy + mr * cell, qx + (mc + 1) * cell, qy + (mr + 1) * cell, qrPaint)
                        }
                    }
                }
                val textY = qy + qrSize + 18f
                canvas.drawText("${tray.code} · ${batch.crop}".take(24), x + 12f, textY, titlePaint)
                canvas.drawText("${batch.variety} · ${tray.plantCount} plants".take(28), x + 12f, textY + 14f, metaPaint)
                canvas.drawText("Sown: ${batch.sowingDate ?: "—"}", x + 12f, textY + 27f, metaPaint)
            }
            doc.finishPage(page)
        }
        return ByteArrayOutputStream().use { out ->
            doc.writeTo(out)
            doc.close()
            out.toByteArray()
        }
    }
}

/**
 * Unified 3-tab QR Center: [ Nursery ] [ Listings ] [ Trays ]
 * Supports poster/label printing (Android PrintManager PDF), PNG sharing, and batch tray selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrCenterScreen(
    state: NurseryHomeState,
    initialTab: Int = 0, // 0 = Nursery, 1 = Listings, 2 = Trays
    initialBatchId: String? = null,
    initialListingId: String? = null,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val realBatches = remember(state.batches) { state.batches.filter { !it.isSample } }
    var selectedListingId by remember(initialListingId, state.listings) {
        mutableStateOf(initialListingId ?: state.listings.firstOrNull()?.id.orEmpty())
    }
    var selectedBatchId by remember(initialBatchId, realBatches) {
        mutableStateOf(initialBatchId ?: realBatches.firstOrNull()?.id.orEmpty())
    }
    var labelSize by remember { mutableStateOf(TrayLabelSize.MEDIUM) }
    var selectedTrayCodes by remember(selectedBatchId) { mutableStateOf<Set<String>>(emptySet()) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Icon(Icons.Filled.QrCode2, null, tint = colors.primary)
                    Text(
                        text = " QR & Print Center",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                PrimaryTabRow(selectedTabIndex = tabIndex) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Nursery") })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Listings") })
                    Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Trays") })
                }
            }
        }

        statusNote?.let { note ->
            Surface(color = AccentGreen.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth()) {
                Text(note, style = MaterialTheme.typography.labelMedium, color = colors.primary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }

        when (tabIndex) {
            0 -> {
                val publicId = state.nurseryPublicId.ifBlank { state.nurseryName.lowercase().replace(" ", "-") }
                val nurseryUrl = "https://krishinest.ai/nurseries/$publicId"
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surface),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = state.nurseryName.ifBlank { "My Nursery" },
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    if (state.verified) {
                                        Icon(Icons.Filled.Verified, null, tint = AccentGreen, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Text("Scan to see our plants", style = MaterialTheme.typography.bodyMedium, color = colors.primary)
                                Surface(color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 2.dp) {
                                    QrMatrixCanvas(payload = nurseryUrl, modifier = Modifier.padding(14.dp).size(200.dp))
                                }
                                Text(nurseryUrl, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Browse plants at ${state.nurseryName}: $nurseryUrl")
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, "Share nursery link")) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                                Text(" Share")
                            }
                            OutlinedButton(
                                onClick = {
                                    val png = PrintAndShareHelper.renderQrPng(nurseryUrl, state.nurseryName.ifBlank { "My Nursery" }, "Scan to see our plants")
                                    PrintAndShareHelper.shareBytes(context, "nursery-qr.png", "image/png", png, "Save or share QR image")
                                    statusNote = "Nursery QR image ready to save or share."
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                                Text(" Save PNG")
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                val pdf = PrintAndShareHelper.buildPosterOrLabelPdf(
                                    title = state.nurseryName.ifBlank { "KrishiNest Nursery" },
                                    subtitle = "Scan to browse healthy seedlings and order online",
                                    payload = nurseryUrl,
                                    footer = nurseryUrl,
                                )
                                PrintAndShareHelper.printPdfBytes(context, "KrishiNest Nursery Poster", pdf)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Filled.Print, null, modifier = Modifier.size(18.dp))
                            Text("  Print poster (PDF)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                val activeListing: MyListing? = state.listings.find { it.id == selectedListingId } ?: state.listings.firstOrNull()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (state.listings.isEmpty()) {
                        item {
                            Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("No listings yet. Create a listing in Market > Listings first.", modifier = Modifier.padding(18.dp))
                            }
                        }
                    } else {
                        item {
                            Text("Choose listing", style = MaterialTheme.typography.labelLarge)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.listings.forEach { l ->
                                    FilterChip(
                                        selected = l.id == activeListing?.id,
                                        onClick = { selectedListingId = l.id },
                                        label = { Text("${l.crop} (${l.plantCount})") },
                                    )
                                }
                            }
                        }
                        if (activeListing != null) {
                            val listingUrl = "https://krishinest.ai/listings/${activeListing.id}"
                            item {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("${activeListing.crop}${if (activeListing.variety.isNotBlank()) " · ${activeListing.variety}" else ""}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                        Text("Rs %.2f / plant · %d in stock".format(activeListing.pricePerPlant, activeListing.plantCount), color = colors.primary, fontWeight = FontWeight.SemiBold)
                                        Surface(color = Color.White, shape = RoundedCornerShape(16.dp), shadowElevation = 2.dp) {
                                            QrMatrixCanvas(payload = listingUrl, modifier = Modifier.padding(14.dp).size(190.dp))
                                        }
                                        Text(listingUrl, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val png = PrintAndShareHelper.renderQrPng(listingUrl, "${activeListing.crop} - ${activeListing.variety}", "Rs %.2f / plant".format(activeListing.pricePerPlant))
                                            PrintAndShareHelper.shareBytes(context, "listing-qr.png", "image/png", png, "Share listing QR")
                                            statusNote = "Listing QR image ready."
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                                        Text(" Share / Save")
                                    }
                                    Button(
                                        onClick = {
                                            val pdf = PrintAndShareHelper.buildPosterOrLabelPdf(
                                                title = "${activeListing.crop} (${activeListing.variety})",
                                                subtitle = "Rs %.2f / plant · Min ${activeListing.minimumPlants} plants".format(activeListing.pricePerPlant),
                                                payload = listingUrl,
                                                footer = "${state.nurseryName} · $listingUrl",
                                            )
                                            PrintAndShareHelper.printPdfBytes(context, "Listing QR - ${activeListing.crop}", pdf)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Filled.Print, null, modifier = Modifier.size(18.dp))
                                        Text(" Print label")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val activeBatch: NurseryBatch? = realBatches.find { it.id == selectedBatchId } ?: realBatches.firstOrNull()
                val trays = remember(activeBatch) { activeBatch?.let { buildTrayTiles(it) }.orEmpty() }
                val effectiveSelected = remember(selectedTrayCodes, trays) {
                    trays.filter { it.code in selectedTrayCodes }
                }
                Column(modifier = Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeBatch == null) {
                        Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Create a batch first to print tray QR labels.", modifier = Modifier.padding(18.dp))
                        }
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            realBatches.forEach { b ->
                                FilterChip(
                                    selected = b.id == activeBatch.id,
                                    onClick = { selectedBatchId = b.id },
                                    label = { Text("${b.crop} (${b.batchName.ifBlank { b.id.take(5) }})") },
                                )
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TrayLabelSize.entries.forEach { sz ->
                                FilterChip(
                                    selected = labelSize == sz,
                                    onClick = { labelSize = sz },
                                    label = { Text(sz.label) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${effectiveSelected.size} / ${trays.size} trays selected", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            Row {
                                TextButton(onClick = { selectedTrayCodes = trays.map { it.code }.toSet() }) { Text("Select all") }
                                TextButton(onClick = { selectedTrayCodes = emptySet() }) { Text("Clear") }
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(trays, key = { it.code }) { tray ->
                                val picked = tray.code in selectedTrayCodes
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = if (picked) colors.primaryContainer else colors.surface),
                                    border = BorderStroke(1.dp, if (picked) colors.primary else colors.outlineVariant),
                                    modifier = Modifier.clickable {
                                        selectedTrayCodes = if (picked) selectedTrayCodes - tray.code else selectedTrayCodes + tray.code
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            Text(tray.code, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${tray.plantCount} pcs", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                        Icon(
                                            if (picked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            null,
                                            tint = if (picked) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val list = effectiveSelected.ifEmpty { trays.take(24) }
                                    val pdf = PrintAndShareHelper.buildTrayLabelsPdf(activeBatch, list, labelSize)
                                    PrintAndShareHelper.shareBytes(context, "trays-${activeBatch.crop.lowercase()}.pdf", "application/pdf", pdf, "Share or save tray PDF")
                                    statusNote = "Generated ${list.size} tray labels PDF."
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                                Text(" Share PDF")
                            }
                            Button(
                                onClick = {
                                    val list = effectiveSelected.ifEmpty { trays.take(24) }
                                    val pdf = PrintAndShareHelper.buildTrayLabelsPdf(activeBatch, list, labelSize)
                                    PrintAndShareHelper.printPdfBytes(context, "Trays - ${activeBatch.crop}", pdf)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Print, null, modifier = Modifier.size(18.dp))
                                Text(" Print selected", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
