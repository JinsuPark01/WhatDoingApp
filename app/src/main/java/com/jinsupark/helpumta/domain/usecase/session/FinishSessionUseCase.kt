package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.FinishedSession
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class FinishSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    suspend operator fun invoke(): FinishedSession? {
        val session = sessionRepository.session.first() ?: return null
        val elapsed = System.currentTimeMillis() - session.startedAt
        val minutes = ((elapsed + 30_000L) / 60_000L).toInt().coerceAtLeast(1)

        sessionRepository.clear()
        sessionNotifier.clear()
        return FinishedSession(
            title = session.title,
            minutes = minutes,
            completedSets = session.completedSets.values.sum()
        )
    }
}
