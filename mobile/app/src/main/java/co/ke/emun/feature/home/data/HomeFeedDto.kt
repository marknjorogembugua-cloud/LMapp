package co.ke.emun.feature.home.data

import co.ke.emun.core.data.CategoryRowDto
import co.ke.emun.core.data.WorkerSearchRowDto
import kotlinx.serialization.Serializable

/** Matches the jsonb shape built by `home_feed()` in
 * backend/supabase/migrations/0008_search.sql exactly. */
@Serializable
data class HomeFeedDto(
    val nearby: List<WorkerSearchRowDto> = emptyList(),
    val topRated: List<WorkerSearchRowDto> = emptyList(),
    val categories: List<CategoryRowDto> = emptyList(),
)
