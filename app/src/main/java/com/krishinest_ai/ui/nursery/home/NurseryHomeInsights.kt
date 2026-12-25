package com.krishinest_ai.ui.nursery.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.NurseryReviewItem
import com.krishinest_ai.data.PlantRequestItem
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.ui.nursery.batches.nextStageAfter
import com.krishinest_ai.ui.nursery.batches.stageStyleFor
import com.krishinest_ai.ui.nursery.market.MarketRange
import com.krishinest_ai.ui.nursery.market.computeMarketInsights
import com.krishinest_ai.ui.nursery.schemes.HorticultureSchemeCatalog
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Emerald600
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private val InsightsLocale: Locale = Locale.forLanguageTag("en-IN")

/**
 * Compact 3-stat business snapshot computed from real orders & listings.
 */
@Composable
internal fun OrderRevenueSummaryCard(
    orders: List<MarketplaceOrder>,
    listings: List<MyListing>,
    onOpenOrders: () -> Unit,
    onOpenListings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(InsightsLocale)
    val revenueOrders = orders.filter { it.status in setOf("confirmed", "ready", "delivered") }
    val totalRevenue = revenueOrders.sumOf { it.totalAmount }.toInt()
    val deliveredCount = orders.count { it.status == "delivered" }
    val publishedCount = listings.count { it.published && it.plantCount > 0 }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.CurrencyRupee, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Business summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricTile(
                    value = "Rs ${nf.format(totalRevenue)}",
                    label = "Order value",
                    onClick = onOpenOrders,
                    modifier = Modifier.weight(1.3f),
                )
                SummaryMetricTile(
                    value = nf.format(deliveredCount),
                    label = "Delivered",
                    onClick = onOpenOrders,
                    modifier = Modifier.weight(0.85f),
                )
                SummaryMetricTile(
                    value = "$publishedCount/${listings.size}",
                    label = "Listed",
                    onClick = onOpenListings,
                    modifier = Modifier.weight(0.85f),
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.primaryContainer,
        modifier = modifier.heightIn(min = 64.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Mirrors frontend/src/features/nursery/dashboard-insights.js:
 * proportional growth-stage bar across active non-sample batches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BatchStageBreakdownCard(
    batches: List<NurseryBatch>,
    onOpenBatches: () -> Unit,
) {
    val active = batches.filter { !it.isSample && it.status == "active" }
    if (active.isEmpty()) return

    val colors = MaterialTheme.colorScheme
    val sown = active.count { it.growthStage == "sown" }
    val germ = active.count { it.growthStage == "germination" }
    val seedling = active.count { it.growthStage == "seedling" }
    val ready = active.count { it.growthStage == "ready" }
    val total = active.size.toFloat().coerceAtLeast(1f)

    val segments = listOf(
        Triple("Sown", sown, Color(0xFF90A4AE)),
        Triple("Germination", germ, Sun),
        Triple("Seedling", seedling, Emerald600),
        Triple("Ready", ready, EmeraldPrimary),
    )

    Card(
        onClick = onOpenBatches,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Batch pipeline",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                Text(
                    text = "${active.size} active",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.outlineVariant),
            ) {
                segments.forEach { (_, count, segColor) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count / total)
                                .fillMaxHeight()
                                .background(segColor),
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                segments.forEach { (label, count, segColor) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(Modifier.size(8.dp).background(segColor, CircleShape))
                        Text(
                            text = "$label ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Snapshot of top marketplace listings with quick jump to Listings tab.
 */
@Composable
internal fun ActiveListingsSnapshotCard(
    listings: List<MyListing>,
    onSeeAll: () -> Unit,
) {
    if (listings.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val top = listings.sortedByDescending { it.published && it.plantCount > 0 }.take(3)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Marketplace listings",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSeeAll).padding(4.dp),
                )
            }
            top.forEachIndexed { idx, listing ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onSeeAll)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${listing.crop}${if (listing.variety.isNotBlank()) " · ${listing.variety}" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Rs ${listing.pricePerPlant}/plant · ${listing.plantCount} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            listing.plantCount <= 0 -> colors.errorContainer
                            listing.published -> AccentGreen.copy(alpha = 0.2f)
                            else -> colors.surfaceVariant
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.onSurface)
                            Text(
                                text = when {
                                    listing.plantCount <= 0 -> "Out"
                                    listing.published -> "Live"
                                    else -> "Hidden"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
                if (idx < top.lastIndex) {
                    HorizontalDivider(color = colors.outlineVariant)
                }
            }
        }
    }
}

/**
 * Seed inventory health summary card with quick + Seed action.
 */
@Composable
internal fun SeedHealthSummaryCard(
    seeds: List<SeedLot>,
    onOpenSeeds: () -> Unit,
    onAddSeed: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val lowCount = seeds.count { it.isLowStock || it.quantity <= 0.0 }
    val expiredCount = seeds.count { lot ->
        lot.expiryDate?.let { runCatching { LocalDate.parse(it).isBefore(today) }.getOrDefault(false) } == true
    }
    val healthyCount = (seeds.size - lowCount).coerceAtLeast(0)

    Card(
        onClick = onOpenSeeds,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = colors.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = colors.primary, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Seed stock (${seeds.size} lots)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                Text(
                    text = if (seeds.isEmpty()) {
                        "Track germination & low-stock alerts"
                    } else {
                        "$healthyCount healthy · $lowCount low" + if (expiredCount > 0) " · $expiredCount expired" else ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAddSeed, modifier = Modifier.heightIn(min = 44.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Seed")
            }
        }
    }
}

/**
 * Lists up to 3 open nursery issues (only shown if open issues exist).
 */
@Composable
internal fun OpenIssuesCard(
    issues: List<NurseryIssue>,
    onOpenProfile: () -> Unit,
) {
    val open = issues.filter { it.status == "open" }
    if (open.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                Icon(Icons.Filled.BugReport, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                Text(
                    text = "Open issues (${open.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }
            open.take(3).forEachIndexed { idx, issue ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onOpenProfile)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(issue.title, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (issue.owner.isNotBlank()) {
                            Text("Owner: ${issue.owner}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
                }
                if (idx < minOf(open.size, 3) - 1) {
                    HorizontalDivider(color = colors.outlineVariant)
                }
            }
        }
    }
}

/**
 * Curated Horticulture Schemes carousel card on Nursery Home (MIDH, NHB, AIF, Telangana).
 */
@Composable
internal fun HorticultureSchemesHomeCard(
    evaluation: SchemeEvaluationResult?,
    onOpenScheme: (schemeId: String?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val featuredIds = listOf("midh-plug", "protected", "aif", "tg-polyhouse", "nhb-rating", "pdmc")
    val featured = featuredIds.mapNotNull { id -> HorticultureSchemeCatalog.schemes.find { it.id == id } }
    val matchedCount = evaluation?.eligibleSchemes?.count { it.eligible }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Horticulture schemes (${HorticultureSchemeCatalog.schemes.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onPrimaryContainer,
                        )
                        Text(
                            text = if (matchedCount != null) {
                                "$matchedCount core schemes matched · Subsidies & portals"
                            } else {
                                "MIDH, NHB, AIF, PMKSY & Telangana subsidies"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenScheme(null) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                featured.forEach { scheme ->
                    Surface(
                        onClick = { onOpenScheme(scheme.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outlineVariant),
                        modifier = Modifier.width(216.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = scheme.region,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                            )
                            Text(
                                text = scheme.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = scheme.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Home Hub Sections synced with upgraded Market, Batches & Nursery screens
// ---------------------------------------------------------------------------

/**
 * Live Market Insights summary card on Home mirroring Market -> Insights.
 * Every pill jumps straight into the exact Market segment (0=Insights, 1=Orders, 2=Requests, 3=Listings, 4=Reviews).
 */
@Composable
internal fun MarketInsightsHomeCard(
    state: NurseryHomeState,
    onOpenSegment: (segment: Int, orderFilter: String?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(InsightsLocale)
    val snap = computeMarketInsights(state, MarketRange.D30)
    val pendingTotal = (snap.onlineUnpaidAmount + snap.cashToCollectAmount).toLong()

    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = Color(0xFF9BF0B4), modifier = Modifier.size(20.dp))
                    Text(
                        text = "Market Insights · 30d",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
                Surface(
                    onClick = { onOpenSegment(0, null) },
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "Open Hub →",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "₹${nf.format(snap.revenueTotal.toLong())}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    Text(
                        text = "Delivered ₹${nf.format(snap.deliveredRevenue.toLong())} · Fulfilment ${snap.fulfilmentRatePct?.let { "$it%" } ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
                Surface(
                    color = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4).copy(alpha = 0.22f) else Color(0xFFFCA5A5).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(99.dp),
                ) {
                    Text(
                        text = "${if (snap.deltaPercent >= 0) "+" else ""}${snap.deltaPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4) else Color(0xFFFCA5A5),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MarketHomeChip(
                    label = "Pending ₹${nf.format(pendingTotal)}",
                    onClick = { onOpenSegment(1, if (snap.readyCount > 0) "ready" else "confirmed") },
                )
                MarketHomeChip(
                    label = "Requests (${snap.pendingPlantRequestsCount})",
                    onClick = { onOpenSegment(2, null) },
                )
                MarketHomeChip(
                    label = "Listings (${state.listings.count { it.published && it.plantCount > 0 }})",
                    onClick = { onOpenSegment(3, null) },
                )
                MarketHomeChip(
                    label = snap.avgRating?.let { String.format(Locale.US, "Reviews %.1f★", it) } ?: "Reviews (${snap.reviewCount})",
                    onClick = { onOpenSegment(4, null) },
                )
            }

            if (snap.topCrops.isNotEmpty()) {
                val top = snap.topCrops.first()
                Surface(
                    onClick = { onOpenSegment(0, null) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Top crop: ${top.crop} (${nf.format(top.plants)} plants)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "₹${nf.format(top.revenue.toLong())}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF9BF0B4),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketHomeChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = Color.White.copy(alpha = 0.16f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/**
 * Custom Plant Requests preview on Home with 1-tap Accept / Start growing / Mark ready actions.
 */
@Composable
internal fun CustomRequestsHomeCard(
    requests: List<PlantRequestItem>,
    isOnline: Boolean,
    busy: Boolean,
    onUpdateStatus: (requestId: String, nextStatus: String, message: String) -> Unit,
    onSeeAll: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val openReqs = requests.filter {
        it.status.trim().lowercase() in setOf("requested", "confirmed", "growing", "ready")
    }.take(3)
    if (openReqs.isEmpty()) return

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Yard, null, tint = AccentGreen, modifier = Modifier.size(20.dp))
                    Text("Custom plant requests", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                TextButton(onClick = onSeeAll) { Text("See all") }
            }
            openReqs.forEachIndexed { idx, req ->
                val st = req.status.trim().lowercase()
                val tint = when (st) {
                    "requested" -> Sun
                    "confirmed" -> Color(0xFF0284C7)
                    "growing" -> colors.primary
                    else -> AccentGreen
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${req.crop}${if (req.variety.isNotBlank()) " - ${req.variety}" else ""}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${req.farmerName} · ${req.quantity} plants · ${st.replaceFirstChar(Char::uppercase)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val (actionLbl, nextSt, msg) = when (st) {
                        "requested" -> Triple("Accept", "confirmed", "Request accepted.")
                        "confirmed" -> Triple("Start growing", "growing", "Started growing seedlings.")
                        "growing" -> Triple("Mark ready", "ready", "Seedlings are ready.")
                        else -> Triple("Delivered", "delivered", "Seedlings delivered.")
                    }
                    Surface(
                        onClick = { if (isOnline && !busy) onUpdateStatus(req.id, nextSt, msg) },
                        enabled = isOnline && !busy,
                        shape = RoundedCornerShape(99.dp),
                        color = tint.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = actionLbl,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                if (idx < openReqs.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
            }
        }
    }
}

/**
 * Live Batches quick-hub card mirroring the upgraded Batches screen:
 * Active counts, stage pills, 1-tap Move -> Next stage, and exact Batch Detail navigation.
 */
@Composable
internal fun BatchesLiveHubCard(
    batches: List<NurseryBatch>,
    updatingBatchId: String?,
    isOnline: Boolean,
    onOpenBatches: () -> Unit,
    onOpenBatchDetail: (String) -> Unit,
    onScanTray: () -> Unit,
    onAdvanceStage: (NurseryBatch, String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(InsightsLocale)
    val active = batches.filter { !it.isSample && it.status.trim().lowercase() == "active" }
    if (active.isEmpty()) return

    val spotlight = active.sortedBy { it.expectedReadyDate ?: "9999-12-31" }.take(3)
    val readyCount = active.count { it.growthStage.trim().lowercase() == "ready" }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Grass, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Active batches", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${active.size} active · ${nf.format(active.sumOf { it.plantCount })} plants · $readyCount ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = onOpenBatches) { Text("Manage") }
            }

            spotlight.forEachIndexed { idx, b ->
                val style = stageStyleFor(b.growthStage, b.status)
                val nextStage = nextStageAfter(b.growthStage)
                val isUpdating = updatingBatchId == b.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenBatchDetail(b.id) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${b.crop}${if (b.variety.isNotBlank()) " - ${b.variety}" else ""}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(color = style.badgeBg, shape = RoundedCornerShape(6.dp)) {
                                Text(style.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = style.badgeFg, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Text(
                                text = "${nf.format(b.plantCount)} plants${if (b.shedName.isNotBlank()) " · ${b.shedName}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (nextStage != null) {
                        Surface(
                            onClick = { if (!isUpdating) onAdvanceStage(b, nextStage) },
                            enabled = !isUpdating,
                            shape = RoundedCornerShape(99.dp),
                            color = colors.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (isUpdating) {
                                    CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 2.dp, color = colors.primary)
                                } else {
                                    Text(
                                        text = if (isOnline) "→ ${nextStage.replaceFirstChar(Char::uppercase)}" else "Queue →",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    } else {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                if (idx < spotlight.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onOpenBatches,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Text("Open Batches", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Surface(
                    onClick = onScanTray,
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Tray", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = colors.primary, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Nursery Operations 2x3 quick-launch hub mirroring the Nursery tab tools.
 */
@Composable
internal fun NurseryOperationsHubCard(
    eligibleSchemesCount: Int,
    onOpenTool: (String) -> Unit,
    onOpenSchemes: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tiles = listOf(
        Triple("Daily Ops", "Checklist & logs", Icons.Filled.Checklist) to { onOpenTool("Daily checklist") },
        Triple("Soil Lab", "Media & OCR", Icons.Filled.Science) to { onOpenTool("Soil & Media") },
        Triple("3D Polyhouse", "Digital twin", Icons.Filled.ViewInAr) to { onOpenTool("Digital twin") },
        Triple("AI Quality", "Tray check", Icons.Filled.AutoAwesome) to { onOpenTool("AI Quality") },
        Triple("AI Forecast", "Demand plan", Icons.AutoMirrored.Filled.TrendingUp) to { onOpenTool("Demand forecast") },
        Triple(
            "Schemes",
            if (eligibleSchemesCount > 0) "$eligibleSchemesCount eligible" else "Check subsidy",
            Icons.Filled.AccountBalance,
        ) to onOpenSchemes,
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Nursery workspace", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            tiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (meta, action) ->
                        Surface(
                            onClick = action,
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = colors.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(meta.third, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(meta.first, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(meta.second, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Customer Reviews pulse card on Home linking directly to Market -> Reviews.
 */
@Composable
internal fun ReviewsPulseHomeCard(
    reviews: List<NurseryReviewItem>,
    onOpenReviews: () -> Unit,
) {
    if (reviews.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val avg = reviews.map { it.rating }.average()
    val unreplied = reviews.count { it.reply.isNullOrBlank() }
    val latest = reviews.first()

    Card(
        onClick = onOpenReviews,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(20.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f ★ · %d review%s", avg, reviews.size, if (reviews.size != 1) "s" else ""),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (unreplied > 0) {
                    Surface(color = Sun.copy(alpha = 0.2f), shape = RoundedCornerShape(99.dp)) {
                        Text(
                            text = "$unreplied need reply",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF8C5A00),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Text(
                text = "\"${latest.comment.ifBlank { "Great seedlings!" }}\" — ${latest.reviewerName}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
                progress = { (avg / 5.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                color = Sun,
                trackColor = colors.outlineVariant.copy(alpha = 0.5f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}
