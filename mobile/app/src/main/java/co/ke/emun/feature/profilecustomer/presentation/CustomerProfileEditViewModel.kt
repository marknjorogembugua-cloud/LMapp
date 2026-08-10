package co.ke.emun.feature.profilecustomer.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.profilecustomer.domain.usecase.GetCustomerProfile
import co.ke.emun.feature.profilecustomer.domain.usecase.UpdateCustomerDefaultAddress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerProfileEditUiState(
    val addressText: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class CustomerProfileEditViewModel @Inject constructor(
    private val getCustomerProfile: GetCustomerProfile,
    private val updateCustomerDefaultAddress: UpdateCustomerDefaultAddress,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerProfileEditUiState())
    val uiState: StateFlow<CustomerProfileEditUiState> = _uiState

    private val _saved = Channel<Unit>(Channel.BUFFERED)
    val saved = _saved.receiveAsFlow()

    init {
        viewModelScope.launch {
            getCustomerProfile().onSuccess { profile ->
                _uiState.value = _uiState.value.copy(
                    addressText = profile.defaultAddressText.orEmpty(),
                    lat = profile.defaultLat,
                    lng = profile.defaultLng,
                )
            }
        }
    }

    fun onAddressChanged(value: String) {
        _uiState.value = _uiState.value.copy(addressText = value, errorMessage = null)
    }

    fun onSave() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isSaving = true, errorMessage = null)
            updateCustomerDefaultAddress(state.addressText, state.lat, state.lng)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false)
                    _saved.send(Unit)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isSaving = false, errorMessage = error.message)
                }
        }
    }
}
