package com.krishinest_ai.ui.nursery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.krishinest_ai.R
import com.krishinest_ai.ui.theme.AccentGreen

enum class NurseryTab(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    BATCHES("batches", "Batches", R.string.nav_batches, Icons.Filled.Grass, Icons.Outlined.Grass),
    MARKET("market", "Market", R.string.nav_market, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    NURSERY("nursery", "Nursery", R.string.nav_nursery, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    PROFILE("profile", "Profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
}

/**
 * Floating pill bottom navigation bar:
 * [ Home ] [ Batches ] [ Market (with red orders/requests badge) ] [ Nursery ] [ Profile ]
 */
@Composable
fun NurseryFloatingPillNavBar(
    currentTab: NurseryTab,
    marketBadgeCount: Int,
    onSelectTab: (NurseryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillBackground = Color(0xFF151A17)
    val activeCapsule = Color(0xFF28332D)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = pillBackground,
            shape = CircleShape,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NurseryTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) activeCapsule else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tabBg",
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                        label = "tabTint",
                    )

                    Box(
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(containerColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(horizontal = if (selected) 14.dp else 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = if (selected) AccentGreen else contentTint,
                                    modifier = Modifier.size(22.dp),
                                )
                                if (tab == NurseryTab.MARKET && marketBadgeCount > 0 && !selected) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = CircleShape,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Text(
                                            text = if (marketBadgeCount > 99) "99+" else marketBadgeCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp),
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
