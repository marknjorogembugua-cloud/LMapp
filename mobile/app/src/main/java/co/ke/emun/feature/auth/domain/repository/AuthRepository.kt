package co.ke.emun.feature.auth.domain.repository

import co.ke.emun.feature.auth.domain.model.AuthSession
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    /** Requests an OTP for [phoneNumber] (E.164). [role]/[fullName] ride along as signup
     * metadata for the auth.users-insert trigger — see docs/API_SPEC.md §1. */
    suspend fun requestPhoneOtp(phoneNumber: String, role: UserRole, fullName: String): Result<Unit>

    suspend fun verifyPhoneOtp(phoneNumber: String, code: String): Result<AuthSession>

    suspend fun signOut(): Result<Unit>

    /** Emits on every session change (restore, sign-in, refresh, sign-out) — see AuthSessionState
     * for why this isn't just a nullable AuthSession. */
    fun observeSessionState(): Flow<AuthSessionState>
}
