package co.ke.emun.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import co.ke.emun.app.theme.BrandGold

@Composable
fun StarRatingInput(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        for (star in 1..5) {
            Icon(
                imageVector = if (star <= value) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = "$star stars",
                tint = BrandGold,
                modifier = Modifier
                    .clickable { onValueChange(star) }
                    .padding(2.dp),
            )
        }
    }
}
