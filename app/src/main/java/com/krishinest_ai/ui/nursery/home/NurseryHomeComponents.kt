package com.krishinest_ai.ui.nursery.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import com.krishinest_ai.R
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.AttentionItem
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MessagePreview
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.data.ReadySoonItem
import com.krishinest_ai.data.WeatherSummary
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

/** Fixed Top Bar: Left = Nursery name + green Verified tick | Right = Offline chip + Sync dot + Bell badge */
@Composable
internal fun NurseryHomeTopBar(
    nurseryName: String,
    verified: Boolean,
    isOnline: Boolean,
    unreadAlerts: Int,
    onOpenAlerts: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.background,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .heightIn(min = 56.dp)
                    .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Text(
                        text = nurseryName.ifBlank { "My Nursery" },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified",
                            tint = AccentGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!isOnline) {
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = "Offline",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Sync dot: green online / grey offline
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(
                                color = if (isOnline) AccentGreen else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                shape = CircleShape,
                            ),
                    )

                    // Bell button with unclipped unread badge
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenAlerts),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications",
                            tint = colors.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                        if (unreadAlerts > 0) {
                            Surface(
                                color = colors.error,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-5).dp, y = 7.dp)
                                    .widthIn(min = 18.dp)
                                    .height(18.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (unreadAlerts > 99) "99+" else unreadAlerts.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onError,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))
        }
    }
}

/** [1] GREETING: "Good morning, <owner name>" + today's date subtitle */
@Composable
internal fun GreetingBlock(ownerName: String) {
    val colors = MaterialTheme.colorScheme
    val hour = LocalTime.now().hour
    val salutation = when {
        hour < 12 -> stringResource(R.string.greeting_morning)
        hour < 17 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }
    val displayName = ownerName.trim().substringBefore(' ').ifBlank { "there" }
    val dateLabel = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", IndianLocale))

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "$salutation, $displayName",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.onBackground,
        )
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

/** [2] VERIFICATION BANNER (yellow card, only if NOT verified) */
@Composable
internal fun VerificationBanner(
    status: String,
    onOpenProfile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isPending = status == "pending"
    val message = if (isPending) {
        stringResource(R.string.verify_pending_title)
    } else {
        stringResource(R.string.verify_upload_prompt)
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Sun.copy(alpha = 0.22f)),
        border = BorderStroke(1.dp, Sun.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFF9A6700),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                )
            }
            OutlinedButton(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.open_profile), color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** [3] WEATHER STRIP (hidden if nursery has no location) */
@Composable
internal fun WeatherStrip(
    weather: WeatherSummary,
    onClick: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val isRainy = weather.rainChancePercent >= 40
    val rainLine = buildString {
        append("Rain ${weather.rainChancePercent}%")
        if (weather.rainTimeLabel.isNotBlank()) {
            append(" ${weather.rainTimeLabel}")
        }
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isRainy) Icons.Filled.Umbrella else Icons.Filled.WbSunny,
                contentDescription = null,
                tint = if (isRainy) colors.primary else Sun,
                modifier = Modifier.size(28.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${weather.tempC}°C  |  $rainLine",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPrimaryContainer,
                )
                Text(
                    text = weather.tip,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
        }
    }
}

/** [4] KPI CARDS (2 x 2 grid, each card tappable, mint #E8F5EE in light mode) */
@Composable
internal fun HomeKpiGrid(
    plantsInStock: Int,
    newOrders: Int,
    activeBatches: Int,
    lowStockSeeds: Int,
    onPlantsClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onBatchesClick: () -> Unit,
    onLowStockClick: () -> Unit,
) {
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                label = stringResource(R.string.kpi_plants_in_stock),
                value = nf.format(plantsInStock),
                icon = Icons.Filled.Eco,
                iconTint = EmeraldPrimary,
                onClick = onPlantsClick,
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = stringResource(R.string.kpi_new_orders),
                value = nf.format(newOrders),
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                iconTint = if (newOrders > 0) Sun else EmeraldPrimary,
                onClick = onOrdersClick,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                label = stringResource(R.string.kpi_active_batches),
                value = nf.format(activeBatches),
                icon = Icons.Filled.Grass,
                iconTint = EmeraldPrimary,
                onClick = onBatchesClick,
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                label = stringResource(R.string.kpi_low_stock_seeds),
                value = nf.format(lowStockSeeds),
                icon = Icons.Filled.Inventory2,
                iconTint = if (lowStockSeeds > 0) MaterialTheme.colorScheme.error else AccentGreen,
                onClick = onLowStockClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onPrimaryContainer,
            )
        }
    }
}

