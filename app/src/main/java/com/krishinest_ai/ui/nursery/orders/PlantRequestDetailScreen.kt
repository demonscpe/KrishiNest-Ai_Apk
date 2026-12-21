package com.krishinest_ai.ui.nursery.orders

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.theme.AccentGreen
import kotlinx.coroutines.launch

@Composable
fun PlantRequestDetailScreen(
    request: PlantRequestItem,
    isOnline: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
    onCreateBatchForRequest: () -> Unit,
    onUpdateRequest: (status: String?, message: String, photos: List<String>, onErr: (String) -> Unit, onDone: () -> Unit) -> Unit,
    onUploadPhoto: suspend (String, String, ByteArray) -> ApiResult<String>,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var actionError by remember { mutableStateOf<String?>(null) }
    var showAddUpdate by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var updatePhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var uploading by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploading = true
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val name = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else "update.jpg"
                }
            }.getOrNull() ?: "update.jpg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null && bytes.isNotEmpty()) {
                when (val res = onUploadPhoto(name, mime, bytes)) {
                    is ApiResult.Success -> updatePhotos = (updatePhotos + res.data).distinct().take(5)
                    is ApiResult.Error -> actionError = res.message
                }
            }
            uploading = false
        }
    }

    val steps = listOf("requested", "confirmed", "growing", "ready", "delivered")
    val activeIdx = steps.indexOf(request.status).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text(request.crop, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                IconButton(onClick = onOpenChat) { Icon(Icons.Filled.Chat, "Open chat") }
            }
        }

        actionError?.let {
            Surface(color = colors.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${request.crop}${if (request.variety.isNotBlank()) " · ${request.variety}" else ""}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("${request.farmerName} · ${request.quantity} plants · Needed within ${request.neededWithinDays} days", style = MaterialTheme.typography.bodySmall)
                        if (request.notes.isNotBlank()) Text("Farmer note: \"${request.notes}\"", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (request.status !in setOf("rejected", "cancelled")) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Growth tracker", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            steps.forEachIndexed { idx, s ->
                                val done = idx <= activeIdx
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = if (done) AccentGreen else colors.outline, modifier = Modifier.size(18.dp))
                                    Text(s.replaceFirstChar(Char::uppercase), fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(onClick = onCreateBatchForRequest, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("+ Create growing batch for this request")
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Progress updates (${request.updates.size}/100)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (request.status !in setOf("delivered", "rejected", "cancelled")) {
                        TextButton(onClick = { noteText = ""; updatePhotos = emptyList(); showAddUpdate = true }) { Text("+ Add update") }
                    }
                }
            }

            if (request.updates.isEmpty()) {
                item {
                    Text("No progress updates posted yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            } else {
                items(request.updates.reversed()) { u ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(u.status.replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                Text(u.createdAt.take(10), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            if (u.message.isNotBlank()) Text(u.message, style = MaterialTheme.typography.bodySmall)
                            if (u.photoFileIds.isNotEmpty()) Text("${u.photoFileIds.size} photo attached", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                        }
                    }
                }
            }
        }

        if (request.status in setOf("requested", "confirmed", "growing", "ready")) {
            Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (request.status) {
                        "requested" -> {
                            OutlinedButton(onClick = { noteText = ""; showRejectDialog = true }, enabled = isOnline && !busy, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Reject", color = colors.error)
                            }
                            Button(onClick = { onUpdateRequest("confirmed", "Request accepted.", emptyList(), { actionError = it }, {}) }, enabled = isOnline && !busy, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Accept request", fontWeight = FontWeight.Bold)
                            }
                        }
                        "confirmed" -> Button(
                            onClick = { onUpdateRequest("growing", "Started growing seedlings.", emptyList(), { actionError = it }, {}) },
                            enabled = isOnline && !busy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text("Start growing", fontWeight = FontWeight.Bold) }
                        "growing" -> {
                            OutlinedButton(onClick = { noteText = ""; updatePhotos = emptyList(); showAddUpdate = true }, enabled = isOnline && !busy, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("+ Add update")
                            }
                            Button(onClick = { onUpdateRequest("ready", "Seedlings are ready.", emptyList(), { actionError = it }, {}) }, enabled = isOnline && !busy, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("Mark ready", fontWeight = FontWeight.Bold)
                            }
                        }
                        "ready" -> Button(
                            onClick = { onUpdateRequest("delivered", "Seedlings delivered.", emptyList(), { actionError = it }, {}) },
                            enabled = isOnline && !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text("Mark delivered", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showAddUpdate) {
        AlertDialog(
            onDismissRequest = { showAddUpdate = false },
            title = { Text("Add progress update") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = noteText, onValueChange = { noteText = it }, label = "Update message for farmer", singleLine = false)
                    OutlinedButton(onClick = { runCatching { photoPicker.launch("image/*") } }, enabled = !uploading) {
                        Icon(Icons.Filled.AddAPhoto, null, Modifier.size(16.dp))
                        Text(if (uploading) " Uploading…" else " Attach photo (${updatePhotos.size}/5)")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showAddUpdate = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy && !uploading && (noteText.isNotBlank() || updatePhotos.isNotEmpty()),
                    onClick = {
                        onUpdateRequest(null, noteText.trim(), updatePhotos, { actionError = it }) {
                            showAddUpdate = false
                        }
                    },
                ) { Text("Post update", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject plant request?") },
            text = { AppTextField(value = noteText, onValueChange = { noteText = it }, label = "Reason (required)") },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = noteText.isNotBlank() && !busy,
                    onClick = {
                        showRejectDialog = false
                        onUpdateRequest("rejected", noteText.trim(), emptyList(), { actionError = it }, {})
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Reject", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
