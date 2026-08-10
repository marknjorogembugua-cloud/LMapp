package co.ke.emun.feature.search.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.designsystem.EmptyState
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.designsystem.WorkerCard
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.search.domain.model.SortOption

@Composable
fun SearchScreen(
    onWorkerClick: (String) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onMapClick, icon = { Icon(Icons.Default.Map, contentDescription = null) }, text = { Text("Map") })
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            FilterRow(uiState, viewModel)

            when (val results = uiState.results) {
                is LoadState.Loading -> FullScreenLoading()
                is LoadState.Error -> ErrorState(results.message, onRetry = viewModel::runSearch)
                is LoadState.Success -> {
                    if (results.data.isEmpty()) {
                        EmptyState("No workers match these filters yet.")
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(results.data, key = { it.userId }) { worker ->
                                WorkerCard(worker = worker, onClick = { onWorkerClick(worker.userId) })
                            }
                            if (uiState.isLoadingMore) {
                                item { CircularProgressIndicator(modifier = Modifier.padding(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(uiState: SearchUiState, viewModel: SearchViewModel) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        item {
            SortDropdown(selected = uiState.filters.sort) { sort ->
                viewModel.onFiltersChanged { copy(sort = sort) }
            }
        }
        item {
            FilterChip(
                selected = uiState.filters.verifiedOnly,
                onClick = { viewModel.onFiltersChanged { copy(verifiedOnly = !verifiedOnly) } },
                label = { Text("Verified") },
            )
        }
        item {
            FilterChip(
                selected = uiState.filters.emergencyOnly,
                onClick = { viewModel.onFiltersChanged { copy(emergencyOnly = !emergencyOnly) } },
                label = { Text("Emergency") },
            )
        }
        items(uiState.categories) { category ->
            FilterChip(
                selected = uiState.filters.categoryId == category.id,
                onClick = {
                    viewModel.onFiltersChanged {
                        copy(categoryId = if (categoryId == category.id) null else category.id)
                    }
                },
                label = { Text(category.name) },
            )
        }
    }
}

@Composable
private fun SortDropdown(selected: SortOption, onSelected: (SortOption) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = false,
            onClick = { expanded = true },
            label = { Text(selected.label) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = { onSelected(option); expanded = false },
                )
            }
        }
    }
}
