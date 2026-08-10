package co.ke.emun.feature.profilecustomer.domain.model

data class CustomerProfile(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val phoneNumber: String?,
    val defaultAddressText: String?,
    val defaultLat: Double?,
    val defaultLng: Double?,
)
