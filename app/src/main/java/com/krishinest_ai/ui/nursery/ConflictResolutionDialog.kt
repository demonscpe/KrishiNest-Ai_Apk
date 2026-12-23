package com.krishinest_ai.ui.nursery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.QueuedMutation

/**
 * 409 Optimistic-Concurrency Conflict Resolution Dialog (Section 3.4):
 * Gives the nursery owner explicit control over conflicted offline mutations:
 * - "Keep Mine" (bumps revision & overwrites server with queued local values)
 * - "Use Server" (discards queued local edit & reloads latest server record)
 */
@Composable
fun ConflictResolutionDialog(
    conflicts: List<QueuedMutation>,
    onKeepMine: (QueuedMutation) -> Unit,
    onUseServer: (QueuedMutation) -> Unit,
    onDismiss: () -> Unit,
) {
    if (conflicts.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.SyncProblem, contentDescription = null, tint = colors.error) },
        title = {
            Text(
                text = "Sync Conflict Detected (${conflicts.size})",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "These offline edits were modified on another device while you were offline. Choose which version to keep:",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                conflicts.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = item.kind.replace('_', ' ').replaceFirstChar(Char::uppercase),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = item.targetId.take(10),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            if (item.conflictMessage.isNotBlank()) {
                                Text(item.conflictMessage, style = MaterialTheme.typography.bodySmall, color = colors.error)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onUseServer(item) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Use Server")
                                }
                                Button(
                                    onClick = { onKeepMine(item) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Keep Mine")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        },
    )
}
