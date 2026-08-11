package co.ke.emun.feature.auth.domain.repository

import android.app.Activity
import co.ke.emun.feature.auth.domain.model.AuthSession
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    /** Firebase phone auth needs an Activity for the reCAPTCHA/SafetyNet
     * fallback flow — a real difference from Supabase's plain REST call, not
     * a leftover. Returns a verificationId to pass into [verifyPhoneOtp]. */
    suspend fun requestPhoneOtp(activity: Activity, phoneNumber: String): Result<String>

    suspend fun verifyPhoneOtp(verificationId: String, code: String): Result<AuthSession>

    /** Firebase phone auth has no signup-metadata field, so role/fullName
     * are written to `users/{uid}` in a separate call right after
     * [verifyPhoneOtp] succeeds, not carried along with the OTP request. */
    suspend fun completeSignup(role: UserRole, fullName: String): Result<Unit>

    suspend fun signOut(): Result<Unit>

    fun observeSessionState(): Flow<AuthSessionState>
}
