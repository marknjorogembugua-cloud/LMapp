package co.ke.emun.feature.booking.presentation

import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import co.ke.emun.app.theme.BrandGold
import co.ke.emun.app.theme.BrandTeal
import co.ke.emun.feature.booking.domain.model.BookingStatus

@Composable
fun BookingStatusChip(status: BookingStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        BookingStatus.REQUESTED -> "Requested" to BrandGold
        BookingStatus.COUNTERED -> "Counter-offer" to BrandGold
        BookingStatus.CONFIRMED -> "Confirmed" to BrandTeal
        BookingStatus.IN_PROGRESS -> "In progress" to BrandTeal
        BookingStatus.COMPLETED -> "Completed" to MaterialTheme.colorScheme.onSurfaceVariant
        BookingStatus.REVIEWED -> "Reviewed" to MaterialTheme.colorScheme.onSurfaceVariant
        BookingStatus.DECLINED -> "Declined" to MaterialTheme.colorScheme.error
        BookingStatus.CANCELLED -> "Cancelled" to MaterialTheme.colorScheme.error
        BookingStatus.DISPUTED -> "Disputed" to MaterialTheme.colorScheme.error
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(disabledLabelColor = color),
        modifier = modifier,
    )
}
