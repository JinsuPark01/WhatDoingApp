package com.jinsupark.helpumta.ui.screen.session

import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.session.SessionPlan
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.model.session.targetSets

object SessionContract {

    data class UiState(
        val session: WorkoutSession? = null,
        val block: PlanBlock? = null,               // null이면 시작한 뒤 계획에서 블록이 지워진 경우
        val dateKey: String = "",
        val checked: Set<String> = emptySet(),
        val isFinishing: Boolean = false
    ) {
        val items: List<PlanItem> get() = block?.items.orEmpty()

        val currentItem: PlanItem? get() = session?.currentItem(items, checked)

        val totalSets: Int get() = items.sumOf { it.targetSets() }

        val doneSets: Int
            get() = session?.let { s -> items.sumOf { s.doneSets(it, checked) } } ?: 0

        val plan: SessionPlan get() = SessionPlan(dateKey, items, checked)
    }

    sealed interface Intent {
        data class CompleteSet(val itemId: String) : Intent
        data class UndoSet(val itemId: String) : Intent
        data class SelectItem(val itemId: String) : Intent
        data object SkipItem : Intent
        data class SetRestSeconds(val seconds: Int) : Intent
        data object StartRest : Intent
        data class AdjustRest(val deltaSeconds: Int) : Intent
        data object CancelRest : Intent
        data object Finish : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data object NavigateBack : SideEffect
    }
}
