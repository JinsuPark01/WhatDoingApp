package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.PlanReport
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.PlanImportRepository
import javax.inject.Inject

class ReportPlanImportUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val planImportRepository: PlanImportRepository
) {
    suspend operator fun invoke(report: PlanReport): Result<Unit> {
        val uid = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인 상태가 아닙니다"))
        return planImportRepository.report(uid, report)
    }
}