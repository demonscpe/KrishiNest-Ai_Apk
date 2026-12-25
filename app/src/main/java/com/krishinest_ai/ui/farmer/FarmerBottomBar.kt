package com.krishinest_ai.ui.farmer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishinest_ai.R
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldPrimary

enum class FarmerTab(
    val label: String,
    @StringRes val labelRes: Int?,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    MARKET("Market", R.string.nav_market, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    REQUESTS("Requests", R.string.nav_requests, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    LANDS("Lands", R.string.nav_lands, Icons.Filled.Landscape, Icons.Outlined.Landscape),
    PROFILE("Profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
}

/**
 * Floating pill bottom navigation bar with inverted contrast:
 * - Light mode screen -> Dark pill navbar (#151A17)
 * - Dark mode screen  -> Light pill navbar (#F6FAF7)
 */
@Composable
fun FarmerFloatingPillNavBar(
    currentTab: FarmerTab,
    requestsBadgeCount: Int,
    onSelectTab: (FarmerTab) -> Unit,
    modifier: Modifier = Modifier,
    isDarkScreen: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
) {
    val pillBg by animateColorAsState(
        targetValue = if (isDarkScreen) Color(0xFFF6FAF7) else Color(0xFF151A17),
        animationSpec = tween(220),
        label = "farmerPillBg",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isDarkScreen) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(220),
        label = "farmerPillBorder",
    )
    val selectedBg = if (isDarkScreen) Color(0xFFDCEFE3) else Color(0xFF28332D)
    val selectedIconInk = if (isDarkScreen) EmeraldPrimary else AccentGreen
    val selectedTextInk = if (isDarkScreen) Color(0xFF0E1A13) else Color.White
    val unselectedInk = if (isDarkScreen) Color(0xFF4B5D53) else Color.White.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = pillBg,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 10.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FarmerTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val badge = if (tab == FarmerTab.REQUESTS) requestsBadgeCount else 0
                    val bg by animateColorAsState(
                        targetValue = if (selected) selectedBg else Color.Transparent,
                        animationSpec = tween(200),
                        label = "farmerTabBg",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) selectedTextInk else unselectedInk,
                        animationSpec = tween(200),
                        label = "farmerTabTint",
                    )
                    Box(
                        modifier = Modifier
                            .then(if (selected) Modifier.weight(1.45f) else Modifier.weight(1f))
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(horizontal = if (selected) 10.dp else 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (badge > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error) {
                                            Text(
                                                text = if (badge > 99) "99+" else badge.toString(),
                                                fontSize = 9.sp,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.labelRes?.let { stringResource(it) } ?: tab.label,
                                    tint = if (selected) selectedIconInk else tint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            if (selected) {
                                Text(
                                    text = tab.labelRes?.let { stringResource(it) } ?: tab.label,
                                    color = selectedTextInk,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
