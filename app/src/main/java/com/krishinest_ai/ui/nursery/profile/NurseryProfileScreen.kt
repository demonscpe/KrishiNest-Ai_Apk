package com.krishinest_ai.ui.nursery.profile

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.krishinest_ai.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.BuildConfig
import com.krishinest_ai.backend.NurseryBackendService
import com.krishinest_ai.data.ApiResult
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.UserProfile
import com.krishinest_ai.ui.components.AppTextField
import com.krishinest_ai.ui.components.LanguagePickerButton
import com.krishinest_ai.ui.components.ProfileSkeletonLayout
import com.krishinest_ai.ui.components.SkeletonBox
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.components.rememberSkeletonAlpha
import com.krishinest_ai.ui.nursery.tools.WhatsAppShareHelper
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Sun
import kotlinx.coroutines.launch

/**
 * Complete Nursery Profile screen implementing all blocks [1] through [9]:
 * Fixed top bar | Profile Header | Verification Status | Nursery Details | Photos |
 * Share My Nursery | Tools | Settings | Help & About | Logout (ONLY red element on page).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NurseryProfileScreen(
    homeState: NurseryHomeState,
    fullProfile: FullNurseryProfile?,
    fallbackProfile: UserProfile?,
    email: String?,
    currentLanguage: String,
    isDark: Boolean,
    settings: ProfileSettingsState,
    onOpenAlerts: () -> Unit,
    onEditDetails: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateNotif: (master: Boolean?, orders: Boolean?, messages: Boolean?, lowStock: Boolean?, alerts: Boolean?) -> Unit,
    onChangePassword: (String) -> Unit,
    onChangeEmailDirect: suspend (currentPassword: String, newEmail: String) -> ApiResult<String> = { _, _ ->
        ApiResult.Error("Email change unavailable.")
    },
    onChangePasswordDirect: suspend (currentPassword: String, newPassword: String) -> ApiResult<String> = { _, _ ->
        ApiResult.Error("Password change unavailable.")
    },
    onOpenTool: (String) -> Unit,
    profileBusy: Boolean = false,
    uploadErrorMessage: String? = null,
    documentNames: Map<String, String> = emptyMap(),
    onRemoveDocument: (String) -> Unit,
    onPickAndUploadDocument: (docName: String) -> Unit = {},
    onPickAndUploadPhoto: () -> Unit = {},
    onRemovePhoto: (String) -> Unit = {},
    onResolveFileUrl: suspend (String) -> ApiResult<NurseryBackendService.FileDownloadInfo> = {
        ApiResult.Error("File viewer unavailable.")
    },
    onSignOut: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDocName by remember { mutableStateOf("Nursery Registration") }
    var fileOpenStatus by remember { mutableStateOf<String?>(null) }

    fun openUploadedFile(fileId: String) {
        scope.launch {
            fileOpenStatus = null
            when (val res = onResolveFileUrl(fileId)) {
                is ApiResult.Success -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(res.data.signedUrl))
                    runCatching { context.startActivity(intent) }.onFailure {
                        fileOpenStatus = "No viewer app found to open ${res.data.fileName}."
                    }
                }
                is ApiResult.Error -> fileOpenStatus = res.message
            }
        }
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showNotifExpanded by remember { mutableStateOf(false) }
    var pendingRemoveDocId by remember { mutableStateOf<String?>(null) }
    val thumbCache = remember { object : LruCache<String, ImageBitmap>(12) {} }
    var showChangeEmailDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val nurseryName = fullProfile?.nurseryName?.takeIf { it.isNotBlank() }
        ?: homeState.nurseryName.takeIf { it.isNotBlank() }
        ?: fallbackProfile?.nurseryName
        ?: "My Nursery"
    val ownerName = fullProfile?.ownerName?.takeIf { it.isNotBlank() }
        ?: homeState.ownerName.takeIf { it.isNotBlank() }
        ?: fallbackProfile?.displayName
        ?: "Owner"
    val accountEmail = fullProfile?.email?.takeIf { it.isNotBlank() }
        ?: fallbackProfile?.email
        ?: email.orEmpty()
    val phone = fullProfile?.phoneNumber?.takeIf { it.isNotBlank() }
        ?: fallbackProfile?.phoneNumber.orEmpty()
    val verified = fullProfile?.verified ?: homeState.verified
    val verStatus = fullProfile?.verificationStatus ?: homeState.verificationStatus
    val isOnline = homeState.isOnline

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // FIXED TOP BAR: Title "Profile" | Right: Bell icon with unread badge
        Surface(color = colors.background, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isOnline) {
                        Surface(
                            color = colors.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.onSurfaceVariant)
                                Text(stringResource(R.string.you_are_offline), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                    ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
                    IconButton(onClick = onOpenAlerts, modifier = Modifier.size(48.dp)) {
                        BadgedBox(
                            badge = {
                                if (homeState.unreadAlertsCount > 0) {
                                    Badge(containerColor = colors.error) {
                                        Text(
                                            text = if (homeState.unreadAlertsCount > 99) "99+" else homeState.unreadAlertsCount.toString(),
                                            color = colors.onError,
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = stringResource(R.string.alerts_title), tint = colors.onBackground)
                        }
                    }
                }
            }
        }

        if (fullProfile == null && isOnline && homeState.isInitialLoading) {
            ProfileSkeletonLayout(modifier = Modifier.weight(1f))
            return
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // [1] PROFILE HEADER CARD
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Avatar + camera button (renders first uploaded nursery photo if available)
                            Box(modifier = Modifier.size(72.dp)) {
                                val firstPhotoId = fullProfile?.photoFileIds?.firstOrNull()
                                var avatarBmp by remember(firstPhotoId) { mutableStateOf(firstPhotoId?.let { thumbCache.get(it) }) }
                                LaunchedEffect(firstPhotoId, isOnline) {
                                    if (firstPhotoId != null && avatarBmp == null && isOnline) {
                                        val loaded = withContext(Dispatchers.IO) {
                                            val url = (onResolveFileUrl(firstPhotoId) as? ApiResult.Success)?.data?.signedUrl ?: return@withContext null
                                            runCatching {
                                                URL(url).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                                            }.getOrNull()
                                        }
                                        if (loaded != null) {
                                            thumbCache.put(firstPhotoId, loaded)
                                            avatarBmp = loaded
                                        }
                                    }
                                }
                                Surface(
                                    color = colors.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    if (avatarBmp != null) {
                                        Image(
                                            bitmap = avatarBmp!!,
                                            contentDescription = "Nursery photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFlorist,
                                            contentDescription = null,
                                            tint = colors.onPrimary,
                                            modifier = Modifier.padding(18.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (isOnline && !profileBusy) {
                                            onPickAndUploadPhoto()
                                        }
                                    },
                                    color = colors.surface,
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(28.dp).align(Alignment.BottomEnd),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = "Change photo", tint = colors.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = nurseryName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (verified) {
                                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = AccentGreen, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Surface(
                                    color = colors.surface.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.nursery_owner_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(stringResource(R.string.owner_prefix, ownerName), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                                if (accountEmail.isNotBlank()) {
                                    Text(accountEmail, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (phone.isNotBlank()) {
                                    Text(phone, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer.copy(alpha = 0.85f))
                                }
                            }
                        }

                        Button(
                            onClick = onEditDetails,
                            enabled = isOnline,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.edit_profile), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // [2] VERIFICATION STATUS CARD (4 states; note no red used here so Logout stays the ONLY red element)
            item {
                VerificationStatusCard(
                    verified = verified,
                    status = verStatus,
                    reason = fullProfile?.verificationReason,
                    verifiedAt = fullProfile?.verifiedAt,
                    documentIds = fullProfile?.documentFileIds.orEmpty(),
                    documentNames = documentNames,
                    docName = pendingDocName,
                    onDocNameChange = { pendingDocName = it },
                    busy = profileBusy,
                    isOnline = isOnline,
                    statusError = fileOpenStatus ?: uploadErrorMessage,
                    onUploadDocs = {
                        fileOpenStatus = null
                        onPickAndUploadDocument(pendingDocName.trim().ifBlank { "Nursery Registration" })
                    },
                    onViewDoc = ::openUploadedFile,
                    onRemoveDoc = { docId -> pendingRemoveDocId = docId },
                )
            }

            // [3] NURSERY DETAILS SUMMARY
            item {
                val locSummary = listOf(
                    fullProfile?.villageTown,
                    fullProfile?.district,
                    fullProfile?.state,
                ).filter { !it.isNullOrBlank() }.joinToString(", ").ifBlank { fallbackProfile?.nurseryLocation ?: "Not set" }
                val coordsSummary = if (fullProfile?.latitude != null && fullProfile.longitude != null) {
                    "${"%.4f".format(fullProfile.latitude)}, ${"%.4f".format(fullProfile.longitude)}"
                } else {
                    "Map pin not set"
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.nursery_details_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                            Text(
                                text = stringResource(R.string.edit_label),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isOnline) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = isOnline, onClick = onEditDetails)
                                    .padding(4.dp),
                            )
                        }
                        DetailSummaryRow(stringResource(R.string.detail_business), "${fullProfile?.nurseryType?.replaceFirstChar(Char::uppercase) ?: "Both"} · Reg: ${fullProfile?.registrationNumber?.ifBlank { "—" } ?: "—"}", onEditDetails, isOnline)
                        HorizontalDivider(color = colors.outlineVariant)
                        DetailSummaryRow(stringResource(R.string.detail_location), "$locSummary · $coordsSummary", onEditDetails, isOnline)
                        HorizontalDivider(color = colors.outlineVariant)
                        DetailSummaryRow(
                            stringResource(R.string.detail_contact),
                            listOf(phone, fullProfile?.whatsappNumber, fullProfile?.operatingHours)
                                .filter { !it.isNullOrBlank() }
                                .joinToString(" · ")
                                .ifBlank { "Tap to add phone, WhatsApp & hours" },
                            onEditDetails,
                            isOnline,
                        )
                        HorizontalDivider(color = colors.outlineVariant)
                        DetailSummaryRow(
                            stringResource(R.string.detail_delivery),
                            if (fullProfile?.deliveryAvailable == true) {
                                "Available${fullProfile.deliveryRadiusKm?.let { " · ${it.toInt()} km radius" }.orEmpty()}"
                            } else {
                                stringResource(R.string.pickup_only)
                            },
                            onEditDetails,
                            isOnline,
                        )
                        val facs = fullProfile?.facilities.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }
                        if (facs.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(stringResource(R.string.detail_facilities), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                facs.forEach { f ->
                                    Surface(color = colors.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                                        Text(f, style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // [4] NURSERY PHOTOS
            item {
                val photoIds = fullProfile?.photoFileIds.orEmpty()
                val photoCount = photoIds.size
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.nursery_photos_count, photoCount), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                            if (profileBusy) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            photoIds.forEachIndexed { idx, pid ->
                                var thumbBmp by remember(pid) { mutableStateOf(thumbCache.get(pid)) }
                                LaunchedEffect(pid, isOnline) {
                                    if (thumbBmp == null && isOnline) {
                                        val loaded = withContext(Dispatchers.IO) {
                                            val url = (onResolveFileUrl(pid) as? ApiResult.Success)?.data?.signedUrl ?: return@withContext null
                                            runCatching {
                                                URL(url).openStream().use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                                            }.getOrNull()
                                        }
                                        if (loaded != null) {
                                            thumbCache.put(pid, loaded)
                                            thumbBmp = loaded
                                        }
                                    }
                                }
                                Box(modifier = Modifier.size(76.dp)) {
                                    Surface(
                                        onClick = { if (isOnline) openUploadedFile(pid) },
                                        color = colors.primaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        if (thumbBmp != null) {
                                            Image(
                                                bitmap = thumbBmp!!,
                                                contentDescription = "Nursery photo ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.LocalFlorist, contentDescription = null, tint = colors.primary)
                                                Text(
                                                    text = "View #${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onPrimaryContainer,
                                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = { if (isOnline && !profileBusy) onRemovePhoto(pid) },
                                        color = colors.surface,
                                        shape = CircleShape,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.size(22.dp).align(Alignment.TopEnd),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove photo", modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                            if (photoCount < 5) {
                                Surface(
                                    onClick = {
                                        if (isOnline && !profileBusy) onPickAndUploadPhoto()
                                    },
                                    color = colors.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.outlineVariant),
                                    modifier = Modifier.size(76.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = "Add photo", tint = if (isOnline) colors.primary else colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // [5] SHARE MY NURSERY
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.public_nursery_page), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                        Text(stringResource(R.string.public_nursery_desc), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    WhatsAppShareHelper.shareText(
                                        context = context,
                                        message = WhatsAppShareHelper.buildNurseryShareMessage(
                                            nurseryName = nurseryName,
                                            publicId = homeState.nurseryPublicId,
                                            verified = verified,
                                        ),
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_whatsapp))
                            }
                            OutlinedButton(
                                onClick = { onOpenTool("QR Center") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_show_qr))
                            }
                        }
                    }
                }
            }

            // [7] SETTINGS
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        // Language row
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = colors.primary)
                            Text(stringResource(R.string.language_label), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
                            LanguagePickerButton(currentLanguage = currentLanguage, onSelectLanguage = onSelectLanguage)
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

                        // Notifications master + expandable sub-toggles
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { showNotifExpanded = !showNotifExpanded }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = colors.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.notifications_title), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                                Text(stringResource(R.string.notifications_sub), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            if (settings.notifMaster) {
                                Icon(
                                    imageVector = if (showNotifExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Switch(
                                checked = settings.notifMaster,
                                onCheckedChange = { onUpdateNotif(it, null, null, null, null) },
                            )
                        }
                        AnimatedVisibility(visible = showNotifExpanded && settings.notifMaster) {
                            Column(modifier = Modifier.padding(start = 48.dp, end = 16.dp, bottom = 8.dp)) {
                                SubToggleRow(stringResource(R.string.notif_orders), settings.notifOrders) { onUpdateNotif(null, it, null, null, null) }
                                SubToggleRow(stringResource(R.string.notif_messages), settings.notifMessages) { onUpdateNotif(null, null, it, null, null) }
                                SubToggleRow(stringResource(R.string.notif_low_stock), settings.notifLowStock) { onUpdateNotif(null, null, null, it, null) }
                                SubToggleRow(stringResource(R.string.notif_alerts), settings.notifAlerts) { onUpdateNotif(null, null, null, null, it) }
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))

                        ProfileActionRow(
                            icon = Icons.Filled.Email,
                            title = stringResource(R.string.change_email),
                            onClick = { showChangeEmailDialog = true },
                        )
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(
                            icon = Icons.Filled.Lock,
                            title = stringResource(R.string.change_password),
                            onClick = { showChangePasswordDialog = true },
                        )
                    }
                }
            }

            // [8] HELP AND ABOUT
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.help_and_about),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        ProfileActionRow(Icons.AutoMirrored.Filled.HelpOutline, stringResource(R.string.help_and_support)) {
                            infoDialog = "Help and support" to "Reach KrishiNest support at support@krishinest.ai or contact your district horticulture coordinator."
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(Icons.Filled.Policy, stringResource(R.string.terms_and_privacy)) {
                            infoDialog = "Terms & Privacy" to "Your nursery records, seed ledgers, and customer orders are securely encrypted and never shared publicly without your permission."
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(Icons.Filled.Policy, stringResource(R.string.privacy_export_delete)) {
                            onOpenTool("Privacy & Account")
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(Icons.Filled.Info, stringResource(R.string.about_krishinest)) {
                            infoDialog = "KrishiNest AI" to "Smart nursery management, verified farmer marketplace, and seed-to-farm traceability.\nVersion v${BuildConfig.VERSION_NAME}"
                        }
                        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.app_version_label), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            // [9] LOGOUT (ONLY red element on the page)
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, colors.error),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.log_out), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.logout_confirm_title)) },
            text = { Text(stringResource(R.string.logout_confirm_body)) },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLogoutDialog = false; onSignOut() },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text(stringResource(R.string.log_out), fontWeight = FontWeight.Bold) }
            },
        )
    }

    pendingRemoveDocId?.let { docId ->
        AlertDialog(
            onDismissRequest = { pendingRemoveDocId = null },
            title = { Text(stringResource(R.string.remove_doc_title)) },
            text = { Text("This will remove \"${documentNames[docId] ?: "this document"}\" from your nursery verification list.") },
            dismissButton = {
                TextButton(onClick = { pendingRemoveDocId = null }) { Text(stringResource(R.string.btn_keep)) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoveDocId = null
                        onRemoveDocument(docId)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text(stringResource(R.string.btn_remove), fontWeight = FontWeight.Bold) }
            },
        )
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) { Text(stringResource(R.string.btn_ok)) }
            },
        )
    }

    if (showChangeEmailDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newEmail by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showChangeEmailDialog = false },
            title = { Text(stringResource(R.string.change_email)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = newEmail, onValueChange = { newEmail = it; err = null }, label = stringResource(R.string.new_email_label))
                    AppTextField(value = currentPwd, onValueChange = { currentPwd = it; err = null }, label = stringResource(R.string.current_password_label), isPassword = true)
                    err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showChangeEmailDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && isOnline && newEmail.isNotBlank() && currentPwd.isNotBlank(),
                    onClick = {
                        scope.launch {
                            busy = true; err = null
                            when (val res = onChangeEmailDirect(currentPwd, newEmail)) {
                                is ApiResult.Success -> { showChangeEmailDialog = false; infoDialog = "Email verification" to res.data }
                                is ApiResult.Error -> err = res.message
                            }
                            busy = false
                        }
                    },
                ) { Text(if (busy) stringResource(R.string.btn_updating) else stringResource(R.string.btn_update), fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showChangePasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showChangePasswordDialog = false },
            title = { Text(stringResource(R.string.change_password)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = currentPwd, onValueChange = { currentPwd = it; err = null }, label = stringResource(R.string.current_password_label), isPassword = true)
                    AppTextField(value = newPwd, onValueChange = { newPwd = it; err = null }, label = stringResource(R.string.new_password_label), isPassword = true)
                    TextButton(enabled = !busy && isOnline, onClick = { showChangePasswordDialog = false; onChangePassword(accountEmail) }) {
                        Text(stringResource(R.string.or_send_reset_email))
                    }
                    err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showChangePasswordDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy && isOnline && currentPwd.isNotBlank() && newPwd.length >= 8,
                    onClick = {
                        scope.launch {
                            busy = true; err = null
                            when (val res = onChangePasswordDirect(currentPwd, newPwd)) {
                                is ApiResult.Success -> { showChangePasswordDialog = false; infoDialog = "Password changed" to res.data }
                                is ApiResult.Error -> err = res.message
                            }
                            busy = false
                        }
                    },
                ) { Text(if (busy) stringResource(R.string.btn_saving) else stringResource(R.string.btn_save), fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun VerificationStatusCard(
    verified: Boolean,
    status: String,
    reason: String?,
    verifiedAt: String?,
    documentIds: List<String>,
    documentNames: Map<String, String>,
    docName: String,
    onDocNameChange: (String) -> Unit,
    busy: Boolean,
    isOnline: Boolean,
    statusError: String?,
    onUploadDocs: () -> Unit,
    onViewDoc: (String) -> Unit,
    onRemoveDoc: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isApproved = verified || status == "approved"
    val isPending = !isApproved && status == "pending"
    val isRejected = !isApproved && status == "rejected"

    val bgColor = when {
        isApproved -> colors.primaryContainer
        isPending || isRejected -> Sun.copy(alpha = 0.18f)
        else -> colors.surface
    }
    val borderColor = when {
        isApproved -> AccentGreen.copy(alpha = 0.5f)
        isPending || isRejected -> Sun.copy(alpha = 0.55f)
        else -> colors.outlineVariant
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = when {
                        isApproved -> Icons.Filled.Verified
                        isPending -> Icons.Filled.HourglassTop
                        isRejected -> Icons.Filled.WarningAmber
                        else -> Icons.Filled.UploadFile
                    },
                    contentDescription = null,
                    tint = when {
                        isApproved -> AccentGreen
                        isPending || isRejected -> Color(0xFF9A6700)
                        else -> colors.primary
                    },
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            isApproved -> stringResource(R.string.verified_nursery)
                            isPending -> stringResource(R.string.under_review_notify)
                            isRejected -> stringResource(R.string.verification_needs_update)
                            else -> stringResource(R.string.upload_reg_docs)
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    if (isApproved && !verifiedAt.isNullOrBlank()) {
                        Text(stringResource(R.string.approved_on, verifiedAt.take(10)), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    if (isRejected && !reason.isNullOrBlank()) {
                        Text(reason, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                    }
                }
            }

            if (!isApproved && documentIds.size >= 5) {
                HorizontalDivider(color = colors.outlineVariant)
                Text(
                    text = stringResource(R.string.max_docs_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }

            if (!isApproved && documentIds.size < 5) {
                HorizontalDivider(color = colors.outlineVariant)
                Text(
                    text = stringResource(R.string.doc_count_progress, documentIds.size),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Nursery Registration", "Horticulture License", "GST / Udyam", "Land / Lease Proof").forEach { preset ->
                        FilterChip(
                            selected = docName.equals(preset, ignoreCase = true),
                            onClick = { onDocNameChange(preset) },
                            label = { Text(preset) },
                        )
                    }
                }
                AppTextField(
                    value = docName,
                    onValueChange = onDocNameChange,
                    label = stringResource(R.string.doc_name_hint),
                )
                Button(
                    onClick = onUploadDocs,
                    enabled = isOnline && !busy && docName.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(color = colors.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.processing_label))
                    } else {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (isRejected) R.string.select_file_update else R.string.select_file_upload))
                    }
                }
            }

            if (busy) {
                val skAlpha = rememberSkeletonAlpha("docUploadSkeleton")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SkeletonBox(Modifier.size(28.dp), skAlpha, RoundedCornerShape(8.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkeletonBox(Modifier.fillMaxWidth(0.7f).height(14.dp), skAlpha, RoundedCornerShape(6.dp))
                        SkeletonBox(Modifier.fillMaxWidth(0.45f).height(10.dp), skAlpha, RoundedCornerShape(6.dp))
                    }
                }
            }

            statusError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }

            if (documentIds.isNotEmpty()) {
                HorizontalDivider(color = colors.outlineVariant)
                Text(stringResource(R.string.uploaded_docs_heading), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                documentIds.forEachIndexed { idx, docId ->
                    val label = documentNames[docId]?.takeIf { it.isNotBlank() } ?: "Document ${idx + 1} (${docId.take(8)})"
                    Surface(
                        color = colors.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(if (isApproved) R.string.uploaded_verified_sub else R.string.uploaded_active_sub),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentGreen,
                                )
                            }
                            IconButton(
                                onClick = { onViewDoc(docId) },
                                enabled = isOnline,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "View document", tint = colors.primary, modifier = Modifier.size(18.dp))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = true,
                                    enabled = isOnline && !busy,
                                    onCheckedChange = { checked ->
                                        if (!checked) onRemoveDoc(docId)
                                    },
                                )
                                Text(stringResource(R.string.uploaded_short), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSummaryRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun SubToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
