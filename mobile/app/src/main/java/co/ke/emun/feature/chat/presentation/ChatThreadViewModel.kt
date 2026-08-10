package co.ke.emun.feature.chat.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.ke.emun.feature.chat.domain.model.ChatMessage
import co.ke.emun.feature.chat.domain.usecase.ObserveMessages
import co.ke.emun.feature.chat.domain.usecase.SendMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatThreadViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMessages: ObserveMessages,
    private val sendMessage: SendMessage,
) : ViewModel() {

    val conversationId: String = checkNotNull(savedStateHandle["conversationId"])

    val messages: StateFlow<List<ChatMessage>> = observeMessages(conversationId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _draft = MutableStateFlow("")
    val draft: StateFlow<String> = _draft

    init {
        viewModelScope.launch { observeMessages.refresh(conversationId) }
    }

    fun onDraftChanged(value: String) {
        _draft.value = value
    }

    fun onSend() {
        val text = _draft.value
        if (text.isBlank()) return
        _draft.value = ""
        viewModelScope.launch { sendMessage(conversationId, text) }
    }
}
