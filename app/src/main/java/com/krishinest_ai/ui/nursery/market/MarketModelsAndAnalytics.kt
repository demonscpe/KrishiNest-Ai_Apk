package com.krishinest_ai.ui.nursery.market

import androidx.compose.ui.graphics.Color
import com.krishinest_ai.data.MarketplaceOrder
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryReviewItem
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MarketRange(val label: String, val days: Int) {
    D7("7 days", 7),
    D30("30 days", 30),
    M3("3 months", 90),
    SEASON("Season", 180),
}

data class CropRevenueSlice(
    val crop: String,
    val revenue: Double,
    val plants: Int,
    val color: Color,
)

data class MonthlyOrderBar(
    val label: String,
    val count: Int,
    val revenue: Double,
)

data class StockDemandWarning(
    val crop: String,
    val listingId: String,
    val plantsLeft: Int,
    val openOrders: Int,
)

data class MarketInsightsSnapshot(
    val revenueTotal: Double,
    val deltaPercent: Int,
    val sparkline: List<Float>,
    val ordersCount: Int,
    val plantsSold: Int,
    val avgRating: Double?,
    val reviewCount: Int,
    val fulfilmentRatePct: Int,
    val monthlyTrend: List<MonthlyOrderBar>,
    val revenueByCrop: List<CropRevenueSlice>,
    val topCrops: List<CropRevenueSlice>,
    val requestedCount: Int,
    val confirmedOrActiveCount: Int,
    val readyCount: Int,
    val deliveredCount: Int,
    val cancelledOrRejectedCount: Int,
    val onlineUnpaidAmount: Double,
    val cashToCollectAmount: Double,
    val stockWarnings: List<StockDemandWarning>,
    val smartTips: List<String>,
)

private val CROP_CHART_PALETTE = listOf(
    Color(0xFF0A5030),
    Color(0xFF4CAF50),
    Color(0xFFF59E0B),
    Color(0xFF0284C7),
    Color(0xFF8B5CF6),
)

private fun parseOrderDate(iso: String): LocalDate? {
    if (iso.isBlank()) return null
    runCatching { return Instant.parse(iso).atZone(ZoneOffset.UTC).toLocalDate() }
    return runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()
}

