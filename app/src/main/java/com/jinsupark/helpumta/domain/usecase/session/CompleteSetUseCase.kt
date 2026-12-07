package com.jinsupark.helpumta.domain.usecase.session

import com.jinsupark.helpumta.domain.model.session.SessionPlan
import com.jinsupark.helpumta.domain.model.session.targetSets
import com.jinsupark.helpumta.domain.repository.SessionNotifier
import com.jinsupark.helpumta.domain.repository.SessionRepository
import com.jinsupark.helpumta.domain.usecase.plan.SetPlanItemCheckedUseCase
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class CompleteSetUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val sessionNotifier: SessionNotifier,
    private val setPlanItemCheckedUseCase: SetPlanItemCheckedUseCase
) {
    /**
     * 세트 하나를 끝낸다: 세트 수 기록 → 그 운동을 다 했으면 오늘 계획에 체크 → 다음 운동으로 →
     * 남은 운동이 있으면 휴식을 자동으로 시작한다 (마지막 세트 뒤엔 쉴 이유가 없어 시작하지 않는다).
     * 체크 저장이 실패해도 세트 진행은 남긴다 — 운동 중에 네트워크 때문에 진행이 막히면 안 된다.
     */
    suspend operator fun invoke(plan: SessionPlan, itemId: String): SessionUpdate {
        val session = sessionRepository.session.first() ?: return SessionUpdate(plan.checked)
        val item = plan.items.find { it.id == itemId } ?: return SessionUpdate(plan.checked)
        if (session.isDone(item, plan.checked)) return SessionUpdate(plan.checked)

        val done = session.doneSets(item, plan.checked) + 1
        var checked = plan.checked
        var syncFailed = false
        if (done >= item.targetSets() && plan.dateKey.isNotBlank()) {
            setPlanItemCheckedUseCase(plan.dateKey, item.id, true).fold(
                onSuccess = { checked = checked + item.id },
                onFailure = { syncFailed = true }
            )
        }

        val progressed = session.copy(
            completedSets = session.completedSets + (item.id to done),
            currentItemId = item.id
        )
        val next = progressed.currentItem(plan.items, checked)

        val updated = if (next != null) {
            progressed.copy(
                currentItemId = next.id,
                restEndsAt = System.currentTimeMillis() + progressed.restSeconds * 1_000L
            )
        } else {
            progressed.copy(restEndsAt = null)
        }

        sessionRepository.save(updated)
        val restEndsAt = updated.restEndsAt
        if (restEndsAt != null) sessionNotifier.startRest(updated, restEndsAt) else sessionNotifier.cancelRest()
        sessionNotifier.showOngoing(updated, updated.statusText(plan.items, checked))

        return SessionUpdate(checked, syncFailed)
    }
}

data class SessionUpdate(
    val checked: Set<String>,
    val syncFailed: Boolean = false
)
