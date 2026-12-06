package com.jinsupark.helpumta.ui.screen.plan

import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan

object PlannerContract {

    data class UiState(
        val plan: WeeklyPlan = WeeklyPlan(),
        val selectedWeekday: Int = 0,
        val todayWeekday: Int = 0,
        val isLoading: Boolean = true,
        val errorMessage: String? = null
    )

    sealed interface Intent {
        data object Load : Intent
        data class SelectWeekday(val weekday: Int) : Intent
        data class AddBlock(val title: String) : Intent
        data class RenameBlock(val blockId: String, val title: String) : Intent
        data class DeleteBlock(val blockId: String) : Intent
        data class SaveItem(val blockId: String, val item: PlanItem) : Intent   // id가 같으면 수정, 없으면 추가
        data class DeleteItem(val blockId: String, val itemId: String) : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
    }
}