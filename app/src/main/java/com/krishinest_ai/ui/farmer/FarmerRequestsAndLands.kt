package com.krishinest_ai.ui.farmer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.krishinest_ai.backend.FarmerBackendService.CropTimelineItem
import com.krishinest_ai.backend.FarmerBackendService.FarmerCropData
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.backend.NurseryBackendService.MapPointData
import com.krishinest_ai.backend.NurseryBackendService.MapStructureData
import com.krishinest_ai.backend.NurseryBackendService.PlaceSearchResult
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.security.SecureScreenEffect
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.nursery.MapBaseLayer
import com.krishinest_ai.ui.nursery.NurserySlippyMapCanvas
import com.krishinest_ai.ui.nursery.PhotonPlaceSearchBox
import com.krishinest_ai.ui.nursery.computeBoundaryAreaSqMeters
import com.krishinest_ai.ui.nursery.orders.ThreadChatScreen
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.roundToInt

data class ParsedFarmerCropRow(
    val crop: String,
    val variety: String,
    val quantity: Int,
    val status: String,
    val plantingDate: String,
)

/** Pure unit-testable Farmer Crop CSV parser (Section 2.4). */
fun parseFarmerCropCsvRows(csvText: String): Result<List<ParsedFarmerCropRow>> {
    val clean = csvText.removePrefix("\uFEFF").trim()
    if (clean.isBlank()) return Result.failure(IllegalArgumentException("CSV file is empty."))
    val lines = clean.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.size < 2) return Result.failure(IllegalArgumentException("Include header + at least 1 crop row."))
    val rows = lines.drop(1)
    if (rows.size > 100) return Result.failure(IllegalArgumentException("Maximum 100 crop rows per CSV upload."))
    return Result.success(
        rows.mapIndexed { idx, line ->
            val cols = line.split(',').map { it.trim().trim('"') }
            val crop = cols.getOrNull(0).orEmpty()
            if (crop.isBlank()) return Result.failure(IllegalArgumentException("Row ${idx + 2}: crop name required."))
            val variety = cols.getOrNull(1).orEmpty()
            val qty = cols.getOrNull(2)?.toIntOrNull()?.takeIf { it > 0 }
                ?: return Result.failure(IllegalArgumentException("Row ${idx + 2}: positive quantity required."))
            val status = cols.getOrNull(3)?.takeIf { it in setOf("Planned", "Planted", "Harvested") } ?: "Planted"
            val date = cols.getOrNull(4)?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: LocalDate.now().toString()
            ParsedFarmerCropRow(crop, variety, qty, status, date)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerRequestsTab(
    state: FarmerUiState,
    onRefresh: () -> Unit,
    onPayOnline: (orderId: String, upiId: String) -> Unit,
    onSwitchToPayAtNursery: (orderId: String) -> Unit,
    onCancelOrder: (orderId: String, reason: String) -> Unit,
    onDownloadReceipt: suspend (orderId: String) -> ApiResult<ByteArray>,
    onDownloadInvoice: suspend (orderId: String) -> ApiResult<ByteArray> = { ApiResult.Error("Invoice unavailable.") },
    onSubmitReview: (orderId: String, rating: Int, comment: String, onDone: () -> Unit) -> Unit,
    onLoadMessages: suspend (isPlantRequest: Boolean, threadId: String) -> ApiResult<List<ThreadMessageItem>>,
    onSendMessage: suspend (isPlantRequest: Boolean, threadId: String, text: String, photoIds: List<String>) -> ApiResult<ThreadMessageItem>,
    onUploadChatPhoto: suspend (fileName: String, contentType: String, bytes: ByteArray) -> ApiResult<String>,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Orders, 1=Plant requests
    var activeOrderForPay by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var activeOrderForReview by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var activeChatThread by remember { mutableStateOf<Triple<Boolean, String, String>?>(null) }

    activeChatThread?.let { (isReq, id, title) ->
        ThreadChatScreen(
            title = title,
            subtitle = if (isReq) "Plant Request Chat" else "Order Chat",
            isPlantRequest = isReq,
            threadId = id,
            onLoadMessages = onLoadMessages,
            onSendMessage = onSendMessage,
            onUploadPhoto = onUploadChatPhoto,
            onBack = { activeChatThread = null },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Text(
                    text = "My Orders & Requests",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(selected = segment == 0, onClick = { segment = 0 }, text = { Text("Orders (${state.orders.size})") })
                    Tab(selected = segment == 1, onClick = { segment = 1 }, text = { Text("Requests (${state.plantRequests.size})") })
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            if (state.isInitialLoading && state.orders.isEmpty() && state.plantRequests.isEmpty()) {
                CardListSkeletonLayout()
            } else if (segment == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.orders.isEmpty()) {
                        item {
                            Text("No orders placed yet. Explore seedlings in Market!", color = colors.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                        }
                    }
                    items(state.orders, key = { it.id }) { o ->
                        FarmerOrderCard(
                            order = o,
                            isOnline = state.isOnline,
                            onPayOnline = { activeOrderForPay = o },
                            onSwitchCod = { onSwitchToPayAtNursery(o.id) },
                            onCancel = { onCancelOrder(o.id, "Cancelled by farmer") },
                            onReceipt = {
                                scope.launch {
                                    when (val res = onDownloadReceipt(o.id)) {
                                        is ApiResult.Success -> PrintAndShareHelper.shareBytes(context, "${o.requestCode}-receipt.pdf", "application/pdf", res.data, "Receipt ${o.requestCode}")
                                        is ApiResult.Error -> Unit
                                    }
                                }
                            },
                            onInvoice = {
                                scope.launch {
                                    when (val res = onDownloadInvoice(o.id)) {
                                        is ApiResult.Success -> PrintAndShareHelper.shareBytes(context, "${o.requestCode}-invoice.pdf", "application/pdf", res.data, "Invoice ${o.requestCode}")
                                        is ApiResult.Error -> Unit
                                    }
                                }
                            },
                            onReview = { activeOrderForReview = o },
                            onChat = { activeChatThread = Triple(false, o.id, o.requestCode) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.plantRequests.isEmpty()) {
                        item {
                            Text("No custom plant requests yet. Pick a nursery in Market to request one.", color = colors.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                        }
                    }
                    items(state.plantRequests, key = { it.id }) { req ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${req.crop}${if (req.variety.isNotBlank()) " · ${req.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                                        Text(req.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                Text("${req.quantity} plants · Needed in ${req.neededWithinDays} days", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                if (req.updates.isNotEmpty()) {
                                    Text("Latest update: ${req.updates.last().message}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                }
                                OutlinedButton(onClick = { activeChatThread = Triple(true, req.id, req.crop) }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(16.dp))
                                    Text("  Open Chat")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeOrderForPay?.let { ord ->
        // Hardware screen capture & Recent-Apps thumbnail block during payment entry (Section 7.6)
        SecureScreenEffect(enabled = true)
        var method by remember { mutableStateOf("upi") } // upi | netbanking | card
        var upi by remember { mutableStateOf("farmer@upi") }
        var mpin by remember { mutableStateOf("") }
        var bankCode by remember { mutableStateOf("SBI") }
        var cardLast4 by remember { mutableStateOf("") }
        val readyToAuthorize = when (method) {
            "upi" -> upi.contains("@") && mpin.length >= 4
            "netbanking" -> bankCode.isNotBlank()
            else -> cardLast4.length >= 4
        }
        AlertDialog(
            onDismissRequest = { activeOrderForPay = null },
            title = { Text("Secure Payment Gateway") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Order ${ord.requestCode} · ₹${ord.totalAmount.toInt()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = method == "upi", onClick = { method = "upi" }, label = { Text("UPI MPIN") })
                        FilterChip(selected = method == "netbanking", onClick = { method = "netbanking" }, label = { Text("Net Bank") })
                        FilterChip(selected = method == "card", onClick = { method = "card" }, label = { Text("Card") })
                    }
                    when (method) {
                        "upi" -> {
                            AppTextField(value = upi, onValueChange = { upi = it }, label = "UPI ID (e.g. farmer@upi)")
                            AppTextField(value = mpin, onValueChange = { mpin = it.filter(Char::isDigit).take(6) }, label = "4 or 6-digit Demo UPI MPIN", isPassword = true, keyboardType = KeyboardType.Number)
                        }
                        "netbanking" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("SBI", "HDFC", "ICICI", "APGVB").forEach { b ->
                                    FilterChip(selected = bankCode == b, onClick = { bankCode = b }, label = { Text(b) })
                                }
                            }
                        }
                        else -> {
                            AppTextField(value = cardLast4, onValueChange = { cardLast4 = it.filter(Char::isDigit).take(16) }, label = "Demo Card Number (4+ digits)", keyboardType = KeyboardType.Number)
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { activeOrderForPay = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = readyToAuthorize,
                    onClick = {
                        val payerHandle = when (method) {
                            "upi" -> upi
                            "netbanking" -> "${bankCode.lowercase()}@netbank"
                            else -> "card${cardLast4.takeLast(4)}@card"
                        }
                        onPayOnline(ord.id, payerHandle)
                        activeOrderForPay = null
                    },
                ) { Text("Authorize ₹${ord.totalAmount.toInt()}", fontWeight = FontWeight.Bold) }
            },
        )
    }

    activeOrderForReview?.let { ord ->
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!busy) activeOrderForReview = null },
            title = { Text("Rate ${ord.crop} Order") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            FilterChip(selected = rating == star, onClick = { rating = star }, label = { Text("$star★") })
                        }
                    }
                    AppTextField(value = comment, onValueChange = { comment = it }, label = "Feedback for nursery")
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { activeOrderForReview = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        onSubmitReview(ord.id, rating, comment) { busy = false; activeOrderForReview = null }
                    },
                ) { Text("Submit", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun FarmerOrderCard(
    order: MarketplaceOrder,
    isOnline: Boolean,
    onPayOnline: () -> Unit,
    onSwitchCod: () -> Unit,
    onCancel: () -> Unit,
    onReceipt: () -> Unit,
    onInvoice: () -> Unit = {},
    onReview: () -> Unit,
    onChat: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val steps = listOf("requested", "confirmed", "packed", "dispatched", "ready", "delivered")
    val currentStage = order.fulfilmentStage.ifBlank { order.status }
    val stepIdx = steps.indexOf(currentStage)

    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(order.requestCode, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                    Text(currentStage.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text("${order.crop}${if (order.variety.isNotBlank()) " · ${order.variety}" else ""} — ${order.plants} plants · ₹${order.totalAmount.toInt()}", style = MaterialTheme.typography.bodyMedium)
            Text("Payment: ${order.paymentOption.replace("_", " ")} (${order.paymentStatus})", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)

            // 6-step timeline strip
            if (stepIdx >= 0) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.forEachIndexed { idx, s ->
                        Surface(
                            color = if (idx <= stepIdx) AccentGreen.copy(alpha = 0.2f) else colors.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = s.replaceFirstChar(Char::uppercase),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx <= stepIdx) EmeraldPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.paymentOption == "online" && order.paymentStatus != "paid" && order.status !in setOf("cancelled", "rejected")) {
                    Button(enabled = isOnline, onClick = onPayOnline) {
                        Icon(Icons.Filled.Payments, null, modifier = Modifier.size(16.dp))
                        Text(" Pay Demo UPI")
                    }
                    OutlinedButton(enabled = isOnline, onClick = onSwitchCod) { Text("Pay at Nursery") }
                }
                OutlinedButton(onClick = onChat) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(16.dp))
                    Text(" Chat")
                }
                OutlinedButton(enabled = isOnline, onClick = onReceipt) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                    Text(" Receipt PDF")
                }
                OutlinedButton(enabled = isOnline, onClick = onInvoice) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                    Text(" Invoice PDF")
                }
                if (order.status == "delivered") {
                    OutlinedButton(enabled = isOnline, onClick = onReview) {
                        Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp))
                        Text(" Review")
                    }
                }
                if (order.status == "requested") {
                    OutlinedButton(enabled = isOnline, onClick = onCancel) {
                        Icon(Icons.Filled.Cancel, null, tint = ErrorLight, modifier = Modifier.size(16.dp))
                        Text(" Cancel", color = ErrorLight)
                    }
                }
            }
        }
    }
}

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
    onCreatePlot: (landId: String, name: String, area: Double, unit: String, onDone: () -> Unit) -> Unit,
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
    ) -> Unit,
    onLoadTimeline: suspend (cropId: String) -> ApiResult<List<CropTimelineItem>>,
    onAddTimeline: suspend (cropId: String, kind: String, dateIso: String, notes: String, alive: Int?, health: String?) -> ApiResult<Unit>,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Fields Map, 1=Plots & Crops

    var searchQuery by remember { mutableStateOf("") }
    var mapCenter by remember { mutableStateOf(MapPointData(17.385, 78.4867)) }
    var mapZoom by remember { mutableIntStateOf(16) }
    var mapLayer by remember { mutableStateOf(MapBaseLayer.SATELLITE) }
    val draftBoundary = remember { mutableStateListOf<MapPointData>() }
    var fieldName by remember { mutableStateOf("") }
    var soilNotes by remember { mutableStateOf("") }
    var waterSource by remember { mutableStateOf("borewell") }
    var fieldErr by remember { mutableStateOf<String?>(null) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var savingField by remember { mutableStateOf(false) }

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
            gpsStatus = "GPS corner #${draftBoundary.size} captured (${"%.5f".format(pt.lat)}, ${"%.5f".format(pt.lng)})"
            fieldErr = null
        } else {
            gpsStatus = "Waiting for outdoor GPS fix — or tap corner directly on satellite map."
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) captureGpsCorner() else fieldErr = "Location permission needed for GPS boundary walk."
    }

    fun handleCropCsvUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            }
            if (raw.isNullOrBlank()) return@launch
            val plot = state.plots.firstOrNull()
            val land = state.fields.firstOrNull()
            if (plot == null || land == null) {
                fieldErr = "Create at least 1 Field and 1 Plot before importing a Crop CSV."
                return@launch
            }
            parseFarmerCropCsvRows(raw).onSuccess { rows ->
                rows.forEach { r ->
                    onCreateCrop(land.id, plot.id, r.crop, r.variety, r.status, r.plantingDate, null, r.quantity, "plants", "csv_import", "", {}, {})
                }
            }
        }
    }

    val cropCsvOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        handleCropCsvUri(uri)
    }
    val cropCsvFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        handleCropCsvUri(uri)
    }

    var showAddPlot by remember { mutableStateOf(false) }
    var showAddCrop by remember { mutableStateOf(false) }
    var timelineCrop by remember { mutableStateOf<FarmerCropData?>(null) }

    val existingPolygons = remember(state.fields) {
        state.fields.mapNotNull { f ->
            if (f.boundary.size < 3) null
            else MapStructureData(
                id = f.id,
                name = f.name,
                kind = "polyhouse",
                lat = f.boundary.map { it.lat }.average(),
                lng = f.boundary.map { it.lng }.average(),
                corners = f.boundary,
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Text(
                    text = "My Lands & Crops",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(selected = segment == 0, onClick = { segment = 0 }, text = { Text("Fields Map (${state.fields.size})") })
                    Tab(selected = segment == 1, onClick = { segment = 1 }, text = { Text("Crops (${state.crops.size})") })
                }
            }
        }

        if (segment == 0) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhotonPlaceSearchBox(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearch = onSearchPlaces,
                        onSelectPlace = { p -> mapCenter = MapPointData(p.latitude, p.longitude); mapZoom = 17 },
                    )
                }
                Box(Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 14.dp)) {
                    NurserySlippyMapCanvas(
                        center = mapCenter,
                        zoom = mapZoom,
                        layer = mapLayer,
                        lowDataMode = lowDataMode,
                        boundary = draftBoundary,
                        structures = existingPolygons,
                        selectedStructureId = null,
                        markerPoint = null,
                        onCenterChanged = { mapCenter = it },
                        onZoomChanged = { z, c -> mapZoom = z; mapCenter = c },
                        onLayerChanged = { mapLayer = it },
                        onMapTap = { pt, _ -> draftBoundary.add(pt); fieldErr = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val areaSqM = computeBoundaryAreaSqMeters(draftBoundary)
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) captureGpsCorner() else runCatching { gpsPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.MyLocation, null, Modifier.size(16.dp))
                        Text("  Walk GPS Boundary (+ Record Current Corner)")
                    }
                    gpsStatus?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (areaSqM > 1) "${draftBoundary.size} corners · ${areaSqM.roundToInt()} m² (${"%.2f".format(areaSqM / 4046.86)} acres)" else "Tap 3+ corners on map to draw field",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row {
                            TextButton(enabled = draftBoundary.isNotEmpty(), onClick = { draftBoundary.removeAt(draftBoundary.lastIndex) }) {
                                Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(16.dp))
                                Text(" Undo")
                            }
                            TextButton(enabled = draftBoundary.isNotEmpty(), onClick = { draftBoundary.clear() }) { Text("Clear") }
                        }
                    }
                    AppTextField(value = fieldName, onValueChange = { fieldName = it; fieldErr = null }, label = "Field name (e.g., East Plot)")
                    AppTextField(value = soilNotes, onValueChange = { soilNotes = it }, label = "Soil notes (e.g., Red loam, pH 6.5)")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("borewell", "canal", "rainfed", "other").forEach { src ->
                            FilterChip(selected = waterSource == src, onClick = { waterSource = src }, label = { Text(src.replaceFirstChar(Char::uppercase)) })
                        }
                    }
                    fieldErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                    Button(
                        enabled = state.isOnline && !savingField && fieldName.isNotBlank() && draftBoundary.size >= 3,
                        onClick = {
                            savingField = true; fieldErr = null
                            onSaveField(null, fieldName, searchQuery, draftBoundary.toList(), waterSource, soilNotes, "", 0,
                                { e -> savingField = false; fieldErr = e },
                                { savingField = false; fieldName = ""; soilNotes = ""; draftBoundary.clear() },
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text(if (savingField) "Saving field…" else "Save Farm Field", fontWeight = FontWeight.Bold) }
                }
            }
        } else {
            PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(enabled = state.fields.isNotEmpty(), onClick = { showAddPlot = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(" Add Plot")
                                }
                                Button(enabled = state.fields.isNotEmpty() && state.plots.isNotEmpty(), onClick = { showAddCrop = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Eco, null, Modifier.size(16.dp)); Text(" Add Crop")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val tpl = "crop,variety,quantity,status,planting_date\nTomato,Arka Rakshak,500,Planted,2026-12-22\nChilli,Teja S-17,800,Planned,2027-01-05\n"
                                        PrintAndShareHelper.shareBytes(context, "farmer-crops-template.csv", "text/csv", NurseryBackendService.toUtf8BomCsvBytes(tpl), "Farmer Crop CSV Template")
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp)); Text(" CSV Template")
                                }
                                OutlinedButton(
                                    enabled = state.fields.isNotEmpty() && state.plots.isNotEmpty(),
                                    onClick = {
                                        var lastErr: Throwable? = null
                                        val opened = runCatching {
                                            cropCsvOpenLauncher.launch(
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
                                            cropCsvFallbackLauncher.launch("*/*")
                                        }.onFailure { lastErr = it }.isSuccess
                                        if (!opened) {
                                            fieldErr = lastErr?.localizedMessage ?: "No file picker available."
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.UploadFile, null, Modifier.size(16.dp)); Text(" Import CSV")
                                }
                            }
                        }
                    }
                    items(state.crops, key = { it.id }) { c ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${c.crop}${if (c.variety.isNotBlank()) " · ${c.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                                        Text(c.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                Text("${c.quantity} ${c.unit} · ${c.plantingDate ?: c.expectedDate ?: ""}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                OutlinedButton(onClick = { timelineCrop = c }, shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Filled.Timeline, null, Modifier.size(16.dp))
                                    Text(" Survival & Timeline")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPlot) {
        var landId by remember { mutableStateOf(state.fields.firstOrNull()?.id.orEmpty()) }
        var pName by remember { mutableStateOf("") }
        var pArea by remember { mutableStateOf("500") }
        AlertDialog(
            onDismissRequest = { showAddPlot = false },
            title = { Text("Add Plot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.fields.forEach { f -> FilterChip(selected = landId == f.id, onClick = { landId = f.id }, label = { Text(f.name) }) }
                    }
                    AppTextField(value = pName, onValueChange = { pName = it }, label = "Plot name (e.g., Block 1)")
                    AppTextField(value = pArea, onValueChange = { pArea = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = "Area (sqm)", keyboardType = KeyboardType.Decimal)
                }
            },
            dismissButton = { TextButton(onClick = { showAddPlot = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(enabled = pName.isNotBlank() && (pArea.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                    onCreatePlot(landId, pName, pArea.toDoubleOrNull() ?: 100.0, "sqm") { showAddPlot = false }
                }) { Text("Save") }
            },
        )
    }

    if (showAddCrop) {
        var plotId by remember { mutableStateOf(state.plots.firstOrNull()?.id.orEmpty()) }
        val landId = state.plots.firstOrNull { it.id == plotId }?.landId ?: state.fields.firstOrNull()?.id.orEmpty()
        var cName by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("200") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAddCrop = false },
            title = { Text("Add Crop Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.plots.forEach { p -> FilterChip(selected = plotId == p.id, onClick = { plotId = p.id }, label = { Text(p.name) }) }
                    }
                    AppTextField(value = cName, onValueChange = { cName = it }, label = "Crop name (e.g., Chilli)")
                    AppTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = "Quantity (plants)", keyboardType = KeyboardType.Number)
                    err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                }
            },
            dismissButton = { TextButton(onClick = { showAddCrop = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(enabled = cName.isNotBlank() && plotId.isNotBlank(), onClick = {
                    onCreateCrop(landId, plotId, cName, "", "Planted", LocalDate.now().toString(), null, qty.toIntOrNull() ?: 100, "plants", "nursery batch", "",
                        { e -> err = e }, { showAddCrop = false })
                }) { Text("Save") }
            },
        )
    }

    timelineCrop?.let { c ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var events by remember { mutableStateOf<List<CropTimelineItem>>(emptyList()) }
        var aliveCount by remember { mutableStateOf(c.quantity.toString()) }
        var notes by remember { mutableStateOf("") }
        LaunchedEffect(c.id) {
            (onLoadTimeline(c.id) as? ApiResult.Success)?.data?.let { events = it }
        }
        ModalBottomSheet(onDismissRequest = { timelineCrop = null }, sheetState = sheetState) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${c.crop} — Survival & Timeline", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                AppTextField(value = aliveCount, onValueChange = { aliveCount = it.filter(Char::isDigit) }, label = "Alive plants count", keyboardType = KeyboardType.Number)
                AppTextField(value = notes, onValueChange = { notes = it }, label = "Observation notes")
                Button(
                    enabled = aliveCount.isNotBlank(),
                    onClick = {
                        scope.launch {
                            if (onAddTimeline(c.id, "survival", LocalDate.now().toString(), notes, aliveCount.toIntOrNull(), "healthy") is ApiResult.Success) {
                                notes = ""
                                (onLoadTimeline(c.id) as? ApiResult.Success)?.data?.let { events = it }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Log Survival Check") }
                HorizontalDivider()
                events.forEach { ev ->
                    Text("• ${ev.date} [${ev.kind}] ${ev.aliveCount?.let { "$it alive · " }.orEmpty()}${ev.notes}", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}
