package com.krishinest_ai.ui.farmer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.backend.FarmerBackendService.PassportTrustResult
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.LanguagePickerButton
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.ErrorLight
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FarmerDocTemplate(
    val key: String,
    @StringRes val shortLabelRes: Int,
    @StringRes val fullLabelRes: Int,
    @StringRes val hintRes: Int,
)

private val FARMER_DOC_TEMPLATES = listOf(
    FarmerDocTemplate("patta", R.string.farmer_doc_patta_short, R.string.farmer_doc_patta_full, R.string.farmer_doc_patta_hint),
    FarmerDocTemplate("ror_1b", R.string.farmer_doc_1b_short, R.string.farmer_doc_1b_full, R.string.farmer_doc_1b_hint),
    FarmerDocTemplate("adangal_1a", R.string.farmer_doc_1a_short, R.string.farmer_doc_1a_full, R.string.farmer_doc_1a_hint),
    FarmerDocTemplate("aadhaar", R.string.farmer_doc_aadhaar_short, R.string.farmer_doc_aadhaar_full, R.string.farmer_doc_aadhaar_hint),
    FarmerDocTemplate("bank_passbook", R.string.farmer_doc_bank_short, R.string.farmer_doc_bank_full, R.string.farmer_doc_bank_hint),
)

private data class FarmerSchemeRule(
    val id: String,
    val name: String,
    val benefit: String,
    val requiredDocKeys: List<String>,
    val portalUrl: String,
)

private val FARMER_SCHEME_RULES = listOf(
    FarmerSchemeRule("pm_kisan", "PM-KISAN", "₹6,000 / year direct benefit", listOf("ror_1b", "aadhaar", "bank_passbook"), "https://pmkisan.gov.in/"),
    FarmerSchemeRule("pmfby", "PMFBY Crop Insurance", "Low-premium crop loss cover", listOf("adangal_1a", "aadhaar", "bank_passbook"), "https://pmfby.gov.in/"),
    FarmerSchemeRule("kcc", "Kisan Credit Card (KCC)", "Short-term credit @ low interest", listOf("patta", "adangal_1a", "aadhaar", "bank_passbook"), "https://www.myscheme.gov.in/"),
    FarmerSchemeRule("rythu_dbt", "State Farmer DBT (Rythu)", "Seasonal input assistance", listOf("ror_1b", "aadhaar", "bank_passbook"), "https://www.myscheme.gov.in/"),
    FarmerSchemeRule("pmksy", "PMKSY Micro-Irrigation", "Up to 55–90% drip/sprinkler subsidy", listOf("patta", "ror_1b", "bank_passbook"), "https://pmksy.gov.in/"),
    FarmerSchemeRule("pm_kusum", "PM-KUSUM Solar Pump", "Solar pump installation subsidy", listOf("patta", "aadhaar", "bank_passbook"), "https://pmkusum.mnre.gov.in/"),
    FarmerSchemeRule("soil_health", "Soil Health Card Scheme", "Free lab soil testing & advisory", listOf("aadhaar", "adangal_1a"), "https://soilhealth.dac.gov.in/"),
    FarmerSchemeRule("smam", "SMAM Farm Machinery Subsidy", "40%–50% subsidy on tractors & tools", listOf("patta", "aadhaar", "bank_passbook"), "https://agrimachinery.nic.in/"),
)

