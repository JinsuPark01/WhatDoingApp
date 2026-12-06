package com.jinsupark.helpumta.data.repository

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.FirebaseFunctionsException.Code
import com.jinsupark.helpumta.data.mapper.toImportedPlan
import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanImportException
import com.jinsupark.helpumta.domain.model.plan.PlanImportException.Reason
import com.jinsupark.helpumta.domain.repository.PlanImportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PlanImportRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions
) : PlanImportRepository {

    override suspend fun structure(text: String): Result<ImportedPlan> =
        try {
            val result = functions.getHttpsCallable(STRUCTURE_PLAN)
                .call(mapOf("text" to text))
                .await()
            Result.success(result.getData().toImportedPlan())
        } catch (e: CancellationException) {
            throw e
        } catch (e: PlanImportException) {
            Result.failure(e)
        } catch (e: FirebaseFunctionsException) {
            Result.failure(PlanImportException(e.toReason()))
        } catch (e: Exception) {
            Result.failure(PlanImportException(Reason.UNKNOWN))
        }

    private fun FirebaseFunctionsException.toReason(): Reason = when (code) {
        Code.RESOURCE_EXHAUSTED -> Reason.DAILY_LIMIT
        Code.INVALID_ARGUMENT -> Reason.INVALID_TEXT
        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> Reason.UNAVAILABLE
        else -> Reason.UNKNOWN
    }

    private companion object {
        const val STRUCTURE_PLAN = "structurePlan"
    }
}