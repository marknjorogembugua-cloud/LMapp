package co.ke.emun.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.usecase.ObserveAuthSession
import co.ke.emun.feature.auth.domain.usecase.SignOut
import co.ke.emun.feature.notifications.domain.usecase.RegisterDeviceToken
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    observeAuthSession: ObserveAuthSession,
    private val signOut: SignOut,
    private val registerDeviceToken: RegisterDeviceToken,
) : ViewModel() {

    val uiState: StateFlow<AuthSessionState> = observeAuthSession()
        .onEach { state -> if (state is AuthSessionState.SignedIn) registerCurrentFcmToken() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthSessionState.Loading)

    fun onSignOut() {
        viewModelScope.launch { signOut() }
    }

    // Failures here are non-fatal by design: no FCM project configured yet
    // (see mobile/README.md) shouldn't block sign-in, just silently mean no
    // push delivery until google-services.json is added.
    private fun registerCurrentFcmToken() {
        viewModelScope.launch {
            runCatching { FirebaseMessaging.getInstance().token.await() }
                .onSuccess { token -> registerDeviceToken(token) }
        }
    }
}
