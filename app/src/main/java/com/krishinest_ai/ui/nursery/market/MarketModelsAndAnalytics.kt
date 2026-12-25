package com.krishinest_ai.ui.nursery.market

import androidx.compose.ui.graphics.Color
import com.krishinest_ai.data.MyListing
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.ui.nursery.orders.effectiveOrderStage
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val InsightsIndianLocale: Locale = Locale.forLanguageTag("en-IN")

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
    val listingId: String? = null,
)

data class MonthlyOrderBar(
    val label: String,
    val fullLabel: String,
    val count: Int,
    val revenue: Double,
)

data class StockDemandWarning(
    val crop: String,
    val listingId: String,
    val plantsLeft: Int,
    val openOrders: Int,
)

data class ListingPerformanceRow(
    val listing: MyListing,
    val openOrders: Int,
    val deliveredOrders: Int,
    val totalOrders: Int,
    val revenue: Double,
    val plantsLeft: Int,
    val averageRating: Double?,
    val reviewCount: Int,
    val statusLabel: String,
)

sealed class SmartTipAction {
    data class OpenOrders(val statusFilter: String) : SmartTipAction()
    data object OpenRequests : SmartTipAction()
    data object OpenListings : SmartTipAction()
    data object OpenListingEditor : SmartTipAction()
    data class OpenListingDetail(val listing: MyListing) : SmartTipAction()
    data object OpenReviews : SmartTipAction()
}

data class SmartTipItem(
    val message: String,
    val actionLabel: String,
    val action: SmartTipAction,
)

