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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryIssue
import com.krishinest_ai.data.SeedLot
import com.krishinest_ai.ui.nursery.schemes.HorticultureSchemeCatalog
import com.krishinest_ai.ui.nursery.schemes.SchemeEvaluationResult
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Emerald600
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
