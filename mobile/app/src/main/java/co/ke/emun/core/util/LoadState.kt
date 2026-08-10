package co.ke.emun.core.util

/** Shared loading/success/error shape reused by feature ViewModels' UiState
 * so every list/detail screen handles these three cases the same way. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}
