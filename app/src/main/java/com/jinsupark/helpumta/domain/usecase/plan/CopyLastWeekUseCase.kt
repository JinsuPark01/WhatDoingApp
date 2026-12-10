package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.isEmpty
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import com.jinsupark.helpumta.domain.util.DayKeys
import javax.inject.Inject

/**
 * 루틴 없이 매주 새로 짜는 사람용. 지난주에 따로 짠 계획을 이번 주로 복사한다.
 * 지난주를 따로 짜지 않았다면 지난주엔 루틴이 깔렸던 것 — 그건 이미 이번 주에도 깔려 있어 가져올 게 없다.
 * @return 가져온 계획. 지난주 계획이 없으면 null
 */
class CopyLastWeekUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase
) {
    suspend operator fun invoke(now: Long = System.currentTimeMillis()): Result<WeeklyPlan?> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))

        val lastWeek = planRepository.getWeek(userId, DayKeys.previousWeekKey(now))
            .getOrElse { return Result.failure(it) }
        if (lastWeek == null || lastWeek.isEmpty) return Result.success(null)

        return saveWeeklyPlanUseCase(lastWeek, PlanTarget.Week(DayKeys.weekKey(now)))
    }
}
