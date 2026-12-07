package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.SessionPolicy
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

// 다음 휴식부터 쓸 길이 — 이미 돌고 있는 휴식은 건드리지 않는다
class SetRestSecondsUseCase @Inject constructor(
    private val sessionRepository: SessionRepository
) {
    suspend operator fun invoke(seconds: Int) {
        val session = sessionRepository.session.first() ?: return
        val clamped = seconds.coerceIn(SessionPolicy.MIN_REST_SECONDS, SessionPolicy.MAX_REST_SECONDS)
        sessionRepository.save(session.copy(restSeconds = clamped))
    }
}
