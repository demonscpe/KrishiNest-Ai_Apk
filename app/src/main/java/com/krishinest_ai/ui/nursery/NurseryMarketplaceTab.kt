package com.krishinest_ai.ui.nursery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.theme.AccentGreen

/**
 * Combined Marketplace tab (replaces separate Orders tab):
 * Houses both incoming farmer Orders and published Nursery Listings in one place.
 */
@Composable
fun NurseryMarketplaceTab(
    state: NurseryHomeState,
    selectedSubTab: Int, // 0 = Orders, 1 = Listings
    onSelectSubTab: (Int) -> Unit,
    initialOrdersFilter: Int,
    ordersNavCounter: Int = 0,
    onAcceptOrder: (String) -> Unit,
    onDeclineOrder: (String) -> Unit,
    onMarkOrderReady: (String) -> Unit,
    onCompleteHandover: (String) -> Unit,
    onTogglePublish: (batchId: String, published: Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Marketplace",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
            )
            if (state.newOrdersCount > 0) {
                Surface(
                    color = AccentGreen.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = "${state.newOrdersCount} new order${if (state.newOrdersCount > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { onSelectSubTab(0) },
                text = {
                    val label = if (state.newOrdersCount > 0) "Orders (${state.newOrdersCount})" else "Orders"
                    Text(label, fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Medium)
                },
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { onSelectSubTab(1) },
                text = {
                    val label = "Listings (${state.listings.size})"
                    Text(label, fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Medium)
                },
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            if (selectedSubTab == 0) {
                NurseryOrdersTab(
                    state = state,
                    initialTab = initialOrdersFilter,
                    navCounter = ordersNavCounter,
                    onAccept = onAcceptOrder,
                    onDecline = onDeclineOrder,
                    onMarkReady = onMarkOrderReady,
                    onCompleteHandover = onCompleteHandover,
                    showHeader = false,
                )
            } else {
                NurseryListingsTab(
                    state = state,
                    onTogglePublish = onTogglePublish,
                    showHeader = false,
                )
            }
        }
    }
}
