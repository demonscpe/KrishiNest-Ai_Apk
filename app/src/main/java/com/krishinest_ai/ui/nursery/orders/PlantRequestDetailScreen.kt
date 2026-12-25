package com.krishinest_ai.ui.nursery.orders

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.krishinest_ai.ui.nursery.tools.ImageDataUriHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    val normalizedStatus = request.status.trim().lowercase()
    var actionError by remember { mutableStateOf<String?>(null) }
    var actionSuccess by remember { mutableStateOf<String?>(null) }
    var showAddUpdate by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var noteText by remember { mutableStateOf("") }
    var updatePhotos by remember { mutableStateOf<List<String>>(emptyList()) }
    var uploading by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            uploading = true
            actionError = null
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val name = runCatching {
                        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (c.moveToFirst() && idx >= 0) c.getString(idx) else "update.jpg"
                        }
                    }.getOrNull() ?: "update.jpg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes != null && bytes.isNotEmpty()) Triple(name, mime, bytes) else null
                }.getOrNull()
            }
            if (loaded != null) {
                when (val res = onUploadPhoto(loaded.first, loaded.second, loaded.third)) {
                    is ApiResult.Success -> updatePhotos = (updatePhotos + res.data).distinct().take(5)
                    is ApiResult.Error -> actionError = res.message
                }
            } else {
                actionError = "Unable to read selected image."
            }
            uploading = false
        }
    }

    val visualPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { handlePickedUri(it) }
    val contentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { handlePickedUri(it) }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { handlePickedUri(it) }

    fun triggerStatusUpdate(targetStatus: String, defaultMessage: String, successLabel: String) {
        actionError = null
        actionSuccess = null
        onUpdateRequest(
            targetStatus,
            defaultMessage,
            emptyList(),
            { err -> actionError = err },
            { actionSuccess = successLabel },
        )
    }

    val steps = listOf("requested", "confirmed", "growing", "ready", "delivered")
    val activeIdx = steps.indexOf(normalizedStatus).coerceAtLeast(0)
    val nextStep = steps.getOrNull(activeIdx + 1)

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Column {
                        Text(request.crop, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Status: ${normalizedStatus.replaceFirstChar(Char::uppercase)}", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    }
                }
                IconButton(onClick = onOpenChat) { Icon(Icons.Filled.Chat, "Open chat") }
            }
        }

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        actionError?.let {
            Surface(color = colors.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(it, color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        actionSuccess?.let {
            Surface(color = AccentGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                    Text(it, color = EmeraldPrimary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                }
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

            if (normalizedStatus !in setOf("rejected", "cancelled")) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Growth tracker", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                            steps.forEachIndexed { idx, s ->
                                val done = idx <= activeIdx
                                val isNext = s == nextStep && isOnline && !busy
                                val actionMessage = when (s) {
                                    "confirmed" -> "Request accepted."
                                    "growing" -> "Started growing seedlings."
                                    "ready" -> "Seedlings are ready."
                                    else -> "Seedlings delivered."
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isNext) {
                                                Modifier.clickable {
                                                    triggerStatusUpdate(
                                                        s,
                                                        actionMessage,
                                                        "Updated status to ${s.replaceFirstChar(Char::uppercase)}!",
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) AccentGreen else colors.outline,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Text(
                                        text = s.replaceFirstChar(Char::uppercase),
                                        fontWeight = if (done || isNext) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isNext) {
                                        Surface(color = EmeraldPrimary.copy(alpha = 0.14f), shape = RoundedCornerShape(99.dp)) {
                                            Text(
                                                text = "Tap to mark ${s.replaceFirstChar(Char::uppercase)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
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
                    if (normalizedStatus !in setOf("delivered", "rejected", "cancelled")) {
                        TextButton(onClick = { noteText = ""; updatePhotos = emptyList(); actionError = null; showAddUpdate = true }) { Text("+ Add update") }
                    }
                }
            }

            if (request.updates.isEmpty()) {
                item {
                    Text("No progress updates posted yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            } else {
                items(request.updates.reversed()) { u ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant), modifier = Modifier.fillMaxWidth()) {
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

        if (normalizedStatus in setOf("requested", "confirmed", "growing", "ready")) {
            Surface(color = colors.surface, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (normalizedStatus) {
                        "requested" -> {
                            OutlinedButton(
                                onClick = { noteText = ""; actionError = null; showRejectDialog = true },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("Reject", color = colors.error)
                            }
                            Button(
                                onClick = { triggerStatusUpdate("confirmed", "Request accepted.", "Request accepted!") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Updating…", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Accept request", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        "confirmed" -> Button(
                            onClick = { triggerStatusUpdate("growing", "Started growing seedlings.", "Status updated to Growing!") },
                            enabled = isOnline && !busy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Updating…", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Start growing", fontWeight = FontWeight.Bold)
                            }
                        }
                        "growing" -> {
                            OutlinedButton(
                                onClick = { noteText = ""; updatePhotos = emptyList(); actionError = null; showAddUpdate = true },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("+ Add update")
                            }
                            Button(
                                onClick = { triggerStatusUpdate("ready", "Seedlings are ready.", "Status updated to Ready!") },
                                enabled = isOnline && !busy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Updating…", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Mark ready", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        "ready" -> Button(
                            onClick = { triggerStatusUpdate("delivered", "Seedlings delivered.", "Status updated to Delivered!") },
                            enabled = isOnline && !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Updating…", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Mark delivered", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddUpdate) {
        AlertDialog(
            onDismissRequest = { if (!busy && !uploading) showAddUpdate = false },
            title = { Text("Add progress update") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = noteText, onValueChange = { noteText = it }, label = "Update message for farmer", singleLine = false)
                    OutlinedButton(
                        onClick = {
                            val err = ImageDataUriHelper.launchResilientImagePicker(
                                visualMediaLauncher = visualPicker,
                                getContentLauncher = contentPicker,
                                openDocumentLauncher = docPicker,
                            )
                            if (err != null) actionError = err
                        },
                        enabled = !uploading,
                    ) {
                        Icon(Icons.Filled.AddAPhoto, null, Modifier.size(16.dp))
                        Text(if (uploading) " Uploading…" else " Attach photo (${updatePhotos.size}/5)")
                    }
                }
            },
            dismissButton = { TextButton(enabled = !busy && !uploading, onClick = { showAddUpdate = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = !busy && !uploading && (noteText.isNotBlank() || updatePhotos.isNotEmpty()),
                    onClick = {
                        actionError = null
                        actionSuccess = null
                        onUpdateRequest(null, noteText.trim(), updatePhotos, { actionError = it }) {
                            actionSuccess = "Progress update posted!"
                            showAddUpdate = false
                        }
                    },
                ) { Text("Post update", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { if (!busy) showRejectDialog = false },
            title = { Text("Reject plant request?") },
            text = { AppTextField(value = noteText, onValueChange = { noteText = it }, label = "Reason (required)") },
            dismissButton = { TextButton(enabled = !busy, onClick = { showRejectDialog = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(
                    enabled = noteText.isNotBlank() && !busy,
                    onClick = {
                        showRejectDialog = false
                        triggerStatusUpdate("rejected", noteText.trim(), "Request rejected.")
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Reject", fontWeight = FontWeight.Bold) }
            },
        )
    }
}
