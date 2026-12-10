package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlannerPlans
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import com.jinsupark.helpumta.domain.util.DayKeys
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

class GetPlannerPlansUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(now: Long = System.currentTimeMillis()): Result<PlannerPlans> = coroutineScope {
        val userId = authRepository.getCurrentUserId()
            ?: return@coroutineScope Result.failure(Exception("로그인이 필요합니다"))

        val weekKey = DayKeys.weekKey(now)
        val routineDeferred = async { planRepository.getRoutine(userId) }
        val weekDeferred = async { planRepository.getWeek(userId, weekKey) }

        val routine = routineDeferred.await().getOrElse { return@coroutineScope Result.failure(it) }
        val week = weekDeferred.await().getOrElse { return@coroutineScope Result.failure(it) }

        Result.success(PlannerPlans(weekKey = weekKey, routine = routine, week = week))
    }
}
