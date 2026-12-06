package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import javax.inject.Inject

class SetPlanItemCheckedUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(dateKey: String, itemId: String, checked: Boolean): Result<Unit> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))
        return planRepository.setItemChecked(userId, dateKey, itemId, checked)
    }
}