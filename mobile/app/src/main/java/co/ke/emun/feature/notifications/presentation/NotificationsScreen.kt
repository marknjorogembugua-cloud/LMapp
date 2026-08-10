package co.ke.emun.feature.notifications.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.designsystem.EmptyState
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.util.LoadState

@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::onMarkAllRead) { Text("Mark all read") }
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            is LoadState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is LoadState.Error -> ErrorState(state.message, Modifier.padding(padding), onRetry = viewModel::load)
            is LoadState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyState("You're all caught up.", Modifier.fillMaxSize().padding(padding))
                } else {
                    LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                        items(state.data, key = { it.id }) { notification ->
                            Column {
                                ListItem(
                                    headlineContent = { Text(notification.title) },
                                    supportingContent = notification.body?.let { { Text(it) } },
                                    colors = if (notification.isRead) {
                                        ListItemDefaults.colors()
                                    } else {
                                        ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    },
                                    modifier = Modifier.clickable { viewModel.onNotificationClicked(notification) },
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
