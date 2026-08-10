package co.ke.emun.app.navigation

/** String-route navigation (Navigation Compose 2.8's type-safe `@Serializable`
 * routes are an alternative, but this scaffold sticks to plain string routes
 * for now — fewer moving parts while only one feature module exists). */
object EmunDestinations {
    const val ROLE_SELECT = "role_select"
    const val PHONE_ENTRY = "phone_entry/{role}"
    const val OTP_VERIFY = "otp_verify/{phoneNumber}"
    const val HOME = "home"

    fun phoneEntry(role: String) = "phone_entry/$role"
    fun otpVerify(phoneNumber: String) = "otp_verify/${android.net.Uri.encode(phoneNumber)}"
}