data class MarketInsightsSnapshot(
    val revenueTotal: Double,
    val deliveredRevenue: Double,
    val avgOrderValue: Double,
    val deltaPercent: Int,
    val sparkline: List<Float>,
    val ordersCount: Int,
    val hasOrdersOutsideRange: Boolean,
    val plantsSold: Int,
    val avgRating: Double?,
    val reviewCount: Int,
    val unrepliedReviewsCount: Int,
    val fulfilmentRatePct: Int?,
    val monthlyTrend: List<MonthlyOrderBar>,
    val revenueByCrop: List<CropRevenueSlice>,
    val topCrops: List<CropRevenueSlice>,
    val requestedCount: Int,
    val confirmedCount: Int,
    val packedCount: Int,
    val dispatchedCount: Int,
    val readyCount: Int,
    val deliveredCount: Int,
    val cancelledOrRejectedCount: Int,
    val onlineUnpaidAmount: Double,
    val cashToCollectAmount: Double,
    val pendingPlantRequestsCount: Int,
    val activePlantRequestsCount: Int,
    val stockWarnings: List<StockDemandWarning>,
    val listingPerformance: List<ListingPerformanceRow>,
    val smartTips: List<SmartTipItem>,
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
    val nf = NumberFormat.getNumberInstance(InsightsIndianLocale)

    val allNormalized = state.allOrders.map { o ->
        Triple(o, o.status.trim().lowercase(), effectiveOrderStage(o))
    }

    val currentOrders = allNormalized.filter { (o, _, _) ->
        val d = parseOrderDate(o.createdAt) ?: today
        !d.isBefore(start) && !d.isAfter(today)
    }
    val prevOrders = allNormalized.filter { (o, _, _) ->
        val d = parseOrderDate(o.createdAt) ?: return@filter false
        !d.isBefore(prevStart) && d.isBefore(start)
    }

    val revenueEligible = currentOrders.filter { (_, st, _) -> st !in setOf("cancelled", "rejected") }
    val prevRevenueEligible = prevOrders.filter { (_, st, _) -> st !in setOf("cancelled", "rejected") }
    val revenueTotal = revenueEligible.sumOf { it.first.totalAmount }
    val deliveredRevenue = currentOrders.filter { (_, st, _) -> st == "delivered" }.sumOf { it.first.totalAmount }
    val avgOrderValue = if (revenueEligible.isNotEmpty()) revenueTotal / revenueEligible.size else 0.0
    val prevRevenue = prevRevenueEligible.sumOf { it.first.totalAmount }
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
        revenueEligible.filter { (o, _, _) ->
            val d = parseOrderDate(o.createdAt) ?: today
            !d.isBefore(bStart) && !d.isAfter(bEnd)
        }.sumOf { it.first.totalAmount }.toFloat()
    }

    val plantsSold = currentOrders.filter { (_, st, _) -> st == "delivered" }.sumOf { it.first.plants }
    val nonPendingOrders = currentOrders.filter { (_, st, _) -> st != "requested" }
    val deliveredCountInRange = currentOrders.count { (_, st, _) -> st == "delivered" }
    val fulfilmentRatePct: Int? = if (nonPendingOrders.isNotEmpty()) {
        ((deliveredCountInRange.toDouble() / nonPendingOrders.size) * 100).toInt().coerceIn(0, 100)
    } else {
        null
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
    val unrepliedReviewsCount = state.reviews.count { it.reply.isNullOrBlank() }

    // 6-month orders trend (all orders so trend is always meaningful)
    val shortMonthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    val fullMonthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    val thisYm = YearMonth.from(today)
    val monthlyTrend = (5 downTo 0).map { offset ->
        val ym = thisYm.minusMonths(offset.toLong())
        val matching = allNormalized.filter { (o, _, _) ->
            val d = parseOrderDate(o.createdAt) ?: return@filter false
            YearMonth.from(d) == ym
        }
        MonthlyOrderBar(
            label = ym.atDay(1).format(shortMonthFmt),
            fullLabel = ym.atDay(1).format(fullMonthFmt),
            count = matching.size,
            revenue = matching.filter { (_, st, _) -> st !in setOf("cancelled", "rejected") }.sumOf { it.first.totalAmount },
        )
    }

    val listingByBatch = state.listings.associateBy { it.batchId }
    val listingByCrop = state.listings.associateBy { it.crop.trim().lowercase() }
    val batchById = state.batches.associateBy { it.id }

    // Revenue by crop & top crops (linked to listing when available)
    val byCrop = revenueEligible.groupBy { it.first.crop.ifBlank { "Seedlings" } }
        .entries
        .mapIndexed { idx, (crop, list) ->
            val linkedListing = list.firstNotNullOfOrNull { (o, _, _) ->
                listingByBatch[o.batchId]
            } ?: listingByCrop[crop.trim().lowercase()]
            CropRevenueSlice(
                crop = crop,
                revenue = list.sumOf { it.first.totalAmount },
                plants = list.sumOf { it.first.plants },
                color = CROP_CHART_PALETTE[idx % CROP_CHART_PALETTE.size],
                listingId = linkedListing?.id,
            )
        }
        .sortedByDescending { it.revenue }

    val topCrops = byCrop.sortedByDescending { it.plants }

    val activeOrders = allNormalized.filter { (_, st, _) -> st in setOf("requested", "confirmed", "ready") }
    val onlineUnpaidAmount = activeOrders
        .filter { (o, _, _) ->
            o.paymentOption.trim().lowercase() == "online" &&
                o.paymentStatus.trim().lowercase() !in setOf("paid", "refunded")
        }
        .sumOf { it.first.totalAmount }
    val cashToCollectAmount = activeOrders
        .filter { (o, _, _) ->
            o.paymentOption.trim().lowercase() != "online" &&
                o.paymentStatus.trim().lowercase() !in setOf("paid", "refunded")
        }
        .sumOf { it.first.totalAmount }

    // Live listing performance enriched from orders + batches + reviews (works online & offline)
    val listingPerformance = state.listings.map { l ->
        val matchingBatch = batchById[l.batchId]
        val matchingOrders = allNormalized.filter { (o, _, _) ->
            (l.id.isNotBlank() && o.listingId == l.id) || (l.batchId.isNotBlank() && o.batchId == l.batchId)
        }
        val liveOpen = matchingOrders.count { (_, st, _) -> st in setOf("requested", "confirmed", "ready") }
        val liveDelivered = matchingOrders.count { (_, st, _) -> st == "delivered" }
        val liveRev = matchingOrders.filter { (_, st, _) -> st !in setOf("cancelled", "rejected") }.sumOf { it.first.totalAmount }
        val livePlantsLeft = matchingBatch?.plantCount ?: l.plantCount
        val liveBatchStatus = matchingBatch?.status?.trim()?.lowercase() ?: l.batchStatus.trim().lowercase()
        val effectiveOpen = if (matchingOrders.isNotEmpty()) liveOpen else l.openOrders
        val effectiveDelivered = if (matchingOrders.isNotEmpty()) liveDelivered else l.deliveredOrders
        val statusLabel = when {
            liveBatchStatus != "active" && liveBatchStatus.isNotBlank() -> "Batch closed"
            livePlantsLeft <= 0 -> "Out of stock"
            l.published -> "Published"
            else -> "Hidden"
        }
        ListingPerformanceRow(
            listing = l,
            openOrders = effectiveOpen,
            deliveredOrders = effectiveDelivered,
            totalOrders = effectiveOpen + effectiveDelivered,
            revenue = liveRev,
            plantsLeft = livePlantsLeft,
            averageRating = l.averageRating,
            reviewCount = l.reviewCount,
            statusLabel = statusLabel,
        )
    }.sortedWith(compareByDescending<ListingPerformanceRow> { it.revenue }.thenByDescending { it.totalOrders })

    val stockWarnings = listingPerformance
        .filter { row ->
            val batchStatus = (batchById[row.listing.batchId]?.status ?: row.listing.batchStatus).trim().lowercase()
            batchStatus == "active" && (row.plantsLeft <= row.listing.minimumPlants.coerceAtLeast(1) * 3 || (row.openOrders > 0 && row.plantsLeft < 500))
        }
        .map { StockDemandWarning(it.listing.crop, it.listing.id, it.plantsLeft, it.openOrders) }

    val pendingPlantRequestsCount = state.plantRequests.count { it.status.trim().lowercase() == "requested" }
    val activePlantRequestsCount = state.plantRequests.count {
        it.status.trim().lowercase() in setOf("confirmed", "growing", "ready")
    }

    val smartTips = buildList {
        val listedIds = state.listings.map { it.batchId }.toSet()
        val unlistedReady = state.batches.filter {
            !it.isSample &&
                it.status.trim().lowercase() == "active" &&
                it.growthStage.trim().lowercase() == "ready" &&
                it.plantCount > 0 &&
                it.id !in listedIds
        }
        unlistedReady.firstOrNull()?.let { b ->
            add(
                SmartTipItem(
                    message = "${b.crop}${if (b.variety.isNotBlank()) " (${b.variety})" else ""} batch is ready (${nf.format(b.plantCount)} plants) and not listed yet.",
                    actionLabel = "Create listing",
                    action = SmartTipAction.OpenListingEditor,
                ),
            )
        }
        if (pendingPlantRequestsCount > 0) {
            add(
                SmartTipItem(
                    message = "$pendingPlantRequestsCount custom plant request${if (pendingPlantRequestsCount > 1) "s wait" else " waits"} for your confirmation.",
                    actionLabel = "Review",
                    action = SmartTipAction.OpenRequests,
                ),
            )
        }
        if (unrepliedReviewsCount > 0) {
            add(
                SmartTipItem(
                    message = "$unrepliedReviewsCount farmer review${if (unrepliedReviewsCount > 1) "s await" else " awaits"} your reply.",
                    actionLabel = "Reply",
                    action = SmartTipAction.OpenReviews,
                ),
            )
        }
        if (cashToCollectAmount > 0) {
            add(
                SmartTipItem(
                    message = "₹${nf.format(cashToCollectAmount.toLong())} scheduled for collection at handover.",
                    actionLabel = "View orders",
                    action = SmartTipAction.OpenOrders("ready"),
                ),
            )
        }
        stockWarnings.firstOrNull()?.let { w ->
            state.listings.find { it.id == w.listingId }?.let { listing ->
                add(
                    SmartTipItem(
                        message = "${w.crop} stock is running low (${nf.format(w.plantsLeft)} left).",
                        actionLabel = "Open listing",
                        action = SmartTipAction.OpenListingDetail(listing),
                    ),
                )
            }
        }
        if (isEmpty()) {
            add(
                SmartTipItem(
                    message = "Keep batch plant counts updated after offline sales so listing availability stays accurate.",
                    actionLabel = "Listings",
                    action = SmartTipAction.OpenListings,
                ),
            )
        }
    }

    return MarketInsightsSnapshot(
        revenueTotal = revenueTotal,
        deliveredRevenue = deliveredRevenue,
        avgOrderValue = avgOrderValue,
        deltaPercent = deltaPercent,
        sparkline = sparkline,
        ordersCount = currentOrders.size,
        hasOrdersOutsideRange = currentOrders.isEmpty() && allNormalized.isNotEmpty(),
        plantsSold = plantsSold,
        avgRating = avgRating,
        reviewCount = reviewCount,
        unrepliedReviewsCount = unrepliedReviewsCount,
        fulfilmentRatePct = fulfilmentRatePct,
        monthlyTrend = monthlyTrend,
        revenueByCrop = byCrop.take(5),
        topCrops = topCrops.take(5),
        requestedCount = currentOrders.count { (_, st, _) -> st == "requested" },
        confirmedCount = currentOrders.count { (_, st, stage) -> st == "confirmed" && stage !in setOf("packed", "dispatched") },
        packedCount = currentOrders.count { (_, st, stage) -> st == "confirmed" && stage == "packed" },
        dispatchedCount = currentOrders.count { (_, st, stage) -> st == "confirmed" && stage == "dispatched" },
        readyCount = currentOrders.count { (_, st, _) -> st == "ready" },
        deliveredCount = deliveredCountInRange,
        cancelledOrRejectedCount = currentOrders.count { (_, st, _) -> st in setOf("cancelled", "rejected") },
        onlineUnpaidAmount = onlineUnpaidAmount,
        cashToCollectAmount = cashToCollectAmount,
        pendingPlantRequestsCount = pendingPlantRequestsCount,
        activePlantRequestsCount = activePlantRequestsCount,
        stockWarnings = stockWarnings,
        listingPerformance = listingPerformance,
        smartTips = smartTips,
    )
}
