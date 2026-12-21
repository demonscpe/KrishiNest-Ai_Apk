package com.krishinest_ai.ui.nursery.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.NurseryHomeState

/**
 * Nursery Home tab (first tab of the Nursery bottom bar).
 * Fixed top bar above a pull-to-refresh scrollable column containing blocks [1] through [11].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseryHomeScreen(
    state: NurseryHomeState,
    applyTopInset: Boolean = true,
    onRefresh: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenOrders: (initialFilter: Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSeeds: () -> Unit,
    onOpenAddBatch: () -> Unit,
    onOpenAddSeed: () -> Unit,
    onOpenTool: (toolName: String) -> Unit,
    onAcceptOrder: (String) -> Unit,
    onDeclineOrder: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // FIXED TOP BAR: Nursery name + Verified tick | Offline chip + Sync dot + Bell badge
        NurseryHomeTopBar(
            nurseryName = state.nurseryName,
            verified = state.verified,
            isOnline = state.isOnline,
            unreadAlerts = state.unreadAlertsCount,
            applyTopInset = applyTopInset,
            onOpenAlerts = onOpenAlerts,
        )

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (state.isInitialLoading) {
                HomeSkeletonLayout()
                return@PullToRefreshBox
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // [1] GREETING
                item {
                    GreetingBlock(ownerName = state.ownerName)
                }

                // [2] VERIFICATION BANNER (only if NOT verified)
                if (!state.verified) {
                    item {
                        VerificationBanner(
                            status = state.verificationStatus,
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }

                // [3] WEATHER STRIP (hidden if nursery has no location)
                val weather = state.weather
                if (state.latitude != null && state.longitude != null && weather != null) {
                    item {
                        WeatherStrip(weather = weather)
                    }
                }

                // [4] KPI CARDS (2 x 2 grid, each card tappable)
                item {
                    HomeKpiGrid(
                        plantsInStock = state.plantsInStock,
                        newOrders = state.newOrdersCount,
                        activeBatches = state.activeBatchesCount,
                        lowStockSeeds = state.lowStockCount,
                        onPlantsClick = onOpenBatches,
                        onOrdersClick = { onOpenOrders(0) },
                        onBatchesClick = onOpenBatches,
                        onLowStockClick = onOpenSeeds,
                    )
                }

                // [5] QUICK ACTIONS (horizontal row of round buttons)
                item {
                    HomeQuickActions(
                        onAddBatch = onOpenAddBatch,
                        onAddSeed = onOpenAddSeed,
                        onScanQr = { onOpenTool("Scan QR") },
                        onAiQuality = { onOpenTool("AI Quality") },
                        onAssistant = { onOpenTool("Voice Assistant") },
                    )
                }

                // [6] NEEDS ATTENTION (only if there are items)
                if (state.attentionItems.isNotEmpty()) {
                    item {
                        NeedsAttentionCard(
                            items = state.attentionItems,
                            onItemClick = { item ->
                                when (item.targetTab) {
                                    "orders" -> onOpenOrders(0)
                                    "batches" -> onOpenBatches()
                                    "seeds" -> onOpenSeeds()
                                    else -> onOpenProfile()
                                }
                            },
                        )
                    }
                }

                // [7] TODAY'S ORDERS (title + "See all")
                item {
                    HomeSectionHeader(
                        title = "Today's orders",
                        actionLabel = "See all",
                        onAction = { onOpenOrders(0) },
                    )
                }
                if (state.ordersError != null) {
                    item {
                        BlockRetryRow(
                            message = state.ordersError,
                            onRetry = onRefresh,
                        )
                    }
                }
                if (state.todaysOrders.isEmpty()) {
                    item {
                        HomeEmptyCard(message = "No pending orders")
                    }
                } else {
                    items(state.todaysOrders.take(5), key = { it.id }) { order ->
                        TodayOrderCard(
                            order = order,
                            isOnline = state.isOnline,
                            onAccept = { onAcceptOrder(order.id) },
                            onDecline = { onDeclineOrder(order.id) },
                            onClick = { onOpenOrders(if (order.status == "confirmed") 1 else 0) },
                        )
                    }
                }

                // [8] GROWING SPACES (title + "See all")
                item {
                    HomeSectionHeader(
                        title = "Growing spaces",
                        actionLabel = "See all",
                        onAction = onOpenBatches,
                    )
                }
                if (state.shedsError != null) {
                    item {
                        BlockRetryRow(
                            message = state.shedsError,
                            onRetry = onRefresh,
                        )
                    }
                }
                if (state.sheds.isEmpty()) {
                    item {
                        HomeEmptyCard(
                            message = "Add your first growing space",
                            ctaLabel = "+ Create batch",
                            onCta = onOpenAddBatch,
                        )
                    }
                } else {
                    items(state.sheds, key = { it.id }) { shed ->
                        GrowingSpaceRow(
                            shed = shed,
                            onClick = onOpenBatches,
                        )
                    }
                }

                // [9] READY SOON (batches ready in next 7 days)
                if (state.readySoon.isNotEmpty()) {
                    item {
                        HomeSectionHeader(title = "Ready soon")
                    }
                    items(state.readySoon, key = { it.batchId }) { item ->
                        ReadySoonRow(item = item, onClick = onOpenBatches)
                    }
                }

                // [10] MESSAGES (only if unread messages exist)
                if (state.messages.isNotEmpty()) {
                    item {
                        HomeSectionHeader(title = "Messages")
                    }
                    items(state.messages, key = { it.id }) { msg ->
                        MessageRow(msg = msg, onClick = { onOpenOrders(0) })
                    }
                }

                // [11] FOOTER (shown when offline)
                if (!state.isOnline) {
                    item {
                        Text(
                            text = formatOfflineLastSynced(state.lastSyncedAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
