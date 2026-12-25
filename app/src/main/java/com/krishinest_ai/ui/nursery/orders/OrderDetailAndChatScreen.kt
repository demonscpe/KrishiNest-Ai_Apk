package com.krishinest_ai.ui.nursery.orders

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.ThreadMessageItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

@Composable
fun OrderDetailScreen(
    order: MarketplaceOrder,
    isOnline: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onUpdateStatus: (status: String, reason: String, cashCollected: Boolean, label: String, onErr: (String) -> Unit) -> Unit,
    onAdvanceTracking: (stage: String, onErr: (String) -> Unit) -> Unit,
    onFetchPdf: suspend (orderId: String, isInvoice: Boolean) -> ApiResult<ByteArray>,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nf = NumberFormat.getNumberInstance(IndianLocale)

    var cashCollected by remember(order.id, order.paymentStatus) { mutableStateOf(order.paymentStatus.trim().lowercase() == "paid") }
    var actionError by remember { mutableStateOf<String?>(null) }
    var pendingFeedback by remember { mutableStateOf<String?>(null) }
    var actionSuccess by remember { mutableStateOf<String?>(null) }
    var reasonPrompt by remember { mutableStateOf<Pair<String, String>?>(null) } // targetStatus to Title
    var reasonText by remember { mutableStateOf("") }
    var showHandoverConfirm by remember { mutableStateOf(false) }
    var downloadingPdf by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val st = order.status.trim().lowercase()
    val stage = effectiveOrderStage(order)
    val paySt = order.paymentStatus.trim().lowercase()
    val steps = listOf("requested", "confirmed", "packed", "dispatched", "ready", "delivered")
    val activeIdx = steps.indexOf(stage).coerceAtLeast(0)

    fun runStatusAction(targetStatus: String, reason: String = "", cash: Boolean = false, label: String) {
        actionError = null
        actionSuccess = null
        pendingFeedback = label
        onUpdateStatus(targetStatus, reason, cash, label) { err ->
            pendingFeedback = null
            actionError = err
        }
    }

    fun runTrackingAction(targetStage: String) {
        actionError = null
        actionSuccess = null
        val label = "Order marked ${targetStage.replaceFirstChar(Char::uppercase)}!"
        pendingFeedback = label
        onAdvanceTracking(targetStage) { err ->
            pendingFeedback = null
            actionError = err
        }
    }

    LaunchedEffect(st, stage) {
        if (pendingFeedback != null && actionError == null) {
            actionSuccess = pendingFeedback
            pendingFeedback = null
        }
    }

    fun handlePdf(isInvoice: Boolean, printDirect: Boolean) {
        scope.launch {
            downloadingPdf = true
            actionError = null
            when (val res = onFetchPdf(order.id, isInvoice)) {
                is ApiResult.Success -> {
                    val fileName = "${if (isInvoice) "invoice" else "receipt"}-${order.requestCode}.pdf"
                    if (printDirect) PrintAndShareHelper.printPdfBytes(context, fileName, res.data)
                    else PrintAndShareHelper.shareBytes(context, fileName, "application/pdf", res.data, "Save or share PDF")
                }
                is ApiResult.Error -> actionError = res.message
            }
            downloadingPdf = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text(order.requestCode, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row {
                    if (st == "delivered") {
                        IconButton(onClick = { handlePdf(isInvoice = false, printDirect = true) }, enabled = !downloadingPdf) {
                            Icon(Icons.Filled.Print, "Print receipt")
                        }
                    }
                    IconButton(onClick = onOpenChat) { Icon(Icons.AutoMirrored.Filled.Chat, "Open chat") }
                }
            }
        }

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        actionError?.let { err ->
            Surface(color = colors.errorContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(12.dp)) {
                Text(err, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        actionSuccess?.let { msg ->
            Surface(color = AccentGreen.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(12.dp)) {
                Text(msg, color = AccentGreen, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(12.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // [1] Status Header
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Status: ${stage.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        if (st != stage && st !in setOf("cancelled", "rejected")) {
                            Text("Order state: ${st.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer)
                        }
                        if (order.invoiceNumber.isNotBlank()) {
                            Text("Invoice: ${order.invoiceNumber}", style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer)
                        }
                    }
                }
            }

            // [2] Vertical Timeline (tap next step to advance)
            if (st !in setOf("cancelled", "rejected")) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fulfilment timeline", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            steps.forEachIndexed { idx, step ->
                                val done = idx <= activeIdx
                                val isNextStep = idx == activeIdx + 1 && isOnline && !busy
                                val ts = order.fulfilmentTimestamps[step]?.take(16)?.replace("T", " ").orEmpty()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) AccentGreen else colors.outline,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(step.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.bodyMedium, fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                                    if (ts.isNotBlank()) {
                                        Text(ts, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    } else if (isNextStep) {
                                        Surface(
                                            onClick = {
                                                when (step) {
                                                    "confirmed" -> runStatusAction("confirmed", label = "Order accepted!")
                                                    "packed" -> runTrackingAction("packed")
                                                    "dispatched" -> runTrackingAction("dispatched")
                                                    "ready" -> runStatusAction("ready", label = "Order marked ready!")
                                                    "delivered" -> {
                                                        actionError = null
                                                        showHandoverConfirm = true
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.primaryContainer,
                                        ) {
                                            Text(
                                                "Tap → ${step.replaceFirstChar(Char::uppercase)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // [3] Farmer Contact
            item {
                val waDigits = order.phone.filter(Char::isDigit).let { d ->
                    if (d.length == 10) "91$d" else d
                }
                val whatsAppTint = Color(0xFF16A34A)
                val chatTint = Color(0xFF0284C7)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Farmer",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.primaryContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = order.farmerName.trim().firstOrNull()?.uppercase() ?: "F",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primary,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = order.farmerName.ifBlank { "Farmer" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (order.phone.isNotBlank()) {
                                    Text(
                                        text = order.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (order.address.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Delivery address: ${order.address}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ContactActionTile(
                                label = "Call",
                                icon = Icons.Filled.Call,
                                tint = colors.primary,
                                enabled = order.phone.isNotBlank(),
                                badgeCount = 0,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.phone}"))) }
                                },
                            )
                            ContactActionTile(
                                label = "WhatsApp",
                                icon = Icons.Filled.Forum,
                                tint = whatsAppTint,
                                enabled = waDigits.isNotBlank(),
                                badgeCount = 0,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits"))) }
                                },
                            )
                            ContactActionTile(
                                label = "Chat",
                                icon = Icons.AutoMirrored.Filled.Chat,
                                tint = chatTint,
                                enabled = true,
                                badgeCount = order.nurseryUnread,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenChat,
                            )
                        }
                    }
                }
            }

            // [4] Items + [5] Payment Card
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Order items & Payment", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                        Text("${order.crop} (${order.variety}) · ${order.quantity} ${order.unit} (${nf.format(order.plants)} plants)", style = MaterialTheme.typography.bodyMedium)
                        Text("Total: ₹${nf.format(order.totalAmount.toLong())}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Payment option: ${if (order.paymentOption == "online") "Online" else "Pay at nursery"}", style = MaterialTheme.typography.bodySmall)
                        Text("Payment status: ${paySt.replace("_", " ").uppercase()}", style = MaterialTheme.typography.labelLarge, color = if (paySt == "paid") AccentGreen else Sun)
                        if (order.paymentReference.isNotBlank()) Text("Ref: ${order.paymentReference}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        if (order.refundReference.isNotBlank()) Text("Refund ref: ${order.refundReference} (${order.refundReason})", style = MaterialTheme.typography.labelSmall, color = colors.error)
                        if (st == "ready" && paySt != "paid" && paySt != "refunded") {
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Cash collected at handover?", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Switch(checked = cashCollected, onCheckedChange = { cashCollected = it })
                            }
                        }
                    }
                }
            }

            // [7] Notes / Reasons
            if (order.notes.isNotBlank() || order.rejectionReason.isNotBlank() || order.cancellationReason.isNotBlank()) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (order.notes.isNotBlank()) Text("Farmer note: ${order.notes}", style = MaterialTheme.typography.bodySmall)
                            if (order.rejectionReason.isNotBlank()) Text("Decline reason: ${order.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = colors.error)
                            if (order.cancellationReason.isNotBlank()) Text("Cancellation reason: ${order.cancellationReason}", style = MaterialTheme.typography.bodySmall, color = colors.error)
                        }
                    }
                }
            }

            // [9] Receipt & Invoice PDFs (only available once Delivered)
            if (st == "delivered") {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Documents (PDF)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { handlePdf(isInvoice = false, printDirect = false) }, enabled = isOnline && !downloadingPdf, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp)); Text(" Receipt")
                                }
                                OutlinedButton(
                                    onClick = { handlePdf(isInvoice = true, printDirect = false) },
                                    enabled = isOnline && !downloadingPdf,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Share, null, Modifier.size(16.dp)); Text(" Invoice")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Status Bar
        if (st in setOf("requested", "confirmed", "ready")) {
            Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (st == "ready") {
                        Text("Delivering deducts ${nf.format(order.plants)} plants from batch stock.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    when (st) {
                        "requested" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { reasonText = ""; reasonPrompt = "rejected" to "Decline order?" },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("Decline", color = colors.error) }
                            Button(
                                onClick = { runStatusAction("confirmed", label = "Order accepted!") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Updating…", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Accept order", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        "confirmed" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { reasonText = ""; reasonPrompt = "cancelled" to "Cancel order?" },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Cancel", color = colors.error) }
                            if (stage !in setOf("packed", "dispatched")) {
                                OutlinedButton(
                                    onClick = { runTrackingAction("packed") },
                                    enabled = isOnline && !busy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text(if (busy) "Saving…" else "Packed") }
                            } else if (stage == "packed") {
                                OutlinedButton(
                                    onClick = { runTrackingAction("dispatched") },
                                    enabled = isOnline && !busy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text(if (busy) "Saving…" else "Dispatched") }
                            }
                            Button(
                                onClick = { runStatusAction("ready", label = "Order marked ready!") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                } else {
                                    Text("Mark ready", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        "ready" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { reasonText = ""; reasonPrompt = "cancelled" to "Cancel order?" },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Cancel", color = colors.error) }
                            Button(
                                onClick = { actionError = null; showHandoverConfirm = true },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Completing…", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Complete handover", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reasonPrompt?.let { (targetStatus, title) ->
        AlertDialog(
            onDismissRequest = { reasonPrompt = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.paymentStatus == "paid") {
                        Text("This order was paid online. Refund will be started automatically.", color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                    AppTextField(value = reasonText, onValueChange = { reasonText = it }, label = "Reason (required)")
                }
            },
            dismissButton = { TextButton(onClick = { reasonPrompt = null }) { Text("Back") } },
            confirmButton = {
                TextButton(
                    enabled = reasonText.isNotBlank() && !busy,
                    onClick = {
                        val cleaned = reasonText.trim()
                        if (cleaned.isBlank()) return@TextButton
                        reasonPrompt = null
                        actionError = null
                        onUpdateStatus(targetStatus, cleaned, false, "Order $targetStatus.") { actionError = it }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Confirm", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showHandoverConfirm) {
        AlertDialog(
            onDismissRequest = { showHandoverConfirm = false },
            title = { Text("Complete handover?") },
            text = {
                Text(
                    if (order.paymentStatus == "paid") {
                        "Online payment is already captured. Completing handover deducts ${order.plants} plants from batch stock."
                    } else if (cashCollected) {
                        "Payment will be recorded as cash collected and ${order.plants} plants will be deducted from stock."
                    } else {
                        "Mark order delivered now (without recording cash collected)?"
                    },
                )
            },
            dismissButton = { TextButton(onClick = { showHandoverConfirm = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showHandoverConfirm = false
                        runStatusAction("delivered", "", cashCollected, "Handover completed!")
                    },
                ) { Text("Deliver order", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun ContactActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean,
    badgeCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val effectiveTint = if (enabled) tint else colors.onSurfaceVariant.copy(alpha = 0.4f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) tint.copy(alpha = 0.10f) else colors.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (enabled) tint.copy(alpha = 0.30f) else colors.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.heightIn(min = 64.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = effectiveTint,
                    modifier = Modifier.padding(horizontal = 6.dp).size(20.dp),
                )
                if (badgeCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.error,
                        modifier = Modifier.size(18.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (badgeCount > 9) "9+" else "$badgeCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = colors.onError,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = effectiveTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ThreadChatScreen(
    title: String,
    subtitle: String,
    isPlantRequest: Boolean,
    threadId: String,
    onLoadMessages: suspend (Boolean, String) -> ApiResult<List<ThreadMessageItem>>,
    onSendMessage: suspend (Boolean, String, String, List<String>) -> ApiResult<ThreadMessageItem>,
    onUploadPhoto: suspend (String, String, ByteArray) -> ApiResult<String>,
    onBack: () -> Unit,
    myRole: String = "nursery",
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var messages by remember { mutableStateOf<List<ThreadMessageItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var uploadingPhoto by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }
    var attachedPhotoIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    BackHandler(onBack = onBack)

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    suspend fun reloadMessages() {
        loading = true
        error = null
        when (val res = onLoadMessages(isPlantRequest, threadId)) {
            is ApiResult.Success -> messages = res.data
            is ApiResult.Error -> error = res.message
        }
        loading = false
    }

    LaunchedEffect(threadId) { reloadMessages() }

    fun handlePickedPhoto(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            uploadingPhoto = true
            error = null
            val payload = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    if (raw.isEmpty()) return@runCatching null
                    val decoded = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.size)
                    if (decoded == null) {
                        val mime = context.contentResolver.getType(uri)?.substringBefore(';') ?: "image/jpeg"
                        if (mime in setOf("image/jpeg", "image/png", "image/webp")) Triple("chat.jpg", mime, raw) else null
                    } else {
                        val maxSide = maxOf(decoded.width, decoded.height)
                        val scaled = if (maxSide > 1280) {
                            val ratio = 1280f / maxSide
                            android.graphics.Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * ratio).toInt().coerceAtLeast(1),
                                (decoded.height * ratio).toInt().coerceAtLeast(1),
                                true,
                            )
                        } else decoded
                        val out = java.io.ByteArrayOutputStream()
                        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                        if (scaled !== decoded) decoded.recycle()
                        Triple("chat_${System.currentTimeMillis()}.jpg", "image/jpeg", out.toByteArray())
                    }
                }.getOrNull()
            }
            if (payload == null || payload.third.isEmpty()) {
                error = "Could not read selected image. Try a JPG, PNG or WebP photo."
                uploadingPhoto = false
                return@launch
            }
            when (val res = onUploadPhoto(payload.first, payload.second, payload.third)) {
                is ApiResult.Success -> attachedPhotoIds = (attachedPhotoIds + res.data).distinct().take(4)
                is ApiResult.Error -> error = res.message
            }
            uploadingPhoto = false
        }
    }

    val photoVisualPicker = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri -> handlePickedPhoto(uri) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        handlePickedPhoto(uri)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background).imePadding()) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                TextButton(enabled = !loading, onClick = { scope.launch { reloadMessages() } }) {
                    Text("Refresh")
                }
            }
        }

        error?.let {
            Surface(color = colors.errorContainer, modifier = Modifier.fillMaxWidth().padding(8.dp), shape = RoundedCornerShape(10.dp)) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { error = null }) { Text("OK", color = colors.error) }
                }
            }
        }

        if (loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (messages.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                            Text("No messages yet. Say hello to start chatting!", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { m ->
                        val mine = m.senderRole.equals(myRole, ignoreCase = true)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Surface(
                                color = if (mine) colors.primary else colors.surfaceVariant,
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (mine) 18.dp else 4.dp,
                                    bottomEnd = if (mine) 4.dp else 18.dp,
                                ),
                                modifier = Modifier.widthIn(max = 290.dp),
                            ) {
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = if (mine) "You" else m.senderLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (mine) colors.onPrimary.copy(alpha = 0.85f) else colors.primary,
                                    )
                                    if (m.body.isNotBlank()) Text(m.body, style = MaterialTheme.typography.bodyMedium, color = if (mine) colors.onPrimary else colors.onSurface)
                                    if (m.photoFileIds.isNotEmpty()) {
                                        Text("${m.photoFileIds.size} photo(s) attached", style = MaterialTheme.typography.labelSmall, color = if (mine) colors.onPrimary.copy(alpha = 0.9f) else colors.primary)
                                    }
                                    Text(m.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = if (mine) colors.onPrimary.copy(alpha = 0.7f) else colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
                if (attachedPhotoIds.isNotEmpty() || uploadingPhoto) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uploadingPhoto) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text("Uploading photo…", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                        } else {
                            Text("${attachedPhotoIds.size}/4 photo(s) attached", style = MaterialTheme.typography.labelSmall, color = colors.primary, modifier = Modifier.weight(1f))
                            TextButton(onClick = { attachedPhotoIds = emptyList() }) { Text("Clear") }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = colors.surfaceVariant.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp),
                    ) {
                        IconButton(
                            enabled = !uploadingPhoto && attachedPhotoIds.size < 4,
                            onClick = {
                                val ok = runCatching {
                                    photoVisualPicker.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                }.isSuccess
                                if (!ok) {
                                    runCatching { photoPicker.launch("image/*") }.onFailure {
                                        error = "No photo picker available on this device."
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Filled.AttachFile, "Attach photo", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it; error = null },
                        placeholder = { Text("Write a message…", style = MaterialTheme.typography.bodyMedium) },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant,
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                    Surface(
                        color = if (!sending && !uploadingPhoto && (inputText.isNotBlank() || attachedPhotoIds.isNotEmpty())) colors.primary else colors.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            enabled = !sending && !uploadingPhoto && (inputText.isNotBlank() || attachedPhotoIds.isNotEmpty()),
                            onClick = {
                                val text = inputText.trim()
                                val photos = attachedPhotoIds
                                scope.launch {
                                    sending = true
                                    when (val res = onSendMessage(isPlantRequest, threadId, text, photos)) {
                                        is ApiResult.Success -> {
                                            messages = messages + res.data
                                            inputText = ""
                                            attachedPhotoIds = emptyList()
                                        }
                                        is ApiResult.Error -> error = res.message
                                    }
                                    sending = false
                                }
                            },
                        ) {
                            if (sending) CircularProgressIndicator(Modifier.size(18.dp), color = colors.onPrimary, strokeWidth = 2.dp)
                            else Icon(
                                Icons.AutoMirrored.Filled.Send,
                                "Send",
                                tint = if (inputText.isNotBlank() || attachedPhotoIds.isNotEmpty()) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
