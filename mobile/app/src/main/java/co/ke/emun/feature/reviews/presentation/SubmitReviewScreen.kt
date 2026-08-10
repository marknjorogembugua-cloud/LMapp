package co.ke.emun.feature.reviews.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.ke.emun.core.designsystem.StarRatingInput
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SubmitReviewScreen(
    onSubmitted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SubmitReviewViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.submitted.collectLatest { onSubmitted() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "How did it go?", style = MaterialTheme.typography.headlineSmall)

        RatingRow("Quality", uiState.quality) { v -> viewModel.onFieldChanged { copy(quality = v) } }
        RatingRow("Communication", uiState.communication) { v -> viewModel.onFieldChanged { copy(communication = v) } }
        RatingRow("Professionalism", uiState.professionalism) { v -> viewModel.onFieldChanged { copy(professionalism = v) } }
        RatingRow("Value", uiState.value) { v -> viewModel.onFieldChanged { copy(value = v) } }
        RatingRow("Punctuality", uiState.punctuality) { v -> viewModel.onFieldChanged { copy(punctuality = v) } }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Would you hire them again?")
            Switch(
                checked = uiState.wouldHireAgain,
                onCheckedChange = { v -> viewModel.onFieldChanged { copy(wouldHireAgain = v) } },
            )
        }

        OutlinedTextField(
            value = uiState.comment,
            onValueChange = { v -> viewModel.onFieldChanged { copy(comment = v) } },
            label = { Text("Leave a comment (optional)") },
            modifier = Modifier.fillMaxWidth(),
        )

        uiState.errorMessage?.let { Text(text = it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = viewModel::onSubmit,
            enabled = uiState.isComplete && !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text("Submit review")
        }
    }
}

@Composable
private fun RatingRow(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        StarRatingInput(value = value, onValueChange = onValueChange)
    }
}
