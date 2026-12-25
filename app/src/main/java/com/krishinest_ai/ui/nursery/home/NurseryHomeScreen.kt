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
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.theme.AccentGreen

/**
 * Nursery Home tab (first tab of the Nursery bottom bar).
 * Unified live dashboard bringing together Batches, Market (Insights, Orders, Requests, Listings, Reviews),
 * Nursery Operations (Daily Ops, Soil Lab, 3D Polyhouse, AI Quality, AI Forecast, Schemes), and Profile status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NurseryHomeScreen(
    state: NurseryHomeState,
    schemeEvaluation: SchemeEvaluationResult? = null,
    successBannerKind: String? = null,
    isDark: Boolean = false,
    updatingBatchId: String? = null,
    marketBusy: Boolean = false,
    onDismissSuccessBanner: () -> Unit = {},
    onRefresh: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenBatchDetail: (batchId: String) -> Unit = { onOpenBatches() },
    onOpenOrders: (initialFilter: Int) -> Unit,
    onOpenListings: () -> Unit = {},
    onOpenMarketSegment: (segment: Int, orderStatusFilter: String?) -> Unit = { seg, status ->
        when (seg) {
            1 -> {
                val idx = when (status) {
                    "confirmed", "packed", "dispatched" -> 1
                    "ready" -> 2
                    "delivered" -> 3
                    else -> 0
                }
                onOpenOrders(idx)
            }
            3 -> onOpenListings()
            else -> onOpenOrders(0)
        }
    },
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
    onAdvanceOrderTracking: (orderId: String, stage: String) -> Unit = { _, _ -> },
    onMarkOrderReady: (orderId: String) -> Unit = {},
    onCompleteOrderHandover: (MarketplaceOrder) -> Unit = {},
    onAdvanceBatchStage: (NurseryBatch, String) -> Unit = { _, _ -> },
    onUpdatePlantRequestStatus: (requestId: String, status: String, message: String) -> Unit = { _, _, _ -> },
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
                        onOrdersClick = { onOpenMarketSegment(1, "requested") },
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
                                    "orders" -> onOpenMarketSegment(1, "requested")
                                    "batches" -> onOpenBatches()
                                    "seeds" -> onOpenSeeds()
                                    else -> onOpenIssues()
                                }
                            },
                        )
                    }
                }

                // [7] MARKET INSIGHTS LIVE HUB (mirrors Market -> Insights / Orders / Requests / Listings / Reviews)
                item {
                    MarketInsightsHomeCard(
                        state = state,
                        onOpenSegment = onOpenMarketSegment,
                    )
                }

                // [8] TODAY'S ORDERS (with inline Accept / Decline / Packed / Dispatched / Ready / Handover)
                item {
                    HomeSectionHeader(
                        title = stringResource(R.string.todays_orders),
                        actionLabel = stringResource(R.string.see_all),
                        onAction = { onOpenMarketSegment(1, "requested") },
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
                        val st = order.status.trim().lowercase()
                        TodayOrderCard(
                            order = order,
                            isOnline = state.isOnline,
                            isUpdating = state.updatingOrderId == order.id,
                            onAccept = { onAcceptOrder(order.id) },
                            onDecline = { onDeclineOrder(order.id) },
                            onAdvanceTracking = { stage -> onAdvanceOrderTracking(order.id, stage) },
                            onMarkReady = { onMarkOrderReady(order.id) },
                            onCompleteHandover = { onCompleteOrderHandover(order) },
                            onClick = { onOpenMarketSegment(1, st) },
                        )
                    }
                }

                // [9] CUSTOM PLANT REQUESTS (with 1-tap Accept / Start growing / Mark ready)
                if (state.plantRequests.any { it.status.trim().lowercase() in setOf("requested", "confirmed", "growing", "ready") }) {
                    item {
                        CustomRequestsHomeCard(
                            requests = state.plantRequests,
                            isOnline = state.isOnline,
                            busy = marketBusy,
                            onUpdateStatus = onUpdatePlantRequestStatus,
                            onSeeAll = { onOpenMarketSegment(2, null) },
                        )
                    }
                }

                // [10] BATCHES LIVE HUB (active counts, 1-tap Move -> Next stage, direct Batch Detail jump)
                if (state.batches.any { !it.isSample && it.status.trim().lowercase() == "active" }) {
                    item {
                        BatchesLiveHubCard(
                            batches = state.batches,
                            updatingBatchId = updatingBatchId,
                            isOnline = state.isOnline,
                            onOpenBatches = onOpenBatches,
                            onOpenBatchDetail = onOpenBatchDetail,
                            onScanTray = { onOpenTool("Scan QR") },
                            onAdvanceStage = onAdvanceBatchStage,
                        )
                    }
                    item {
                        BatchStageBreakdownCard(
                            batches = state.batches,
                            onOpenBatches = onOpenBatches,
                        )
                    }
                }

                // [11] GROWING SPACES (title + "See all")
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

                // [12] READY SOON (tapping opens exact Batch Detail!)
                if (state.readySoon.isNotEmpty()) {
                    item {
                        HomeSectionHeader(title = stringResource(R.string.ready_soon))
                    }
                    items(state.readySoon, key = { it.batchId }) { item ->
                        ReadySoonRow(item = item, onClick = { onOpenBatchDetail(item.batchId) })
                    }
                }

                // [13] NURSERY OPERATIONS HUB (Daily Ops, Soil Lab, 3D Polyhouse, AI Quality, AI Forecast, Schemes)
                item {
                    NurseryOperationsHubCard(
                        eligibleSchemesCount = schemeEvaluation?.eligibleSchemes?.count { it.eligible } ?: 0,
                        onOpenTool = onOpenTool,
                        onOpenSchemes = { onOpenSchemes(null) },
                    )
                }

                // [14] LISTINGS SNAPSHOT & REVIEWS PULSE
                if (state.listings.isNotEmpty()) {
                    item {
                        ActiveListingsSnapshotCard(
                            listings = state.listings,
                            onSeeAll = { onOpenMarketSegment(3, null) },
                        )
                    }
                }
                if (state.reviews.isNotEmpty()) {
                    item {
                        ReviewsPulseHomeCard(
                            reviews = state.reviews,
                            onOpenReviews = { onOpenMarketSegment(4, null) },
                        )
                    }
                }

                // [15] MESSAGES (only if unread messages exist)
                if (state.messages.isNotEmpty()) {
                    item {
                        HomeSectionHeader(title = stringResource(R.string.messages_title))
                    }
                    items(state.messages, key = { it.id }) { msg ->
                        MessageRow(msg = msg, onClick = { onOpenMarketSegment(1, "requested") })
                    }
                }

                // [16] SEEDS, OPEN ISSUES & HORTICULTURE SCHEMES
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

                // [17] FOOTER (shown when offline)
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