/** [5] QUICK ACTIONS (horizontal row of round buttons) */
@Composable
internal fun HomeQuickActions(
    onAddBatch: () -> Unit,
    onAddSeed: () -> Unit,
    onScanQr: () -> Unit,
    onAiQuality: () -> Unit,
    onAssistant: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.quick_actions),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RoundQuickAction(stringResource(R.string.qa_add_batch), Icons.Filled.Add, onAddBatch)
            RoundQuickAction(stringResource(R.string.qa_add_seed), Icons.Filled.Inventory2, onAddSeed)
            RoundQuickAction(stringResource(R.string.qa_scan_qr), Icons.Filled.QrCodeScanner, onScanQr)
            RoundQuickAction(stringResource(R.string.qa_ai_quality), Icons.Filled.AutoAwesome, onAiQuality)
            RoundQuickAction(stringResource(R.string.qa_assistant), Icons.Filled.Mic, onAssistant)
        }
    }
}

@Composable
private fun RoundQuickAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Surface(
            color = colors.primaryContainer,
            shape = CircleShape,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** [6] NEEDS ATTENTION (only shown if items exist) */
@Composable
internal fun NeedsAttentionCard(
    items: List<AttentionItem>,
    onItemClick: (AttentionItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.needs_attention),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onItemClick(item) }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(8.dp).background(colors.error, CircleShape))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(color = colors.outlineVariant)
                }
            }
        }
    }
}

