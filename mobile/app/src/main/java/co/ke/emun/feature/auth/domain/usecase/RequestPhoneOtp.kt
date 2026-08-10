package co.ke.emun.feature.auth.domain.usecase

import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/** Business rule lives here, not in the ViewModel or the repository impl:
 * a phone number must be a plausible Kenyan E.164 number before we spend an
 * OTP send on it (Supabase Auth's own SMS-provider rate limit is the second
 * line of defense, not the first). */
class RequestPhoneOtp @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(phoneNumber: String, role: UserRole, fullName: String): Result<Unit> {
        if (!KENYAN_E164.matches(phoneNumber)) {
            return Result.failure(IllegalArgumentException("Enter a valid Kenyan phone number"))
        }
        if (fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your name"))
        }
        return authRepository.requestPhoneOtp(phoneNumber, role, fullName.trim())
    }

    private companion object {
        // Kenyan mobile numbers: +254 7XX XXX XXX (older ranges) or +254 1XX XXX XXX
        // (newer ranges opened once the 07xx block filled up).
        val KENYAN_E164 = Regex("^\\+254[17]\\d{8}$")
    }
}
