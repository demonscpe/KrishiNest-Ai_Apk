package com.krishinest_ai.ui.farmer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class FarmerTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    MARKET("Market", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    REQUESTS("Requests", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    LANDS("Lands", Icons.Filled.Landscape, Icons.Outlined.Landscape),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person),
}

private val FarmerPillBarBg = Color(0xFF1A1B1E)
private val FarmerPillSelectedBg = Color(0xFF2E3035)
private val FarmerPillSelectedInk = Color(0xFFFFFFFF)
private val FarmerPillUnselectedInk = Color(0xFF9E9EA6)

@Composable
fun FarmerFloatingPillNavBar(
    currentTab: FarmerTab,
    requestsBadgeCount: Int,
    onSelectTab: (FarmerTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = FarmerPillBarBg,
            shape = RoundedCornerShape(999.dp),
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
                        targetValue = if (selected) FarmerPillSelectedBg else Color.Transparent,
                        animationSpec = tween(200),
                        label = "farmerTabBg",
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) FarmerPillSelectedInk else FarmerPillUnselectedInk,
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
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            if (selected) {
                                Text(
                                    text = tab.label,
                                    color = tint,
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
