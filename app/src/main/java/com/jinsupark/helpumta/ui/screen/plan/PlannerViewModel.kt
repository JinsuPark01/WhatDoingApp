package com.jinsupark.helpumta.ui.screen.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanDay
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanScope
import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.swapDays
import com.jinsupark.helpumta.domain.usecase.plan.CopyLastWeekUseCase
import com.jinsupark.helpumta.domain.usecase.plan.GetPlannerPlansUseCase
import com.jinsupark.helpumta.domain.usecase.plan.ResetWeekUseCase
import com.jinsupark.helpumta.domain.usecase.plan.SaveWeeklyPlanUseCase
import com.jinsupark.helpumta.domain.usecase.plan.UndoPlanImportUseCase
import com.jinsupark.helpumta.domain.util.DayKeys
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val getPlannerPlansUseCase: GetPlannerPlansUseCase,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase,
    private val resetWeekUseCase: ResetWeekUseCase,
    private val copyLastWeekUseCase: CopyLastWeekUseCase,
    private val undoPlanImportUseCase: UndoPlanImportUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlannerContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<PlannerContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    // 저장 실패 시 되돌릴 기준 — 마지막으로 서버에 반영된 상태
    private var savedRoutine = WeeklyPlan()
    private var savedWeek: WeeklyPlan? = null
    private var hasLoaded = false

    init {
        val today = DayKeys.weekdayIndex(System.currentTimeMillis())
        _uiState.update { it.copy(selectedWeekday = today, todayWeekday = today) }
    }

    fun handleIntent(intent: PlannerContract.Intent) {
        when (intent) {
            PlannerContract.Intent.Load -> load()
            is PlannerContract.Intent.SelectScope ->
                _uiState.update { it.copy(scope = intent.scope) }
            is PlannerContract.Intent.SelectWeekday ->
                _uiState.update { it.copy(selectedWeekday = intent.weekday) }
            is PlannerContract.Intent.AddBlock -> editSelectedDay { day ->
                if (day.blocks.size >= PlanPolicy.MAX_BLOCKS_PER_DAY) day
                else day.copy(blocks = day.blocks + PlanBlock(id = UUID.randomUUID().toString(), title = intent.title))
            }
            is PlannerContract.Intent.RenameBlock ->
                editBlock(intent.blockId) { it.copy(title = intent.title) }
            is PlannerContract.Intent.DeleteBlock -> editSelectedDay { day ->
                day.copy(blocks = day.blocks.filterNot { it.id == intent.blockId })
            }
            is PlannerContract.Intent.SaveItem -> editBlock(intent.blockId) { block ->
                val exists = block.items.any { it.id == intent.item.id }
                block.copy(
                    items = if (exists) block.items.map { if (it.id == intent.item.id) intent.item else it }
                    else (block.items + intent.item).take(PlanPolicy.MAX_ITEMS_PER_BLOCK)
                )
            }
            is PlannerContract.Intent.DeleteItem -> editBlock(intent.blockId) { block ->
                block.copy(items = block.items.filterNot { it.id == intent.itemId })
            }
            is PlannerContract.Intent.SwapDay -> swapDay(intent.targetWeekday)
            PlannerContract.Intent.ClearDay -> editSelectedDay { it.copy(blocks = emptyList()) }
            PlannerContract.Intent.ClearWeek -> clearWeek()
            PlannerContract.Intent.ResetWeek -> resetWeek()
            PlannerContract.Intent.CopyLastWeek -> copyLastWeek()
            PlannerContract.Intent.UndoImport -> undoImport()
        }
    }

    // 화면에 돌아올 때마다 부른다 (AI 가져오기로 계획이 바뀌었을 수 있다).
    // 한 번 불러온 뒤의 실패는 지금 화면을 지우지 않는다
    private fun load() {
        viewModelScope.launch {
            getPlannerPlansUseCase().fold(
                onSuccess = { plans ->
                    hasLoaded = true
                    savedRoutine = plans.routine ?: WeeklyPlan()
                    savedWeek = plans.week
                    _uiState.update {
                        it.copy(
                            routine = savedRoutine,
                            week = savedWeek,
                            weekKey = plans.weekKey,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = {
                    if (!hasLoaded) {
                        _uiState.update { it.copy(isLoading = false, errorMessage = "계획을 불러오지 못했어요") }
                    }
                }
            )
        }
    }

    private fun editBlock(blockId: String, transform: (PlanBlock) -> PlanBlock) {
        editSelectedDay { day ->
            day.copy(blocks = day.blocks.map { if (it.id == blockId) transform(it) else it })
        }
    }

    private fun editSelectedDay(transform: (PlanDay) -> PlanDay) {
        val weekday = _uiState.value.selectedWeekday
        editPlan { it.updateDay(weekday, transform) }
    }

    // 바꾼 요일로 따라가야 방금 옮긴 운동이 바로 보인다
    private fun swapDay(targetWeekday: Int) {
        val selected = _uiState.value.selectedWeekday
        if (targetWeekday == selected) return
        editPlan { it.swapDays(selected, targetWeekday) }
        _uiState.update { it.copy(selectedWeekday = targetWeekday) }
    }

    /** 지금 탭의 계획을 고친다. 화면에 먼저 반영하고 저장하며, 실패하면 마지막으로 저장된 상태로 되돌린다 */
    private fun editPlan(transform: (WeeklyPlan) -> WeeklyPlan) {
        val state = _uiState.value
        val scope = state.scope
        val next = transform(state.displayed)
        showPlan(scope, next)

        viewModelScope.launch {
            saveWeeklyPlanUseCase(next, targetOf(scope)).fold(
                onSuccess = { saved ->
                    rememberSaved(scope, saved)
                    showPlan(scope, saved)
                },
                onFailure = {
                    _uiState.update { it.copy(routine = savedRoutine, week = savedWeek) }
                    _sideEffect.emit(PlannerContract.SideEffect.ShowToast("저장하지 못했어요. 다시 시도해주세요."))
                }
            )
        }
    }

    // 루틴이 있어도 이번 주엔 아무것도 깔지 않는다 — 빈 이번 주 계획을 저장해 루틴을 가린다
    private fun clearWeek() {
        runWeekAction("이번 주를 비우지 못했어요") {
            saveWeeklyPlanUseCase(WeeklyPlan(), targetOf(PlanScope.WEEK)).map { saved ->
                rememberSaved(PlanScope.WEEK, saved)
                _uiState.update { it.copy(week = saved) }
            }
        }
    }

    private fun resetWeek() {
        val weekKey = _uiState.value.weekKey
        runWeekAction("루틴으로 되돌리지 못했어요") {
            resetWeekUseCase(weekKey).map {
                savedWeek = null
                _uiState.update { it.copy(week = null) }
            }
        }
    }

    private fun copyLastWeek() {
        runWeekAction("지난주 계획을 가져오지 못했어요") {
            copyLastWeekUseCase().map { copied ->
                if (copied == null) {
                    _sideEffect.emit(PlannerContract.SideEffect.ShowToast("지난주에 따로 짠 계획이 없어요"))
                } else {
                    rememberSaved(PlanScope.WEEK, copied)
                    _uiState.update { it.copy(week = copied) }
                }
            }
        }
    }

    private fun undoImport() {
        runWeekAction("되돌리지 못했어요") {
            undoPlanImportUseCase().onSuccess { load() }
        }
    }

    private fun runWeekAction(failMessage: String, action: suspend () -> Result<Unit>) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            action().onFailure {
                _sideEffect.emit(PlannerContract.SideEffect.ShowToast(failMessage))
            }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    private fun showPlan(scope: PlanScope, plan: WeeklyPlan) {
        _uiState.update {
            when (scope) {
                PlanScope.WEEK -> it.copy(week = plan)
                PlanScope.ROUTINE -> it.copy(routine = plan)
            }
        }
    }

    private fun rememberSaved(scope: PlanScope, plan: WeeklyPlan) {
        when (scope) {
            PlanScope.WEEK -> savedWeek = plan
            PlanScope.ROUTINE -> savedRoutine = plan
        }
    }

    private fun targetOf(scope: PlanScope): PlanTarget = when (scope) {
        PlanScope.WEEK -> PlanTarget.Week(_uiState.value.weekKey)
        PlanScope.ROUTINE -> PlanTarget.Routine
    }
}
