package com.jinsupark.helpumta.ui.screen.plan

import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanScope
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.isEmpty

object PlannerContract {

    data class UiState(
        val scope: PlanScope = PlanScope.WEEK,
        val routine: WeeklyPlan = WeeklyPlan(),
        val week: WeeklyPlan? = null,           // null = 이번 주는 루틴을 그대로 따른다
        val weekKey: String = "",
        val selectedWeekday: Int = 0,
        val todayWeekday: Int = 0,
        val isLoading: Boolean = true,
        val isBusy: Boolean = false,            // 이번 주 비우기·되돌리기·지난주 가져오기 처리 중
        val errorMessage: String? = null
    ) {
        // 이번 주 탭은 따로 바꾼 계획이 없으면 루틴을 보여준다 — 고치는 순간 그 복사본이 이번 주 계획이 된다
        val displayed: WeeklyPlan
            get() = when (scope) {
                PlanScope.WEEK -> week ?: routine
                PlanScope.ROUTINE -> routine
            }

        val hasWeekOverride: Boolean get() = week != null
        val isRoutineEmpty: Boolean get() = routine.isEmpty
    }

    sealed interface Intent {
        data object Load : Intent
        data class SelectScope(val scope: PlanScope) : Intent
        data class SelectWeekday(val weekday: Int) : Intent
        data class AddBlock(val title: String) : Intent
        data class RenameBlock(val blockId: String, val title: String) : Intent
        data class DeleteBlock(val blockId: String) : Intent
        data class SaveItem(val blockId: String, val item: PlanItem) : Intent   // id가 같으면 수정, 없으면 추가
        data class DeleteItem(val blockId: String, val itemId: String) : Intent
        data class SwapDay(val targetWeekday: Int) : Intent
        data object ClearDay : Intent
        data object ClearWeek : Intent
        data object ResetWeek : Intent
        data object CopyLastWeek : Intent
        data object UndoImport : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
    }
}
