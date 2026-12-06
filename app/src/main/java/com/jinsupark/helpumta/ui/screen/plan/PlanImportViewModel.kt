package com.jinsupark.helpumta.ui.screen.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.plan.PlanImportException
import com.jinsupark.helpumta.domain.model.plan.PlanImportException.Reason
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.usecase.plan.GetWeeklyPlanUseCase
import com.jinsupark.helpumta.domain.usecase.plan.SaveWeeklyPlanUseCase
import com.jinsupark.helpumta.domain.usecase.plan.StructurePlanTextUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlanImportViewModel @Inject constructor(
    private val structurePlanTextUseCase: StructurePlanTextUseCase,
    private val getWeeklyPlanUseCase: GetWeeklyPlanUseCase,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlanImportContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<PlanImportContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    init {
        checkExistingPlan()
    }

    fun handleIntent(intent: PlanImportContract.Intent) {
        when (intent) {
            is PlanImportContract.Intent.UpdateText ->
                _uiState.update { it.copy(text = intent.text.take(PlanPolicy.MAX_IMPORT_TEXT_LENGTH)) }
            PlanImportContract.Intent.Structure -> structure()
            PlanImportContract.Intent.BackToInput -> _uiState.update { it.copy(preview = null) }
            PlanImportContract.Intent.Apply -> apply()
        }
    }

    // 덮어쓰기 확인을 띄울지 정하는 용도 — 실패하면 확인을 띄우는 쪽(안전한 쪽)으로 둔다
    private fun checkExistingPlan() {
        viewModelScope.launch {
            val hasPlan = getWeeklyPlanUseCase().fold(
                onSuccess = { plan -> plan?.days?.any { it.items.isNotEmpty() } == true },
                onFailure = { true }
            )
            _uiState.update { it.copy(hasExistingPlan = hasPlan) }
        }
    }

    private fun structure() {
        val state = _uiState.value
        if (!state.isTextValid || state.isStructuring) return

        _uiState.update { it.copy(isStructuring = true) }
        viewModelScope.launch {
            structurePlanTextUseCase(state.text).fold(
                onSuccess = { imported ->
                    _uiState.update { it.copy(isStructuring = false, preview = imported) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isStructuring = false) }
                    _sideEffect.emit(PlanImportContract.SideEffect.ShowToast(e.toMessage()))
                }
            )
        }
    }

    private fun apply() {
        val state = _uiState.value
        val preview = state.preview ?: return
        if (state.isApplying) return

        _uiState.update { it.copy(isApplying = true) }
        viewModelScope.launch {
            saveWeeklyPlanUseCase(preview.plan).fold(
                onSuccess = {
                    _sideEffect.emit(PlanImportContract.SideEffect.ShowToast("플래너에 적용했어요"))
                    _sideEffect.emit(PlanImportContract.SideEffect.Applied)
                },
                onFailure = {
                    _uiState.update { it.copy(isApplying = false) }
                    _sideEffect.emit(PlanImportContract.SideEffect.ShowToast("적용하지 못했어요. 다시 시도해주세요."))
                }
            )
        }
    }

    private fun Throwable.toMessage(): String = when ((this as? PlanImportException)?.reason) {
        Reason.NOT_A_PLAN -> "운동 계획을 찾지 못했어요. 어떤 운동을 하는지 적힌 글을 넣어주세요."
        Reason.DAILY_LIMIT -> "AI 정리는 하루 ${PlanPolicy.DAILY_IMPORT_LIMIT}번까지예요. 내일 다시 시도해주세요."
        Reason.INVALID_TEXT -> "정리할 수 없는 글이에요. 조금 줄여서 다시 시도해주세요."
        Reason.UNAVAILABLE -> "AI가 응답하지 않아요. 잠시 후 다시 시도해주세요."
        else -> "정리하지 못했어요. 다시 시도해주세요."
    }
}