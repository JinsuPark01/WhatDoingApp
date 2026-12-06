package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.plan.ImportedPlan

interface PlanImportRepository {
    suspend fun structure(text: String): Result<ImportedPlan>
}