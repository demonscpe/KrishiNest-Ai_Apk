package com.krishinest_ai.ui.farmer

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.security.SecureScreenEffect
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.nursery.orders.ThreadChatScreen
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate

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

private fun paymentChipColors(status: String): Pair<Color, String> = when (status.lowercase()) {
    "paid" -> AccentGreen to "Paid"
    "pay_at_nursery", "pending_cod" -> Color(0xFFB45309) to "Pay at Nursery"
    "processing" -> Color(0xFF0284C7) to "Processing"
    "refunded" -> Color(0xFF6B7280) to "Refunded"
    "failed" -> ErrorLight to "Failed"
    else -> ErrorLight to "Unpaid"
}

private fun statusChipColor(status: String): Color = when (status.lowercase()) {
    "requested" -> Color(0xFF2563EB)
    "confirmed", "packed", "dispatched", "growing" -> Color(0xFFB45309)
    "ready", "delivered" -> AccentGreen
    "cancelled", "rejected" -> ErrorLight
    else -> EmeraldPrimary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerRequestsTab(
    state: FarmerUiState,
    onRefresh: () -> Unit,
    onPayOnline: (orderId: String, upiId: String) -> Unit,
    onPayOnlineFull: (
        orderId: String,
        method: String,
        instrument: JSONObject,
        mpin: String,
        bankUserId: String,
        bankPassword: String,
        otp: String,
        onError: (String) -> Unit,
        onDone: () -> Unit,
    ) -> Unit = { id, _, instrument, _, _, _, _, _, onDone ->
        onPayOnline(id, instrument.optString("upi_id", "farmer@upi"))
        onDone()
    },
    onSwitchToPayAtNursery: (orderId: String) -> Unit,
    onCancelOrder: (orderId: String, reason: String) -> Unit,
    onDownloadReceipt: suspend (orderId: String) -> ApiResult<ByteArray>,
    onDownloadInvoice: suspend (orderId: String) -> ApiResult<ByteArray> = { ApiResult.Error("Invoice unavailable.") },
    onSubmitReview: (orderId: String, rating: Int, comment: String, onError: (String) -> Unit, onDone: () -> Unit) -> Unit,
    onLoadMessages: suspend (isPlantRequest: Boolean, threadId: String) -> ApiResult<List<ThreadMessageItem>>,
    onSendMessage: suspend (isPlantRequest: Boolean, threadId: String, text: String, photoIds: List<String>) -> ApiResult<ThreadMessageItem>,
    onUploadChatPhoto: suspend (fileName: String, contentType: String, bytes: ByteArray) -> ApiResult<String>,
    onChatOpenChanged: (Boolean) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var segment by rememberSaveable { mutableIntStateOf(0) } // 0=Orders, 1=Plant requests
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var orderFilter by rememberSaveable { mutableStateOf("All") }
    var requestFilter by rememberSaveable { mutableStateOf("All") }
    var busyPdfKey by remember { mutableStateOf<String?>(null) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // isError to msg

    var activeOrderForPay by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var activeOrderForCancel by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var activeOrderForReview by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var activeRequestDetails by remember { mutableStateOf<PlantRequestItem?>(null) }
    var activeChatThread by remember { mutableStateOf<Triple<Boolean, String, String>?>(null) }

    val isChatOpen = activeChatThread != null
    androidx.compose.runtime.LaunchedEffect(isChatOpen) {
        onChatOpenChanged(isChatOpen)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onChatOpenChanged(false) }
    }

    activeChatThread?.let { (isReq, id, title) ->
        ThreadChatScreen(
            title = title,
            subtitle = if (isReq) "Plant Request Chat" else "Order Chat",
            isPlantRequest = isReq,
            threadId = id,
            onLoadMessages = onLoadMessages,
            onSendMessage = onSendMessage,
            onUploadPhoto = onUploadChatPhoto,
            onBack = {
                activeChatThread = null
                onRefresh() // Clear unread badge count immediately
            },
            myRole = "farmer",
        )
        return
    }

    fun downloadAndHandlePdf(order: MarketplaceOrder, isInvoice: Boolean, printDirect: Boolean) {
        val key = "${order.id}:${if (isInvoice) "inv" else "rec"}:${if (printDirect) "p" else "s"}"
        if (busyPdfKey != null) return
        scope.launch {
            busyPdfKey = key
            feedbackBanner = null
            val res = if (isInvoice) onDownloadInvoice(order.id) else onDownloadReceipt(order.id)
            when (res) {
                is ApiResult.Success -> {
                    val fileName = "${order.requestCode}-${if (isInvoice) "invoice" else "receipt"}.pdf"
                    val label = "${if (isInvoice) "Invoice" else "Receipt"} ${order.requestCode}"
                    if (printDirect) {
                        PrintAndShareHelper.printPdfBytes(context, label, res.data)
                    } else {
                        PrintAndShareHelper.shareBytes(context, fileName, "application/pdf", res.data, label)
                    }
                    feedbackBanner = false to "$label ready (${res.data.size / 1024} KB)."
                }
                is ApiResult.Error -> {
                    feedbackBanner = true to res.message
                }
            }
            busyPdfKey = null
        }
    }

    val filteredOrders = remember(state.orders, searchQuery, orderFilter) {
        val q = searchQuery.trim().lowercase()
        state.orders.filter { o ->
            val matchFilter = when (orderFilter) {
                "Open" -> o.status in setOf("requested", "confirmed", "packed", "dispatched")
                "Ready" -> o.status == "ready"
                "Delivered" -> o.status == "delivered"
                "Closed" -> o.status in setOf("cancelled", "rejected")
                else -> true
            }
            val matchSearch = q.isEmpty() ||
                o.requestCode.lowercase().contains(q) ||
                o.crop.lowercase().contains(q) ||
                o.variety.lowercase().contains(q) ||
                o.nurseryName.lowercase().contains(q)
            matchFilter && matchSearch
        }
    }

    val filteredRequests = remember(state.plantRequests, searchQuery, requestFilter) {
        val q = searchQuery.trim().lowercase()
        state.plantRequests.filter { r ->
            val matchFilter = when (requestFilter) {
                "Open" -> r.status in setOf("requested", "confirmed")
                "Growing" -> r.status == "growing"
                "Ready" -> r.status == "ready"
                "Delivered" -> r.status == "delivered"
                "Closed" -> r.status in setOf("cancelled", "rejected")
                else -> true
            }
            val matchSearch = q.isEmpty() ||
                r.crop.lowercase().contains(q) ||
                r.variety.lowercase().contains(q) ||
                r.nurseryName.lowercase().contains(q)
            matchFilter && matchSearch
        }
    }

    val ordersUnread = state.orders.sumOf { it.farmerUnread }
    val requestsUnread = state.plantRequests.sumOf { it.farmerUnread }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "My Orders & Requests",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = colors.primary)
                    }
                }
                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(
                        selected = segment == 0,
                        onClick = { segment = 0 },
                        text = {
                            Text(
                                if (ordersUnread > 0) "Orders (${state.orders.size}) · $ordersUnread" else "Orders (${state.orders.size})",
                                maxLines = 1,
                            )
                        },
                    )
                    Tab(
                        selected = segment == 1,
                        onClick = { segment = 1 },
                        text = {
                            Text(
                                if (requestsUnread > 0) "Requests (${state.plantRequests.size}) · $requestsUnread" else "Requests (${state.plantRequests.size})",
                                maxLines = 1,
                            )
                        },
                    )
                }
            }
        }

        // Search + Filter Chips
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AppTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = if (segment == 0) "Search ReqId, crop, or nursery…" else "Search crop or nursery…",
                leadingIcon = Icons.Filled.Search,
            )
            val filterOptions = if (segment == 0) {
                listOf("All", "Open", "Ready", "Delivered", "Closed")
            } else {
                listOf("All", "Open", "Growing", "Ready", "Delivered", "Closed")
            }
            val currentFilter = if (segment == 0) orderFilter else requestFilter
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filterOptions.forEach { f ->
                    FilterChip(
                        selected = currentFilter == f,
                        onClick = { if (segment == 0) orderFilter = f else requestFilter = f },
                        label = { Text(f, maxLines = 1) },
                    )
                }
            }
            feedbackBanner?.let { (isErr, msg) ->
                Surface(
                    color = if (isErr) colors.errorContainer else colors.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isErr) colors.onErrorContainer else EmeraldPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { feedbackBanner = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
            if (state.isInitialLoading && state.orders.isEmpty() && state.plantRequests.isEmpty()) {
                CardListSkeletonLayout()
            } else if (segment == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (filteredOrders.isEmpty()) {
                        item {
                            Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (state.orders.isEmpty()) "No orders placed yet. Explore seedlings in Market!"
                                    else "No orders match your filter.",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                    items(filteredOrders, key = { it.id }) { o ->
                        FarmerOrderCard(
                            order = o,
                            isOnline = state.isOnline,
                            busyPdfKey = busyPdfKey,
                            onPayOnline = { activeOrderForPay = o },
                            onSwitchCod = { onSwitchToPayAtNursery(o.id) },
                            onCancel = { activeOrderForCancel = o },
                            onShareReceipt = { downloadAndHandlePdf(o, isInvoice = false, printDirect = false) },
                            onPrintReceipt = { downloadAndHandlePdf(o, isInvoice = false, printDirect = true) },
                            onShareInvoice = { downloadAndHandlePdf(o, isInvoice = true, printDirect = false) },
                            onPrintInvoice = { downloadAndHandlePdf(o, isInvoice = true, printDirect = true) },
                            onReview = { activeOrderForReview = o },
                            onChat = { activeChatThread = Triple(false, o.id, o.requestCode) },
                            onCallNursery = {
                                val tel = o.nurseryContact.filter { it.isDigit() || it == '+' }
                                if (tel.isNotBlank()) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$tel"))) }
                                        .onFailure { feedbackBanner = true to "No dialer app available." }
                                } else {
                                    feedbackBanner = true to "Nursery contact phone is not listed."
                                }
                            },
                            onWhatsAppNursery = {
                                val digits = o.nurseryContact.filter(Char::isDigit)
                                if (digits.length >= 6) {
                                    val msg = "Hello ${o.nurseryName.ifBlank { "Nursery" }}, regarding my order ${o.requestCode} (${o.crop}, ${o.plants} plants)."
                                    WhatsAppShareHelper.shareText(context, msg, digits)
                                } else {
                                    feedbackBanner = true to "Nursery WhatsApp number is not listed."
                                }
                            },
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (filteredRequests.isEmpty()) {
                        item {
                            Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (state.plantRequests.isEmpty()) "No custom plant requests yet. Pick a nursery in Market to request one."
                                    else "No requests match your filter.",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                    items(filteredRequests, key = { it.id }) { req ->
                        FarmerPlantRequestCard(
                            req = req,
                            onOpenTimeline = { activeRequestDetails = req },
                            onOpenChat = { activeChatThread = Triple(true, req.id, req.crop) },
                        )
                    }
                }
            }
        }
    }

    // ─── Multi-Method Secure Payment Dialog ───
    activeOrderForPay?.let { ord ->
        SecureScreenEffect(enabled = true)
        var method by remember { mutableStateOf("upi") } // upi | netbanking | card
        var upi by remember { mutableStateOf("farmer@upi") }
        var mpin by remember { mutableStateOf("") }
        var bankName by remember { mutableStateOf("SBI") }
        var bankUserId by remember { mutableStateOf("") }
        var bankPassword by remember { mutableStateOf("") }
        var cardNumber by remember { mutableStateOf("") }
        var cardHolder by remember { mutableStateOf(state.farmerName) }
        var cardExpiry by remember { mutableStateOf("12/29") }
        var cardCvv by remember { mutableStateOf("") }
        var otp by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var payErr by remember { mutableStateOf<String?>(null) }

        val ready = when (method) {
            "upi" -> upi.contains("@") && mpin.length in 4..6
            "netbanking" -> bankUserId.isNotBlank() && bankPassword.isNotBlank() && otp.length >= 4
            else -> cardNumber.filter(Char::isDigit).length in 13..19 &&
                cardHolder.trim().length >= 2 &&
                cardExpiry.matches(Regex("^(0[1-9]|1[0-2])/\\d{2}$")) &&
                cardCvv.length in 3..4 &&
                otp.length >= 4
        }

        AlertDialog(
            onDismissRequest = { if (!busy) activeOrderForPay = null },
            title = { Text("Secure Payment Gateway") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Order ${ord.requestCode} · ₹${ord.totalAmount.toInt()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FilterChip(selected = method == "upi", onClick = { method = "upi"; payErr = null }, label = { Text("UPI MPIN") })
                        FilterChip(selected = method == "netbanking", onClick = { method = "netbanking"; payErr = null }, label = { Text("Net Bank") })
                        FilterChip(selected = method == "card", onClick = { method = "card"; payErr = null }, label = { Text("Card") })
                    }
                    when (method) {
                        "upi" -> {
                            AppTextField(value = upi, onValueChange = { upi = it; payErr = null }, label = "UPI ID (e.g. farmer@upi)")
                            AppTextField(value = mpin, onValueChange = { mpin = it.filter(Char::isDigit).take(6); payErr = null }, label = "Demo UPI MPIN (4–6 digits)", isPassword = true, keyboardType = KeyboardType.Number)
                        }
                        "netbanking" -> {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("SBI", "HDFC", "ICICI", "Axis", "Canara", "Union Bank").forEach { b ->
                                    FilterChip(selected = bankName == b, onClick = { bankName = b }, label = { Text(b) })
                                }
                            }
                            AppTextField(value = bankUserId, onValueChange = { bankUserId = it; payErr = null }, label = "Demo Bank User ID")
                            AppTextField(value = bankPassword, onValueChange = { bankPassword = it; payErr = null }, label = "Demo Bank Password", isPassword = true)
                            AppTextField(value = otp, onValueChange = { otp = it.filter(Char::isDigit).take(6); payErr = null }, label = "Demo OTP", isPassword = true, keyboardType = KeyboardType.Number)
                        }
                        else -> {
                            AppTextField(value = cardNumber, onValueChange = { cardNumber = it.filter(Char::isDigit).take(19); payErr = null }, label = "Demo Card Number (Luhn valid)", keyboardType = KeyboardType.Number)
                            AppTextField(value = cardHolder, onValueChange = { cardHolder = it; payErr = null }, label = "Card Holder Name")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppTextField(value = cardExpiry, onValueChange = { cardExpiry = it.take(5); payErr = null }, label = "MM/YY", modifier = Modifier.weight(1f))
                                AppTextField(value = cardCvv, onValueChange = { cardCvv = it.filter(Char::isDigit).take(4); payErr = null }, label = "CVV", isPassword = true, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                            }
                            AppTextField(value = otp, onValueChange = { otp = it.filter(Char::isDigit).take(6); payErr = null }, label = "Demo OTP", isPassword = true, keyboardType = KeyboardType.Number)
                        }
                    }
                    payErr?.let {
                        Surface(color = colors.errorContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { activeOrderForPay = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy && ready,
                    onClick = {
                        busy = true
                        payErr = null
                        val inst = when (method) {
                            "upi" -> JSONObject().put("upi_id", upi.trim()).put("app", "UPI")
                            "netbanking" -> JSONObject().put("bank_name", bankName)
                            else -> JSONObject()
                                .put("card_number", cardNumber.filter(Char::isDigit))
                                .put("card_holder", cardHolder.trim())
                                .put("expiry", cardExpiry.trim())
                                .put("cvv", cardCvv.trim())
                        }
                        onPayOnlineFull(
                            ord.id,
                            method,
                            inst,
                            mpin,
                            bankUserId,
                            bankPassword,
                            otp,
                            { err -> busy = false; payErr = err },
                            { busy = false; activeOrderForPay = null },
                        )
                    },
                ) { Text(if (busy) "Authorizing…" else "Pay ₹${ord.totalAmount.toInt()}", fontWeight = FontWeight.Bold) }
            },
        )
    }

    // ─── Cancel Order Confirmation Dialog ───
    activeOrderForCancel?.let { ord ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeOrderForCancel = null },
            title = { Text("Cancel order ${ord.requestCode}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ord.paymentStatus == "paid") {
                        Text("This order was paid online. Refund will be started automatically.", color = ErrorLight, style = MaterialTheme.typography.bodySmall)
                    }
                    AppTextField(value = reason, onValueChange = { reason = it }, label = "Reason (optional)")
                }
            },
            dismissButton = { TextButton(onClick = { activeOrderForCancel = null }) { Text("Keep Order") } },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelOrder(ord.id, reason.trim().ifBlank { "Cancelled by farmer" })
                        activeOrderForCancel = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorLight),
                ) { Text("Cancel Order", fontWeight = FontWeight.Bold) }
            },
        )
    }

    // ─── Review Dialog with Inline Error Handling ───
    activeOrderForReview?.let { ord ->
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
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
                    AppTextField(value = comment, onValueChange = { comment = it; err = null }, label = "Feedback for nursery")
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { activeOrderForReview = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        err = null
                        onSubmitReview(
                            ord.id,
                            rating,
                            comment,
                            { e -> busy = false; err = e },
                            { busy = false; activeOrderForReview = null },
                        )
                    },
                ) { Text(if (busy) "Submitting…" else "Submit", fontWeight = FontWeight.Bold) }
            },
        )
    }

    // ─── Plant Request Progress Timeline Sheet ───
    activeRequestDetails?.let { req ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { activeRequestDetails = null }, sheetState = sheetState) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${req.crop}${if (req.variety.isNotBlank()) " · ${req.variety}" else ""}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${req.quantity} plants · Needed within ${req.neededWithinDays} days", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                if (req.nurseryName.isNotBlank()) {
                    Text("Nursery: ${req.nurseryName}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                }
                if (req.notes.isNotBlank()) {
                    Text("Your note: ${req.notes}", style = MaterialTheme.typography.bodySmall)
                }
                if (req.rejectionReason.isNotBlank()) {
                    Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Reason: ${req.rejectionReason}", color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
                HorizontalDivider()
                Text("Nursery Progress Updates (${req.updates.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                if (req.updates.isEmpty()) {
                    Text("No progress updates yet. Check back or send a message in chat.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    req.updates.asReversed().forEach { u ->
                        Surface(color = colors.surfaceVariant.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(u.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                                    Text(u.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                if (u.message.isNotBlank()) Text(u.message, style = MaterialTheme.typography.bodySmall)
                                if (u.photoFileIds.isNotEmpty()) Text("${u.photoFileIds.size} photo(s) attached", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        activeRequestDetails = null
                        activeChatThread = Triple(true, req.id, req.crop)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Nursery Chat", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun FarmerOrderCard(
    order: MarketplaceOrder,
    isOnline: Boolean,
    busyPdfKey: String?,
    onPayOnline: () -> Unit,
    onSwitchCod: () -> Unit,
    onCancel: () -> Unit,
    onShareReceipt: () -> Unit,
    onPrintReceipt: () -> Unit,
    onShareInvoice: () -> Unit,
    onPrintInvoice: () -> Unit,
    onReview: () -> Unit,
    onChat: () -> Unit,
    onCallNursery: () -> Unit,
    onWhatsAppNursery: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val steps = listOf("requested", "confirmed", "packed", "dispatched", "ready", "delivered")
    val currentStage = order.fulfilmentStage.ifBlank { order.status }
    val stepIdx = steps.indexOf(currentStage)
    val (payColor, payLabel) = paymentChipColors(order.paymentStatus)
    val stColor = statusChipColor(currentStage)
    val invoiceAllowed = order.status != "requested" &&
        !(order.status in setOf("cancelled", "rejected") && order.invoiceNumber.isBlank() && order.paidAt.isBlank())

    val recShareKey = "${order.id}:rec:s"
    val recPrintKey = "${order.id}:rec:p"
    val invShareKey = "${order.id}:inv:s"
    val invPrintKey = "${order.id}:inv:p"

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(order.requestCode, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                    if (order.nurseryName.isNotBlank()) {
                        Text(order.nurseryName, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (order.farmerUnread > 0) {
                        Surface(color = ErrorLight, shape = CircleShape) {
                            Text("${order.farmerUnread}", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                    }
                    Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                        Text(currentStage.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = stColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            Text(
                "${order.crop}${if (order.variety.isNotBlank()) " · ${order.variety}" else ""} — ${order.quantity} ${order.unit} (${order.plants} plants) · ₹${order.totalAmount.toInt()}",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = payColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                    Text(payLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = payColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
                if (order.paymentReference.isNotBlank()) {
                    Text("Ref: ${order.paymentReference}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (order.refundReference.isNotBlank()) {
                Text("Refund: ${order.refundReference}${if (order.refundReason.isNotBlank()) " (${order.refundReason})" else ""}", style = MaterialTheme.typography.labelSmall, color = ErrorLight)
            }
            if (order.rejectionReason.isNotBlank()) {
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Decline reason: ${order.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(8.dp))
                }
            }
            if (order.cancellationReason.isNotBlank()) {
                Text("Cancelled: ${order.cancellationReason}", style = MaterialTheme.typography.labelSmall, color = ErrorLight)
            }
            if (order.trackingNote.isNotBlank()) {
                Text("Update: ${order.trackingNote}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
            }

            // 6-step timeline strip with active timestamps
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
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // Payment & Contact Actions
            if (order.paymentOption == "online" && order.paymentStatus != "paid" && order.paymentStatus != "refunded" && order.status !in setOf("cancelled", "rejected")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(enabled = isOnline, onClick = onPayOnline, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Filled.Payments, null, modifier = Modifier.size(16.dp))
                        Text(" Pay Online")
                    }
                    OutlinedButton(enabled = isOnline, onClick = onSwitchCod, shape = RoundedCornerShape(10.dp)) {
                        Text("Pay at Nursery")
                    }
                }
            }

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onChat, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(15.dp))
                    Text(if (order.farmerUnread > 0) " Chat (${order.farmerUnread})" else " Chat", style = MaterialTheme.typography.labelSmall)
                }
                if (order.nurseryContact.isNotBlank()) {
                    OutlinedButton(onClick = onCallNursery, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.Call, null, modifier = Modifier.size(15.dp))
                        Text(" Call", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = onWhatsAppNursery, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("WhatsApp", color = Color(0xFF15803D), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
                if (order.status == "delivered") {
                    OutlinedButton(enabled = isOnline, onClick = onReview, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.Star, null, tint = Color(0xFFB45309), modifier = Modifier.size(15.dp))
                        Text(" Review", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (order.status == "requested") {
                    OutlinedButton(enabled = isOnline, onClick = onCancel, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.Cancel, null, tint = ErrorLight, modifier = Modifier.size(15.dp))
                        Text(" Cancel", color = ErrorLight, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))

            // Receipt & Invoice PDF Row (Share + Print)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = isOnline && busyPdfKey == null, onClick = onShareReceipt, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    if (busyPdfKey == recShareKey) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.PictureAsPdf, null, modifier = Modifier.size(14.dp))
                    Text(" Receipt", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(enabled = isOnline && busyPdfKey == null, onClick = onPrintReceipt, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    if (busyPdfKey == recPrintKey) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Print, null, modifier = Modifier.size(14.dp))
                    Text(" Print", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(enabled = isOnline && invoiceAllowed && busyPdfKey == null, onClick = onShareInvoice, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    if (busyPdfKey == invShareKey) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Download, null, modifier = Modifier.size(14.dp))
                    Text(" Invoice", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(enabled = isOnline && invoiceAllowed && busyPdfKey == null, onClick = onPrintInvoice, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    if (busyPdfKey == invPrintKey) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Print, null, modifier = Modifier.size(14.dp))
                    Text(" Print", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (!invoiceAllowed) {
                Text("Invoice unlocks once the nursery confirms your order.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FarmerPlantRequestCard(
    req: PlantRequestItem,
    onOpenTimeline: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val steps = listOf("requested", "confirmed", "growing", "ready", "delivered")
    val stepIdx = steps.indexOf(req.status.lowercase())
    val stColor = statusChipColor(req.status)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${req.crop}${if (req.variety.isNotBlank()) " · ${req.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (req.nurseryName.isNotBlank()) Text(req.nurseryName, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (req.farmerUnread > 0) {
                        Surface(color = ErrorLight, shape = CircleShape) {
                            Text("${req.farmerUnread}", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                    }
                    Surface(color = stColor.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                        Text(req.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = stColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            Text("${req.quantity} plants · Needed in ${req.neededWithinDays} days", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

            if (stepIdx >= 0) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.forEachIndexed { idx, s ->
                        Surface(color = if (idx <= stepIdx) AccentGreen.copy(alpha = 0.2f) else colors.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = s.replaceFirstChar(Char::uppercase),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx <= stepIdx) EmeraldPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (req.rejectionReason.isNotBlank()) {
                Surface(color = colors.errorContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Decline reason: ${req.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.padding(8.dp))
                }
            }
            if (req.updates.isNotEmpty()) {
                Text("Latest update: ${req.updates.last().message}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenTimeline, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Icon(Icons.Filled.Timeline, null, modifier = Modifier.size(15.dp))
                    Text(" Updates (${req.updates.size})", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onOpenChat, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(15.dp))
                    Text(if (req.farmerUnread > 0) " Chat (${req.farmerUnread})" else " Open Chat", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
