package com.krishinest_ai.data

sealed class Dest {
    data object Onboarding : Dest()
    data object Welcome : Dest()
    data object FarmerHome : Dest()
    data object NurseryHome : Dest()
    data object Unsupported : Dest()
}

data class AuthTokens(
    val uid: String,
    val email: String,
    val idToken: String,
    val refreshToken: String,
    val expiresInSeconds: Int,
)

data class RefreshedTokens(
    val uid: String,
    val idToken: String,
    val refreshToken: String,
    val expiresInSeconds: Int,
)

data class UserMe(
    val uid: String,
    val email: String?,
    val role: String,
)

data class UserProfile(
    val uid: String,
    val email: String?,
    val emailVerified: Boolean,
    val role: String,
    val status: String,
    val displayName: String?,
    val phoneNumber: String?,
    val preferredLanguage: String,
    val verified: Boolean,
    val verificationStatus: String, // "unverified" | "pending" | "approved" | "rejected"
    val verificationReason: String?,
    val nurseryName: String?,
    val nurseryLocation: String?,
    val nurseryType: String?,
    val nurseryCategories: List<String>,
    val deliveryAvailable: Boolean,
)

data class NurseryDetailsPayload(
    val nurseryName: String,
    val ownerName: String,
    val registrationNumber: String,
    val yearsInOperation: Int,
    val addressLine: String,
    val villageTown: String,
    val mandalTaluk: String,
    val district: String,
    val state: String,
    val pinCode: String,
    val phoneNumber: String,
    val nurseryType: String, // "retail" | "wholesale" | "both"
    val categories: List<String>, // "fruit" | "vegetable" | "ornamental" | "medicinal" | "forest" | "plantation"
    val specialties: String,
    val productionCapacity: Int,
    val capacityPeriod: String, // "month" | "season"
    val deliveryAvailable: Boolean,
    val deliveryRadiusKm: Double?,
)

data class PublicListing(
    val id: String,
    val crop: String,
    val variety: String,
    val nurseryName: String,
    val location: String,
    val verified: Boolean,
    val pricePerPlant: Double,
    val plantCount: Int,
    val growthStage: String,
    val deliveryAvailable: Boolean,
    val rating: Double,
    val reviewCount: Int,
)

data class PublicNursery(
    val id: String,
    val name: String,
    val location: String,
    val verified: Boolean,
    val categories: List<String>,
    val nurseryType: String,
    val deliveryAvailable: Boolean,
    val yearsInOperation: Int?,
    val rating: Double,
    val reviewCount: Int,
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val code: String? = null,
        val statusCode: Int = 0,
        val isRateLimited: Boolean = false,
        val isNetworkError: Boolean = false,
    ) : ApiResult<Nothing>()
}
