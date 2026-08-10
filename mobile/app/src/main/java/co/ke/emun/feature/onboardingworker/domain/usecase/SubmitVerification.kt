package co.ke.emun.feature.onboardingworker.domain.usecase

import android.net.Uri
import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import javax.inject.Inject

class SubmitVerification @Inject constructor(
    private val repository: VerificationRepository,
) {
    suspend operator fun invoke(idDocumentUri: Uri?, selfieUri: Uri?, businessLicenseUri: Uri?): Result<Unit> {
        if (idDocumentUri == null) return Result.failure(IllegalArgumentException("Upload a photo of your ID"))
        if (selfieUri == null) return Result.failure(IllegalArgumentException("Upload a selfie"))
        return repository.submitVerification(idDocumentUri, selfieUri, businessLicenseUri)
    }
}
