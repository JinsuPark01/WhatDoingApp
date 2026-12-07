package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.session.SessionPolicy
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class StartSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    // 운동은 한 번에 하나만 — 진행 중인 게 있으면 새로 만들지 않고 그걸 돌려준다.
    // 사용자가 진행 중 알림을 지웠을 수 있어 그때도 알림은 다시 올린다
    suspend operator fun invoke(block: PlanBlock, checked: Set<String>): WorkoutSession {
        val existing = sessionRepository.session.first()
        if (existing != null) {
            val status = if (existing.blockId == block.id) existing.statusText(block.items, checked) else null
            sessionNotifier.showOngoing(existing, status)
            return existing
        }

        val session = WorkoutSession(
            blockId = block.id,
            title = block.title.trim().ifBlank { SessionPolicy.DEFAULT_TITLE },
            startedAt = System.currentTimeMillis()
        )
        val started = session.copy(currentItemId = session.currentItem(block.items, checked)?.id)
        sessionRepository.save(started)
        sessionNotifier.showOngoing(started, started.statusText(block.items, checked))
        return started
    }
}
