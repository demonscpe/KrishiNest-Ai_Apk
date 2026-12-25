package com.krishinest_ai.ui.nursery.orders

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.CardListSkeletonLayout
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

internal fun orderStageRank(stage: String): Int = when (stage.trim().lowercase()) {
    "requested" -> 0
    "confirmed" -> 1
    "packed" -> 2
    "dispatched" -> 3
    "ready" -> 4
    "delivered" -> 5
    else -> -1
}

internal fun effectiveOrderStage(order: MarketplaceOrder): String {
    val st = order.status.trim().lowercase()
    if (st in setOf("cancelled", "rejected")) return st
    val stage = order.fulfilmentStage.trim().lowercase().ifBlank { st }
    return if (orderStageRank(st) > orderStageRank(stage)) st else stage
}

private fun matchesOrderFilter(order: MarketplaceOrder, filter: String): Boolean {
    val st = order.status.trim().lowercase()
    val stage = effectiveOrderStage(order)
    return when (filter) {
        "requested" -> st == "requested"
        "confirmed" -> st == "confirmed" && stage !in setOf("packed", "dispatched")
        "packed" -> st == "confirmed" && stage == "packed"
        "dispatched" -> st == "confirmed" && stage == "dispatched"
        "ready" -> st == "ready"
        "delivered" -> st == "delivered"
        "closed" -> st in setOf("cancelled", "rejected")
        else -> true
    }
}

