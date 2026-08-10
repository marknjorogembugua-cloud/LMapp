package co.ke.emun.feature.home.domain.model

import co.ke.emun.core.model.Category
import co.ke.emun.core.model.WorkerSummary

data class HomeFeed(
    val nearby: List<WorkerSummary>,
    val topRated: List<WorkerSummary>,
    val categories: List<Category>,
)
