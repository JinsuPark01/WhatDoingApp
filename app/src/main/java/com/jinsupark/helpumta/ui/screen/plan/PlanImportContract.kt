package com.jinsupark.helpumta.ui.screen.plan

import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy

object PlanImportContract {

    data class UiState(
        val text: String = "",
        val isStructuring: Boolean = false,
        val preview: ImportedPlan? = null,
        val hasExistingPlan: Boolean = false,
        val isApplying: Boolean = false
    ) {
        val isTextValid: Boolean get() = text.trim().length >= PlanPolicy.MIN_IMPORT_TEXT_LENGTH
    }

    sealed interface Intent {
        data class UpdateText(val text: String) : Intent
        data object Structure : Intent
        data object BackToInput : Intent
        data object Apply : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data object Applied : SideEffect
    }
}