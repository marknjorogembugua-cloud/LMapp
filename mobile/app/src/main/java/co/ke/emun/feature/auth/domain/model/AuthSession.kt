package co.ke.emun.feature.auth.domain.model

/** Domain-layer view of the authenticated user — never exposes the raw Supabase session/JWT upward. */
data class AuthSession(
    val userId: String,
    val role: UserRole,
    val phoneNumber: String?,
    val fullName: String?,
)
