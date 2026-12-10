package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.ApplyMode
import com.jinsupark.helpumta.domain.model.plan.PlanScope
import com.jinsupark.helpumta.domain.model.plan.PlanSnapshot
import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.replaceDaysWith
import com.jinsupark.helpumta.domain.repository.PlanUndoStore
import javax.inject.Inject

/**
 * AI가 정리한 계획을 플래너에 넣는다.
 * 적용 직전 상태를 남겨둬서 플래너에서 바로 되돌릴 수 있게 한다.
 */
class ApplyImportedPlanUseCase @Inject constructor(
    private val getPlannerPlansUseCase: GetPlannerPlansUseCase,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase,
    private val planUndoStore: PlanUndoStore
) {
    suspend operator fun invoke(
        imported: WeeklyPlan,
        scope: PlanScope,
        mode: ApplyMode
    ): Result<WeeklyPlan> {
        val plans = getPlannerPlansUseCase().getOrElse { return Result.failure(it) }

        // 이번 주에 넣을 때 바탕은 "지금 이번 주에 보이는 계획" — 따로 바꾼 적 없으면 루틴이다
        val target: PlanTarget
        val previous: WeeklyPlan?
        val base: WeeklyPlan
        when (scope) {
            PlanScope.ROUTINE -> {
                target = PlanTarget.Routine
                previous = plans.routine
                base = plans.routine ?: WeeklyPlan()
            }
            PlanScope.WEEK -> {
                target = PlanTarget.Week(plans.weekKey)
                previous = plans.week
                base = plans.thisWeek ?: WeeklyPlan()
            }
        }

        val next = when (mode) {
            ApplyMode.REPLACE_DAYS -> base.replaceDaysWith(imported)
            ApplyMode.REPLACE_ALL -> imported
        }

        return saveWeeklyPlanUseCase(next, target).onSuccess {
            planUndoStore.put(PlanSnapshot(target = target, previous = previous))
        }
    }
}
