package co.ke.emun.feature.onboardingworker.domain.model

data class VerificationStatusInfo(
    val hasWorkerProfile: Boolean,
    /** unverified | pending | approved | rejected — see `verification_status`
     * enum in backend/supabase/migrations/0001_extensions_and_enums.sql. */
    val status: String,
    val rejectReason: String?,
)
