package com.krishinest_ai.ui.nursery.orders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.NurseryViewModel

private sealed class OrdersSubRoute {
    data object Main : OrdersSubRoute()
    data class OrderDetail(val orderId: String) : OrdersSubRoute()
    data class OrderChat(val orderId: String) : OrdersSubRoute()
    data class RequestDetail(val requestId: String) : OrdersSubRoute()
    data class RequestChat(val requestId: String) : OrdersSubRoute()
}

@Composable
fun OrdersRouteHost(
    state: NurseryHomeState,
    vm: NurseryViewModel,
    initialSegment: Int = 0,
    initialOrderStatus: String = "requested",
    navCounter: Int = 0,
    onOpenAlerts: () -> Unit,
    onCreateBatchFromRequest: () -> Unit,
) {
    val busy by vm.marketBusy.collectAsState()
    var route by remember { mutableStateOf<OrdersSubRoute>(OrdersSubRoute.Main) }
    var quickDeclineOrder by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var quickHandoverOrder by remember { mutableStateOf<MarketplaceOrder?>(null) }
    var quickCashCollected by remember { mutableStateOf(false) }
    var quickRejectRequest by remember { mutableStateOf<PlantRequestItem?>(null) }
    var quickReason by remember { mutableStateOf("") }

    BackHandler(enabled = route != OrdersSubRoute.Main) {
        route = when (val cur = route) {
            is OrdersSubRoute.OrderChat -> OrdersSubRoute.OrderDetail(cur.orderId)
            is OrdersSubRoute.RequestChat -> OrdersSubRoute.RequestDetail(cur.requestId)
            else -> OrdersSubRoute.Main
        }
    }

    when (val r = route) {
        is OrdersSubRoute.Main -> {
            OrdersMainScreen(
                state = state,
                initialSegment = initialSegment,
                initialStatusFilter = initialOrderStatus,
                navCounter = navCounter,
                onRefresh = { vm.refresh(silent = false) },
                onOpenAlerts = onOpenAlerts,
                onOpenOrderDetail = { o -> route = OrdersSubRoute.OrderDetail(o.id) },
                onOpenRequestDetail = { req -> route = OrdersSubRoute.RequestDetail(req.id) },
                onAcceptOrder = vm::acceptOrder,
                onDeclineOrder = { o -> quickReason = ""; quickDeclineOrder = o },
                onAdvanceTracking = { orderId, stage -> vm.updateOrderTrackingStage(orderId, stage) },
                onMarkReady = vm::markOrderReady,
                onCompleteHandover = { o ->
                    quickCashCollected = o.paymentStatus.trim().lowercase() == "paid"
                    quickHandoverOrder = o
                },
                onAcceptRequest = { reqId ->
                    vm.updatePlantRequestStatus(reqId, "confirmed", "Request accepted.")
                },
                onUpdateRequestStatus = { reqId, nextStatus, msg ->
                    vm.updatePlantRequestStatus(reqId, nextStatus, msg)
                },
                onRejectRequest = { req -> quickReason = ""; quickRejectRequest = req },
                busy = busy,
            )
        }

        is OrdersSubRoute.OrderDetail -> {
            val order = state.allOrders.find { it.id == r.orderId }
            if (order == null) {
                route = OrdersSubRoute.Main
            } else {
                OrderDetailScreen(
                    order = order,
                    isOnline = state.isOnline,
                    busy = busy || state.updatingOrderId == order.id,
                    onBack = { route = OrdersSubRoute.Main },
                    onOpenChat = { route = OrdersSubRoute.OrderChat(order.id) },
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

        is OrdersSubRoute.OrderChat -> {
            val order = state.allOrders.find { it.id == r.orderId }
            ThreadChatScreen(
                title = order?.requestCode ?: "Order chat",
                subtitle = order?.farmerName ?: "Farmer",
                isPlantRequest = false,
                threadId = r.orderId,
                onLoadMessages = vm::loadThreadMessages,
                onSendMessage = vm::sendThreadMessage,
                onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                onBack = { route = OrdersSubRoute.OrderDetail(r.orderId) },
            )
        }

        is OrdersSubRoute.RequestDetail -> {
            val req = state.plantRequests.find { it.id == r.requestId }
            if (req == null) {
                route = OrdersSubRoute.Main
            } else {
                PlantRequestDetailScreen(
                    request = req,
                    isOnline = state.isOnline,
                    busy = busy,
                    onBack = { route = OrdersSubRoute.Main },
                    onOpenChat = { route = OrdersSubRoute.RequestChat(req.id) },
                    onCreateBatchForRequest = onCreateBatchFromRequest,
                    onUpdateRequest = { st, msg, photos, onErr, onDone ->
                        vm.updatePlantRequestStatus(req.id, st, msg, photos, onError = onErr, onDone = onDone)
                    },
                    onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                )
            }
        }

        is OrdersSubRoute.RequestChat -> {
            val req = state.plantRequests.find { it.id == r.requestId }
            ThreadChatScreen(
                title = req?.crop ?: "Plant request chat",
                subtitle = req?.farmerName ?: "Farmer",
                isPlantRequest = true,
                threadId = r.requestId,
                onLoadMessages = vm::loadThreadMessages,
                onSendMessage = vm::sendThreadMessage,
                onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                onBack = { route = OrdersSubRoute.RequestDetail(r.requestId) },
            )
        }
    }

    quickDeclineOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { quickDeclineOrder = null },
            title = { Text("Decline ${order.requestCode}?") },
            text = {
                Column {
                    if (order.paymentStatus == "paid") {
                        Text("Refund will be started automatically for this paid order.", color = MaterialTheme.colorScheme.error)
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
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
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
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Reject", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
