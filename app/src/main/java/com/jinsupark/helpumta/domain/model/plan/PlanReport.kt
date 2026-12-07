package com.jinsupark.helpumta.domain.model.plan

enum class PlanReportReason { MISSING_ITEM, WRONG_VALUE, NOT_A_PLAN, INAPPROPRIATE, OTHER }

data class PlanReport(
    val inputText: String,
    val result: ImportedPlan,
    val reason: PlanReportReason,
    val memo: String
)

object PlanReportPolicy {
    const val MAX_MEMO_LENGTH = 200
}