package com.krishinest_ai.ui.nursery.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.fragment.app.FragmentActivity
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.security.DeviceSecurityGuard
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.nursery.qr.PrintAndShareHelper
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.theme.ErrorLight
import kotlinx.coroutines.launch

/**
 * Play Store Compliance, Permission Rationale, Data Safety Export & Account Deletion Sheet
 * (Sections 1.6, 7.4, 7.7, 7.8, 8.10).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountPrivacyAndDeleteSheet(
    isOnline: Boolean,
    onExportData: suspend () -> ApiResult<String>,
    onDeleteAccount: suspend () -> ApiResult<String>,
    onAccountDeletedSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val rootSignal = remember { DeviceSecurityGuard.detectRootOrTamperSignal() }

    var exporting by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.PrivacyTip, null, tint = colors.primary)
                Text("Privacy, Permissions & Account Data", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }

            rootSignal?.let { warning ->
                Surface(
                    color = ErrorLight.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ErrorLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(warning, style = MaterialTheme.typography.bodySmall, color = ErrorLight, modifier = Modifier.padding(12.dp))
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Security, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text("Why KrishiNest AI Requests Permissions", fontWeight = FontWeight.Bold)
                    }
                    Text("• Camera: Scan tray/passport QR codes and capture seedling or verification photos.", style = MaterialTheme.typography.bodySmall)
                    Text("• Location (GPS): Walk farm field boundaries and show local Open-Meteo rain/heat forecasts.", style = MaterialTheme.typography.bodySmall)
                    Text("• Notifications: Instant alerts for new farmer orders, messages, and low seed stock.", style = MaterialTheme.typography.bodySmall)
                    Text("• Microphone: Optional voice input in English, Telugu, Hindi, Tamil, and Kannada.", style = MaterialTheme.typography.bodySmall)
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Data Safety & Encryption", fontWeight = FontWeight.Bold)
                    Text(
                        text = "Authentication tokens are encrypted at rest with Android Keystore AES-256-GCM. Release traffic uses HTTPS exclusively. You can export your complete data archive or permanently delete your account at any time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                enabled = isOnline && !exporting,
                onClick = {
                    scope.launch {
                        exporting = true; errorMessage = null
                        when (val res = onExportData()) {
                            is ApiResult.Success -> {
                                PrintAndShareHelper.shareBytes(
                                    context,
                                    "krishinest-account-export.json",
                                    "application/json",
                                    res.data.toByteArray(Charsets.UTF_8),
                                    "Export My KrishiNest Data",
                                )
                                statusMessage = "Account export generated."
                            }
                            is ApiResult.Error -> errorMessage = res.message
                        }
                        exporting = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                Text(if (exporting) "  Preparing JSON Archive…" else "  Download My Account Data (JSON)")
            }

            HorizontalDivider()

            OutlinedButton(
                enabled = isOnline,
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorLight),
                border = BorderStroke(1.dp, ErrorLight),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.DeleteForever, null, Modifier.size(18.dp))
                Text("  Delete My Account Permanently", fontWeight = FontWeight.Bold)
            }

            statusMessage?.let { Text(it, color = colors.primary, style = MaterialTheme.typography.bodySmall) }
            errorMessage?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm) {
        var confirmWord by remember { mutableStateOf("") }
        var deleting by remember { mutableStateOf(false) }
        var delErr by remember { mutableStateOf<String?>(null) }

        fun executeDeletion() {
            scope.launch {
                deleting = true; delErr = null
                when (val res = onDeleteAccount()) {
                    is ApiResult.Success -> {
                        showDeleteConfirm = false
                        onDismiss()
                        onAccountDeletedSignOut()
                    }
                    is ApiResult.Error -> delErr = res.message
                }
                deleting = false
            }
        }

        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?", color = ErrorLight, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This permanently deletes your KrishiNest AI login, unpublishes active marketplace listings, and removes your personal profile data. Type DELETE to confirm:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    AppTextField(value = confirmWord, onValueChange = { confirmWord = it }, label = "Type DELETE")
                    delErr?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = {
                TextButton(enabled = !deleting, onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting && confirmWord.trim() == "DELETE",
                    onClick = {
                        // Biometric step-up before destructive account deletion when available (Section 7.4)
                        val act = context as? FragmentActivity
                        if (act != null && BiometricHelper.canAuthenticate(act)) {
                            BiometricHelper.authenticate(
                                activity = act,
                                title = "Confirm Account Deletion",
                                subtitle = "Verify your identity to permanently delete this account",
                                negativeButtonText = "Cancel",
                                onSuccess = { executeDeletion() },
                                onError = { msg -> delErr = msg },
                            )
                        } else {
                            executeDeletion()
                        }
                    },
                ) {
                    Text(if (deleting) "Deleting…" else "Delete Forever", color = ErrorLight, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
