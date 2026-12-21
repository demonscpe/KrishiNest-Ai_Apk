package com.krishinest_ai.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.UserProfile
import com.krishinest_ai.ui.components.KrishiNestMark
import com.krishinest_ai.ui.components.LanguagePickerButton
import com.krishinest_ai.ui.components.PrimaryButton
import com.krishinest_ai.ui.components.SecondaryOutlinedButton
import com.krishinest_ai.ui.components.ThemeToggleButton
import com.krishinest_ai.ui.session.BiometricHelper
import com.krishinest_ai.ui.theme.AccentGreen

@Composable
fun RoleHomeScreen(
    isNursery: Boolean,
    email: String?,
    displayName: String?,
    profile: UserProfile?,
    profileRefreshing: Boolean,
    successBannerKind: String?,
    nurseryPendingReview: Boolean,
    biometricEnabled: Boolean,
    requiresBiometricUnlock: Boolean,
    currentLanguage: String,
    isDark: Boolean,
    onSelectLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onTriggerBiometricUnlock: () -> Unit,
    onRefreshProfile: () -> Unit,
    onDismissSuccessBanner: () -> Unit,
    onBrowseMarketplace: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val biometricAvailable = remember(context) { BiometricHelper.canAuthenticate(context) }
    var showBiometricUnavailable by remember { mutableStateOf(false) }

    if (requiresBiometricUnlock && biometricAvailable) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                color = colors.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(88.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(22.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.biometric_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.biometric_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            PrimaryButton(
                text = stringResource(R.string.unlock_biometric),
                onClick = onTriggerBiometricUnlock,
            )
            Spacer(Modifier.height(12.dp))
            SecondaryOutlinedButton(
                text = stringResource(R.string.sign_out),
                onClick = onSignOut,
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KrishiNestMark(size = 36.dp)
                Text(
                    text = stringResource(
                        if (isNursery) R.string.nursery_home_title else R.string.farmer_home_title,
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LanguagePickerButton(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                )
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
            }
        }

        // Login / Registration success banner
        AnimatedVisibility(visible = successBannerKind != null) {
            Surface(
                color = AccentGreen.copy(alpha = if (isDark) 0.22f else 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(
                            if (successBannerKind == "register") R.string.register_success else R.string.login_success,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissSuccessBanner, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.dismiss),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Real account profile card loaded from Firestore (/api/v1/users/me)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        color = colors.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = if (isNursery) Icons.Filled.LocalFlorist else Icons.Filled.Agriculture,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier.padding(13.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profile?.displayName
                                ?: displayName
                                ?: stringResource(if (isNursery) R.string.nursery_role else R.string.farmer_role),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onPrimaryContainer,
                        )
                        Text(
                            text = stringResource(
                                R.string.signed_in_as,
                                profile?.email ?: email.orEmpty(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    IconButton(
                        onClick = onRefreshProfile,
                        enabled = !profileRefreshing,
                        modifier = Modifier.size(48.dp),
                    ) {
                        if (profileRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimaryContainer,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.refresh_profile),
                                tint = colors.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (!profile?.phoneNumber.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = profile?.phoneNumber.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }

                if (isNursery && !profile?.nurseryName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = profile?.nurseryName.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }

                if (isNursery && !profile?.nurseryLocation.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = profile?.nurseryLocation.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }

                if (isNursery && profile != null) {
                    val statusLabel = when {
                        profile.verified -> stringResource(R.string.status_verified)
                        profile.verificationStatus == "pending" -> stringResource(R.string.status_pending)
                        profile.verificationStatus == "rejected" -> stringResource(R.string.status_rejected)
                        else -> stringResource(R.string.status_unverified)
                    }
                    Surface(
                        color = colors.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (profile.verified) Icons.Filled.Verified else Icons.Filled.HourglassTop,
                                contentDescription = null,
                                tint = if (profile.verified) AccentGreen else colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (isNursery && (nurseryPendingReview || (profile != null && !profile.verified && profile.verificationStatus == "pending"))) {
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = colors.primary)
                    Text(
                        text = stringResource(R.string.pending_review_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = colors.primary)
                Text(
                    text = stringResource(R.string.biometric_toggle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { want ->
                        if (want && !biometricAvailable) {
                            showBiometricUnavailable = true
                        } else {
                            showBiometricUnavailable = false
                            onToggleBiometric(want)
                        }
                    },
                )
            }
        }
        if (showBiometricUnavailable) {
            Text(
                text = stringResource(R.string.biometric_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error,
            )
        }

        Spacer(Modifier.height(6.dp))
        PrimaryButton(
            text = stringResource(R.string.browse_marketplace),
            onClick = onBrowseMarketplace,
        )
        SecondaryOutlinedButton(
            text = stringResource(R.string.sign_out),
            onClick = onSignOut,
            leadingIcon = Icons.AutoMirrored.Filled.Logout,
        )
    }
}

@Composable
fun UnsupportedRoleScreen(
    role: String,
    onSignOut: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = colors.surfaceVariant,
            shape = CircleShape,
            modifier = Modifier.size(84.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Storefront,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.padding(20.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.unsupported_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.unsupported_body, role.ifBlank { "unknown" }),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        PrimaryButton(
            text = stringResource(R.string.sign_out),
            onClick = onSignOut,
        )
    }
}
