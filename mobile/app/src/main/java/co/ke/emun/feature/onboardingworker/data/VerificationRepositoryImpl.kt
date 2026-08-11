package co.ke.emun.feature.onboardingworker.data

import android.net.Uri
import co.ke.emun.feature.onboardingworker.domain.model.VerificationStatusInfo
import co.ke.emun.feature.onboardingworker.domain.repository.VerificationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VerificationRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : VerificationRepository {

    override suspend fun ensureWorkerProfileExists(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val ref = firestore.collection("workerProfiles").document(uid)
        if (!ref.get().await().exists()) {
            ref.set(mapOf("createdAt" to com.google.firebase.Timestamp.now(), "verificationStatus" to "unverified", "isPaused" to false)).await()
            firestore.collection("users").document(uid).update("role", "worker").await()
        }
    }

    override suspend fun getOwnVerificationStatus(): Result<VerificationStatusInfo> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val profile = firestore.collection("workerProfiles").document(uid).get().await()
        if (!profile.exists()) {
            return@runCatching VerificationStatusInfo(hasWorkerProfile = false, status = "unverified", rejectReason = null)
        }
        val latest = firestore.collection("verificationRequests")
            .whereEqualTo("workerId", uid).orderBy("createdAt", Query.Direction.DESCENDING).limit(1)
            .get().await().documents.firstOrNull()

        VerificationStatusInfo(
            hasWorkerProfile = true,
            status = profile.getString("verificationStatus") ?: "unverified",
            rejectReason = latest?.takeIf { it.getString("status") == "rejected" }?.getString("rejectReason"),
        )
    }

    override suspend fun submitVerification(idDocumentUri: Uri, selfieUri: Uri, businessLicenseUri: Uri?): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val ts = System.currentTimeMillis()

        val idPath = upload("verification/$uid/id-$ts.jpg", idDocumentUri)
        val selfiePath = upload("verification/$uid/selfie-$ts.jpg", selfieUri)
        val licensePath = businessLicenseUri?.let { upload("verification/$uid/license-$ts.jpg", it) }

        firestore.collection("verificationRequests").add(
            mapOf(
                "workerId" to uid, "idDocumentUrl" to idPath, "selfieUrl" to selfiePath,
                "businessLicenseUrl" to licensePath, "status" to "pending",
                "createdAt" to com.google.firebase.Timestamp.now(),
            ),
        ).await()
        firestore.collection("workerProfiles").document(uid).update("verificationStatus", "pending").await()
    }

    private suspend fun upload(path: String, uri: Uri): String {
        val ref = storage.reference.child(path)
        ref.putFile(uri).await()
        return path
    }
}
