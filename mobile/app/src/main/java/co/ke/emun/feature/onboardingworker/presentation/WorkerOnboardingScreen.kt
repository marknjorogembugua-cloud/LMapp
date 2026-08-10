package co.ke.emun.feature.onboardingworker.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.designsystem.ErrorState
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.core.util.LoadState

@Composable
fun WorkerOnboardingScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkerOnboardingViewModel = hiltViewModel(),
) {
    val statusState by viewModel.statusState.collectAsStateWithLifecycle()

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
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (val state = statusState) {
            is LoadState.Loading -> FullScreenLoading(contentModifier)
            is LoadState.Error -> ErrorState(state.message, contentModifier, onRetry = viewModel::load)
            is LoadState.Success -> when (state.data.status) {
                "approved" -> ApprovedCard(contentModifier, onEditProfile)
                "pending" -> PendingCard(contentModifier)
                else -> SubmissionForm(contentModifier, state.data.rejectReason, viewModel)
            }
        }
    }
}

@Composable
private fun ApprovedCard(modifier: Modifier, onEditProfile: () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("You're a verified Emun worker.", style = MaterialTheme.typography.titleLarge)
        Text(
            "Keep your profile up to date so customers can find you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
        )
        Button(onClick = onEditProfile, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Edit your profile")
        }
    }
}

@Composable
private fun PendingCard(modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Your verification is under review.", style = MaterialTheme.typography.titleLarge)
        Text(
            "We'll notify you as soon as an admin has reviewed your documents — usually within 48 hours.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun SubmissionForm(
    modifier: Modifier,
    rejectReason: String?,
    viewModel: WorkerOnboardingViewModel,
) {
    val formState by viewModel.formState.collectAsStateWithLifecycle()

    val idDocumentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        viewModel.onIdDocumentSelected(uri)
    }
    val selfiePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        viewModel.onSelfieSelected(uri)
    }
    val licensePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        viewModel.onBusinessLicenseSelected(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Verify your identity", style = MaterialTheme.typography.titleLarge)
        Text(
            "Customers only see verified workers in search results. This takes about 2 minutes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        rejectReason?.let { reason ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(
                    text = "Your last submission was rejected: $reason",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }

        PickerRow(label = "National ID photo", selected = formState.idDocumentUri != null) {
            idDocumentPicker.launch("image/*")
        }
        PickerRow(label = "Selfie", selected = formState.selfieUri != null) {
            selfiePicker.launch("image/*")
        }
        PickerRow(label = "Business license (optional)", selected = formState.businessLicenseUri != null) {
            licensePicker.launch("image/*")
        }

        formState.errorMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = viewModel::onSubmit,
            enabled = !formState.isSubmitting && formState.idDocumentUri != null && formState.selfieUri != null,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text("Submit for review")
        }
    }
}

@Composable
private fun PickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Text(if (selected) "$label ✓ selected" else label)
    }
}
