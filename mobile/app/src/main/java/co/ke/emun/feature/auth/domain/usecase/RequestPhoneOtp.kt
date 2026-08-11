package co.ke.emun.feature.auth.domain.usecase

import android.app.Activity
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import javax.inject.Inject

/** Business rule lives here, not in the ViewModel or the repository impl:
 * a phone number must be a plausible Kenyan E.164 number before we spend an
 * OTP send on it (Firebase Auth's own rate limit is the second line of
 * defense, not the first). */
class RequestPhoneOtp @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(activity: Activity, phoneNumber: String): Result<String> {
        if (!KENYAN_E164.matches(phoneNumber)) {
            return Result.failure(IllegalArgumentException("Enter a valid Kenyan phone number"))
        }
        return authRepository.requestPhoneOtp(activity, phoneNumber)
    }

    private companion object {
        // Kenyan mobile numbers: +254 7XX XXX XXX (older ranges) or +254 1XX XXX XXX
        // (newer ranges opened once the 07xx block filled up).
        val KENYAN_E164 = Regex("^\\+254[17]\\d{8}$")
    }
}