/** [7] TODAY'S ORDER CARD (Accept/Decline + Packed/Dispatched/Ready/Handover, buttons >= 48dp) */
@Composable
internal fun TodayOrderCard(
    order: MarketplaceOrder,
    isOnline: Boolean,
    isUpdating: Boolean = false,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onAdvanceTracking: (stage: String) -> Unit = {},
    onMarkReady: () -> Unit = {},
    onCompleteHandover: () -> Unit = {},
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    val unitLabel = "${order.unit}${if (order.quantity != 1) "s" else ""}"
    val st = order.status.trim().lowercase()
    val stage = com.krishinest_ai.ui.nursery.orders.effectiveOrderStage(order)
    val stageTint = when (stage) {
        "requested" -> Sun
        "confirmed" -> Color(0xFF0284C7)
        "packed" -> Color(0xFF4F46E5)
        "dispatched" -> Color(0xFF7C3AED)
        "ready", "delivered" -> AccentGreen
        else -> colors.error
    }
    val paymentLabel = when (order.paymentOption.trim().lowercase()) {
        "online", "upi", "prepaid" -> "Online"
        else -> "Pay at nursery"
    }
    val statusLabel = stage.replaceFirstChar(Char::uppercase)
    val cropText = order.crop.ifBlank { "Order" }
    var confirmDecline by remember { mutableStateOf(false) }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = order.requestCode,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                )
                Surface(color = stageTint.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = stageTint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = "$cropText - ${nf.format(order.quantity)} $unitLabel - ₹${nf.format(order.totalAmount.toInt())}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )
            Text(
                text = "${order.farmerName} · Payment: $paymentLabel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            when (st) {
                "requested" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onAccept,
                            enabled = isOnline && !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            if (isUpdating) {
                                CircularProgressIndicator(
                                    color = colors.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(stringResource(R.string.btn_accept), fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = { confirmDecline = true },
                            enabled = isOnline && !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isOnline && !isUpdating) colors.outline else colors.outlineVariant),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_decline),
                                color = if (isOnline && !isUpdating) colors.error else colors.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                "confirmed" -> {
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (stage !in setOf("packed", "dispatched")) {
                            OutlinedButton(
                                onClick = { onAdvanceTracking("packed") },
                                enabled = isOnline && !isUpdating,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text(if (isUpdating) "Saving…" else "Mark packed", fontWeight = FontWeight.SemiBold)
                            }
                        } else if (stage == "packed") {
                            OutlinedButton(
                                onClick = { onAdvanceTracking("dispatched") },
                                enabled = isOnline && !isUpdating,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            ) {
                                Text(if (isUpdating) "Saving…" else "Dispatched", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = onMarkReady,
                            enabled = isOnline && !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        ) {
                            if (isUpdating) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                            else Text("Mark ready", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                "ready" -> {
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onCompleteHandover,
                        enabled = isOnline && !isUpdating,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    ) {
                        if (isUpdating) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                        else Text("Complete handover / Delivered", fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (!isOnline && st in setOf("requested", "confirmed", "ready")) {
                Text(
                    text = stringResource(R.string.connect_to_act),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmDecline) {
        AlertDialog(
            onDismissRequest = { confirmDecline = false },
            title = { Text("Decline order ${order.requestCode}?") },
            text = { Text("Decline ${nf.format(order.quantity)} $unitLabel of $cropText from ${order.farmerName}?") },
            dismissButton = {
                TextButton(onClick = { confirmDecline = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDecline = false
                        onDecline()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text(stringResource(R.string.btn_decline), fontWeight = FontWeight.Bold) }
            },
        )
    }
}

/** [8] GROWING SPACES ROW */
@Composable
internal fun GrowingSpaceRow(
    shed: NurseryShed,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fraction = (shed.occupied.toFloat() / shed.capacity.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val percent = (fraction * 100).toInt()

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = shed.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .width(120.dp)
                    .height(9.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = if (percent >= 90) Sun else colors.primary,
                trackColor = colors.primaryContainer,
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
                modifier = Modifier.width(38.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}

/** [9] READY SOON ROW */
@Composable
internal fun ReadySoonRow(
    item: ReadySoonItem,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val daysText = when (item.daysLeft) {
        0 -> "today"
        1 -> "in 1 day"
        else -> "in ${item.daysLeft} days"
    }
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Text(
                text = "${item.crop} - ${item.label}",
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = daysText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary,
            )
        }
    }
}

/** [10] MESSAGE ROW */
@Composable
internal fun MessageRow(
    msg: MessagePreview,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.ChatBubbleOutline,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = msg.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = colors.primaryContainer,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = "${msg.unreadCount} new",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/** Reusable section title + optional "See all" action */
@Composable
internal fun HomeSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

/** Friendly empty state card with optional 48dp CTA button */
@Composable
internal fun HomeEmptyCard(
    message: String,
    ctaLabel: String? = null,
    onCta: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (ctaLabel != null && onCta != null) {
                PrimaryButton(text = ctaLabel, onClick = onCta)
            }
        }
    }
}

/** Small inline Retry row for a specific block that failed */
@Composable
internal fun BlockRetryRow(
    message: String,
    onRetry: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.errorContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onErrorContainer,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 40.dp)) {
                Text("Retry", color = colors.error, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Grey skeleton boxes matching the exact layout positions */
@Composable
internal fun HomeSkeletonLayout() {
    val transition = rememberInfiniteTransition(label = "nurseryHomeSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    val boxColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Greeting
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.width(210.dp).height(26.dp).clip(RoundedCornerShape(8.dp)).background(boxColor))
            Box(Modifier.width(130.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(boxColor))
        }
        // Weather strip
        Box(Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
        // 2x2 KPIs
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
                Box(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
                Box(Modifier.weight(1f).height(94.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
            }
        }
        // Quick actions round buttons
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(5) {
                Box(Modifier.size(54.dp).clip(CircleShape).background(boxColor))
            }
        }
        // Orders skeleton
        Box(Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
        // Spaces skeleton
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(boxColor))
    }
}

internal fun formatOfflineLastSynced(lastSyncedAtMillis: Long?): String {
    if (lastSyncedAtMillis == null) return "Last synced: not yet"
    val mins = ((System.currentTimeMillis() - lastSyncedAtMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        mins < 1 -> "Last synced just now"
        mins == 1L -> "Last synced 1 min ago"
        mins < 60 -> "Last synced $mins min ago"
        else -> "Last synced ${mins / 60} hr ago"
    }
}
