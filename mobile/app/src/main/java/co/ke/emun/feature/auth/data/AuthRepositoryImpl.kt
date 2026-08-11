package co.ke.emun.feature.auth.data

import android.app.Activity
import co.ke.emun.feature.auth.domain.model.AuthSession
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.model.UserRole
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : AuthRepository {

    override suspend fun requestPhoneOtp(activity: Activity, phoneNumber: String): Result<String> =
        suspendCoroutine { continuation ->
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // Auto-retrieved on some devices without the user typing a code —
                    // signal this by resolving with a sentinel the ViewModel treats as
                    // "already verified" rather than a real verificationId to type into.
                    continuation.resume(Result.success(AUTO_VERIFIED_SENTINEL))
                }

                override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
                    continuation.resume(Result.failure(e))
                }

                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    continuation.resume(Result.success(verificationId))
                }
            }

            val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        }

    override suspend fun verifyPhoneOtp(verificationId: String, code: String): Result<AuthSession> = runCatching {
        val authCredential = PhoneAuthProvider.getCredential(verificationId, code)
        val result = firebaseAuth.signInWithCredential(authCredential).await()
        val user = result.user ?: error("Verification succeeded but no user was returned")
        AuthSession(
            userId = user.uid,
            role = UserRole.CUSTOMER, // resolved properly on the next observeSessionState() emission, which reads Firestore
            phoneNumber = user.phoneNumber,
            fullName = user.displayName,
        )
    }

    override suspend fun completeSignup(role: UserRole, fullName: String): Result<Unit> = runCatching {
        val uid = firebaseAuth.currentUser?.uid ?: error("Not signed in")
        firestore.collection("users").document(uid)
            .set(mapOf("role" to role.wireValue, "fullName" to fullName), SetOptions.merge())
            .await()
        firebaseAuth.currentUser?.let {
            val update = com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(fullName).build()
            it.updateProfile(update).await()
        }
    }

    override suspend fun signOut(): Result<Unit> = runCatching { firebaseAuth.signOut() }

    override fun observeSessionState(): Flow<AuthSessionState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            if (user == null) {
                trySend(AuthSessionState.SignedOut)
            } else {
                // Firebase Auth itself doesn't carry role/fullName the way
                // Supabase's user_metadata did — read the users/{uid}
                // document Firestore already caches locally (see
                // FirebaseModule's persistentCacheSettings), so this doesn't
                // cost a network round trip on every auth-state change.
                firestore.collection("users").document(user.uid).get()
                    .addOnSuccessListener { doc ->
                        val role = doc.getString("role")?.let(UserRole::fromWireValue) ?: UserRole.CUSTOMER
                        val fullName = doc.getString("fullName") ?: user.displayName
                        trySend(
                            AuthSessionState.SignedIn(
                                AuthSession(userId = user.uid, role = role, phoneNumber = user.phoneNumber, fullName = fullName),
                            ),
                        )
                    }
                    .addOnFailureListener {
                        trySend(AuthSessionState.SignedIn(AuthSession(user.uid, UserRole.CUSTOMER, user.phoneNumber, user.displayName)))
                    }
            }
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    companion object {
        const val AUTO_VERIFIED_SENTINEL = "__auto_verified__"
    }
}
