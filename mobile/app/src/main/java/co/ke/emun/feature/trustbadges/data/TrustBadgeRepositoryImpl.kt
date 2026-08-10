package co.ke.emun.feature.trustbadges.data

import co.ke.emun.feature.trustbadges.domain.model.TrustBadge
import co.ke.emun.feature.trustbadges.domain.repository.TrustBadgeRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class WorkerBadgeRowDto(@SerialName("trust_badges") val badge: TrustBadgeRefDto? = null)

@Serializable
private data class TrustBadgeRefDto(
    val code: String,
    val name: String,
    val description: String? = null,
)

@Singleton
class TrustBadgeRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : TrustBadgeRepository {

    override suspend fun getBadgesForWorker(workerId: String): Result<List<TrustBadge>> = runCatching {
        supabase.postgrest.from("worker_trust_badges")
            .select(columns = Columns.raw("trust_badges(code, name, description)")) {
                filter { eq("worker_id", workerId) }
            }
            .decodeList<WorkerBadgeRowDto>()
            .mapNotNull { it.badge }
            .map { TrustBadge(it.code, it.name, it.description) }
    }
}
