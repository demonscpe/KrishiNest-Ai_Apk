package com.krishinest_ai.data

data class NurseryBatch(
    val id: String,
    val batchName: String,
    val crop: String,
    val variety: String,
    val growthStage: String, // sown | germination | seedling | ready
    val plantCount: Int,
    val shedId: String,
    val shedName: String,
    val section: String,
    val status: String, // active | closed
    val isSample: Boolean,
    val expectedReadyDate: String?, // YYYY-MM-DD
    val sowingDate: String?,
    val plantingDate: String? = null,
    val seasonalSuitability: String = "",
    val seedQuantity: Int = plantCount,
    val germinatedCount: Int = plantCount,
    val trayCount: Int? = null,
    val plantsPerTray: Int? = null,
    val seedLotId: String? = null,
    val notes: String = "",
    val revision: Int = 1,
    val photoFileIds: List<String> = emptyList(),
)

data class NurseryShed(
    val id: String,
    val name: String,
    val structureType: String,
    val capacity: Int,
    val occupied: Int,
    val sections: List<String>,
    val isSample: Boolean,
    val photoFileIds: List<String> = emptyList(),
)

data class BatchHistoryEntry(
    val id: String,
    val changedAt: String,
    val summary: String,
    val actorUid: String = "",
    val plantCount: Int = 0,
    val germinatedCount: Int = 0,
    val stage: String = "",
)

data class QualityAssessmentItem(
    val id: String,
    val grade: String,
    val score: Double,
    val summary: String,
    val createdAt: String,
)

data class QueuedMutation(
    val id: String,
    val kind: String, // create_batch | update_batch | create_shed | update_shed | create_seed | update_seed | stock_update | qr_scan | create_issue | order_status
    val targetId: String,
    val payloadJson: String,
    val createdAtMillis: Long,
    val status: String = "pending", // pending | conflict_409
    val conflictMessage: String = "",
)

data class SeedLot(
    val id: String,
    val crop: String,
    val variety: String,
    val category: String,
    val quantity: Double,
    val unit: String, // seeds | kg
    val lowStockThreshold: Double?,
    val expiryDate: String?,
    val supplier: String = "",
    val lotNumber: String = "",
    val grade: String = "ungraded",
    val germinationRate: Double? = null,
    val revision: Int = 1,
) {
    val isLowStock: Boolean
        get() = lowStockThreshold != null && quantity <= lowStockThreshold
}

data class NurseryIssue(
    val id: String,
    val title: String,
    val owner: String,
    val status: String, // open | resolved
)

data class MarketplaceOrder(
    val id: String,
    val requestCode: String,
    val farmerName: String,
    val phone: String,
    val crop: String,
    val variety: String,
    val quantity: Int,
    val unit: String,
    val totalAmount: Double,
    val status: String, // requested | confirmed | ready | delivered | cancelled | rejected
    val fulfilment: String,
    val paymentOption: String,
    val nurseryUnread: Int,
    val createdAt: String,
    val batchId: String = "",
    val listingId: String = "",
    val plants: Int = quantity,
    val unitPrice: Double = 0.0,
    val address: String = "",
    val notes: String = "",
    val paymentStatus: String = if (paymentOption == "online") "unpaid" else "pay_at_nursery",
    val paymentMethod: String = "",
    val paymentReference: String = "",
    val paidAt: String = "",
    val refundedAt: String = "",
    val refundReference: String = "",
    val refundReason: String = "",
    val fulfilmentStage: String = status,
    val fulfilmentTimestamps: Map<String, String> = emptyMap(),
    val trackingNote: String = "",
    val rejectionReason: String = "",
    val cancellationReason: String = "",
    val invoiceNumber: String = "",
    val nurseryContact: String = "",
    val updatedAt: String = createdAt,
    val farmerUnread: Int = 0,
    val nurseryName: String = "",
)

