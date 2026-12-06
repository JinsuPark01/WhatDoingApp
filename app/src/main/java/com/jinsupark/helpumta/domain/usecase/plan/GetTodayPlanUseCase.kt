package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.TodayPlan
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import com.jinsupark.helpumta.domain.util.DayKeys
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

class GetTodayPlanUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    /** 계획을 만든 적 없으면 null — 홈에서 '계획 짜기'로 안내한다 */
    suspend operator fun invoke(now: Long = System.currentTimeMillis()): Result<TodayPlan?> = coroutineScope {
        val userId = authRepository.getCurrentUserId()
            ?: return@coroutineScope Result.failure(Exception("로그인이 필요합니다"))

        val dateKey = DayKeys.dayKey(now)
        val weekday = DayKeys.weekdayIndex(now)

        val planDeferred = async { planRepository.getPlan(userId) }
        val checkedDeferred = async { planRepository.getCheckedItems(userId, dateKey) }

        val plan = planDeferred.await().getOrElse { return@coroutineScope Result.failure(it) }
        if (plan == null || plan.days.isEmpty()) return@coroutineScope Result.success(null)

        // 체크 기록을 못 읽어도 계획은 보여준다 (체크 표시만 빠진다)
        val checked = checkedDeferred.await().getOrDefault(emptySet())
        val day = plan.dayOf(weekday)

        Result.success(
            TodayPlan(
                dateKey = dateKey,
                weekday = weekday,
                day = day,
                // 항목을 지운 뒤에도 체크 기록엔 옛 id가 남을 수 있다 → 지금 있는 항목만
                checked = checked intersect day?.items.orEmpty().map { it.id }.toSet()
            )
        )
    }
}