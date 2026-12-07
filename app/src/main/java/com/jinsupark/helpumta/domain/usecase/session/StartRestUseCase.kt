package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

// 세트 완료 없이 바로 쉬고 싶을 때 — 길이는 사용자가 골라둔 휴식 시간을 쓴다
class StartRestUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    suspend operator fun invoke() {
        val session = sessionRepository.session.first() ?: return
        val endsAt = System.currentTimeMillis() + session.restSeconds * 1_000L
        val updated = session.copy(restEndsAt = endsAt)
        sessionRepository.save(updated)
        sessionNotifier.startRest(updated, endsAt)
    }
}
