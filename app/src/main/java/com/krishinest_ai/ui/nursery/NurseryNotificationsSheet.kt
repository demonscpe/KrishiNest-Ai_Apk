package com.krishinest_ai.ui.nursery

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.krishinest_ai.data.AlertItem
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AlertFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    ORDERS("Orders"),
    STOCK("Stock"),
    VERIFICATION("Account"),
}

/**
 * Complete Notifications sheet with clean responsive layout:
 * - Non-overflowing header with unread pill & close button
 * - Scrollable filter chips separated from bulk action buttons (no wrapping/squishing)
 * - Color-coded notification cards with safe keys & navigation bar insets
 * - Mark as read, Mark all read, individual dismiss, and Clear all with confirmation
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseryNotificationsSheet(
    alerts: List<AlertItem>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteAlert: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    var selectedFilter by remember { mutableStateOf(AlertFilter.ALL) }
    var confirmClear by remember { mutableStateOf(false) }

    val unreadCount = remember(alerts) { alerts.count { !it.read } }
    val visibleAlerts = remember(alerts, selectedFilter) {
        when (selectedFilter) {
            AlertFilter.ALL -> alerts
            AlertFilter.UNREAD -> alerts.filter { !it.read }
            AlertFilter.ORDERS -> alerts.filter {
                it.type.contains("order", ignoreCase = true) ||
                    it.type.contains("request", ignoreCase = true) ||
                    it.type.contains("chat", ignoreCase = true) ||
                    it.type.contains("message", ignoreCase = true)
            }
            AlertFilter.STOCK -> alerts.filter {
                it.type.contains("seed", ignoreCase = true) ||
                    it.type.contains("stock", ignoreCase = true) ||
                    it.type.contains("batch", ignoreCase = true)
            }
            AlertFilter.VERIFICATION -> alerts.filter {
                it.type.contains("verif", ignoreCase = true) ||
                    it.type.contains("scheme", ignoreCase = true) ||
                    it.type.contains("account", ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = colors.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (unreadCount > 0) {
                        Surface(
                            color = colors.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = "$unreadCount new",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.error,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = colors.onSurfaceVariant,
                    )
                }
            }

            // Scrollable Filter Chips Row (never overflows or wraps awkwardly)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlertFilter.entries.forEach { filter ->
                    val label = when (filter) {
                        AlertFilter.ALL -> "${filter.label} (${alerts.size})"
                        AlertFilter.UNREAD -> "${filter.label} ($unreadCount)"
                        else -> filter.label
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                            )
                        },
                    )
                }
            }

            // Dedicated Bulk Actions Bar (separate from filter chips so text never squishes)
            if (alerts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.heightIn(min = 40.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Mark all read",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else {
                        Text(
                            text = "Showing ${visibleAlerts.size} of ${alerts.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }

                    TextButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.heightIn(min = 40.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Clear all",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))

            if (visibleAlerts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = colors.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(60.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Text(
                        text = when {
                            alerts.isEmpty() -> "All caught up!"
                            selectedFilter == AlertFilter.UNREAD -> "No unread notifications"
                            else -> "No ${selectedFilter.label.lowercase()} alerts"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (alerts.isEmpty()) {
                            "New order alerts, low-stock warnings, and verification updates appear here."
                        } else {
                            "Try switching to All to see your other notifications."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(
                        items = visibleAlerts,
                        key = { idx, alert ->
                            alert.id.ifBlank { "${idx}_${alert.type}_${alert.createdAt}_${alert.title}" }
                        },
                    ) { _, alert ->
                        NotificationCard(
                            alert = alert,
                            onMarkRead = { onMarkRead(alert.id) },
                            onDelete = { onDeleteAlert(alert.id) },
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all notifications?") },
            text = { Text("This will permanently remove all notifications from your list.") },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorLight),
                ) { Text("Clear all", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun NotificationCard(
    alert: AlertItem,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val (icon, accentColor, categoryLabel) = remember(alert.type) {
        when {
            alert.type.contains("order", ignoreCase = true) ->
                Triple(Icons.AutoMirrored.Filled.ReceiptLong, Color(0xFF0284C7), "Order")
            alert.type.contains("request", ignoreCase = true) ->
                Triple(Icons.AutoMirrored.Filled.ReceiptLong, EmeraldPrimary, "Request")
            alert.type.contains("seed", ignoreCase = true) || alert.type.contains("stock", ignoreCase = true) ->
                Triple(Icons.Filled.Inventory2, Color(0xFFB45309), "Stock")
            alert.type.contains("scheme", ignoreCase = true) ->
                Triple(Icons.Filled.AccountBalance, Color(0xFF7C3AED), "Scheme")
            alert.type.contains("verif", ignoreCase = true) ->
                Triple(Icons.Filled.Verified, AccentGreen, "Account")
            else ->
                Triple(Icons.Filled.Notifications, EmeraldPrimary, "Alert")
        }
    }
    val timeLabel = remember(alert.createdAt) { formatAlertTimestamp(alert.createdAt) }

    Surface(
        color = if (alert.read) colors.surface else colors.primaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (alert.read) colors.outlineVariant else accentColor.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !alert.read, onClick = onMarkRead),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!alert.read) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(accentColor, CircleShape),
                        )
                    }
                    Text(
                        text = alert.title.ifBlank { categoryLabel },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (alert.read) FontWeight.Medium else FontWeight.Bold,
                        ),
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (alert.body.isNotBlank()) {
                    Text(
                        text = alert.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = accentColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = categoryLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (timeLabel.isNotBlank()) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    if (!alert.read) {
                        Text(
                            text = "Mark read",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onMarkRead)
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss notification",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

private fun formatAlertTimestamp(iso: String): String {
    if (iso.isBlank()) return ""
    return runCatching {
        val instant = Instant.parse(iso)
        val mins = Duration.between(instant, Instant.now()).toMinutes().coerceAtLeast(0L)
        when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m ago"
            mins < 24 * 60 -> "${mins / 60}h ago"
            else -> instant.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("en-IN")))
        }
    }.getOrDefault(iso.take(10))
}
