package com.jinsupark.helpumta.ui.screen.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanDay
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.usecase.plan.GetWeeklyPlanUseCase
import com.jinsupark.helpumta.domain.usecase.plan.SaveWeeklyPlanUseCase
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
    private val getWeeklyPlanUseCase: GetWeeklyPlanUseCase,
    private val saveWeeklyPlanUseCase: SaveWeeklyPlanUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlannerContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<PlannerContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    // 저장 실패 시 되돌릴 기준 — 마지막으로 서버에 반영된 상태
    private var savedPlan = WeeklyPlan()
    private var hasLoaded = false

    init {
        val today = DayKeys.weekdayIndex(System.currentTimeMillis())
        _uiState.update { it.copy(selectedWeekday = today, todayWeekday = today) }
    }

    fun handleIntent(intent: PlannerContract.Intent) {
        when (intent) {
            PlannerContract.Intent.Load -> load()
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
        }
    }

    // 화면에 돌아올 때마다 부른다 (AI 가져오기로 계획이 바뀌었을 수 있다).
    // 한 번 불러온 뒤의 실패는 지금 화면을 지우지 않는다
    private fun load() {
        viewModelScope.launch {
            getWeeklyPlanUseCase().fold(
                onSuccess = { plan ->
                    hasLoaded = true
                    savedPlan = plan ?: WeeklyPlan()
                    _uiState.update { it.copy(plan = savedPlan, isLoading = false, errorMessage = null) }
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

    /** 화면에 먼저 반영하고 저장한다. 실패하면 마지막으로 저장된 상태로 되돌린다 */
    private fun editSelectedDay(transform: (PlanDay) -> PlanDay) {
        val state = _uiState.value
        val next = state.plan.updateDay(state.selectedWeekday, transform)
        _uiState.update { it.copy(plan = next) }

        viewModelScope.launch {
            saveWeeklyPlanUseCase(next).fold(
                onSuccess = { saved ->
                    savedPlan = saved
                    _uiState.update { it.copy(plan = saved) }
                },
                onFailure = {
                    _uiState.update { it.copy(plan = savedPlan) }
                    _sideEffect.emit(PlannerContract.SideEffect.ShowToast("저장하지 못했어요. 다시 시도해주세요."))
                }
            )
        }
    }
}