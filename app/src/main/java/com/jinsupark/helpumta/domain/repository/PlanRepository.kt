package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan

interface PlanRepository {
    /** 기본 루틴. 만든 적 없으면 null */
    suspend fun getRoutine(userId: String): Result<WeeklyPlan?>

    /** 그 주만 따로 바꾼 계획. 바꾼 적 없으면 null */
    suspend fun getWeek(userId: String, weekKey: String): Result<WeeklyPlan?>

    suspend fun savePlan(userId: String, target: PlanTarget, plan: WeeklyPlan): Result<Unit>
    suspend fun deletePlan(userId: String, target: PlanTarget): Result<Unit>

    suspend fun getCheckedItems(userId: String, dateKey: String): Result<Set<String>>
    suspend fun setItemChecked(userId: String, dateKey: String, itemId: String, checked: Boolean): Result<Unit>
}
