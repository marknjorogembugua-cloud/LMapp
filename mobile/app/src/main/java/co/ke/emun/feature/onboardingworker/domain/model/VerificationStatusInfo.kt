package co.ke.emun.feature.onboardingworker.domain.model

data class VerificationStatusInfo(
    val hasWorkerProfile: Boolean,
    /** unverified | pending | approved | rejected — `workerProfiles.verificationStatus`. */
    val status: String,
    val rejectReason: String?,
)
