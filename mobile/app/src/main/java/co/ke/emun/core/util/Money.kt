package co.ke.emun.core.util

import java.text.NumberFormat
import java.util.Locale

/** All prices are stored/transmitted as integer cents in KES — see
 * docs/DATABASE_SCHEMA.md. This is the one place that turns that into
 * "KSh 1,500" for display. */
fun Int.centsToKesLabel(): String {
    val shillings = this / 100.0
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (this@centsToKesLabel % 100 == 0) 0 else 2
    }
    return "KSh ${formatter.format(shillings)}"
}
