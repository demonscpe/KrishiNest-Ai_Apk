package com.krishinest_ai.ui.nursery.market

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.Sun
import java.text.NumberFormat
import java.util.Locale

private val IndianLocale: Locale = Locale.forLanguageTag("en-IN")

@Composable
fun MarketInsightsTab(
    state: NurseryHomeState,
    onOpenOrders: () -> Unit,
    onOpenListings: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenListingDetail: (MyListing) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nf = NumberFormat.getNumberInstance(IndianLocale)
    var range by rememberSaveable { mutableStateOf(MarketRange.D30) }
    val snap = remember(state.allOrders, state.listings, state.reviews, state.batches, range) {
        computeMarketInsights(state, range)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Modern Segmented Date Range Control
        item {
            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MarketRange.entries.forEach { r ->
                        val selected = range == r
                        Surface(
                            color = if (selected) colors.surface else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { range = r },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = r.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) EmeraldPrimary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hero Revenue card with gradient, trend badge & sparkline
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenOrders),
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Revenue · ${range.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Surface(
                            color = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4).copy(alpha = 0.22f) else Color(0xFFFCA5A5).copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (snap.deltaPercent >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4) else Color(0xFFFCA5A5),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${if (snap.deltaPercent >= 0) "+" else ""}${snap.deltaPercent}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4) else Color(0xFFFCA5A5),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "₹${nf.format(snap.revenueTotal.toLong())}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text(
                                text = "vs prior ${range.label.lowercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        SparklineCanvas(
                            values = snap.sparkline,
                            lineColor = Color(0xFF9BF0B4),
                            modifier = Modifier.width(108.dp).height(46.dp),
                        )
                    }
                }
            }
        }

        // 2x2 KPI Grid with circular icon badges
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MarketKpiCard(
                        title = "Orders",
                        value = nf.format(snap.ordersCount),
                        subtitle = "See orders",
                        icon = Icons.Filled.ReceiptLong,
                        tint = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenOrders,
                    )
                    MarketKpiCard(
                        title = "Plants sold",
                        value = nf.format(snap.plantsSold),
                        subtitle = "Delivered",
                        icon = Icons.Filled.LocalShipping,
                        tint = AccentGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenOrders,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MarketKpiCard(
                        title = "Avg rating",
                        value = snap.avgRating?.let { String.format(Locale.US, "%.1f ★", it) } ?: "—",
                        subtitle = "${snap.reviewCount} review${if (snap.reviewCount != 1) "s" else ""}",
                        icon = Icons.Filled.Star,
                        tint = Sun,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenReviews,
                    )
                    MarketKpiCard(
                        title = "Fulfilment",
                        value = "${snap.fulfilmentRatePct}%",
                        subtitle = "On confirmed",
                        icon = Icons.Filled.CheckCircle,
                        tint = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenOrders,
                    )
                }
            }
        }

        // Pending Money Highlight Strip
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                onClick = onOpenOrders,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.AccountBalanceWallet, null, tint = colors.primary, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Pending payments", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "Online unpaid ₹${nf.format(snap.onlineUnpaidAmount.toLong())} · Cash ₹${nf.format(snap.cashToCollectAmount.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
                }
            }
        }

        // Orders Trend (6 months rounded bar chart with highlighted peak)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Orders trend", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("Last 6 months", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                        TextButton(onClick = onOpenOrders) { Text("View all") }
                    }
                    val maxCnt = (snap.monthlyTrend.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(126.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        snap.monthlyTrend.forEach { bar ->
                            val isPeak = bar.count > 0 && bar.count == maxCnt
                            val frac = (bar.count.toFloat() / maxCnt.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            ) {
                                Text(
                                    text = if (bar.count > 0) bar.count.toString() else "",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isPeak) EmeraldPrimary else colors.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .fillMaxHeight(frac * 0.7f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isPeak -> EmeraldPrimary
                                                bar.count > 0 -> AccentGreen.copy(alpha = 0.55f)
                                                else -> colors.outlineVariant.copy(alpha = 0.5f)
                                            },
                                        ),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = bar.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isPeak) colors.onSurface else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Revenue by Crop (Donut with center total)
        if (snap.revenueByCrop.isNotEmpty()) {
            item {
                val totalRev = snap.revenueByCrop.sumOf { it.revenue }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Revenue by crop", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                                DonutChartCanvas(slices = snap.revenueByCrop, modifier = Modifier.size(120.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("₹${nf.format(totalRev.toLong())}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("${snap.revenueByCrop.size} crops", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                snap.revenueByCrop.forEach { slice ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(10.dp).background(slice.color, CircleShape))
                                        Text(slice.crop, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text("₹${nf.format(slice.revenue.toLong())}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Selling Crops
        if (snap.topCrops.isNotEmpty()) {
            item {
                val maxPlants = (snap.topCrops.maxOfOrNull { it.plants } ?: 1).coerceAtLeast(1)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Top selling crops", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        snap.topCrops.forEach { c ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.crop, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${nf.format(c.plants)} plants", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { (c.plants.toFloat() / maxPlants).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                                    color = c.color,
                                    trackColor = colors.outlineVariant.copy(alpha = 0.55f),
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Order Status Mix
        item {
            val total = (snap.requestedCount + snap.confirmedOrActiveCount + snap.readyCount + snap.deliveredCount + snap.cancelledOrRejectedCount).coerceAtLeast(1)
            val segments = listOf(
                Triple("New", snap.requestedCount, Sun),
                Triple("Confirmed", snap.confirmedOrActiveCount, Color(0xFF0284C7)),
                Triple("Ready", snap.readyCount, AccentGreen),
                Triple("Delivered", snap.deliveredCount, EmeraldPrimary),
                Triple("Cancelled", snap.cancelledOrRejectedCount, colors.error),
            )
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Order status mix", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(99.dp))) {
                        segments.filter { it.second > 0 }.forEach { (_, count, col) ->
                            Box(Modifier.weight(count.toFloat() / total).fillMaxHeight().background(col))
                        }
                        if (segments.all { it.second == 0 }) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight().background(colors.outlineVariant.copy(alpha = 0.5f)))
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        segments.forEach { (label, count, col) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(8.dp).background(col, CircleShape))
                                Text("$label ($count)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Stock vs Demand warnings
        if (snap.stockWarnings.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Sun.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, Sun.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.WarningAmber, null, tint = Sun)
                            Text("Stock vs Demand", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        snap.stockWarnings.forEach { w ->
                            Surface(
                                onClick = { state.listings.find { it.id == w.listingId }?.let(onOpenListingDetail) },
                                color = colors.surface.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${w.crop}: ${nf.format(w.plantsLeft)} left · ${w.openOrders} open order${if (w.openOrders != 1) "s" else ""}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Listing Performance table
        if (state.listings.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Listing performance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            TextButton(onClick = onOpenListings) { Text("All listings") }
                        }
                        state.listings.take(6).forEachIndexed { idx, l ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenListingDetail(l) }
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${l.crop} ${l.variety}".trim(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${l.openOrders + l.deliveredOrders} orders · ${l.computedStatus.replace("_", " ")}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                Surface(
                                    color = Sun.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = l.averageRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                            if (idx < state.listings.take(6).lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // Smart Tips
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer.copy(alpha = 0.65f)),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = EmeraldPrimary, shape = CircleShape, modifier = Modifier.size(28.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Lightbulb, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("Smart tips", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                    }
                    snap.smartTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = tint.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.onSurface)
                Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.onSurfaceVariant)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
            }
        }
    }
}

@Composable
private fun SparklineCanvas(values: List<Float>, lineColor: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val pts = if (values.size >= 2) values else listOf(0f, 0f)
        val max = (pts.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val min = pts.minOrNull() ?: 0f
        val span = (max - min).coerceAtLeast(1f)
        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
        val path = Path()
        pts.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = (v - min) / span
            val y = size.height - (norm * (size.height - 8f) + 4f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = lineColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    }
}

@Composable
private fun DonutChartCanvas(slices: List<CropRevenueSlice>, modifier: Modifier) {
    val total = slices.sumOf { it.revenue }.coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val stroke = 24f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        var startAngle = -90f
        slices.forEach { s ->
            val sweep = ((s.revenue / total) * 360.0).toFloat()
            drawArc(
                color = s.color,
                startAngle = startAngle,
                sweepAngle = (sweep - 3f).coerceAtLeast(1.5f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            startAngle += sweep
        }
    }
}
