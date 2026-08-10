package co.ke.emun.feature.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.app.theme.BrandGold
import co.ke.emun.core.designsystem.CategoryGridItem
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.designsystem.SectionHeader
import co.ke.emun.core.designsystem.WorkerCard
import co.ke.emun.core.util.LoadState

@Composable
fun HomeScreen(
    onWorkerClick: (String) -> Unit,
    onSeeAllCategories: () -> Unit,
    onEmergencyClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is LoadState.Loading -> FullScreenLoading(modifier)
        is LoadState.Error -> ErrorState(state.message, modifier, onRetry = viewModel::load)
        is LoadState.Success -> LazyColumn(modifier = modifier.fillMaxSize()) {
            item {
                Card(
                    onClick = onSeeAllCategories,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Find an electrician, plumber, cleaner…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Categories", actionLabel = "See all", onAction = onSeeAllCategories)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(state.data.categories) { category ->
                        CategoryGridItem(name = category.name, iconUrl = category.iconUrl, onClick = onSeeAllCategories)
                    }
                }
            }

            item {
                Card(
                    onClick = onEmergencyClick,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = BrandGold)
                        Text(
                            text = "Need help right now? See emergency workers",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }

            if (state.data.nearby.isNotEmpty()) {
                item { SectionHeader(title = "Near you") }
                items(state.data.nearby) { worker ->
                    WorkerCard(
                        worker = worker,
                        onClick = { onWorkerClick(worker.userId) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }

            if (state.data.topRated.isNotEmpty()) {
                item { SectionHeader(title = "Top rated") }
                items(state.data.topRated) { worker ->
                    WorkerCard(
                        worker = worker,
                        onClick = { onWorkerClick(worker.userId) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
