package com.krishinest_ai.ui.nursery.market

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.NurseryViewModel
import com.krishinest_ai.ui.nursery.orders.OrderDetailScreen
import com.krishinest_ai.ui.nursery.orders.OrdersSegmentBody
import com.krishinest_ai.ui.nursery.orders.PlantRequestDetailScreen
import com.krishinest_ai.ui.nursery.orders.PlantRequestsSegmentBody
import com.krishinest_ai.ui.nursery.orders.ThreadChatScreen
import com.krishinest_ai.ui.nursery.qr.QrCenterScreen
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary

private sealed class MarketSubRoute {
    data object Main : MarketSubRoute()
    data class ListingDetail(val listingId: String) : MarketSubRoute()
    data class ListingEditor(val listingId: String?) : MarketSubRoute()
    data class OrderDetail(val orderId: String) : MarketSubRoute()
    data class OrderChat(val orderId: String) : MarketSubRoute()
    data class RequestDetail(val requestId: String) : MarketSubRoute()
    data class RequestChat(val requestId: String) : MarketSubRoute()
    data class QrCenter(val tabIndex: Int, val listingId: String? = null) : MarketSubRoute()
}

private data class MarketSegmentSpec(
    val idx: Int,
    val label: String,
    val badgeCount: Int = 0,
    val highlightBadge: Boolean = false,
)

/**
 * Unified Market Hub under the 5-tab navbar ([ Home | Batches | Market | Nursery | Profile ]):
 * Houses ALL selling workflows in one place:
 *   0 = Insights | 1 = Orders | 2 = Requests | 3 = Listings | 4 = Reviews
 * plus Listing Detail/Editor, Order Detail/Chat/Receipt PDF, Request Detail/Chat/Updates, and QR Center.
 */
