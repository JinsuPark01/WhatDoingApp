package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanReport

interface PlanImportRepository {
    suspend fun structure(text: String): Result<ImportedPlan>
    suspend fun report(uid: String, report: PlanReport): Result<Unit>
}