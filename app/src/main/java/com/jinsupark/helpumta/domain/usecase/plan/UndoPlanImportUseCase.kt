package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import com.jinsupark.helpumta.domain.repository.PlanUndoStore
import javax.inject.Inject

class UndoPlanImportUseCase @Inject constructor(
    private val planUndoStore: PlanUndoStore,
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase
) {
    suspend operator fun invoke(): Result<Unit> {
        val snapshot = planUndoStore.take() ?: return Result.success(Unit)
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))

        val previous = snapshot.previous
        return when {
            previous != null -> saveWeeklyPlanUseCase(previous, snapshot.target).map { }
            // 이번 주를 따로 바꾼 적 없던 상태 → 문서를 지워 다시 루틴을 따르게
            snapshot.target is PlanTarget.Week -> planRepository.deletePlan(userId, snapshot.target)
            // 루틴이 없던 상태 → 지우면 개발 중 쓰던 옛 문서(current)가 다시 읽힐 수 있어 빈 루틴으로 저장
            else -> saveWeeklyPlanUseCase(WeeklyPlan(), PlanTarget.Routine).map { }
        }
    }
}
