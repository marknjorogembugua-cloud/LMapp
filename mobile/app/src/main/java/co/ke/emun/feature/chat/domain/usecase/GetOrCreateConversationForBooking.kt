package co.ke.emun.feature.chat.domain.usecase

import co.ke.emun.feature.chat.domain.repository.ChatRepository
import javax.inject.Inject

class GetOrCreateConversationForBooking @Inject constructor(
    private val repository: ChatRepository,
) {
    suspend operator fun invoke(bookingId: String, customerId: String, workerId: String): Result<String> =
        repository.getOrCreateConversationForBooking(bookingId, customerId, workerId)
}
