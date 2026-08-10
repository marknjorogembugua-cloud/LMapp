package co.ke.emun.feature.calling

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * FR-CALL-1/2: native dialer + WhatsApp shortcut. Uses ACTION_DIAL (not
 * ACTION_CALL) deliberately — it opens the dialer pre-filled rather than
 * placing the call directly, which needs no CALL_PHONE runtime permission
 * and leaves the actual dial action as a conscious user tap.
 */
@Composable
fun CallActionsRow(
    phoneNumber: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = { launchDial(context, phoneNumber) },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Default.Call, contentDescription = null)
            Text(text = " Call")
        }
        Button(
            onClick = { launchWhatsApp(context, phoneNumber) },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Default.Chat, contentDescription = null)
            Text(text = " WhatsApp")
        }
    }
}

fun launchDial(context: Context, phoneNumber: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
    context.startActivity(intent)
}

fun launchWhatsApp(context: Context, phoneNumber: String) {
    val digitsOnly = phoneNumber.filter { it.isDigit() }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digitsOnly"))
    context.startActivity(intent)
}
