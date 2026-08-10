package co.ke.emun.feature.onboardingworker.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.core.util.LoadState
import co.ke.emun.feature.onboardingworker.domain.model.VerificationStatusInfo
import co.ke.emun.feature.onboardingworker.domain.usecase.EnsureWorkerProfileExists
import co.ke.emun.feature.onboardingworker.domain.usecase.GetOwnVerificationStatus
import co.ke.emun.feature.onboardingworker.domain.usecase.SubmitVerification
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubmissionFormState(
    val idDocumentUri: Uri? = null,
    val selfieUri: Uri? = null,
    val businessLicenseUri: Uri? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submitted: Boolean = false,
)

@HiltViewModel
class WorkerOnboardingViewModel @Inject constructor(
    private val ensureWorkerProfileExists: EnsureWorkerProfileExists,
    private val getOwnVerificationStatus: GetOwnVerificationStatus,
    private val submitVerification: SubmitVerification,
) : ViewModel() {

    private val _statusState = MutableStateFlow<LoadState<VerificationStatusInfo>>(LoadState.Loading)
    val statusState: StateFlow<LoadState<VerificationStatusInfo>> = _statusState

    private val _formState = MutableStateFlow(SubmissionFormState())
    val formState: StateFlow<SubmissionFormState> = _formState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _statusState.value = LoadState.Loading
            ensureWorkerProfileExists()
                .onFailure { _statusState.value = LoadState.Error(it.message ?: "Something went wrong"); return@launch }

            getOwnVerificationStatus()
                .onSuccess { _statusState.value = LoadState.Success(it) }
                .onFailure { _statusState.value = LoadState.Error(it.message ?: "Couldn't load your status") }
        }
    }

    fun onIdDocumentSelected(uri: Uri?) {
        _formState.value = _formState.value.copy(idDocumentUri = uri, errorMessage = null)
    }

    fun onSelfieSelected(uri: Uri?) {
        _formState.value = _formState.value.copy(selfieUri = uri, errorMessage = null)
    }

    fun onBusinessLicenseSelected(uri: Uri?) {
        _formState.value = _formState.value.copy(businessLicenseUri = uri, errorMessage = null)
    }

    fun onSubmit() {
        val form = _formState.value
        viewModelScope.launch {
            _formState.value = form.copy(isSubmitting = true, errorMessage = null)
            submitVerification(form.idDocumentUri, form.selfieUri, form.businessLicenseUri)
                .onSuccess {
                    _formState.value = _formState.value.copy(isSubmitting = false, submitted = true)
                    load()
                }
                .onFailure { error ->
                    _formState.value = _formState.value.copy(isSubmitting = false, errorMessage = error.message)
                }
        }
    }
}
