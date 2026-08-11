package co.ke.emun.core.network

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Replaces SupabaseModule (single SupabaseClient) with one provider per
 * Firebase product — each Android Firebase SDK is its own singleton rather
 * than one umbrella client. See docs/ARCHITECTURE.md §2.1/§2.7.
 *
 * Standing caveat for every repository built on these (grep the codebase for
 * "FirebaseFunctions" and "Filter.or" to find them all): this was written
 * without the actual Firebase BoM resolved, so `getHttpsCallable(...).call(...)`
 * result typing (raw `Any?`/`Map<*,*>`, cast in core/data/FirebaseMappers.kt)
 * and `Filter.or(...)` (com.google.firebase.firestore.Filter, added in a
 * reasonably recent firestore-ktx version) should both be double-checked
 * against whatever version gradle/libs.versions.toml's firebase-bom resolves
 * to on first real build.
 */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore {
        val firestore = FirebaseFirestore.getInstance()
        // Offline persistence is on by default on Android, but set it
        // explicitly so the cache-size intent is documented rather than
        // implicit — see ARCHITECTURE.md §2.5.
        firestore.firestoreSettings = firestoreSettings {
            setLocalCacheSettings(persistentCacheSettings {})
        }
        return firestore
    }

    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions = FirebaseFunctions.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance()
}
