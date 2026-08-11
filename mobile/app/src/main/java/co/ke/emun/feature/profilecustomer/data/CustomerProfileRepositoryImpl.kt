package co.ke.emun.feature.profilecustomer.data

import co.ke.emun.feature.profilecustomer.domain.model.CustomerProfile
import co.ke.emun.feature.profilecustomer.domain.repository.CustomerProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomerProfileRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : CustomerProfileRepository {

    override suspend fun getOwnProfile(): Result<CustomerProfile> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        val userDoc = firestore.collection("users").document(uid).get().await()
        val profileDoc = firestore.collection("customerProfiles").document(uid).get().await()

        CustomerProfile(
            userId = uid,
            fullName = userDoc.getString("fullName") ?: "",
            avatarUrl = userDoc.getString("avatarUrl"),
            phoneNumber = userDoc.getString("phoneNumber"),
            defaultAddressText = profileDoc.getString("defaultAddressText"),
            defaultLat = profileDoc.getDouble("defaultLat"),
            defaultLng = profileDoc.getDouble("defaultLng"),
        )
    }

    override suspend fun updateDefaultAddress(addressText: String, lat: Double?, lng: Double?): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("customerProfiles").document(uid)
            .set(mapOf("defaultAddressText" to addressText, "defaultLat" to lat, "defaultLng" to lng), SetOptions.merge())
            .await()
    }
}
