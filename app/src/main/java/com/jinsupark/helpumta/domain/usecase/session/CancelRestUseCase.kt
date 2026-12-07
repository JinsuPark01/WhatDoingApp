package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class CancelRestUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    suspend operator fun invoke() {
        val session = sessionRepository.session.first() ?: return
        sessionRepository.save(session.copy(restEndsAt = null))
        sessionNotifier.cancelRest()
    }
}
