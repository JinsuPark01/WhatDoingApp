package com.jinsupark.helpumta.domain.usecase.plan

import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanImportException
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.repository.PlanImportRepository
import javax.inject.Inject

class StructurePlanTextUseCase @Inject constructor(
    private val planImportRepository: PlanImportRepository
) {
    // 서버도 같은 검사를 하지만, 걸러질 글로 하루 횟수를 쓰지 않게 앞에서 막는다
    suspend operator fun invoke(text: String): Result<ImportedPlan> {
        val trimmed = text.trim()
        if (trimmed.length !in PlanPolicy.MIN_IMPORT_TEXT_LENGTH..PlanPolicy.MAX_IMPORT_TEXT_LENGTH) {
            return Result.failure(PlanImportException(PlanImportException.Reason.INVALID_TEXT))
        }
        return planImportRepository.structure(trimmed)
    }
}