@Composable
fun FarmerProfileTab(
    state: FarmerUiState,
    currentLanguage: String,
    isDark: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onUploadDocument: (docType: String, label: String, fileName: String, mimeType: String, bytes: ByteArray) -> Unit = { _, _, _, _, _ -> },
    onRemoveDocument: (docId: String) -> Unit = {},
    onClearDocumentError: () -> Unit = {},
    onGetDocumentUrl: suspend (fileId: String) -> ApiResult<NurseryBackendService.FileDownloadInfo> = { ApiResult.Error("Unavailable") },
    onUpdateProfile: (displayName: String, phone: String, onError: (String) -> Unit, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onUploadProfilePhoto: (fileName: String, mimeType: String, bytes: ByteArray) -> Unit = { _, _, _ -> },
    onSendEmailVerification: () -> Unit = {},
    onRefreshEmailVerification: () -> Unit = {},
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

    var selectedDocKey by remember { mutableStateOf("patta") }
    var customDocLabel by remember { mutableStateOf("") }
    var confirmRemoveDoc by remember { mutableStateOf<FarmerDocumentItem?>(null) }
    var openingFileId by remember { mutableStateOf<String?>(null) }
    var pickerNotice by remember { mutableStateOf<String?>(null) }

    var showEditProfile by remember { mutableStateOf(false) }
    var showChangeEmail by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var infoMsg by remember { mutableStateOf<Pair<String, String>?>(null) }
    var profileBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(state.photoUrl) {
        if (state.photoUrl.isBlank()) {
            profileBitmap = null
        } else {
            profileBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = java.net.URL(state.photoUrl).openConnection()
                    conn.connectTimeout = 8000
                    conn.readTimeout = 12000
                    conn.getInputStream().use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }

    fun handlePickedPhotoUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = context.contentResolver
                    val rawBytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    if (rawBytes.isEmpty()) return@runCatching null
                    val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@runCatching null
                    val maxSide = maxOf(decoded.width, decoded.height)
                    val scaled = if (maxSide > 1024) {
                        val ratio = 1024f / maxSide
                        Bitmap.createScaledBitmap(
                            decoded,
                            (decoded.width * ratio).toInt().coerceAtLeast(1),
                            (decoded.height * ratio).toInt().coerceAtLeast(1),
                            true,
                        )
                    } else decoded
                    val out = java.io.ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    if (scaled !== decoded) decoded.recycle()
                    Triple("farmer_avatar.jpg", "image/jpeg", out.toByteArray())
                }.getOrNull()
            }
            if (loaded == null || loaded.third.isEmpty()) {
                pickerNotice = context.getString(R.string.farmer_err_load_photo)
                return@launch
            }
            onUploadProfilePhoto(loaded.first, loaded.second, loaded.third)
        }
    }

    val photoVisualLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        handlePickedPhotoUri(uri)
    }
    val photoFallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handlePickedPhotoUri(uri)
    }

    fun launchPhotoPicker() {
        val ok = runCatching {
            photoVisualLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.isSuccess
        if (!ok) {
            val fallback = runCatching { photoFallbackLauncher.launch("image/*") }.isSuccess
            if (!fallback) pickerNotice = context.getString(R.string.farmer_err_no_photo_picker)
        }
    }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = context.contentResolver
                    val rawMime = cr.getType(uri)
                    val fileName = runCatching {
                        cr.query(uri, null, null, null, null)?.use { c ->
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                        }
                    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "farmer_doc.pdf"
                    val mime = when {
                        !rawMime.isNullOrBlank() && rawMime != "application/octet-stream" -> rawMime.substringBefore(';')
                        fileName.endsWith(".pdf", true) -> "application/pdf"
                        fileName.endsWith(".png", true) -> "image/png"
                        fileName.endsWith(".webp", true) -> "image/webp"
                        else -> "image/jpeg"
                    }
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: cr.openFileDescriptor(uri, "r")?.use { pfd ->
                            java.io.FileInputStream(pfd.fileDescriptor).use { it.readBytes() }
                        }
                        ?: ByteArray(0)
                    Triple(fileName, mime, bytes)
                }.getOrNull()
            }
            if (loaded == null || loaded.third.isEmpty()) {
                pickerNotice = context.getString(R.string.farmer_err_read_file)
                return@launch
            }
            if (loaded.third.size > 10 * 1024 * 1024) {
                pickerNotice = context.getString(R.string.farmer_err_file_size)
                return@launch
            }
            val tmpl = FARMER_DOC_TEMPLATES.find { it.key == selectedDocKey }
            val label = if (selectedDocKey == "other") {
                customDocLabel.trim().ifBlank { context.getString(R.string.farmer_land_doc_default) }
            } else {
                tmpl?.let { context.getString(it.fullLabelRes) } ?: context.getString(R.string.farmer_doc_label_default)
            }
            pickerNotice = null
            onUploadDocument(selectedDocKey, label, loaded.first, loaded.second, loaded.third)
            if (selectedDocKey == "other") customDocLabel = ""
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handlePickedUri(uri)
    }
    val getContentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handlePickedUri(uri)
    }

    fun launchDocumentPicker() {
        pickerNotice = null
        val opened = runCatching {
            openDocLauncher.launch(arrayOf("application/pdf", "image/*"))
        }.isSuccess
        if (!opened) {
            val fallback = runCatching { getContentLauncher.launch("*/*") }.isSuccess
            if (!fallback) {
                pickerNotice = context.getString(R.string.farmer_err_no_file_picker)
            }
        }
    }

    val uploadedKeys = remember(state.documents) { state.documents.map { it.docType }.toSet() }
    val uploadedCoreCount = remember(uploadedKeys) { FARMER_DOC_TEMPLATES.count { it.key in uploadedKeys } }
    val isVerifiedFarmer = uploadedCoreCount >= FARMER_DOC_TEMPLATES.size
    val eligibleSchemesCount = remember(uploadedKeys) {
        FARMER_SCHEME_RULES.count { rule ->
            rule.requiredDocKeys.all { req -> req in uploadedKeys }
        }
    }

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
            // [1] Profile Header Card with Auto-Verified Badge & Edit Profile button
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable(enabled = state.isOnline && !state.photoUploading, onClick = ::launchPhotoPicker),
                            ) {
                                Surface(
                                    color = EmeraldPrimary,
                                    shape = CircleShape,
                                    border = BorderStroke(2.dp, Color.White),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val bmp = profileBitmap
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Profile photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            )
                                        } else {
                                            Icon(Icons.Filled.Agriculture, null, tint = Color.White, modifier = Modifier.size(32.dp))
                                        }
                                        if (state.photoUploading) {
                                            Box(
                                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White)
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    color = colors.surface,
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.size(26.dp).align(Alignment.BottomEnd),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = "Change photo", tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = state.farmerName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isVerifiedFarmer) {
                                        Icon(Icons.Filled.Verified, contentDescription = stringResource(R.string.farmer_verified_badge), tint = AccentGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (state.email.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = state.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (state.emailVerified) AccentGreen.copy(alpha = 0.2f) else Sun.copy(alpha = 0.22f),
                                        ) {
                                            Text(
                                                text = stringResource(if (state.emailVerified) R.string.farmer_status_verified else R.string.farmer_status_unverified),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (state.emailVerified) EmeraldPrimary else Color(0xFF8C5A00),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                                if (state.phone.isNotBlank()) Text(state.phone, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (isVerifiedFarmer) stringResource(R.string.farmer_verified_docs_short)
                                    else stringResource(R.string.farmer_fields_docs_summary, state.fields.size, uploadedCoreCount),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isVerifiedFarmer) AccentGreen else EmeraldPrimary,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditProfile = true },
                            enabled = state.isOnline,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        ) {
                            Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp), tint = EmeraldPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.edit_profile), color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // [1B] Verification Status Card (Auto-Verified after 5 documents)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isVerifiedFarmer) AccentGreen.copy(alpha = 0.14f) else Sun.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isVerifiedFarmer) AccentGreen.copy(alpha = 0.5f) else Sun.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (isVerifiedFarmer) Icons.Filled.VerifiedUser else Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = if (isVerifiedFarmer) AccentGreen else Color(0xFF8C5A00),
                            modifier = Modifier.size(26.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isVerifiedFarmer) stringResource(R.string.farmer_verified_badge)
                                else stringResource(R.string.farmer_verification_pending, uploadedCoreCount),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isVerifiedFarmer) EmeraldPrimary else Color(0xFF8C5A00),
                            )
                            Text(
                                text = stringResource(if (isVerifiedFarmer) R.string.farmer_verified_desc else R.string.farmer_pending_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // [2] Farmer Land & Identity Documents (Patta, 1-B, 1-A, Aadhaar, Bank Passbook, Soil Card, Lease, Survey Map)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.farmer_docs_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = stringResource(R.string.farmer_docs_progress, uploadedCoreCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVerifiedFarmer) EmeraldPrimary else colors.onSurfaceVariant,
                                )
                            }
                            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(99.dp)) {
                                Text(
                                    text = "$uploadedCoreCount/${FARMER_DOC_TEMPLATES.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (uploadedCoreCount.toFloat() / FARMER_DOC_TEMPLATES.size).coerceIn(0f, 1f) },
                            color = AccentGreen,
                            trackColor = colors.outlineVariant.copy(alpha = 0.55f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(99.dp)),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FARMER_DOC_TEMPLATES.forEach { tmpl ->
                                val hasDoc = tmpl.key in uploadedKeys
                                FilterChip(
                                    selected = selectedDocKey == tmpl.key,
                                    onClick = { selectedDocKey = tmpl.key },
                                    leadingIcon = if (hasDoc) {
                                        { Icon(Icons.Filled.CheckCircle, null, tint = AccentGreen, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(stringResource(tmpl.shortLabelRes), maxLines = 1, softWrap = false) },
                                )
                            }
                            FilterChip(
                                selected = selectedDocKey == "other",
                                onClick = { selectedDocKey = "other" },
                                label = { Text(stringResource(R.string.farmer_doc_other), maxLines = 1, softWrap = false) },
                            )
                        }

                        val activeTemplate = FARMER_DOC_TEMPLATES.find { it.key == selectedDocKey }
                        if (selectedDocKey == "other") {
                            AppTextField(value = customDocLabel, onValueChange = { customDocLabel = it }, label = stringResource(R.string.farmer_doc_other_hint))
                        } else if (activeTemplate != null) {
                            Text(
                                "${stringResource(activeTemplate.fullLabelRes)} — ${stringResource(activeTemplate.hintRes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }

                        Button(
                            onClick = ::launchDocumentPicker,
                            enabled = state.isOnline && !state.uploadingDocument,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            if (state.uploadingDocument) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.processing_label), fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Filled.UploadFile, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                val targetLabel = activeTemplate?.let { stringResource(it.shortLabelRes) }
                                    ?: stringResource(R.string.farmer_doc_label_default)
                                Text(
                                    if (state.isOnline) stringResource(R.string.farmer_upload_doc_btn, targetLabel)
                                    else stringResource(R.string.farmer_offline_upload_btn),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        (pickerNotice ?: state.documentError)?.let { err ->
                            Surface(color = colors.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { pickerNotice = null; onClearDocumentError() }) {
                                        Text(stringResource(R.string.dismiss), color = colors.error)
                                    }
                                }
                            }
                        }

                        if (state.documents.isNotEmpty()) {
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                            state.documents.forEach { doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(color = AccentGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.size(38.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Description, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(doc.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${doc.fileName} · ${doc.uploadedAt.ifBlank { stringResource(R.string.uploaded_short) }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        enabled = openingFileId != doc.fileId && state.isOnline,
                                        onClick = {
                                            scope.launch {
                                                openingFileId = doc.fileId
                                                when (val res = onGetDocumentUrl(doc.fileId)) {
                                                    is ApiResult.Success -> {
                                                        val opened = runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.data.signedUrl)))
                                                        }.isSuccess
                                                        if (!opened) infoMsg = context.getString(R.string.farmer_open_doc_title) to context.getString(R.string.farmer_err_no_viewer)
                                                    }
                                                    is ApiResult.Error -> infoMsg = context.getString(R.string.farmer_err_open_file) to res.message
                                                }
                                                openingFileId = null
                                            }
                                        },
                                    ) {
                                        if (openingFileId == doc.fileId) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        else Icon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.farmer_open_doc_title), tint = colors.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { confirmRemoveDoc = doc }) {
                                        Icon(Icons.Filled.Delete, stringResource(R.string.btn_remove), tint = colors.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // [3] Farmer Schemes Eligibility Readiness (auto-updates from uploaded documents!)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.farmer_scheme_eligibility), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = stringResource(R.string.farmer_scheme_ready_count, eligibleSchemesCount, FARMER_SCHEME_RULES.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (eligibleSchemesCount > 0) EmeraldPrimary else colors.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onOpenSchemes) { Text(stringResource(R.string.farmer_all_schemes)) }
                        }

                        FARMER_SCHEME_RULES.forEachIndexed { idx, rule ->
                            val missingKeys = rule.requiredDocKeys.filter { req -> req !in uploadedKeys }
                            val ready = missingKeys.isEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(rule.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text(rule.benefit, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                    }
                                    Surface(
                                        color = if (ready) AccentGreen.copy(alpha = 0.16f) else Sun.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(99.dp),
                                    ) {
                                        Text(
                                            text = if (ready) stringResource(R.string.farmer_scheme_ready)
                                            else stringResource(R.string.farmer_scheme_missing, missingKeys.size),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (ready) EmeraldPrimary else Color(0xFF8C5A00),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                if (!ready) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        missingKeys.forEach { mk ->
                                            val shortRes = FARMER_DOC_TEMPLATES.find { it.key == mk }?.shortLabelRes
                                            val short = if (shortRes != null) stringResource(shortRes) else mk
                                            Surface(
                                                onClick = { selectedDocKey = mk },
                                                shape = RoundedCornerShape(8.dp),
                                                color = colors.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.farmer_upload_missing, short),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < FARMER_SCHEME_RULES.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }
            }

            // [4] Farmer Tools
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column {
                        FarmerActionRow(Icons.Filled.QrCodeScanner, stringResource(R.string.farmer_tool_passport_qr), onOpenPassportVerify)
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.CameraAlt, stringResource(R.string.farmer_tool_plant_scan), onOpenPlantScan)
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.AccountBalance, stringResource(R.string.farmer_tool_schemes), onOpenSchemes)
                    }
                }
            }

            // [5] Account Settings (App Lock removed)
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Language, null, tint = colors.primary)
                            Text(stringResource(R.string.language_label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            LanguagePickerButton(currentLanguage = currentLanguage, onSelectLanguage = onSelectLanguage)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                        if (!state.emailVerified && state.email.isNotBlank()) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.farmer_email_not_verified), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFF8C5A00))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = onSendEmailVerification,
                                        enabled = state.isOnline && !state.sendingVerificationLink,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                    ) {
                                        if (state.sendingVerificationLink) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                                        else Text(stringResource(R.string.farmer_send_verify_link), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onRefreshEmailVerification,
                                        enabled = state.isOnline,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 42.dp),
                                    ) { Text(stringResource(R.string.farmer_check_verify)) }
                                }
                            }
                            HorizontalDivider(color = colors.outlineVariant)
                        }
                        FarmerActionRow(Icons.Filled.Email, stringResource(R.string.change_email)) { showChangeEmail = true }
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.Lock, stringResource(R.string.farmer_change_password_reset)) { showChangePassword = true }
                        HorizontalDivider(color = colors.outlineVariant)
                        FarmerActionRow(Icons.Filled.PrivacyTip, stringResource(R.string.privacy_export_delete), onOpenPrivacyAccount)
                    }
                }
            }

            // [6] Log out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorLight.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                    Text("  ${stringResource(R.string.log_out)}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    confirmRemoveDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { confirmRemoveDoc = null },
            title = { Text(stringResource(R.string.farmer_remove_doc_title, doc.label)) },
            text = { Text(stringResource(R.string.farmer_remove_doc_body, doc.fileName)) },
            dismissButton = { TextButton(onClick = { confirmRemoveDoc = null }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemoveDoc = null
                        onRemoveDocument(doc.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text(stringResource(R.string.btn_remove), fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showEditProfile) {
        var nameInput by remember(state.farmerName) { mutableStateOf(state.farmerName) }
        var phoneInput by remember(state.phone) { mutableStateOf(state.phone) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!state.profileSaving) showEditProfile = false },
            title = { Text(stringResource(R.string.farmer_edit_profile_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(value = nameInput, onValueChange = { nameInput = it; err = null }, label = stringResource(R.string.name_label))
                    AppTextField(value = phoneInput, onValueChange = { phoneInput = it; err = null }, label = stringResource(R.string.phone_label))
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = {
                TextButton(enabled = !state.profileSaving, onClick = { showEditProfile = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.profileSaving && nameInput.trim().isNotEmpty(),
                    onClick = {
                        onUpdateProfile(
                            nameInput.trim(),
                            phoneInput.trim(),
                            { err = it },
                            { showEditProfile = false },
                        )
                    },
                ) {
                    Text(stringResource(if (state.profileSaving) R.string.btn_saving else R.string.btn_save), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    infoMsg?.let { (t, m) ->
        AlertDialog(onDismissRequest = { infoMsg = null }, title = { Text(t) }, text = { Text(m) }, confirmButton = {
            TextButton(onClick = { infoMsg = null }) { Text(stringResource(R.string.btn_ok)) }
        })
    }

    if (showChangeEmail) {
        var newEmail by remember { mutableStateOf("") }
        var pwd by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        val emailValid = newEmail.trim().contains("@") && newEmail.trim().contains(".")
        AlertDialog(
            onDismissRequest = { if (!busy) showChangeEmail = false },
            title = { Text(stringResource(R.string.farmer_change_email_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.farmer_change_email_desc), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    AppTextField(value = newEmail, onValueChange = { newEmail = it; err = null }, label = stringResource(R.string.new_email_label))
                    AppTextField(value = pwd, onValueChange = { pwd = it; err = null }, label = stringResource(R.string.current_password_label), isPassword = true)
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { showChangeEmail = false }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(enabled = !busy && emailValid && pwd.isNotBlank(), onClick = {
                    scope.launch {
                        busy = true
                        err = null
                        when (val res = onChangeEmail(pwd, newEmail.trim())) {
                            is ApiResult.Success -> { showChangeEmail = false; infoMsg = context.getString(R.string.farmer_verify_link_sent_title) to res.data }
                            is ApiResult.Error -> err = res.message
                        }
                        busy = false
                    }
                }) { Text(stringResource(if (busy) R.string.farmer_sending else R.string.farmer_send_link), fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showChangePassword) {
        var curPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        val matches = newPwd.length >= 8 && newPwd == confirmPwd
        AlertDialog(
            onDismissRequest = { if (!busy) showChangePassword = false },
            title = { Text(stringResource(R.string.farmer_change_password_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = curPwd, onValueChange = { curPwd = it; err = null }, label = stringResource(R.string.current_password_label), isPassword = true)
                    AppTextField(value = newPwd, onValueChange = { newPwd = it; err = null }, label = stringResource(R.string.new_password_label), isPassword = true)
                    AppTextField(value = confirmPwd, onValueChange = { confirmPwd = it; err = null }, label = stringResource(R.string.farmer_confirm_new_password), isPassword = true)
                    if (confirmPwd.isNotBlank() && newPwd != confirmPwd) {
                        Text(stringResource(R.string.err_password_match), color = colors.error, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(enabled = !busy && state.email.isNotBlank(), onClick = { showChangePassword = false; onSendReset(state.email) }) {
                        Text(stringResource(R.string.farmer_or_send_reset_to, state.email))
                    }
                    err?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { showChangePassword = false }) { Text(stringResource(R.string.cancel)) } },
            confirmButton = {
                TextButton(enabled = !busy && curPwd.isNotBlank() && matches, onClick = {
                    scope.launch {
                        busy = true
                        err = null
                        when (val res = onChangePassword(curPwd, newPwd)) {
                            is ApiResult.Success -> { showChangePassword = false; infoMsg = context.getString(R.string.farmer_password_updated_title) to res.data }
                            is ApiResult.Error -> err = res.message
                        }
                        busy = false
                    }
                }) { Text(stringResource(if (busy) R.string.btn_saving else R.string.btn_save), fontWeight = FontWeight.Bold) }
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
            Text(stringResource(R.string.farmer_passport_title), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            AppTextField(value = tokenInput, onValueChange = { tokenInput = it; err = null }, label = stringResource(R.string.farmer_passport_hint))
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
            ) { Text(stringResource(if (loading) R.string.farmer_passport_verifying else R.string.farmer_passport_verify_btn)) }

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
                                text = stringResource(
                                    when {
                                        r.revoked -> R.string.farmer_passport_revoked
                                        ok -> R.string.farmer_passport_verified
                                        else -> R.string.farmer_passport_failed
                                    },
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (ok) EmeraldPrimary else ErrorLight,
                            )
                        }
                        Text("${r.crop}${if (r.variety.isNotBlank()) " · ${r.variety}" else ""} (${r.grade})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.farmer_passport_nursery_line, r.nurseryName, r.plantCount, r.sowingDate.ifBlank { "—" }),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        val chainText = stringResource(if (r.chainVerified) R.string.farmer_passport_chain_ok else R.string.farmer_passport_chain_unverified)
                        Text("$chainText · ${r.message}", style = MaterialTheme.typography.labelSmall)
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
                                Text("  ${stringResource(R.string.farmer_passport_share_wa)}")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
