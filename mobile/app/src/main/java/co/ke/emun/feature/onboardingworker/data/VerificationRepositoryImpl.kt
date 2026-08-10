package co.ke.emun.feature.onboardingworker.data

import android.content.Context
import android.net.Uri
import co.ke.emun.feature.onboardingworker.domain.model.VerificationStatusInfo
import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import io.github.jan_tennert.supabase.storage.storage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VerificationRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    @ApplicationContext private val context: Context,
) : VerificationRepository {

    override suspend fun ensureWorkerProfileExists(): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")

        val existing = supabase.postgrest.from("worker_profiles")
            .select(columns = Columns.raw("user_id")) { filter { eq("user_id", userId) } }
            .decodeList<WorkerProfileStatusDto>()

        if (existing.isEmpty()) {
            supabase.postgrest.from("worker_profiles").insert(InsertWorkerProfileDto(userId))
            supabase.postgrest.from("users").update(UpdateUserRoleDto()) { filter { eq("id", userId) } }
        }
    }

    override suspend fun getOwnVerificationStatus(): Result<VerificationStatusInfo> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")

        val profile = supabase.postgrest.from("worker_profiles")
            .select(columns = Columns.raw("verification_status")) { filter { eq("user_id", userId) } }
            .decodeSingleOrNull<WorkerProfileStatusDto>()
            ?: return@runCatching VerificationStatusInfo(hasWorkerProfile = false, status = "unverified", rejectReason = null)

        val latestRequest = supabase.postgrest.from("verification_requests")
            .select(columns = Columns.raw("status, reject_reason")) {
                filter { eq("worker_id", userId) }
                order("created_at", io.github.jan_tennert.supabase.postgrest.query.Order.DESCENDING)
                limit(1)
            }
            .decodeSingleOrNull<VerificationRequestStatusDto>()

        VerificationStatusInfo(
            hasWorkerProfile = true,
            status = profile.verificationStatus,
            rejectReason = latestRequest?.takeIf { it.status == "rejected" }?.rejectReason,
        )
    }

    override suspend fun submitVerification(idDocumentUri: Uri, selfieUri: Uri, businessLicenseUri: Uri?): Result<Unit> =
        runCatching {
            val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            val timestamp = System.currentTimeMillis()

            val idDocumentPath = uploadToVerificationBucket(userId, "id-$timestamp.jpg", idDocumentUri)
            val selfiePath = uploadToVerificationBucket(userId, "selfie-$timestamp.jpg", selfieUri)
            val businessLicensePath = businessLicenseUri?.let {
                uploadToVerificationBucket(userId, "license-$timestamp.jpg", it)
            }

            supabase.postgrest.from("verification_requests").insert(
                InsertVerificationRequestDto(
                    workerId = userId,
                    idDocumentUrl = idDocumentPath,
                    selfieUrl = selfiePath,
                    businessLicenseUrl = businessLicensePath,
                ),
            )
        }

    private suspend fun uploadToVerificationBucket(userId: String, filename: String, uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read the selected file")
        val path = "$userId/$filename"
        supabase.storage.from("verification").upload(path, bytes)
        return path
    }
}
