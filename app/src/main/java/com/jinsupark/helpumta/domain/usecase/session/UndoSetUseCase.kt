package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.SessionPlan
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import com.jinsupark.helpumta.domain.usecase.plan.SetPlanItemCheckedUseCase
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class UndoSetUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier,
    private val setPlanItemCheckedUseCase: SetPlanItemCheckedUseCase
) {
    // 잘못 누른 세트를 하나 되돌리고 그 운동을 다시 지금 할 운동으로 둔다.
    // 그 세트 뒤에 자동으로 시작된 휴식도 의미가 없어져 같이 멈춘다
    suspend operator fun invoke(plan: SessionPlan, itemId: String): SessionUpdate {
        val session = sessionRepository.session.first() ?: return SessionUpdate(plan.checked)
        val item = plan.items.find { it.id == itemId } ?: return SessionUpdate(plan.checked)

        val doneBefore = session.doneSets(item, plan.checked)
        if (doneBefore <= 0) return SessionUpdate(plan.checked)

        var checked = plan.checked
        var syncFailed = false
        if (item.id in checked && plan.dateKey.isNotBlank()) {
            setPlanItemCheckedUseCase(plan.dateKey, item.id, false).fold(
                onSuccess = { checked = checked - item.id },
                onFailure = { syncFailed = true }
            )
        }

        val updated = session.copy(
            completedSets = session.completedSets + (item.id to doneBefore - 1),
            currentItemId = item.id,
            restEndsAt = null
        )
        sessionRepository.save(updated)
        sessionNotifier.cancelRest()
        sessionNotifier.showOngoing(updated, updated.statusText(plan.items, checked))

        return SessionUpdate(checked, syncFailed)
    }
}
