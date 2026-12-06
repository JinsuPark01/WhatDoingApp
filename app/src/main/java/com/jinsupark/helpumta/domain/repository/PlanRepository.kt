package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan

interface PlanRepository {
    /** 계획을 만든 적 없으면 null */
    suspend fun getPlan(userId: String): Result<WeeklyPlan?>
    suspend fun savePlan(userId: String, plan: WeeklyPlan): Result<Unit>

    suspend fun getCheckedItems(userId: String, dateKey: String): Result<Set<String>>
    suspend fun setItemChecked(userId: String, dateKey: String, itemId: String, checked: Boolean): Result<Unit>
}