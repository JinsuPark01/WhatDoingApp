package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import javax.inject.Inject

class GetWeeklyPlanUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<WeeklyPlan?> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))
        return planRepository.getPlan(userId)
    }
}