@Composable
fun OrdersMainScreen(
    state: NurseryHomeState,
    initialSegment: Int = 0, // 0 = Orders, 1 = Plant requests
    initialStatusFilter: String = "requested",
    navCounter: Int = 0,
    onRefresh: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenOrderDetail: (MarketplaceOrder) -> Unit,
    onOpenRequestDetail: (PlantRequestItem) -> Unit,
    onAcceptOrder: (String) -> Unit,
    onDeclineOrder: (MarketplaceOrder) -> Unit,
    onAdvanceTracking: (orderId: String, stage: String) -> Unit = { _, _ -> },
    onMarkReady: (orderId: String) -> Unit = {},
    onCompleteHandover: (MarketplaceOrder) -> Unit = {},
    onAcceptRequest: (String) -> Unit,
    onUpdateRequestStatus: (String, String, String) -> Unit = { reqId, nextSt, _ ->
        if (nextSt == "confirmed") onAcceptRequest(reqId)
    },
    onRejectRequest: (PlantRequestItem) -> Unit,
    busy: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    var segment by rememberSaveable(initialSegment, navCounter) { mutableIntStateOf(initialSegment.coerceIn(0, 1)) }
    var orderStatusFilter by rememberSaveable(initialStatusFilter, navCounter) { mutableStateOf(initialStatusFilter) }
    var requestStatusFilter by rememberSaveable { mutableStateOf("requested") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }

    val orderStatuses = listOf(
        "requested" to "New",
        "confirmed" to "Confirmed",
        "packed" to "Packed",
        "dispatched" to "Dispatched",
        "ready" to "Ready",
        "delivered" to "Delivered",
        "closed" to "Cancelled",
    )

    val filteredOrders = remember(state.allOrders, orderStatusFilter, search) {
        val term = search.trim().lowercase()
        state.allOrders.filter { o ->
            val stMatch = matchesOrderFilter(o, orderStatusFilter)
            val sMatch = term.isEmpty() || "${o.requestCode} ${o.farmerName} ${o.crop} ${o.variety}".lowercase().contains(term)
            stMatch && sMatch
        }
    }

    val filteredRequests = remember(state.plantRequests, requestStatusFilter, search) {
        val term = search.trim().lowercase()
        state.plantRequests.filter { r ->
            val st = r.status.trim().lowercase()
            val stMatch = when (requestStatusFilter) {
                "closed" -> st in setOf("rejected", "cancelled")
                else -> st == requestStatusFilter
            }
            val sMatch = term.isEmpty() || "${r.crop} ${r.variety} ${r.farmerName}".lowercase().contains(term)
            stMatch && sMatch
        }
    }

    val pendingCash = remember(state.allOrders) {
        state.allOrders.filter { it.status in setOf("requested", "confirmed", "ready") && it.paymentStatus != "paid" }
            .sumOf { it.totalAmount }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // Top bar
        Surface(color = colors.background, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Orders", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                        Box(Modifier.size(9.dp).background(if (state.isOnline) AccentGreen else colors.outline, CircleShape))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showSearch = !showSearch; if (!showSearch) search = "" }) {
                            Icon(Icons.Filled.Search, "Search")
                        }
                        IconButton(
                            onClick = {
                                val csv = buildString {
                                    appendLine("req_id,farmer_name,phone,crop,variety,quantity,unit,plants,subtotal,status,payment_option,payment_status,created_at")
                                    state.allOrders.forEach { o ->
                                        appendLine("\"${o.requestCode}\",\"${o.farmerName}\",\"${o.phone}\",\"${o.crop}\",\"${o.variety}\",${o.quantity},${o.unit},${o.plants},${o.totalAmount},${o.status},${o.paymentOption},${o.paymentStatus},${o.createdAt}")
                                    }
                                }
                                PrintAndShareHelper.shareBytes(
                                    context,
                                    "nursery-orders.csv",
                                    "text/csv",
                                    csv.toByteArray(Charsets.UTF_8),
                                    "Export Orders CSV",
                                )
                            },
                        ) {
                            Icon(Icons.Filled.Download, "Export CSV")
                        }
                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenAlerts),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Notifications, "Notifications")
                            if (state.unreadAlertsCount > 0) {
                                Surface(
                                    color = colors.error,
                                    shape = CircleShape,
                                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-5).dp, y = 7.dp).widthIn(min = 18.dp).height(18.dp),
                                ) {
                                    Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (state.unreadAlertsCount > 99) "99+" else state.unreadAlertsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.onError,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        AppTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = "Search ReqId (KN-REQ-...), farmer, crop…",
                            leadingIcon = Icons.Filled.Search,
                            imeAction = ImeAction.Search,
                        )
                    }
                }

                PrimaryTabRow(selectedTabIndex = segment) {
                    Tab(
                        selected = segment == 0,
                        onClick = { segment = 0 },
                        text = {
                            val badge = if (state.newOrdersCount > 0) " (${state.newOrdersCount})" else ""
                            Text("Orders$badge", fontWeight = if (segment == 0) FontWeight.Bold else FontWeight.Medium)
                        },
                    )
                    Tab(
                        selected = segment == 1,
                        onClick = { segment = 1 },
                        text = {
                            val badge = if (state.newPlantRequestsCount > 0) " (${state.newPlantRequestsCount})" else ""
                            Text("Plant requests$badge", fontWeight = if (segment == 1) FontWeight.Bold else FontWeight.Medium)
                        },
                    )
                }
            }
        }

        if (!state.isOnline) {
            Surface(color = colors.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CloudOff, null, modifier = Modifier.size(14.dp))
                    Text("Offline — viewing cached orders. Status actions need internet.", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            if (state.isInitialLoading && state.allOrders.isEmpty() && state.plantRequests.isEmpty()) {
                CardListSkeletonLayout()
            } else if (segment == 0) {
                OrdersSegmentBody(
                    state = state,
                    initialStatusFilter = initialStatusFilter,
                    navCounter = navCounter,
                    searchQuery = search,
                    onOpenOrderDetail = onOpenOrderDetail,
                    onAcceptOrder = onAcceptOrder,
                    onDeclineOrder = onDeclineOrder,
                    onAdvanceTracking = onAdvanceTracking,
                    onMarkReady = onMarkReady,
                    onCompleteHandover = onCompleteHandover,
                )
            } else {
                PlantRequestsSegmentBody(
                    state = state,
                    searchQuery = search,
                    busy = busy,
                    onOpenRequestDetail = onOpenRequestDetail,
                    onAcceptRequest = onAcceptRequest,
                    onUpdateRequestStatus = onUpdateRequestStatus,
                    onRejectRequest = onRejectRequest,
                )
            }
        }
    }
}

