package co.ke.emun.feature.profileworker.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardOptions
import co.ke.emun.core.designsystem.FullScreenLoading
import kotlinx.coroutines.flow.collectLatest

private data class EditField(val label: String, val value: String, val onChange: (String) -> Unit, val keyboardType: KeyboardType = KeyboardType.Text)

@Composable
fun WorkerProfileEditScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkerProfileEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.saved.collectLatest { onBack() }
    }

    if (uiState.isLoading) {
        FullScreenLoading(modifier)
        return
    }

    val fields = listOf(
        EditField("Business name (optional)", uiState.businessName) { v -> viewModel.onFieldChanged { copy(businessName = v) } },
        EditField("About you", uiState.bio) { v -> viewModel.onFieldChanged { copy(bio = v) } },
        EditField("Years of experience", uiState.yearsExperience, keyboardType = KeyboardType.Number) { v ->
            viewModel.onFieldChanged { copy(yearsExperience = v.filter { it.isDigit() }) }
        },
        EditField("County", uiState.county) { v -> viewModel.onFieldChanged { copy(county = v) } },
        EditField("Town", uiState.town) { v -> viewModel.onFieldChanged { copy(town = v) } },
        EditField("Starting price (KSh)", uiState.startingPrice, keyboardType = KeyboardType.Number) { v ->
            viewModel.onFieldChanged { copy(startingPrice = v.filter { it.isDigit() }) }
        },
    )

    LazyColumn(
        modifier = modifier
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text(text = "Edit your profile", style = MaterialTheme.typography.titleLarge) }

        items(fields) { field ->
            OutlinedTextField(
                value = field.value,
                onValueChange = field.onChange,
                label = { Text(field.label) },
                keyboardOptions = KeyboardOptions(keyboardType = field.keyboardType),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Offer emergency service")
                Switch(
                    checked = uiState.emergencyService,
                    onCheckedChange = { v -> viewModel.onFieldChanged { copy(emergencyService = v) } },
                )
            }
        }

        uiState.errorMessage?.let { message ->
            item { Text(text = message, color = MaterialTheme.colorScheme.error) }
        }

        item {
            Button(
                onClick = viewModel::onSave,
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text("Save")
            }
        }
    }
}
