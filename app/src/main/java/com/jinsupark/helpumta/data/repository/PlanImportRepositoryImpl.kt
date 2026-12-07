package com.jinsupark.helpumta.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.FirebaseFunctionsException.Code
import com.jinsupark.helpumta.data.mapper.toImportedPlan
import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanImportException
import com.jinsupark.helpumta.domain.model.plan.PlanImportException.Reason
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanReport
import com.jinsupark.helpumta.domain.model.plan.PlanReportPolicy
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.PlanImportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PlanImportRepositoryImpl @Inject constructor(
    private val functions: FirebaseFunctions,
    private val firestore: FirebaseFirestore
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

    // 결과는 콘솔에서 바로 읽히게 글로 펼쳐 저장한다 — 중첩 구조는 규칙으로 크기를 막기도 어렵다
    override suspend fun report(uid: String, report: PlanReport): Result<Unit> =
        try {
            firestore.collection(AI_REPORTS).add(
                mapOf(
                    "uid" to uid,
                    "reason" to report.reason.name,
                    "memo" to report.memo.take(PlanReportPolicy.MAX_MEMO_LENGTH),
                    "inputText" to report.inputText.take(PlanPolicy.MAX_IMPORT_TEXT_LENGTH),
                    "outputText" to report.result.plan.toReportText().take(MAX_OUTPUT_TEXT),
                    "createdAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun FirebaseFunctionsException.toReason(): Reason = when (code) {
        Code.RESOURCE_EXHAUSTED -> Reason.DAILY_LIMIT
        Code.INVALID_ARGUMENT -> Reason.INVALID_TEXT
        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> Reason.UNAVAILABLE
        else -> Reason.UNKNOWN
    }

    private fun WeeklyPlan.toReportText(): String =
        days.joinToString("\n") { day ->
            val blocks = day.blocks.joinToString(" | ") { block ->
                "[${block.title}] " + block.items.joinToString(", ") { it.toReportText() }
            }
            "${WEEKDAYS[day.weekday]}: $blocks"
        }

    private fun PlanItem.toReportText(): String =
        buildList {
            add(name)
            add(kind.name)
            sets?.let { add("${it}세트") }
            reps?.let { add("${it}회") }
            minutes?.let { add("${it}분") }
            distanceKm?.let { add("${it}km") }
            if (note.isNotBlank()) add("메모: $note")
        }.joinToString(" ")

    private companion object {
        const val STRUCTURE_PLAN = "structurePlan"
        // firestore.rules의 aiReports와 같아야 한다
        const val AI_REPORTS = "aiReports"
        const val MAX_OUTPUT_TEXT = 20_000
        val WEEKDAYS = listOf("월", "화", "수", "목", "금", "토", "일")
    }
}