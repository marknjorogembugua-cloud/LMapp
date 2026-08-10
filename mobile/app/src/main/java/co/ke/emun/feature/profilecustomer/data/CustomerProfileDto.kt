package co.ke.emun.feature.profilecustomer.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// snake_case @SerialName mappings mirror the Postgres column names in
// backend/supabase/migrations/0002_users_and_profiles.sql directly — Postgrest
// returns/accepts JSON keyed by the actual column names, not a REST-specific shape.

@Serializable
data class UserWithCustomerProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("customer_profiles") val customerProfile: CustomerProfileDto? = null,
)

@Serializable
data class CustomerProfileDto(
    @SerialName("default_address_text") val defaultAddressText: String? = null,
    @SerialName("default_lat") val defaultLat: Double? = null,
    @SerialName("default_lng") val defaultLng: Double? = null,
)

@Serializable
data class UpsertCustomerProfileDto(
    @SerialName("user_id") val userId: String,
    @SerialName("default_address_text") val defaultAddressText: String,
    @SerialName("default_lat") val defaultLat: Double?,
    @SerialName("default_lng") val defaultLng: Double?,
)
