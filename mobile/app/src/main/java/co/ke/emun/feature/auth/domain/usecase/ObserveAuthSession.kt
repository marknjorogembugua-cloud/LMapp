package co.ke.emun.feature.auth.domain.usecase

import co.ke.emun.feature.auth.domain.model.AuthSessionState
import co.ke.emun.feature.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAuthSession @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke(): Flow<AuthSessionState> = authRepository.observeSessionState()
}
