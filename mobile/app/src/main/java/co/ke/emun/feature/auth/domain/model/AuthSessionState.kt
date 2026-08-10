package co.ke.emun.feature.auth.domain.model

/**
 * Distinguishes "still restoring the session from local storage" from
 * "confirmed signed out" — collapsing these into a nullable AuthSession
 * would flash the sign-in screen for a second on every cold start, even for
 * an already-authenticated returning user, before Supabase Auth finishes
 * reading its persisted session.
 */
sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object SignedOut : AuthSessionState
    data class SignedIn(val session: AuthSession) : AuthSessionState
}
