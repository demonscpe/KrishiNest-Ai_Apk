package com.krishinest_ai.ui.farmer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import com.krishinest_ai.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.backend.FarmerBackendService.PassportTrustResult
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.LanguagePickerButton
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import kotlinx.coroutines.launch

@Composable
fun FarmerProfileTab(
    state: FarmerUiState,
    currentLanguage: String,
    isDark: Boolean,
    biometricEnabled: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onOpenPassportVerify: () -> Unit,
    onOpenPlantScan: () -> Unit,
    onOpenSchemes: () -> Unit,
    onOpenPrivacyAccount: () -> Unit = {},
    onChangeEmail: suspend (String, String) -> ApiResult<String>,
    onChangePassword: suspend (String, String) -> ApiResult<String>,
    onSendReset: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticate(context) }

    var showChangeEmail by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var infoMsg by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.farmer_profile_title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(color = EmeraldPrimary, shape = CircleShape, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Agriculture, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(state.farmerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            if (state.email.isNotBlank()) Text(state.email, style = MaterialTheme.typography.bodySmall)
                            if (state.phone.isNotBlank()) Text(state.phone, style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.verified_farmer_account), style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column {
                        FarmerActionRow(Icons.Filled.QrCodeScanner, "Verify Plant Passport QR", onOpenPassportVerify)
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.CameraAlt, "AI Plant Health Scan", onOpenPlantScan)
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.AccountBalance, "Agriculture & Horticulture Schemes", onOpenSchemes)
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Language, null, tint = colors.primary)
                            Text("Language", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            LanguagePickerButton(currentLanguage = currentLanguage, onSelectLanguage = onSelectLanguage)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Fingerprint, null, tint = colors.primary)
                            Text("App Lock", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Switch(checked = biometricEnabled, enabled = biometricAvailable, onCheckedChange = onToggleBiometric)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.Email, "Change email") { showChangeEmail = true }
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.Lock, "Change password") { showChangePassword = true }
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.PrivacyTip, "Privacy, Data Export & Delete Account", onOpenPrivacyAccount)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorLight.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Text("  Log out", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    infoMsg?.let { (t, m) ->
        AlertDialog(onDismissRequest = { infoMsg = null }, title = { Text(t) }, text = { Text(m) }, confirmButton = {
            TextButton(onClick = { infoMsg = null }) { Text("OK") }
        })
    }

    if (showChangeEmail) {
        var newEmail by remember { mutableStateOf("") }
        var pwd by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showChangeEmail = false },
            title = { Text("Change Email") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = newEmail, onValueChange = { newEmail = it }, label = "New email")
                    AppTextField(value = pwd, onValueChange = { pwd = it }, label = "Current password", isPassword = true)
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { showChangeEmail = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(enabled = !busy && newEmail.isNotBlank() && pwd.isNotBlank(), onClick = {
                    scope.launch {
                        busy = true
                        when (val res = onChangeEmail(pwd, newEmail)) {
                            is ApiResult.Success -> { showChangeEmail = false; infoMsg = "Email update" to res.data }
                            is ApiResult.Error -> err = res.message
                        }
                        busy = false
                    }
                }) { Text(if (busy) "Saving…" else "Update") }
            },
        )
    }

    if (showChangePassword) {
        var curPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showChangePassword = false },
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = curPwd, onValueChange = { curPwd = it }, label = "Current password", isPassword = true)
                    AppTextField(value = newPwd, onValueChange = { newPwd = it }, label = "New password (8+ chars)", isPassword = true)
                    TextButton(enabled = !busy, onClick = { showChangePassword = false; onSendReset(state.email) }) { Text("Or send reset email") }
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { showChangePassword = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(enabled = !busy && curPwd.isNotBlank() && newPwd.length >= 8, onClick = {
                    scope.launch {
                        busy = true
                        when (val res = onChangePassword(curPwd, newPwd)) {
                            is ApiResult.Success -> { showChangePassword = false; infoMsg = "Password updated" to res.data }
                            is ApiResult.Error -> err = res.message
                        }
                        busy = false
                    }
                }) { Text(if (busy) "Saving…" else "Save") }
            },
        )
    }
}

@Composable
private fun FarmerActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Reusable Passport Verification Trust Dialog (Section E):
 * Shows prominent Verified Green Shield + SHA-256 chain status or Revoked alert.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportTrustSheet(
    initialToken: String = "",
    onVerify: suspend (String) -> ApiResult<PassportTrustResult>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tokenInput by remember(initialToken) { mutableStateOf(initialToken) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PassportTrustResult?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialToken) {
        if (initialToken.isNotBlank()) {
            loading = true; err = null
            when (val res = onVerify(initialToken)) {
                is ApiResult.Success -> result = res.data
                is ApiResult.Error -> err = res.message
            }
            loading = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Plant Passport Verification", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            AppTextField(value = tokenInput, onValueChange = { tokenInput = it; err = null }, label = "Enter passport code or URL")
            Button(
                enabled = !loading && tokenInput.isNotBlank(),
                onClick = {
                    scope.launch {
                        loading = true; err = null
                        when (val res = onVerify(tokenInput)) {
                            is ApiResult.Success -> result = res.data
                            is ApiResult.Error -> err = res.message
                        }
                        loading = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text(if (loading) "Verifying chain…" else "Verify Traceability") }

            err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }

            result?.let { r ->
                val ok = r.valid && !r.revoked
                Surface(
                    color = if (ok) AccentGreen.copy(alpha = 0.16f) else ErrorLight.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (ok) AccentGreen else ErrorLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Filled.VerifiedUser else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (ok) AccentGreen else ErrorLight,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = when {
                                    r.revoked -> "REVOKED — Do Not Accept"
                                    ok -> "VERIFIED PLANT PASSPORT"
                                    else -> "VERIFICATION FAILED"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (ok) EmeraldPrimary else ErrorLight,
                            )
                        }
                        Text("${r.crop}${if (r.variety.isNotBlank()) " · ${r.variety}" else ""} (${r.grade})", style = MaterialTheme.typography.titleSmall)
                        Text("Nursery: ${r.nurseryName} · ${r.plantCount} plants · Sown ${r.sowingDate.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Hash chain: ${if (r.chainVerified) "SHA-256 chain intact" else "Unverified"} · ${r.message}", style = MaterialTheme.typography.labelSmall)
                        if (ok && tokenInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    WhatsAppShareHelper.shareText(
                                        context,
                                        WhatsAppShareHelper.buildPassportShareMessage(r.crop, r.variety, tokenInput.substringAfterLast('/')),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Share, null, Modifier.size(16.dp))
                                Text("  Share Verified Passport on WhatsApp")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