@Composable
fun OrdersSegmentBody(
    state: NurseryHomeState,
    initialStatusFilter: String = "requested",
    navCounter: Int = 0,
    searchQuery: String = "",
    showInlineSearchAndExport: Boolean = false,
    onOpenOrderDetail: (MarketplaceOrder) -> Unit,
    onAcceptOrder: (String) -> Unit,
    onDeclineOrder: (MarketplaceOrder) -> Unit,
    onAdvanceTracking: (orderId: String, stage: String) -> Unit = { _, _ -> },
    onMarkReady: (orderId: String) -> Unit = {},
    onCompleteHandover: (MarketplaceOrder) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    var orderStatusFilter by rememberSaveable(initialStatusFilter, navCounter) { mutableStateOf(initialStatusFilter) }
    var localSearch by rememberSaveable { mutableStateOf("") }
    val effectiveSearch = if (showInlineSearchAndExport) localSearch else searchQuery

    val orderStatuses = listOf(
        "requested" to "New",
        "confirmed" to "Confirmed",
        "packed" to "Packed",
        "dispatched" to "Dispatched",
        "ready" to "Ready",
        "delivered" to "Delivered",
        "closed" to "Cancelled",
    )

    val filteredOrders = remember(state.allOrders, orderStatusFilter, effectiveSearch) {
        val term = effectiveSearch.trim().lowercase()
        state.allOrders.filter { o ->
            val stMatch = matchesOrderFilter(o, orderStatusFilter)
            val sMatch = term.isEmpty() || "${o.requestCode} ${o.farmerName} ${o.crop} ${o.variety}".lowercase().contains(term)
            stMatch && sMatch
        }
    }

    val pendingCash = remember(state.allOrders) {
        state.allOrders.filter {
            it.status.trim().lowercase() in setOf("requested", "confirmed", "ready") &&
                it.paymentStatus.trim().lowercase() != "paid"
        }.sumOf { it.totalAmount }
    }

    Column(Modifier.fillMaxSize()) {
        if (state.updatingOrderId != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (showInlineSearchAndExport) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    AppTextField(
                        value = localSearch,
                        onValueChange = { localSearch = it },
                        label = "Search ReqId, farmer, crop…",
                        leadingIcon = Icons.Filled.Search,
                        imeAction = ImeAction.Search,
                    )
                }
                IconButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("req_id,farmer_name,phone,crop,variety,quantity,unit,plants,subtotal,status,payment_option,payment_status,created_at")
                            state.allOrders.forEach { o ->
                                appendLine("\"${o.requestCode}\",\"${o.farmerName}\",\"${o.phone}\",\"${o.crop}\",\"${o.variety}\",${o.quantity},${o.unit},${o.plants},${o.totalAmount},${o.status},${o.paymentOption},${o.paymentStatus},${o.createdAt}")
                            }
                        }
                        PrintAndShareHelper.shareBytes(
                            context,
                            "nursery-orders.csv",
                            "text/csv",
                            csv.toByteArray(Charsets.UTF_8),
                            "Export Orders CSV",
                        )
                    },
                ) {
                    Icon(Icons.Filled.Download, "Export Orders CSV")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            orderStatuses.forEach { (key, label) ->
                val cnt = state.allOrders.count { o -> matchesOrderFilter(o, key) }
                FilterChip(
                    selected = orderStatusFilter == key,
                    onClick = { orderStatusFilter = key },
                    label = { Text(if (cnt > 0) "$label ($cnt)" else label) },
                )
            }
        }

        Surface(
            color = colors.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Text(
                text = "${state.newOrdersCount} new  |  ${state.allOrders.count { it.status.trim().lowercase() == "ready" }} ready  |  ₹${nf.format(pendingCash.toLong())} pending",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredOrders.isEmpty()) {
                item {
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.ReceiptLong, null, tint = colors.primary)
                            Text("No orders in this status.", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            } else {
                items(filteredOrders, key = { it.id }) { order ->
                    OrderListCard(
                        order = order,
                        isOnline = state.isOnline,
                        busy = state.updatingOrderId == order.id,
                        onClick = { onOpenOrderDetail(order) },
                        onAccept = { onAcceptOrder(order.id) },
                        onDecline = { onDeclineOrder(order) },
                        onAdvanceTracking = { stage -> onAdvanceTracking(order.id, stage) },
                        onMarkReady = { onMarkReady(order.id) },
                        onCompleteHandover = { onCompleteHandover(order) },
                    )
                }
            }
        }
    }
}

