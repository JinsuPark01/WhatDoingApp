package com.jinsupark.helpumta.domain.model.plan

data class ImportedPlan(
    val plan: WeeklyPlan,
    val autoAssignedWeekdays: Boolean   // 요일 없이 온 계획을 서버가 고르게 배치했는지
)

class PlanImportException(val reason: Reason) : Exception(reason.name) {
    enum class Reason { NOT_A_PLAN, DAILY_LIMIT, INVALID_TEXT, UNAVAILABLE, UNKNOWN }
}