data class MyListing(
    val id: String,
    val batchId: String,
    val crop: String,
    val variety: String,
    val pricePerPlant: Double,
    val plantCount: Int,
    val published: Boolean,
    val computedStatus: String, // published | hidden | out_of_stock | batch_closed
    val section: String = "",
    val space: String = "",
    val plantsPerTray: Int? = null,
    val growthStage: String = "",
    val expectedReadyDate: String? = null,
    val batchStatus: String = "active",
    val pricePerTray: Double? = null,
    val minimumPlants: Int = 1,
    val contact: String = "",
    val openOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val averageRating: Double? = null,
    val reviewCount: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
    val farmerUnread: Int = 0,
    val nurseryName: String = "",
    val rejectionReason: String = "",
)

data class PlantRequestProgressUpdate(
    val status: String,
    val message: String,
    val photoFileIds: List<String> = emptyList(),
    val actorRole: String = "nursery",
    val createdAt: String = "",
)

data class PlantRequestItem(
    val id: String,
    val crop: String,
    val farmerName: String,
    val quantity: Int,
    val nurseryUnread: Int,
    val status: String,
    val variety: String = "",
    val neededWithinDays: Int = 30,
    val notes: String = "",
    val updates: List<PlantRequestProgressUpdate> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = "",
    val farmerUnread: Int = 0,
    val nurseryName: String = "",
    val rejectionReason: String = "",
)

data class NurseryReviewItem(
    val id: String,
    val orderId: String,
    val listingId: String,
    val reviewerName: String,
    val crop: String,
    val rating: Int,
    val comment: String,
    val reply: String? = null,
    val repliedAt: String? = null,
    val createdAt: String = "",
)

data class ThreadMessageItem(
    val id: String,
    val senderRole: String,
    val senderLabel: String,
    val body: String,
    val photoFileIds: List<String> = emptyList(),
    val createdAt: String = "",
)

data class AlertItem(
    val id: String,
    val title: String,
    val body: String,
    val read: Boolean,
    val createdAt: String,
    val type: String = "",
)

data class WeatherSummary(
    val tempC: Int,
    val rainChancePercent: Int,
    val rainTimeLabel: String = "",
    val tip: String,
)

data class AttentionItem(
    val id: String,
    val title: String,
    val targetTab: String, // orders | batches | seeds | issues
    val count: Int = 1,
)

data class ReadySoonItem(
    val batchId: String,
    val crop: String,
    val label: String,
    val daysLeft: Int,
)

data class MessagePreview(
    val id: String,
    val sender: String,
    val summary: String,
    val unreadCount: Int,
)

data class NurseryHomeState(
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOnline: Boolean = true,
    val isSyncedFromServer: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val ordersError: String? = null,
    val shedsError: String? = null,
    val batchesError: String? = null,
    val nurseryName: String = "",
    val ownerName: String = "",
    val verified: Boolean = false,
    val verificationStatus: String = "unverified",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val weather: WeatherSummary? = null,
    val plantsInStock: Int = 0,
    val newOrdersCount: Int = 0,
    val newPlantRequestsCount: Int = 0,
    val activeBatchesCount: Int = 0,
    val lowStockCount: Int = 0,
    val unreadAlertsCount: Int = 0,
    val attentionItems: List<AttentionItem> = emptyList(),
    val todaysOrders: List<MarketplaceOrder> = emptyList(),
    val allOrders: List<MarketplaceOrder> = emptyList(),
    val updatingOrderId: String? = null,
    val sheds: List<NurseryShed> = emptyList(),
    val batches: List<NurseryBatch> = emptyList(),
    val readySoon: List<ReadySoonItem> = emptyList(),
    val seeds: List<SeedLot> = emptyList(),
    val issues: List<NurseryIssue> = emptyList(),
    val listings: List<MyListing> = emptyList(),
    val plantRequests: List<PlantRequestItem> = emptyList(),
    val reviews: List<NurseryReviewItem> = emptyList(),
    val nurseryPublicId: String = "",
    val alerts: List<AlertItem> = emptyList(),
    val messages: List<MessagePreview> = emptyList(),
    val queuedCount: Int = 0,
)
