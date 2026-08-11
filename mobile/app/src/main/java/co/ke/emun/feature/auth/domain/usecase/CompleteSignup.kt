package co.ke.emun.feature.auth.domain.usecase

import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

class CompleteSignup @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(role: UserRole, fullName: String): Result<Unit> {
        if (fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your name"))
        }
        return authRepository.completeSignup(role, fullName.trim())
    }
}
