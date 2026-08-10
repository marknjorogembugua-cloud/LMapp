package co.ke.emun.feature.onboardingworker.domain.repository

import android.net.Uri
import co.ke.emun.feature.onboardingworker.domain.model.VerificationStatusInfo

/**
 * Domain layer taking a platform [Uri] directly is a pragmatic compromise,
 * not the strict Clean Architecture ideal (a fully platform-agnostic
 * boundary would define its own file-handle abstraction) — accepted here
 * because image picking is inherently an Android Photo Picker / content
 * resolver concern and the extra indirection wouldn't buy much at this
 * module's size.
 */
interface VerificationRepository {
    /** Creates the `worker_profiles` row and flips `users.role` to 'worker'
     * if this account doesn't have one yet — see docs/DATABASE_SCHEMA.md;
     * one role per user is the existing schema's model, not a shortcut
     * introduced here. No-op if a worker profile already exists. */
    suspend fun ensureWorkerProfileExists(): Result<Unit>

    suspend fun getOwnVerificationStatus(): Result<VerificationStatusInfo>

    suspend fun submitVerification(
        idDocumentUri: Uri,
        selfieUri: Uri,
        businessLicenseUri: Uri?,
    ): Result<Unit>
}
