package co.ke.emun.feature.profilecustomer.domain.repository

import co.ke.emun.feature.profilecustomer.domain.model.CustomerProfile

interface CustomerProfileRepository {
    suspend fun getOwnProfile(): Result<CustomerProfile>

    suspend fun updateDefaultAddress(
        addressText: String,
        lat: Double?,
        lng: Double?,
    ): Result<Unit>
}
