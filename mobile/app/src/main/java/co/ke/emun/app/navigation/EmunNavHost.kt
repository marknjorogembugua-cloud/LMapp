package co.ke.emun.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import co.ke.emun.core.designsystem.FullScreenLoading
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.presentation.OtpVerifyScreen
import co.ke.emun.feature.auth.presentation.PhoneEntryScreen
import co.ke.emun.feature.auth.presentation.RoleSelectScreen

private object AuthDestinations {
    const val ROLE_SELECT = "role_select"
    const val PHONE_ENTRY = "phone_entry/{role}"
    const val OTP_VERIFY = "otp_verify/{phoneNumber}"

    fun phoneEntry(role: String) = "phone_entry/$role"
    fun otpVerify(phoneNumber: String) = "otp_verify/${android.net.Uri.encode(phoneNumber)}"
}

/**
 * Root of the whole app: while the session is being restored from local
 * storage, shows a spinner rather than flashing sign-in (see
 * AuthSessionState's doc comment); otherwise routes to the auth flow or the
 * main bottom-nav shell.
 */
@Composable
fun EmunNavHost() {
    val rootViewModel: RootViewModel = hiltViewModel()
    val sessionState by rootViewModel.uiState.collectAsStateWithLifecycle()

    when (sessionState) {
        is AuthSessionState.Loading -> FullScreenLoading()
        is AuthSessionState.SignedOut -> AuthNavHost()
        is AuthSessionState.SignedIn -> MainScaffold(onSignOut = rootViewModel::onSignOut)
    }
}

@Composable
private fun AuthNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = AuthDestinations.ROLE_SELECT) {

        composable(AuthDestinations.ROLE_SELECT) {
            RoleSelectScreen(
                onRoleSelected = { role -> navController.navigate(AuthDestinations.phoneEntry(role.wireValue)) },
            )
        }

        composable(
            route = AuthDestinations.PHONE_ENTRY,
            arguments = listOf(navArgument("role") { type = NavType.StringType }),
        ) {
            PhoneEntryScreen(
                onOtpRequested = { phoneNumber -> navController.navigate(AuthDestinations.otpVerify(phoneNumber)) },
            )
        }

        composable(
            route = AuthDestinations.OTP_VERIFY,
            arguments = listOf(navArgument("phoneNumber") { type = NavType.StringType }),
        ) {
            OtpVerifyScreen(
                // No explicit navigate-to-main call needed: RootViewModel's
                // session Flow flips to SignedIn as soon as verifyPhoneOtp
                // succeeds, and EmunNavHost recomposes to MainScaffold on its
                // own — this callback is a no-op placeholder for that reason.
                onVerified = {},
            )
        }
    }
}