fun computeMarketInsights(state: NurseryHomeState, range: MarketRange): MarketInsightsSnapshot {
    val today = LocalDate.now()
    val start = today.minusDays(range.days.toLong() - 1)
    val prevStart = start.minusDays(range.days.toLong())

    val currentOrders = state.allOrders.filter { o ->
        val d = parseOrderDate(o.createdAt) ?: today
        !d.isBefore(start) && !d.isAfter(today)
    }
    val prevOrders = state.allOrders.filter { o ->
        val d = parseOrderDate(o.createdAt) ?: return@filter false
        !d.isBefore(prevStart) && d.isBefore(start)
    }

    val revenueEligible = currentOrders.filter { it.status !in setOf("cancelled", "rejected") }
    val prevRevenueEligible = prevOrders.filter { it.status !in setOf("cancelled", "rejected") }
    val revenueTotal = revenueEligible.sumOf { it.totalAmount }
    val prevRevenue = prevRevenueEligible.sumOf { it.totalAmount }
    val deltaPercent = when {
        prevRevenue > 0.0 -> (((revenueTotal - prevRevenue) / prevRevenue) * 100).toInt()
        revenueTotal > 0.0 -> 100
        else -> 0
    }

    // 7-bucket sparkline across the chosen window
    val bucketDays = (range.days / 7).coerceAtLeast(1)
    val sparkline = (0 until 7).map { idx ->
        val bStart = start.plusDays((idx * bucketDays).toLong())
        val bEnd = if (idx == 6) today else bStart.plusDays((bucketDays - 1).toLong())
        revenueEligible.filter { o ->
            val d = parseOrderDate(o.createdAt) ?: today
            !d.isBefore(bStart) && !d.isAfter(bEnd)
        }.sumOf { it.totalAmount }.toFloat()
    }

    val plantsSold = currentOrders.filter { it.status == "delivered" }.sumOf { it.plants }
    val nonPendingOrders = currentOrders.filter { it.status != "requested" }
    val deliveredCountInRange = currentOrders.count { it.status == "delivered" }
    val fulfilmentRatePct = if (nonPendingOrders.isNotEmpty()) {
        ((deliveredCountInRange.toDouble() / nonPendingOrders.size) * 100).toInt().coerceIn(0, 100)
    } else if (currentOrders.isNotEmpty()) {
        0
    } else {
        100
    }

    val reviewRatings = state.reviews.map { it.rating }
    val avgRating = if (reviewRatings.isNotEmpty()) {
        reviewRatings.average()
    } else {
        val ratedListings = state.listings.mapNotNull { l -> l.averageRating?.let { it to l.reviewCount.coerceAtLeast(1) } }
        if (ratedListings.isNotEmpty()) {
            val totalWeight = ratedListings.sumOf { it.second }
            ratedListings.sumOf { it.first * it.second } / totalWeight.coerceAtLeast(1)
        } else null
    }
    val reviewCount = if (state.reviews.isNotEmpty()) state.reviews.size else state.listings.sumOf { it.reviewCount }

    // 6-month orders trend (all orders so trend is always meaningful)
    val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    val thisYm = YearMonth.from(today)
    val monthlyTrend = (5 downTo 0).map { offset ->
        val ym = thisYm.minusMonths(offset.toLong())
        val matching = state.allOrders.filter { o ->
            val d = parseOrderDate(o.createdAt) ?: return@filter false
            YearMonth.from(d) == ym
        }
        MonthlyOrderBar(
            label = ym.atDay(1).format(monthFmt),
            count = matching.size,
            revenue = matching.filter { it.status !in setOf("cancelled", "rejected") }.sumOf { it.totalAmount },
        )
    }

    // Revenue by crop & top crops
    val byCrop = revenueEligible.groupBy { it.crop.ifBlank { "Seedlings" } }
        .entries
        .mapIndexed { idx, (crop, list) ->
            CropRevenueSlice(
                crop = crop,
                revenue = list.sumOf { it.totalAmount },
                plants = list.sumOf { it.plants },
                color = CROP_CHART_PALETTE[idx % CROP_CHART_PALETTE.size],
            )
        }
        .sortedByDescending { it.revenue }

    val topCrops = byCrop.sortedByDescending { it.plants }

    val activeOrders = state.allOrders.filter { it.status in setOf("requested", "confirmed", "ready") }
    val onlineUnpaidAmount = activeOrders
        .filter { it.paymentOption == "online" && it.paymentStatus !in setOf("paid", "refunded") }
        .sumOf { it.totalAmount }
    val cashToCollectAmount = activeOrders
        .filter { it.paymentOption != "online" && it.paymentStatus !in setOf("paid", "refunded") }
        .sumOf { it.totalAmount }

    val stockWarnings = state.listings
        .filter { l ->
            l.batchStatus == "active" && (l.plantCount <= l.minimumPlants * 3 || (l.openOrders > 0 && l.plantCount < 500))
        }
        .map { StockDemandWarning(it.crop, it.id, it.plantCount, it.openOrders) }

    val smartTips = buildList {
        val listedIds = state.listings.map { it.batchId }.toSet()
        val unlistedReady = state.batches.filter { !it.isSample && it.status == "active" && it.growthStage == "ready" && it.plantCount > 0 && it.id !in listedIds }
        unlistedReady.firstOrNull()?.let { b ->
            add("${b.crop} (${b.variety}) batch is ready (${b.plantCount} plants) but not listed yet.")
        }
        val unreplied = state.reviews.count { it.reply == null }
        if (unreplied > 0) {
            add("$unreplied farmer review${if (unreplied > 1) "s await" else " awaits"} your reply in Reviews.")
        }
        if (cashToCollectAmount > 0) {
            add("Rs ${cashToCollectAmount.toInt()} scheduled for collection at handover.")
        }
        if (stockWarnings.isNotEmpty()) {
            add("${stockWarnings.first().crop} stock is running low (${stockWarnings.first().plantsLeft} left).")
        }
        if (isEmpty()) {
            add("Keep batch plant counts updated after offline sales so listing availability stays accurate.")
        }
    }

    return MarketInsightsSnapshot(
        revenueTotal = revenueTotal,
        deltaPercent = deltaPercent,
        sparkline = sparkline,
        ordersCount = currentOrders.size,
        plantsSold = plantsSold,
        avgRating = avgRating,
        reviewCount = reviewCount,
        fulfilmentRatePct = fulfilmentRatePct,
        monthlyTrend = monthlyTrend,
        revenueByCrop = byCrop.take(5),
        topCrops = topCrops.take(5),
        requestedCount = currentOrders.count { it.status == "requested" },
        confirmedOrActiveCount = currentOrders.count { it.status == "confirmed" },
        readyCount = currentOrders.count { it.status == "ready" },
        deliveredCount = deliveredCountInRange,
        cancelledOrRejectedCount = currentOrders.count { it.status in setOf("cancelled", "rejected") },
        onlineUnpaidAmount = onlineUnpaidAmount,
        cashToCollectAmount = cashToCollectAmount,
        stockWarnings = stockWarnings,
        smartTips = smartTips,
    )
}
