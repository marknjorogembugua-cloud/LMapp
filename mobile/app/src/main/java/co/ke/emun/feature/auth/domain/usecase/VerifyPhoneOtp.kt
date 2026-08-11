package co.ke.emun.feature.auth.domain.usecase

import co.ke.emun.feature.auth.domain.model.AuthSession
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyPhoneOtp @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(verificationId: String, code: String): Result<AuthSession> {
        if (code.length != 6 || code.any { !it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit code"))
        }
        return authRepository.verifyPhoneOtp(verificationId, code)
    }
}
