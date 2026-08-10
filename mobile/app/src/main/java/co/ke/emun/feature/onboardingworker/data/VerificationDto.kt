package co.ke.emun.feature.onboardingworker.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WorkerProfileStatusDto(
    @SerialName("verification_status") val verificationStatus: String,
)

@Serializable
data class VerificationRequestStatusDto(
    val status: String,
    @SerialName("reject_reason") val rejectReason: String? = null,
)

@Serializable
data class InsertWorkerProfileDto(
    @SerialName("user_id") val userId: String,
)

@Serializable
data class UpdateUserRoleDto(val role: String = "worker")

@Serializable
data class InsertVerificationRequestDto(
    @SerialName("worker_id") val workerId: String,
    @SerialName("id_document_url") val idDocumentUrl: String,
    @SerialName("selfie_url") val selfieUrl: String,
    @SerialName("business_license_url") val businessLicenseUrl: String?,
)
