package co.ke.emun.feature.profilecustomer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.usecase.ObserveAuthSession
import co.ke.emun.feature.profilecustomer.domain.model.CustomerProfile
import co.ke.emun.feature.profilecustomer.domain.usecase.GetCustomerProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomerProfileViewModel @Inject constructor(
    private val getCustomerProfile: GetCustomerProfile,
    private val observeAuthSession: ObserveAuthSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoadState<CustomerProfile>>(LoadState.Loading)
    val uiState: StateFlow<LoadState<CustomerProfile>> = _uiState

    val isWorker = MutableStateFlow(false)

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = LoadState.Loading
            val session = observeAuthSession().first()
            isWorker.value = (session as? AuthSessionState.SignedIn)?.session?.role?.name == "WORKER"

            getCustomerProfile()
                .onSuccess { _uiState.value = LoadState.Success(it) }
                .onFailure { _uiState.value = LoadState.Error(it.message ?: "Couldn't load profile") }
        }
    }
}
