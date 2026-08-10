package co.ke.emun.feature.profileworker.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.designsystem.RatingStars
import co.ke.emun.core.util.LoadState
import co.ke.emun.core.util.centsToKesLabel
import co.ke.emun.feature.calling.CallActionsRow
import co.ke.emun.feature.profileworker.domain.model.WorkerProfileDetail
import co.ke.emun.feature.reviews.domain.model.Review
import co.ke.emun.feature.trustbadges.domain.model.TrustBadge
import androidx.compose.material3.AssistChip

@Composable
fun WorkerProfileScreen(
    onBack: () -> Unit,
    onBook: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkerProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                        )
                    }
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            is LoadState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is LoadState.Error -> ErrorState(state.message, Modifier.padding(padding), onRetry = viewModel::load)
            is LoadState.Success -> WorkerProfileContent(state.data, badges, reviews, padding, onBook)
        }
    }
}

@Composable
private fun WorkerProfileContent(
    worker: WorkerProfileDetail,
    badges: List<TrustBadge>,
    reviews: List<Review>,
    padding: PaddingValues,
    onBook: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            item {
                Column(modifier = Modifier.padding(24.dp)) {
                    AsyncImage(
                        model = worker.avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp).clip(CircleShape),
                    )
                    Text(
                        text = worker.businessName?.takeIf { it.isNotBlank() } ?: worker.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    worker.primaryCategoryName?.let {
                        Text(text = it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RatingStars(worker.ratingAvg, worker.ratingCount, modifier = Modifier.padding(top = 4.dp))

                    Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatColumn(label = "Jobs done", value = worker.completedJobsCount.toString())
                        StatColumn(label = "Years exp.", value = worker.yearsExperience.toString())
                        worker.startingPriceCents?.let { StatColumn(label = "From", value = it.centsToKesLabel()) }
                    }

                    worker.phoneNumber?.let {
                        CallActionsRow(phoneNumber = it, modifier = Modifier.padding(top = 20.dp))
                    }
                }
            }

            if (badges.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                    ) {
                        items(badges) { badge ->
                            AssistChip(onClick = {}, label = { Text(badge.name) })
                        }
                    }
                }
            }

            worker.bio?.takeIf { it.isNotBlank() }?.let { bio ->
                item {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                        Text(text = "About", style = MaterialTheme.typography.titleMedium)
                        Text(text = bio, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            if (worker.portfolioImageUrls.isNotEmpty()) {
                item {
                    Text(
                        text = "Portfolio",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                    ) {
                        items(worker.portfolioImageUrls) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(120.dp).clip(RoundedCornerShape(12.dp)),
                            )
                        }
                    }
                }
            }

            if (reviews.isNotEmpty()) {
                item {
                    Text(
                        text = "Reviews",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
                items(reviews) { review -> ReviewRow(review) }
            }
        }

        Surface(shadowElevation = 8.dp) {
            Button(
                onClick = { onBook(worker.userId) },
                enabled = !worker.isPaused,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) {
                Text(if (worker.isPaused) "Currently unavailable" else "Book ${worker.fullName.substringBefore(' ')}")
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column {
        Text(text = value, style = MaterialTheme.typography.titleMedium)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReviewRow(review: Review) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            AsyncImage(
                model = review.reviewerAvatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(32.dp).clip(CircleShape),
            )
            Text(
                text = review.reviewerName,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        RatingStars(ratingAvg = review.overallRating, ratingCount = 1, modifier = Modifier.padding(top = 4.dp))
        review.comment?.takeIf { it.isNotBlank() }?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