@Composable
fun PlantRequestsSegmentBody(
    state: NurseryHomeState,
    searchQuery: String = "",
    showInlineSearch: Boolean = false,
    busy: Boolean = false,
    onOpenRequestDetail: (PlantRequestItem) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onUpdateRequestStatus: (requestId: String, status: String, message: String) -> Unit = { _, _, _ -> },
    onRejectRequest: (PlantRequestItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var requestStatusFilter by rememberSaveable { mutableStateOf("requested") }
    var localSearch by rememberSaveable { mutableStateOf("") }
    val effectiveSearch = if (showInlineSearch) localSearch else searchQuery

    val filteredRequests = remember(state.plantRequests, requestStatusFilter, effectiveSearch) {
        val term = effectiveSearch.trim().lowercase()
        state.plantRequests.filter { r ->
            val st = r.status.trim().lowercase()
            val stMatch = when (requestStatusFilter) {
                "closed" -> st in setOf("rejected", "cancelled")
                else -> st == requestStatusFilter
            }
            val sMatch = term.isEmpty() || "${r.crop} ${r.variety} ${r.farmerName}".lowercase().contains(term)
            stMatch && sMatch
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (showInlineSearch) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                AppTextField(
                    value = localSearch,
                    onValueChange = { localSearch = it },
                    label = "Search crop, variety, farmer…",
                    leadingIcon = Icons.Filled.Search,
                    imeAction = ImeAction.Search,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "requested" to "New",
                "confirmed" to "Confirmed",
                "growing" to "Growing",
                "ready" to "Ready",
                "delivered" to "Delivered",
                "closed" to "Closed",
            ).forEach { (key, label) ->
                val cnt = state.plantRequests.count { r ->
                    val st = r.status.trim().lowercase()
                    if (key == "closed") st in setOf("rejected", "cancelled") else st == key
                }
                FilterChip(
                    selected = requestStatusFilter == key,
                    onClick = { requestStatusFilter = key },
                    label = { Text(if (cnt > 0) "$label ($cnt)" else label) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredRequests.isEmpty()) {
                item {
                    Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Yard, null, tint = colors.primary)
                            Text("No plant requests in this status.", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            } else {
                items(filteredRequests, key = { it.id }) { req ->
                    PlantRequestCard(
                        req = req,
                        isOnline = state.isOnline,
                        busy = busy,
                        onClick = { onOpenRequestDetail(req) },
                        onAccept = { onAcceptRequest(req.id) },
                        onAdvanceStatus = { nextStatus, note -> onUpdateRequestStatus(req.id, nextStatus, note) },
                        onReject = { onRejectRequest(req) },
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderListCard(
    order: MarketplaceOrder,
    isOnline: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onAdvanceTracking: (stage: String) -> Unit,
    onMarkReady: () -> Unit,
    onCompleteHandover: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    var dragOffset by remember(order.id) { mutableFloatStateOf(0f) }

    val st = order.status.trim().lowercase()
    val stage = effectiveOrderStage(order)
    val stageTint = when (stage) {
        "requested" -> Sun
        "confirmed" -> Color(0xFF0284C7)
        "packed" -> Color(0xFF4F46E5)
        "dispatched" -> Color(0xFF7C3AED)
        "ready" -> AccentGreen
        "delivered" -> AccentGreen
        else -> colors.error
    }

    val (payLabel, payColor) = when (order.paymentStatus.trim().lowercase()) {
        "paid" -> "Paid" to AccentGreen
        "refunded" -> "Refunded" to colors.onSurfaceVariant
        "unpaid", "failed" -> "Unpaid" to colors.error
        else -> "Pay at nursery" to Sun
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragOffset.roundToInt(), 0) }
            .then(
                if (st == "requested" && isOnline && !busy) {
                    Modifier.pointerInput(order.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                when {
                                    dragOffset > 150f -> onAccept()
                                    dragOffset < -150f -> onDecline()
                                }
                                dragOffset = 0f
                            },
                            onDragCancel = { dragOffset = 0f },
                            onHorizontalDrag = { _, delta ->
                                dragOffset = (dragOffset + delta).coerceIn(-180f, 180f)
                            },
                        )
                    }
                } else Modifier,
            ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(order.requestCode, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                Surface(color = stageTint.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = stage.replaceFirstChar(Char::uppercase),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = stageTint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text("${order.farmerName} · ${order.phone}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                "${order.crop}${if (order.variety.isNotBlank()) " - ${order.variety}" else ""} · ${nf.format(order.plants)} plants (${order.fulfilment})",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("₹${nf.format(order.totalAmount.toLong())}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Surface(color = payColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(payLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = payColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            if (order.nurseryUnread > 0) {
                Text("${order.nurseryUnread} new message${if (order.nurseryUnread > 1) "s" else ""}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.error)
            }
            when (st) {
                "requested" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onDecline, enabled = isOnline && !busy, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                            Text("Decline", color = colors.error)
                        }
                        Button(onClick = onAccept, enabled = isOnline && !busy, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                            else Text("Accept", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                "confirmed" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (stage !in setOf("packed", "dispatched")) {
                            OutlinedButton(
                                onClick = { onAdvanceTracking("packed") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text(if (busy) "Saving…" else "Mark packed", fontWeight = FontWeight.SemiBold)
                            }
                        } else if (stage == "packed") {
                            OutlinedButton(
                                onClick = { onAdvanceTracking("dispatched") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text(if (busy) "Saving…" else "Dispatched", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = onMarkReady,
                            enabled = isOnline && !busy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                            else Text("Mark ready", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                "ready" -> {
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onCompleteHandover,
                        enabled = isOnline && !busy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        else Text("Complete handover / Delivered", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantRequestCard(
    req: PlantRequestItem,
    isOnline: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    onAccept: () -> Unit,
    onAdvanceStatus: (status: String, message: String) -> Unit,
    onReject: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val st = req.status.trim().lowercase()
    val statusTint = when (st) {
        "requested" -> Sun
        "confirmed" -> Color(0xFF0284C7)
        "growing" -> colors.primary
        "ready" -> AccentGreen
        "delivered" -> AccentGreen
        else -> colors.error
    }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${req.crop}${if (req.variety.isNotBlank()) " - ${req.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                Surface(color = statusTint.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(st.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusTint, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text("${req.farmerName} · ${req.quantity} plants · Needed within ${req.neededWithinDays} days", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            if (req.notes.isNotBlank()) {
                Text("Note: \"${req.notes}\"", style = MaterialTheme.typography.bodySmall)
            }
            if (req.nurseryUnread > 0) {
                Text("${req.nurseryUnread} new message${if (req.nurseryUnread > 1) "s" else ""}", style = MaterialTheme.typography.labelSmall, color = colors.error)
            }
            when (st) {
                "requested" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onReject, enabled = isOnline && !busy, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                        Text("Reject", color = colors.error)
                    }
                    Button(onClick = onAccept, enabled = isOnline && !busy, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 44.dp)) {
                        if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        else Text("Accept", fontWeight = FontWeight.Bold)
                    }
                }
                "confirmed" -> Button(
                    onClick = { onAdvanceStatus("growing", "Started growing seedlings.") },
                    enabled = isOnline && !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    else Text("Start growing", fontWeight = FontWeight.Bold)
                }
                "growing" -> Button(
                    onClick = { onAdvanceStatus("ready", "Seedlings are ready.") },
                    enabled = isOnline && !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    else Text("Mark ready", fontWeight = FontWeight.Bold)
                }
                "ready" -> Button(
                    onClick = { onAdvanceStatus("delivered", "Seedlings delivered.") },
                    enabled = isOnline && !busy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    else Text("Mark delivered", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
