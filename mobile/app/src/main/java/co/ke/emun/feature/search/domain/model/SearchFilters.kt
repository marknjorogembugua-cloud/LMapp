package co.ke.emun.feature.search.domain.model

enum class SortOption(val wireValue: String, val label: String) {
    NEAREST("nearest", "Nearest"),
    RATING("rating", "Highest rated"),
    PRICE_ASC("price_asc", "Lowest price"),
    EXPERIENCE("experience", "Most experienced"),
    MOST_BOOKED("most_booked", "Most booked"),
}

data class SearchFilters(
    val categoryId: String? = null,
    val minPriceCents: Int? = null,
    val maxPriceCents: Int? = null,
    val minRating: Double? = null,
    val verifiedOnly: Boolean = false,
    val emergencyOnly: Boolean = false,
    val sort: SortOption = SortOption.NEAREST,
    val radiusKm: Double = 25.0,
)
