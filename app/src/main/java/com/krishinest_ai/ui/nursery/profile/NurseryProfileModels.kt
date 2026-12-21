package com.krishinest_ai.ui.nursery.profile

/**
 * Full editable nursery profile mirroring Backend/app/modules/users/schemas.py (NurseryDetails + UserProfileResponse).
 */
data class FullNurseryProfile(
    val uid: String = "",
    val email: String = "",
    val verified: Boolean = false,
    val verificationStatus: String = "unverified", // unverified | pending | approved | rejected
    val verificationReason: String? = null,
    val verifiedAt: String? = null,
    val nurseryName: String = "",
    val ownerName: String = "",
    val registrationNumber: String = "",
    val yearsInOperation: Int = 0,
    val nurseryType: String = "both", // retail | wholesale | both
    val categories: List<String> = listOf("vegetable"),
    val specialties: String = "",
    val productionCapacity: Int = 0,
    val capacityPeriod: String = "season", // month | season
    val addressLine: String = "",
    val villageTown: String = "",
    val mandalTaluk: String = "",
    val district: String = "",
    val state: String = "",
    val pinCode: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val phoneNumber: String = "",
    val whatsappNumber: String = "",
    val operatingHours: String = "",
    val deliveryAvailable: Boolean = false,
    val deliveryRadiusKm: Double? = null,
    val facilities: String = "",
    val photoFileIds: List<String> = emptyList(),
    val documentFileIds: List<String> = emptyList(),
)

data class ProfileSettingsState(
    val lowDataMode: Boolean = false,
    val notifMaster: Boolean = true,
    val notifOrders: Boolean = true,
    val notifMessages: Boolean = true,
    val notifLowStock: Boolean = true,
    val notifAlerts: Boolean = true,
)
