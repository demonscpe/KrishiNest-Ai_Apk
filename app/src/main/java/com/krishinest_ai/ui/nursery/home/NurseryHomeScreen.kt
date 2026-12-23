package com.krishinest_ai.ui.nursery.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.theme.AccentGreen

/**
 * Nursery Home tab (first tab of the Nursery bottom bar).
 * Fixed top bar above a pull-to-refresh scrollable column containing blocks [1] through [11].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseryHomeScreen(
    state: NurseryHomeState,
    schemeEvaluation: SchemeEvaluationResult? = null,
    successBannerKind: String? = null,
    isDark: Boolean = false,
    onDismissSuccessBanner: () -> Unit = {},
    onRefresh: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenOrders: (initialFilter: Int) -> Unit,
    onOpenListings: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSeeds: () -> Unit,
    onOpenIssues: () -> Unit = {},
    onOpenSchemes: (schemeId: String?) -> Unit = {},
    onOpenAddSpace: () -> Unit = {},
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
        // FIXED TOP BAR: Always pinned at top edge, clean spacing & unclipped bell badge
        NurseryHomeTopBar(
            nurseryName = state.nurseryName,
            verified = state.verified,
            isOnline = state.isOnline,
            unreadAlerts = state.unreadAlertsCount,
            onOpenAlerts = onOpenAlerts,
        )

        AnimatedVisibility(visible = successBannerKind != null) {
            Surface(
                color = AccentGreen.copy(alpha = if (isDark) 0.24f else 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(
                            if (successBannerKind == "register") {
                                R.string.register_success
                            } else {
                                R.string.login_success
                            },
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissSuccessBanner, modifier = Modifier.size(36.dp)) {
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
                        WeatherStrip(
                            weather = weather,
                            onClick = { onOpenTool("Weather") },
                        )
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
                                    else -> onOpenIssues()
                                }
                            },
                        )
                    }
                }

                // [7] TODAY'S ORDERS (title + "See all")
                item {
                    HomeSectionHeader(
                        title = stringResource(R.string.todays_orders),
                        actionLabel = stringResource(R.string.see_all),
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
                        HomeEmptyCard(message = stringResource(R.string.no_pending_orders))
                    }
                } else {
                    items(state.todaysOrders.take(5), key = { it.id }) { order ->
                        TodayOrderCard(
                            order = order,
                            isOnline = state.isOnline,
                            isUpdating = state.updatingOrderId == order.id,
                            onAccept = { onAcceptOrder(order.id) },
                            onDecline = { onDeclineOrder(order.id) },
                            onClick = { onOpenOrders(if (order.status == "confirmed") 1 else 0) },
                        )
                    }
                }

                // [8] GROWING SPACES (title + "See all")
                item {
                    HomeSectionHeader(
                        title = stringResource(R.string.growing_spaces),
                        actionLabel = stringResource(R.string.see_all),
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
                            message = stringResource(R.string.add_first_space),
                            ctaLabel = stringResource(R.string.add_growing_space),
                            onCta = onOpenAddSpace,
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
                        HomeSectionHeader(title = stringResource(R.string.ready_soon))
                    }
                    items(state.readySoon, key = { it.batchId }) { item ->
                        ReadySoonRow(item = item, onClick = onOpenBatches)
                    }
                }

                // [10] MESSAGES (only if unread messages exist)
                if (state.messages.isNotEmpty()) {
                    item {
                        HomeSectionHeader(title = stringResource(R.string.messages_title))
                    }
                    items(state.messages, key = { it.id }) { msg ->
                        MessageRow(msg = msg, onClick = { onOpenOrders(0) })
                    }
                }

                // [11] EXTRA LIVE-DATA INSIGHTS (business summary, batch pipeline, listings, seeds, open issues)
                item {
                    OrderRevenueSummaryCard(
                        orders = state.allOrders,
                        listings = state.listings,
                        onOpenOrders = { onOpenOrders(0) },
                        onOpenListings = onOpenListings,
                    )
                }
                if (state.batches.any { !it.isSample && it.status == "active" }) {
                    item {
                        BatchStageBreakdownCard(
                            batches = state.batches,
                            onOpenBatches = onOpenBatches,
                        )
                    }
                }
                if (state.listings.isNotEmpty()) {
                    item {
                        ActiveListingsSnapshotCard(
                            listings = state.listings,
                            onSeeAll = onOpenListings,
                        )
                    }
                }
                item {
                    SeedHealthSummaryCard(
                        seeds = state.seeds,
                        onOpenSeeds = onOpenSeeds,
                        onAddSeed = onOpenAddSeed,
                    )
                }
                if (state.issues.any { it.status == "open" }) {
                    item {
                        OpenIssuesCard(
                            issues = state.issues,
                            onOpenProfile = onOpenIssues,
                        )
                    }
                }
                item {
                    HorticultureSchemesHomeCard(
                        evaluation = schemeEvaluation,
                        onOpenScheme = onOpenSchemes,
                    )
                }

                // [12] FOOTER (shown when offline)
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
