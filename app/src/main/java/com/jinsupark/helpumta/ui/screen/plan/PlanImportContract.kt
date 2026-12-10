package com.jinsupark.helpumta.ui.screen.plan

import com.jinsupark.helpumta.domain.model.plan.ApplyMode
import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanReportReason
import com.jinsupark.helpumta.domain.model.plan.PlanScope

object PlanImportContract {

    data class UiState(
        val text: String = "",
        val isStructuring: Boolean = false,
        val preview: ImportedPlan? = null,
        val isApplySheetOpen: Boolean = false,
        val isApplying: Boolean = false,
        val isReportSheetOpen: Boolean = false,
        val reportReason: PlanReportReason? = null,
        val reportMemo: String = "",
        val isReporting: Boolean = false,
        val isReported: Boolean = false
    ) {
        val isTextValid: Boolean get() = text.trim().length >= PlanPolicy.MIN_IMPORT_TEXT_LENGTH
    }

    sealed interface Intent {
        data class UpdateText(val text: String) : Intent
        data object Structure : Intent
        data object BackToInput : Intent
        data object OpenApply : Intent
        data object DismissApply : Intent
        data class Apply(val scope: PlanScope, val mode: ApplyMode) : Intent
        data object OpenReport : Intent
        data object DismissReport : Intent
        data class SelectReportReason(val reason: PlanReportReason) : Intent
        data class UpdateReportMemo(val memo: String) : Intent
        data object SubmitReport : Intent
    }

    sealed interface SideEffect {
        data class ShowToast(val message: String) : SideEffect
        data object Applied : SideEffect
    }
}
