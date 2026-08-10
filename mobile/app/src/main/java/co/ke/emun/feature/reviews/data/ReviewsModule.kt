package co.ke.emun.feature.reviews.data

import co.ke.emun.feature.reviews.domain.repository.ReviewsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReviewsModule {
    @Binds
    abstract fun bindReviewsRepository(impl: ReviewsRepositoryImpl): ReviewsRepository
}
