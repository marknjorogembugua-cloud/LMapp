package co.ke.emun.feature.profilecustomer.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import co.ke.emun.core.util.LoadState

@Composable
fun CustomerProfileScreen(
    onSignOut: () -> Unit,
    onEditProfile: () -> Unit,
    onFavorites: () -> Unit,
    onNotifications: () -> Unit,
    onWorkerProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomerProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isWorker by viewModel.isWorker.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is LoadState.Loading -> FullScreenLoading(modifier)
        is LoadState.Error -> ErrorState(state.message, modifier, onRetry = viewModel::load)
        is LoadState.Success -> {
            val profile = state.data
            Column(modifier = modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    AsyncImage(
                        model = profile.avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape),
                    )
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(text = profile.fullName, style = MaterialTheme.typography.titleLarge)
                        profile.phoneNumber?.let {
                            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider()

                ListItem(
                    headlineContent = { Text("Edit profile") },
                    modifier = Modifier.clickableRow(onEditProfile),
                )
                ListItem(
                    headlineContent = { Text("Favorites") },
                    modifier = Modifier.clickableRow(onFavorites),
                )
                ListItem(
                    headlineContent = { Text("Notifications") },
                    modifier = Modifier.clickableRow(onNotifications),
                )
                ListItem(
                    headlineContent = { Text(if (isWorker) "Manage worker profile" else "Become a worker") },
                    supportingContent = if (isWorker) null else {
                        { Text("Start earning by offering your skills on Emun") }
                    },
                    modifier = Modifier.clickableRow(onWorkerProfile),
                )

                HorizontalDivider()

                ListItem(
                    headlineContent = { Text("Sign out", color = MaterialTheme.colorScheme.error) },
                    modifier = Modifier.clickableRow(onSignOut),
                )
            }
        }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
