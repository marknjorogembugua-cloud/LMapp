package co.ke.emun.feature.booking.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.util.LoadState
import co.ke.emun.core.util.centsToKesLabel
import co.ke.emun.core.util.toScheduledLabel
import co.ke.emun.feature.booking.domain.model.Booking
import co.ke.emun.feature.calling.CallActionsRow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun BookingDetailScreen(
    onBack: () -> Unit,
    onChat: (String) -> Unit,
    onReview: (String) -> Unit,
    onPay: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookingDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is BookingDetailEvent.ConversationReady -> onChat(event.conversationId)
                is BookingDetailEvent.ActionFailed -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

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
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when (val state = uiState) {
            is LoadState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is LoadState.Error -> ErrorState(state.message, Modifier.padding(padding))
            is LoadState.Success -> BookingDetailContent(
                booking = state.data,
                padding = padding,
                viewModel = viewModel,
                onReview = onReview,
                onPay = onPay,
            )
        }
    }
}

@Composable
private fun BookingDetailContent(
    booking: Booking,
    padding: PaddingValues,
    viewModel: BookingDetailViewModel,
    onReview: (String) -> Unit,
    onPay: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        modifier = Modifier.fillMaxSize().padding(padding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                BookingStatusChip(status = booking.status)
                Text(text = booking.counterpartName, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
            }
        }

        item {
            InfoRow(label = "When", value = booking.scheduledAtEpochMillis.toScheduledLabel())
        }
        item { InfoRow(label = "Where", value = booking.addressText) }
        item { InfoRow(label = "Job", value = booking.jobDescription) }
        booking.budgetCents?.let { item { InfoRow(label = "Budget", value = it.centsToKesLabel()) } }
        booking.agreedPriceCents?.let { item { InfoRow(label = "Agreed price", value = it.centsToKesLabel()) } }
        booking.specialInstructions?.takeIf { it.isNotBlank() }?.let {
            item { InfoRow(label = "Notes", value = it) }
        }

        item { HorizontalDivider() }

        booking.counterpartPhone?.let {
            item { CallActionsRow(phoneNumber = it) }
        }

        item {
            OutlinedButton(onClick = viewModel::onChatClicked, modifier = Modifier.fillMaxWidth()) {
                Text("Message")
            }
        }

        if (booking.canPay) {
            item {
                Button(onClick = { onPay(booking.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pay with M-Pesa")
                }
            }
        }

        if (booking.canAccept) {
            item {
                Button(onClick = viewModel::onAccept, modifier = Modifier.fillMaxWidth()) { Text("Accept") }
            }
        }
        if (booking.canDecline) {
            item {
                OutlinedButton(onClick = { viewModel.onDecline(null) }, modifier = Modifier.fillMaxWidth()) { Text("Decline") }
            }
        }
        if (booking.canAcceptCounter) {
            item {
                Button(onClick = viewModel::onAcceptCounter, modifier = Modifier.fillMaxWidth()) { Text("Accept counter-offer") }
            }
        }
        if (booking.canStart) {
            item {
                Button(onClick = viewModel::onStart, modifier = Modifier.fillMaxWidth()) { Text("Start job") }
            }
        }
        if (booking.canComplete) {
            item {
                Button(onClick = viewModel::onComplete, modifier = Modifier.fillMaxWidth()) { Text("Mark completed") }
            }
        }
        if (booking.canReview) {
            item {
                Button(onClick = { onReview(booking.id) }, modifier = Modifier.fillMaxWidth()) { Text("Leave a review") }
            }
        }
        if (booking.canCancel) {
            item {
                OutlinedButton(onClick = { viewModel.onCancel(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel booking", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
