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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Date range chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MarketRange.entries.forEach { r ->
                    FilterChip(selected = range == r, onClick = { range = r }, label = { Text(r.label) })
                }
            }
        }

        // Hero Revenue card with gradient & sparkline
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenOrders),
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Revenue (${range.label})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Rs ${nf.format(snap.revenueTotal.toLong())}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = if (snap.deltaPercent >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                    contentDescription = null,
                                    tint = if (snap.deltaPercent >= 0) Color(0xFF9BF0B4) else Color(0xFFFCA5A5),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${if (snap.deltaPercent >= 0) "+" else ""}${snap.deltaPercent}% vs prior ${range.label.lowercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                        SparklineCanvas(
                            values = snap.sparkline,
                            lineColor = Color(0xFF9BF0B4),
                            modifier = Modifier.width(108.dp).height(44.dp),
                        )
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MarketKpiCard("Orders", nf.format(snap.ordersCount), "See orders", Modifier.weight(1f), onOpenOrders)
                    MarketKpiCard("Plants sold", nf.format(snap.plantsSold), "Delivered", Modifier.weight(1f), onOpenOrders)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MarketKpiCard(
                        "Avg rating",
                        snap.avgRating?.let { String.format(Locale.US, "%.1f ★", it) } ?: "—",
                        "${snap.reviewCount} review${if (snap.reviewCount != 1) "s" else ""}",
                        Modifier.weight(1f),
                        onOpenReviews,
                    )
                    MarketKpiCard("Fulfilment rate", "${snap.fulfilmentRatePct}%", "On confirmed", Modifier.weight(1f), onOpenOrders)
                }
            }
        }

        // 1. Orders Trend (6 months bar chart)
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Orders trend (6 months)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        TextButton(onClick = onOpenOrders) { Text("See orders") }
                    }
                    val maxCnt = (snap.monthlyTrend.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        snap.monthlyTrend.forEach { bar ->
                            val frac = (bar.count.toFloat() / maxCnt.toFloat()).coerceIn(0.06f, 1f)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Text(bar.count.toString(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .fillMaxHeight(frac * 0.72f)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (bar.count > 0) colors.primary else colors.outlineVariant),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(bar.label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 2. Revenue by Crop (Donut) + 3. Top Selling Crops
        if (snap.revenueByCrop.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Revenue by crop", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            DonutChartCanvas(slices = snap.revenueByCrop, modifier = Modifier.size(116.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                snap.revenueByCrop.forEach { slice ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(10.dp).background(slice.color, CircleShape))
                                        Text(slice.crop, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text("Rs ${nf.format(slice.revenue.toLong())}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (snap.topCrops.isNotEmpty()) {
            item {
                val maxPlants = (snap.topCrops.maxOfOrNull { it.plants } ?: 1).coerceAtLeast(1)
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Top selling crops", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        snap.topCrops.forEach { c ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.crop, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("${nf.format(c.plants)} plants", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { (c.plants.toFloat() / maxPlants).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                                    color = c.color,
                                    trackColor = colors.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Order Status Mix
        item {
            val total = (snap.requestedCount + snap.confirmedOrActiveCount + snap.readyCount + snap.deliveredCount + snap.cancelledOrRejectedCount).coerceAtLeast(1)
            val segments = listOf(
                Triple("Requested", snap.requestedCount, Sun),
                Triple("Confirmed", snap.confirmedOrActiveCount, Color(0xFF0284C7)),
                Triple("Ready", snap.readyCount, AccentGreen),
                Triple("Delivered", snap.deliveredCount, EmeraldPrimary),
                Triple("Cancelled", snap.cancelledOrRejectedCount, colors.error),
            )
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Order status mix", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
                        segments.filter { it.second > 0 }.forEach { (_, count, col) ->
                            Box(Modifier.weight(count.toFloat() / total).fillMaxHeight().background(col))
                        }
                        if (segments.all { it.second == 0 }) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight().background(colors.outlineVariant))
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        segments.forEach { (label, count, col) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).background(col, CircleShape))
                                Text("$label ($count)", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 5. Pending Money
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outlineVariant),
                onClick = onOpenOrders,
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.AccountBalanceWallet, null, tint = colors.primary, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Pending payments", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Unpaid online: Rs ${nf.format(snap.onlineUnpaidAmount.toLong())}  ·  Collect at nursery: Rs ${nf.format(snap.cashToCollectAmount.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 6. Stock vs Demand warnings
        if (snap.stockWarnings.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Sun.copy(alpha = 0.12f)), border = BorderStroke(1.dp, Sun.copy(alpha = 0.45f))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.WarningAmber, null, tint = Sun)
                            Text("Stock vs Demand", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        snap.stockWarnings.forEach { w ->
                            Text(
                                text = "• ${w.crop}: ${nf.format(w.plantsLeft)} plants left · ${w.openOrders} open order${if (w.openOrders != 1) "s" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.clickable { state.listings.find { it.id == w.listingId }?.let(onOpenListingDetail) },
                            )
                        }
                    }
                }
            }
        }

        // 7. Listing Performance table
        if (state.listings.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.surface), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Listing performance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            TextButton(onClick = onOpenListings) { Text("All listings") }
                        }
                        state.listings.take(6).forEachIndexed { idx, l ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenListingDetail(l) }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${l.crop} ${l.variety}".trim(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${l.openOrders + l.deliveredOrders} orders · ${l.computedStatus.replace("_", " ")}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Star, null, tint = Sun, modifier = Modifier.size(14.dp))
                                    Text(l.averageRating?.let { String.format(Locale.US, "%.1f", it) } ?: "—", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (idx < state.listings.take(6).lastIndex) HorizontalDivider(color = colors.outlineVariant)
                        }
                    }
                }
            }
        }

        // 8. Smart Tips + Phase 2 note
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colors.primaryContainer.copy(alpha = 0.7f))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Lightbulb, null, tint = colors.primary)
                        Text("Smart tips", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.primary)
                    }
                    snap.smartTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                    }
                }
            }
        }

        item {
            Surface(color = colors.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Phase 2 metrics (Listing views, enquiry-to-order conversion, repeat farmer rate) will appear once analytics telemetry endpoint is enabled.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun MarketKpiCard(title: String, value: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.primary)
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
        drawPath(path = path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun DonutChartCanvas(slices: List<CropRevenueSlice>, modifier: Modifier) {
    val total = slices.sumOf { it.revenue }.coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val stroke = 26f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        var startAngle = -90f
        slices.forEach { s ->
            val sweep = ((s.revenue / total) * 360.0).toFloat()
            drawArc(
                color = s.color,
                startAngle = startAngle,
                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
            )
            startAngle += sweep
        }
    }
}
