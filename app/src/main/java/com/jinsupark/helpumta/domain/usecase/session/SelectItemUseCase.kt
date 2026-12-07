package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.SessionPlan
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

// 순서를 바꿔 하고 싶을 때 (기구가 차 있는 등) 지금 할 운동을 직접 고른다
class SelectItemUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier
) {
    suspend operator fun invoke(plan: SessionPlan, itemId: String) {
        val session = sessionRepository.session.first() ?: return
        val item = plan.items.find { it.id == itemId } ?: return
        if (session.isDone(item, plan.checked)) return

        val updated = session.copy(currentItemId = item.id)
        sessionRepository.save(updated)
        sessionNotifier.showOngoing(updated, updated.statusText(plan.items, plan.checked))
    }
}