@Composable
fun MarketRouteHost(
    state: NurseryHomeState,
    vm: NurseryViewModel,
    defaultContact: String,
    initialSegment: Int = 0, // 0=Insights, 1=Orders, 2=Requests, 3=Listings, 4=Reviews
    initialOrderStatus: String = "requested",
    navCounter: Int = 0,
    onOpenAlerts: () -> Unit,
    onCreateBatchFromRequest: () -> Unit,
    onChatOpenChanged: (Boolean) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val busy by vm.marketBusy.collectAsState()
    var segment by rememberSaveable(initialSegment, navCounter) { mutableIntStateOf(initialSegment.coerceIn(0, 4)) }
    var activeOrderStatusFilter by rememberSaveable(initialOrderStatus, navCounter) { mutableStateOf(initialOrderStatus) }
    var ordersNavToken by rememberSaveable { mutableIntStateOf(navCounter) }
    var route by remember { mutableStateOf<MarketSubRoute>(MarketSubRoute.Main) }
    val isChatOpen = route is MarketSubRoute.OrderChat || route is MarketSubRoute.RequestChat
    androidx.compose.runtime.LaunchedEffect(isChatOpen) {
        onChatOpenChanged(isChatOpen)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onChatOpenChanged(false) }
    }
    var editorError by remember { mutableStateOf<String?>(null) }

    var quickDeclineOrder by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var quickHandoverOrder by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var quickCashCollected by remember { mutableStateOf(false) }
    var quickRejectRequest by remember { mutableStateOf<PlantRequestItem?>(null) }
    var quickReason by remember { mutableStateOf("") }

    BackHandler(enabled = route != MarketSubRoute.Main) {
        route = when (val cur = route) {
            is MarketSubRoute.OrderChat -> MarketSubRoute.OrderDetail(cur.orderId)
            is MarketSubRoute.RequestChat -> MarketSubRoute.RequestDetail(cur.requestId)
            else -> MarketSubRoute.Main
        }
    }

    when (val r = route) {
        is MarketSubRoute.Main -> {
            Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
                Surface(color = colors.background, shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        // Modern top bar with status subtitle + tonal action buttons
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Market",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onBackground,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .background(if (state.isOnline) AccentGreen else colors.outline, CircleShape),
                                    )
                                }
                                Text(
                                    text = if (state.isOnline) "Sales, orders, listings & reviews" else "Offline · Viewing cached sales",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = colors.primaryContainer.copy(alpha = 0.7f),
                                    shape = CircleShape,
                                ) {
                                    IconButton(
                                        onClick = { route = MarketSubRoute.QrCenter(0) },
                                        modifier = Modifier.size(42.dp),
                                    ) {
                                        Icon(Icons.Filled.QrCode2, "QR Center", tint = colors.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier.size(42.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceVariant)
                                            .clickable(onClick = onOpenAlerts),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Notifications, "Notifications", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                                    }
                                    if (state.unreadAlertsCount > 0) {
                                        Surface(
                                            color = colors.error,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .widthIn(min = 18.dp)
                                                .height(18.dp),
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

                        // Modern Pill Segmented Navigation Strip
                        val segments = listOf(
                            MarketSegmentSpec(0, "Insights"),
                            MarketSegmentSpec(1, "Orders", state.newOrdersCount, highlightBadge = state.newOrdersCount > 0),
                            MarketSegmentSpec(2, "Requests", state.newPlantRequestsCount, highlightBadge = state.newPlantRequestsCount > 0),
                            MarketSegmentSpec(3, "Listings", state.listings.size),
                            MarketSegmentSpec(4, "Reviews", state.reviews.size),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            segments.forEach { spec ->
                                val selected = segment == spec.idx
                                Surface(
                                    onClick = { segment = spec.idx },
                                    color = if (selected) EmeraldPrimary else colors.surfaceVariant,
                                    shape = RoundedCornerShape(99.dp),
                                    modifier = Modifier.heightIn(min = 38.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = spec.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Color.White else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        if (spec.badgeCount > 0) {
                                            Surface(
                                                color = when {
                                                    selected -> Color.White.copy(alpha = 0.24f)
                                                    spec.highlightBadge -> colors.error
                                                    else -> colors.surface
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier.widthIn(min = 20.dp).height(20.dp),
                                            ) {
                                                Box(Modifier.padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (spec.badgeCount > 99) "99+" else spec.badgeCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = when {
                                                            selected -> Color.White
                                                            spec.highlightBadge -> colors.onError
                                                            else -> colors.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!state.isOnline) {
                    Surface(color = colors.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.CloudOff, null, modifier = Modifier.size(14.dp), tint = colors.onSurfaceVariant)
                            Text(
                                text = "Offline — viewing cached market data. Changes require internet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { vm.refresh(silent = false) },
                    modifier = Modifier.weight(1f),
                ) {
                    when (segment) {
                        0 -> MarketInsightsTab(
                            state = state,
                            onOpenOrders = { filter ->
                                if (!filter.isNullOrBlank()) {
                                    activeOrderStatusFilter = filter
                                    ordersNavToken++
                                }
                                segment = 1
                            },
                            onOpenRequests = { segment = 2 },
                            onOpenListings = { segment = 3 },
                            onOpenListingEditor = {
                                editorError = null
                                route = MarketSubRoute.ListingEditor(null)
                            },
                            onOpenReviews = { segment = 4 },
                            onOpenListingDetail = { l -> route = MarketSubRoute.ListingDetail(l.id) },
                        )
                        1 -> OrdersSegmentBody(
                            state = state,
                            initialStatusFilter = activeOrderStatusFilter,
                            navCounter = ordersNavToken,
                            showInlineSearchAndExport = true,
                            onOpenOrderDetail = { o -> route = MarketSubRoute.OrderDetail(o.id) },
                            onAcceptOrder = vm::acceptOrder,
                            onDeclineOrder = { o -> quickReason = ""; quickDeclineOrder = o },
                            onAdvanceTracking = { orderId, stage -> vm.updateOrderTrackingStage(orderId, stage) },
                            onMarkReady = vm::markOrderReady,
                            onCompleteHandover = { o ->
                                quickCashCollected = o.paymentStatus.trim().lowercase() == "paid"
                                quickHandoverOrder = o
                            },
                        )
                        2 -> PlantRequestsSegmentBody(
                            state = state,
                            showInlineSearch = true,
                            busy = busy,
                            onOpenRequestDetail = { req -> route = MarketSubRoute.RequestDetail(req.id) },
                            onAcceptRequest = { reqId ->
                                vm.updatePlantRequestStatus(reqId, "confirmed", "Request accepted.")
                            },
                            onUpdateRequestStatus = { reqId, nextStatus, msg ->
                                vm.updatePlantRequestStatus(reqId, nextStatus, msg)
                            },
                            onRejectRequest = { req -> quickReason = ""; quickRejectRequest = req },
                        )
                        3 -> MarketListingsTab(
                            state = state,
                            onOpenListingDetail = { l -> route = MarketSubRoute.ListingDetail(l.id) },
                            onOpenListingEditor = { l ->
                                editorError = null
                                route = MarketSubRoute.ListingEditor(l?.id)
                            },
                            onOpenQrForListing = { l -> route = MarketSubRoute.QrCenter(1, l.id) },
                            onTogglePublish = vm::toggleListing,
                        )
                        else -> MarketReviewsTab(
                            state = state,
                            busy = busy,
                            onReplyToReview = vm::replyToNurseryReview,
                        )
                    }
                }
            }
        }

        is MarketSubRoute.ListingDetail -> {
            val listing = state.listings.find { it.id == r.listingId }
            if (listing == null) {
                route = MarketSubRoute.Main
            } else {
                val batch = state.batches.find { it.id == listing.batchId }
                ListingDetailScreen(
                    listing = listing,
                    batch = batch,
                    orders = state.allOrders,
                    nurseryName = state.nurseryName,
                    busy = busy,
                    onBack = { route = MarketSubRoute.Main },
                    onEdit = {
                        editorError = null
                        route = MarketSubRoute.ListingEditor(listing.id)
                    },
                    onDelete = {
                        vm.deleteMarketplaceListing(listing.batchId) {
                            route = MarketSubRoute.Main
                        }
                    },
                    onTogglePublish = { pub -> vm.toggleListing(listing.batchId, pub) },
                    onOpenQr = { route = MarketSubRoute.QrCenter(1, listing.id) },
                    onOpenBatchOrders = {
                        segment = 1
                        route = MarketSubRoute.Main
                    },
                )
            }
        }

        is MarketSubRoute.ListingEditor -> {
            val existing = r.listingId?.let { id -> state.listings.find { it.id == id } }
            ListingEditorScreen(
                existing = existing,
                batches = state.batches,
                defaultContact = defaultContact,
                saving = busy,
                serverError = editorError,
                onClearError = { editorError = null },
                onBack = {
                    editorError = null
                    route = if (existing != null) MarketSubRoute.ListingDetail(existing.id) else MarketSubRoute.Main
                },
                onSave = { batchId, pricePlant, priceTray, minPlants, contact, published ->
                    editorError = null
                    vm.saveMarketplaceListing(
                        batchId = batchId,
                        pricePerPlant = pricePlant,
                        pricePerTray = priceTray,
                        minimumPlants = minPlants,
                        contact = contact,
                        published = published,
                        onError = { editorError = it },
                        onDone = {
                            editorError = null
                            segment = 3
                            route = MarketSubRoute.Main
                        },
                    )
                },
            )
        }

        is MarketSubRoute.OrderDetail -> {
            val order = state.allOrders.find { it.id == r.orderId }
            if (order == null) {
                route = MarketSubRoute.Main
            } else {
                OrderDetailScreen(
                    order = order,
                    isOnline = state.isOnline,
                    busy = busy || state.updatingOrderId == order.id,
                    onBack = { route = MarketSubRoute.Main },
                    onOpenChat = { route = MarketSubRoute.OrderChat(order.id) },
                    onUpdateStatus = { st, reason, cash, label, onErr ->
                        vm.updateOrderWithReason(order.id, st, reason, cash, label, onError = onErr) {}
                    },
                    onAdvanceTracking = { stage, onErr ->
                        vm.updateOrderTrackingStage(order.id, stage, onError = onErr) {}
                    },
                    onFetchPdf = vm::downloadOrderPdf,
                )
            }
        }

        is MarketSubRoute.OrderChat -> {
            val order = state.allOrders.find { it.id == r.orderId }
            ThreadChatScreen(
                title = order?.requestCode ?: "Order chat",
                subtitle = order?.farmerName ?: "Farmer",
                isPlantRequest = false,
                threadId = r.orderId,
                onLoadMessages = vm::loadThreadMessages,
                onSendMessage = vm::sendThreadMessage,
                onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                onBack = { route = MarketSubRoute.OrderDetail(r.orderId) },
            )
        }

        is MarketSubRoute.RequestDetail -> {
            val req = state.plantRequests.find { it.id == r.requestId }
            if (req == null) {
                route = MarketSubRoute.Main
            } else {
                PlantRequestDetailScreen(
                    request = req,
                    isOnline = state.isOnline,
                    busy = busy,
                    onBack = { route = MarketSubRoute.Main },
                    onOpenChat = { route = MarketSubRoute.RequestChat(req.id) },
                    onCreateBatchForRequest = onCreateBatchFromRequest,
                    onUpdateRequest = { st, msg, photos, onErr, onDone ->
                        vm.updatePlantRequestStatus(req.id, st, msg, photos, onError = onErr, onDone = onDone)
                    },
                    onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                )
            }
        }

        is MarketSubRoute.RequestChat -> {
            val req = state.plantRequests.find { it.id == r.requestId }
            ThreadChatScreen(
                title = req?.crop ?: "Plant request chat",
                subtitle = req?.farmerName ?: "Farmer",
                isPlantRequest = true,
                threadId = r.requestId,
                onLoadMessages = vm::loadThreadMessages,
                onSendMessage = vm::sendThreadMessage,
                onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                onBack = { route = MarketSubRoute.RequestDetail(r.requestId) },
            )
        }

        is MarketSubRoute.QrCenter -> {
            QrCenterScreen(
                state = state,
                initialTab = r.tabIndex,
                initialListingId = r.listingId,
                onBack = { route = MarketSubRoute.Main },
            )
        }
    }

    quickDeclineOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { quickDeclineOrder = null },
            title = { Text("Decline ${order.requestCode}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.paymentStatus == "paid") {
                        Text("Refund will be started automatically for this paid order.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                    AppTextField(value = quickReason, onValueChange = { quickReason = it }, label = "Decline reason (required)")
                }
            },
            dismissButton = { TextButton(onClick = { quickDeclineOrder = null }) { Text("Back") } },
            confirmButton = {
                TextButton(
                    enabled = quickReason.isNotBlank(),
                    onClick = {
                        val rsn = quickReason.trim()
                        quickDeclineOrder = null
                        vm.updateOrderWithReason(order.id, "rejected", rsn, false, "Order declined.") {}
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Decline", fontWeight = FontWeight.Bold) }
            },
        )
    }

    quickHandoverOrder?.let { order ->
        val isPaid = order.paymentStatus.trim().lowercase() == "paid"
        AlertDialog(
            onDismissRequest = { quickHandoverOrder = null },
            title = { Text("Complete handover for ${order.requestCode}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (isPaid) {
                            "Online payment is already received. Completing handover deducts ${order.plants} plants from batch stock."
                        } else {
                            "Completing handover marks this order delivered and deducts ${order.plants} plants from batch stock."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (!isPaid && order.paymentStatus.trim().lowercase() != "refunded") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Cash collected?", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Switch(checked = quickCashCollected, onCheckedChange = { quickCashCollected = it })
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { quickHandoverOrder = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cash = quickCashCollected
                        quickHandoverOrder = null
                        vm.updateOrderWithReason(order.id, "delivered", "", cash, "Order delivered & handover completed!") {}
                    },
                ) { Text("Deliver order", fontWeight = FontWeight.Bold) }
            },
        )
    }

    quickRejectRequest?.let { req ->
        AlertDialog(
            onDismissRequest = { quickRejectRequest = null },
            title = { Text("Reject ${req.crop} request?") },
            text = { AppTextField(value = quickReason, onValueChange = { quickReason = it }, label = "Reason (required)") },
            dismissButton = { TextButton(onClick = { quickRejectRequest = null }) { Text("Back") } },
            confirmButton = {
                TextButton(
                    enabled = quickReason.isNotBlank(),
                    onClick = {
                        val rsn = quickReason.trim()
                        quickRejectRequest = null
                        vm.updatePlantRequestStatus(req.id, "rejected", rsn)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Reject", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
