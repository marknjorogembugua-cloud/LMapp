package co.ke.emun.feature.profileworker.data

import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileUpdate
import co.ke.emun.feature.profileworker.domain.repository.WorkerProfileRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import javax.inject.Inject
import javax.inject.Singleton

private const val SELECT_COLUMNS =
    "user_id, business_name, bio, primary_category_id, years_experience, county, town, languages, " +
        "starting_price_cents, emergency_service, is_paused, verification_status, rating_avg, rating_count, " +
        "completed_jobs_count, repeat_customer_count, " +
        "users(full_name, avatar_url, phone_number), categories(name), portfolio_media(url)"

@Singleton
class WorkerProfileRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : WorkerProfileRepository {

    override suspend fun getWorkerProfile(workerId: String): Result<WorkerProfileDetail> = runCatching {
        supabase.postgrest.from("worker_profiles")
            .select(columns = Columns.raw(SELECT_COLUMNS)) { filter { eq("user_id", workerId) } }
            .decodeSingle<WorkerProfileRowDto>()
            .toDomain()
    }

    override suspend fun getOwnWorkerProfile(): Result<WorkerProfileDetail> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        getWorkerProfile(userId).getOrThrow()
    }

    override suspend fun updateOwnProfile(update: WorkerProfileUpdate): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.postgrest.from("worker_profiles").update(
            UpdateWorkerProfileDto(
                businessName = update.businessName,
                bio = update.bio,
                primaryCategoryId = update.primaryCategoryId,
                yearsExperience = update.yearsExperience,
                county = update.county,
                town = update.town,
                languages = update.languages,
                startingPriceCents = update.startingPriceCents,
                emergencyService = update.emergencyService,
            ),
        ) { filter { eq("user_id", userId) } }
    }

    override suspend fun setPaused(paused: Boolean): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
        supabase.postgrest.from("worker_profiles")
            .update(UpdatePausedDto(paused)) { filter { eq("user_id", userId) } }
    }

    private fun WorkerProfileRowDto.toDomain() = WorkerProfileDetail(
        userId = userId,
        fullName = users?.fullName ?: "",
        avatarUrl = users?.avatarUrl,
        phoneNumber = users?.phoneNumber,
        businessName = businessName,
        bio = bio,
        primaryCategoryId = primaryCategoryId,
        primaryCategoryName = categories?.name,
        yearsExperience = yearsExperience,
        county = county,
        town = town,
        languages = languages,
        startingPriceCents = startingPriceCents,
        emergencyService = emergencyService,
        isPaused = isPaused,
        verificationStatus = verificationStatus,
        ratingAvg = ratingAvg,
        ratingCount = ratingCount,
        completedJobsCount = completedJobsCount,
        repeatCustomerCount = repeatCustomerCount,
        portfolioImageUrls = portfolioMedia.map { it.url },
    )
}
