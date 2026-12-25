package com.krishinest_ai.data

import com.krishinest_ai.backend.NurseryBackendService

/**
 * Compatibility facade delegating to [com.krishinest_ai.backend.NurseryBackendService].
 */
class NurseryApi(
    private val service: NurseryBackendService = NurseryBackendService(),
) {
    suspend fun getProfileMeta(token: String) = service.getProfileMeta(token)
    suspend fun getBatches(token: String) = service.listBatches(token)
    suspend fun getSheds(token: String) = service.listSheds(token)
    suspend fun createShed(token: String, name: String, capacity: Int, structureType: String, sections: List<String>) =
        service.createShed(token, name, capacity, structureType, sections)
    suspend fun getSeeds(token: String) = service.listSeedLots(token)
    suspend fun getIssues(token: String) = service.listIssues(token)
    suspend fun getOrders(token: String) = service.listOrders(token)
    suspend fun getMyListings(token: String) = service.listMyListings(token)
    suspend fun getPlantRequests(token: String) = service.listPlantRequests(token)
    suspend fun getAlerts(token: String) = service.listAlerts(token)
    suspend fun updateOrderStatus(
        token: String,
        orderId: String,
        status: String,
        reason: String = "",
        cashCollected: Boolean = false,
    ): ApiResult<MarketplaceOrder> = service.updateOrderStatus(token, orderId, status, reason, cashCollected)

    suspend fun toggleListingVisibility(token: String, batchId: String, published: Boolean) =
        service.toggleListingVisibility(token, batchId, published)

    suspend fun markAlertRead(token: String, alertId: String) = service.markAlertRead(token, alertId)
    suspend fun markAllAlertsRead(token: String) = service.markAllAlertsRead(token)
    suspend fun deleteAlert(token: String, alertId: String) = service.deleteAlert(token, alertId)
    suspend fun clearAllAlerts(token: String) = service.clearAllAlerts(token)
    suspend fun evaluateSchemes(token: String) = service.evaluateSchemes(token)

    suspend fun createBatch(
        token: String,
        crop: String,
        variety: String,
        sowingDate: String,
        seedQty: Int,
        germinated: Int,
        plantCount: Int,
        stage: String,
        shedId: String,
        section: String,
    ) = service.createBatch(
        token = token,
        crop = crop,
        variety = variety,
        sowingDate = sowingDate,
        seedQty = seedQty,
        germinated = germinated,
        plantCount = plantCount,
        stage = stage,
        shedId = shedId,
        section = section,
    )

    suspend fun createSeedLot(
        token: String,
        crop: String,
        variety: String,
        category: String,
        quantity: Double,
        unit: String,
        lowStockThreshold: Double?,
        supplier: String = "",
        lotNumber: String = "",
        expiryDate: String? = null,
        grade: String = "ungraded",
        gradeCheckedOn: String? = null,
        gradeNotes: String = "",
    ) = service.createSeedLot(
        token = token,
        crop = crop,
        variety = variety,
        category = category,
        quantity = quantity,
        unit = unit,
        lowStockThreshold = lowStockThreshold,
        supplier = supplier,
        lotNumber = lotNumber,
        expiryDate = expiryDate,
        grade = grade,
        gradeCheckedOn = gradeCheckedOn,
        gradeNotes = gradeNotes,
    )

    suspend fun deleteSeedLot(token: String, lotId: String, revision: Int) =
        service.deleteSeedLot(token, lotId, revision)

    suspend fun updateSeedLotQuantity(token: String, lot: SeedLot, newQuantity: Double) =
        service.updateSeedLotQuantity(token, lot, newQuantity)

    suspend fun fetchWeather(lat: Double?, lng: Double?) = service.fetchWeather(lat, lng)
}
