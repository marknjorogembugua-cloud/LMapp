package co.ke.emun.feature.profilecustomer.domain.usecase

import co.ke.emun.feature.profilecustomer.domain.repository.CustomerProfileRepository
import javax.inject.Inject

class UpdateCustomerDefaultAddress @Inject constructor(
    private val repository: CustomerProfileRepository,
) {
    suspend operator fun invoke(addressText: String, lat: Double?, lng: Double?): Result<Unit> {
        if (addressText.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter an address"))
        }
        return repository.updateDefaultAddress(addressText.trim(), lat, lng)
    }
}
