package co.ke.emun.feature.chat.domain.usecase

import co.ke.emun.feature.chat.domain.model.ChatConversation
import co.ke.emun.feature.chat.domain.model.ChatMessage
import co.ke.emun.feature.chat.domain.model.MessageType
import co.ke.emun.feature.chat.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveConversations @Inject constructor(private val repository: ChatRepository) {
    operator fun invoke(): Flow<List<ChatConversation>> = repository.observeConversations()
    suspend fun refresh(): Result<Unit> = repository.refreshConversations()
}

class ObserveMessages @Inject constructor(private val repository: ChatRepository) {
    operator fun invoke(conversationId: String): Flow<List<ChatMessage>> = repository.observeMessages(conversationId)
    suspend fun refresh(conversationId: String): Result<Unit> = repository.refreshMessages(conversationId)
}

class SendMessage @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(conversationId: String, text: String): Result<Unit> {
        if (text.isBlank()) return Result.failure(IllegalArgumentException("Message can't be empty"))
        return repository.sendMessage(conversationId, MessageType.TEXT, text.trim(), null, null, null)
    }
}
