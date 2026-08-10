package co.ke.emun.feature.auth.data

import co.ke.emun.feature.auth.domain.model.AuthSession
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.OtpType
import io.github.jan_tennert.supabase.auth.SessionStatus
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.auth.providers.builtin.OTP
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

// NOTE: this targets supabase-kt 2.6.x's documented Auth API surface as of
// this writing. The library's API has moved between major versions before
// (see the migration guides at supabase.com/docs/reference/kotlin) — verify
// signInWith(OTP)/verifyPhoneOtp/sessionStatus still match when this first
// actually builds against the version resolved by gradle/libs.versions.toml.
// In particular, double-check SessionStatus's exact subtype names below
// (LoadingFromStorage / RefreshFailure vs. NetworkError) against that
// version — the `when` below needs to stay exhaustive.
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : AuthRepository {

    override suspend fun requestPhoneOtp(phoneNumber: String, role: UserRole, fullName: String): Result<Unit> =
        runCatching {
            supabase.auth.signInWith(OTP) {
                phone = phoneNumber
                data = buildJsonObject {
                    put("role", JsonPrimitive(role.wireValue))
                    put("fullName", JsonPrimitive(fullName))
                }
            }
        }

    override suspend fun verifyPhoneOtp(phoneNumber: String, code: String): Result<AuthSession> =
        runCatching {
            supabase.auth.verifyPhoneOtp(
                type = OtpType.Phone.SMS,
                phone = phoneNumber,
                token = code,
            )
            currentSession() ?: error("Verification succeeded but no session was established")
        }

    override suspend fun signOut(): Result<Unit> = runCatching { supabase.auth.signOut() }

    override fun observeSessionState(): Flow<AuthSessionState> =
        supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated ->
                    status.session.user?.toAuthSession()?.let { AuthSessionState.SignedIn(it) }
                        ?: AuthSessionState.SignedOut
                is SessionStatus.NotAuthenticated -> AuthSessionState.SignedOut
                is SessionStatus.LoadingFromStorage -> AuthSessionState.Loading
                is SessionStatus.RefreshFailure -> AuthSessionState.SignedOut
            }
        }

    private fun currentSession(): AuthSession? =
        (supabase.auth.sessionStatus.value as? SessionStatus.Authenticated)?.session?.user?.toAuthSession()

    // Reads role/name from the JWT's cached user metadata, which is accurate
    // right after signup but can go stale if an admin changes a user's role
    // later — feature/profile should re-fetch from `public.users` (the
    // actual source of truth, see docs/DATABASE_SCHEMA.md) once that module
    // exists, rather than trusting this for anything authorization-sensitive.
    private fun io.github.jan_tennert.supabase.auth.user.UserInfo.toAuthSession(): AuthSession {
        val metadataRole = userMetadata?.get("role")?.jsonPrimitive?.content
        val metadataName = userMetadata?.get("fullName")?.jsonPrimitive?.content
        return AuthSession(
            userId = id,
            role = metadataRole?.let { UserRole.fromWireValue(it) } ?: UserRole.CUSTOMER,
            phoneNumber = phone,
            fullName = metadataName,
        )
    }
}
