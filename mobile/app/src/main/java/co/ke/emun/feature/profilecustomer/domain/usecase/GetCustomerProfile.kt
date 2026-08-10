package co.ke.emun.feature.profilecustomer.domain.usecase

import co.ke.emun.feature.profilecustomer.domain.model.CustomerProfile
import co.ke.emun.feature.profilecustomer.domain.repository.CustomerProfileRepository
import javax.inject.Inject

class GetCustomerProfile @Inject constructor(
    private val repository: CustomerProfileRepository,
) {
    suspend operator fun invoke(): Result<CustomerProfile> = repository.getOwnProfile()
}
