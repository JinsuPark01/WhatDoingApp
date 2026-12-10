package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanRepository
import javax.inject.Inject

// 이번 주에 바꾼 걸 버리고 기본 루틴을 다시 따른다 — 이번 주 문서가 없으면 루틴이 보이는 구조라 지우기만 하면 된다
class ResetWeekUseCase @Inject constructor(
    private val planRepository: PlanRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(weekKey: String): Result<Unit> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))
        return planRepository.deletePlan(userId, PlanTarget.Week(weekKey))
    }
}
