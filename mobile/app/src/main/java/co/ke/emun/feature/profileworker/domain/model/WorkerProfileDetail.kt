package co.ke.emun.feature.profileworker.domain.model

data class WorkerProfileDetail(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val phoneNumber: String?,
    val businessName: String?,
    val bio: String?,
    val primaryCategoryId: String?,
    val primaryCategoryName: String?,
    val yearsExperience: Int,
    val county: String?,
    val town: String?,
    val languages: List<String>,
    val startingPriceCents: Int?,
    val emergencyService: Boolean,
    val isPaused: Boolean,
    val verificationStatus: String,
    val ratingAvg: Double,
    val ratingCount: Int,
    val completedJobsCount: Int,
    val repeatCustomerCount: Int,
    val portfolioImageUrls: List<String>,
) {
    val isVerified: Boolean get() = verificationStatus == "approved"
}

/** Fields a worker can edit about their own profile — see docs/API_SPEC.md §2.1 `PATCH /workers/me`. */
data class WorkerProfileUpdate(
    val businessName: String?,
    val bio: String?,
    val primaryCategoryId: String?,
    val yearsExperience: Int,
    val county: String?,
    val town: String?,
    val languages: List<String>,
    val startingPriceCents: Int?,
    val emergencyService: Boolean,
)
