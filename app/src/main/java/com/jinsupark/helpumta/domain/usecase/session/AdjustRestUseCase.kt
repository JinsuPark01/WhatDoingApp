package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.SessionPolicy
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class AdjustRestUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    // 남은 시간은 MAX_REST_SECONDS를 넘지 않게 자른다 — 휴식 서비스(shortService)가 약 3분이면 끝나야 해서
    suspend operator fun invoke(deltaSeconds: Int) {
        val session = sessionRepository.session.first() ?: return
        val now = System.currentTimeMillis()
        val endsAt = session.restEndsAt?.takeIf { it > now } ?: return

        val adjusted = (endsAt + deltaSeconds * 1_000L).coerceIn(
            now + MIN_REMAINING_MILLIS,
            now + SessionPolicy.MAX_REST_SECONDS * 1_000L
        )
        val updated = session.copy(restEndsAt = adjusted)
        sessionRepository.save(updated)
        sessionNotifier.startRest(updated, adjusted)
    }

    private companion object {
        const val MIN_REMAINING_MILLIS = 5_000L
    }
}
