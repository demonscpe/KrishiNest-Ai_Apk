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
)

data class NurseryShed(
    val id: String,
    val name: String,
    val structureType: String,
    val capacity: Int,
    val occupied: Int,
    val sections: List<String>,
    val isSample: Boolean,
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
)

data class PlantRequestItem(
    val id: String,
    val crop: String,
    val farmerName: String,
    val quantity: Int,
    val nurseryUnread: Int,
    val status: String,
)

data class AlertItem(
    val id: String,
    val title: String,
    val body: String,
    val read: Boolean,
    val createdAt: String,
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
    val activeBatchesCount: Int = 0,
    val lowStockCount: Int = 0,
    val unreadAlertsCount: Int = 0,
    val attentionItems: List<AttentionItem> = emptyList(),
    val todaysOrders: List<MarketplaceOrder> = emptyList(),
    val allOrders: List<MarketplaceOrder> = emptyList(),
    val sheds: List<NurseryShed> = emptyList(),
    val batches: List<NurseryBatch> = emptyList(),
    val readySoon: List<ReadySoonItem> = emptyList(),
    val seeds: List<SeedLot> = emptyList(),
    val issues: List<NurseryIssue> = emptyList(),
    val listings: List<MyListing> = emptyList(),
    val alerts: List<AlertItem> = emptyList(),
    val messages: List<MessagePreview> = emptyList(),
)
