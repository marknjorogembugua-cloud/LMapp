package co.ke.emun.core.network

import co.ke.emun.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan_tennert.supabase.auth.Auth
import io.github.jan_tennert.supabase.createSupabaseClient
import io.github.jan_tennert.supabase.functions.Functions
import io.github.jan_tennert.supabase.postgrest.Postgrest
import io.github.jan_tennert.supabase.realtime.Realtime
import io.github.jan_tennert.supabase.serializer.KotlinXSerializer
import io.github.jan_tennert.supabase.storage.Storage
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/**
 * Single Supabase client for the whole app: wraps Postgrest, Auth, Realtime,
 * Storage, and Functions behind one typed client, per
 * docs/ARCHITECTURE.md §2.1 — there is deliberately no separate
 * Retrofit/OkHttp stack for CRUD calls.
 *
 * SUPABASE_URL / SUPABASE_ANON_KEY come from BuildConfig fields wired per
 * build variant (see app/build.gradle.kts buildTypes — dev/staging/prod
 * point at separate Supabase projects, matching docs/ARCHITECTURE.md §6).
 * The anon key is safe to ship in the app: it identifies the project, not a
 * privilege — Row Level Security is what actually gates access.
 */
@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(): io.github.jan_tennert.supabase.SupabaseClient =
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
        ) {
            // Defensive: most repositories select an explicit, DTO-matching
            // column list (see e.g. feature/profileworker's SELECT_COLUMNS),
            // but this keeps a column the backend adds later from ever
            // hard-crashing decode on a client that hasn't caught up yet.
            // Verify `defaultSerializer` is still the right builder hook on
            // whatever supabase-kt version gradle/libs.versions.toml resolves.
            defaultSerializer = KotlinXSerializer(Json { ignoreUnknownKeys = true })
            install(Auth)
            install(Postgrest)
            install(Realtime)
            install(Storage)
            install(Functions)
        }
}
