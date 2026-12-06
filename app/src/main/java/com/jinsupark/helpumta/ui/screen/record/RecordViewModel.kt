package com.jinsupark.helpumta.ui.screen.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.record.WorkoutPolicy
import com.jinsupark.helpumta.domain.usecase.record.AddRecentWorkoutTypeUseCase
import com.jinsupark.helpumta.domain.usecase.record.CreateRecordUseCase
import com.jinsupark.helpumta.domain.usecase.record.GetRecentWorkoutTypesUseCase
import com.jinsupark.helpumta.domain.usecase.record.GetRecordByIdUseCase
import com.jinsupark.helpumta.domain.usecase.plan.GetTodayPlanUseCase
import com.jinsupark.helpumta.domain.usecase.record.UpdateRecordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecordViewModel @Inject constructor(
    private val createRecordUseCase: CreateRecordUseCase,
    private val updateRecordUseCase: UpdateRecordUseCase,
    private val getRecordByIdUseCase: GetRecordByIdUseCase,
    private val getRecentWorkoutTypesUseCase: GetRecentWorkoutTypesUseCase,
    private val addRecentWorkoutTypeUseCase: AddRecentWorkoutTypeUseCase,
    private val getTodayPlanUseCase: GetTodayPlanUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecordContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<RecordContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    init {
        observeRecentWorkoutTypes()
    }

    fun handleIntent(intent: RecordContract.Intent) {
        when (intent) {
            is RecordContract.Intent.Initialize -> {
                if (_uiState.value.groupId.isNotBlank()) return  // 중복 방어
                _uiState.update { it.copy(
                    groupId = intent.groupId,
                    recordId = intent.recordId
                )}
                if (intent.recordId != null) {
                    loadRecord(intent.recordId)
                } else {
                    loadTodayBlocks()
                }
            }
            is RecordContract.Intent.UpdateWorkoutType -> {
                _uiState.update { it.copy(workoutType = intent.type) }
            }
            is RecordContract.Intent.UpdateDuration -> {
                val filtered = intent.duration.filter { it.isDigit() }
                val capped = when {
                    filtered.isEmpty() -> filtered                          // 지우는 중 허용
                    (filtered.toLongOrNull() ?: Long.MAX_VALUE) > WorkoutPolicy.MAX_DURATION_MINUTES ->
                        _uiState.value.workoutDuration                     // 초과 입력 무시
                    else -> filtered
                }
                _uiState.update { it.copy(workoutDuration = capped) }
            }
            is RecordContract.Intent.UpdateImage -> {
                _uiState.update { it.copy(imageUri = intent.uri) }
            }
            is RecordContract.Intent.UpdateComment -> {
                _uiState.update { it.copy(comment = intent.comment) }
            }
            RecordContract.Intent.SubmitRecord -> submitRecord()
        }
    }

    private fun observeRecentWorkoutTypes() {
        viewModelScope.launch {
            getRecentWorkoutTypesUseCase().collect { types ->
                _uiState.update { it.copy(recentWorkoutTypes = types) }
            }
        }
    }

    // 오늘 운동이 하나면 바로 채운다. 여럿이면 어느 그룹에 올리는 기록인지 몰라서 칩으로만 보여준다.
    // 계획은 부가 정보라 실패해도 기록 작성은 그대로 된다
    private fun loadTodayBlocks() {
        viewModelScope.launch {
            getTodayPlanUseCase().onSuccess { plan ->
                val titles = plan?.blocks.orEmpty()
                    .map { it.title.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                _uiState.update { state ->
                    // 불러오는 사이 사용자가 먼저 입력했으면 덮어쓰지 않는다
                    val prefill = titles.singleOrNull()?.takeIf { state.workoutType.isBlank() }
                    state.copy(
                        todayBlockTitles = titles,
                        workoutType = prefill ?: state.workoutType
                    )
                }
            }
        }
    }

    private fun submitRecord() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val state = _uiState.value
            val result = if (state.isEditMode) {
                updateRecordUseCase(
                    recordId = state.recordId!!,
                    workoutType = state.workoutType,
                    workoutDuration = state.workoutDuration.toInt(),
                    imageUri = state.imageUri,
                    comment = state.comment
                ).map { state.recordId }
            } else {
                createRecordUseCase(
                    groupId = state.groupId,
                    workoutType = state.workoutType,
                    workoutDuration = state.workoutDuration.toInt(),
                    imageUri = state.imageUri,
                    comment = state.comment
                )
            }

            result.fold(
                onSuccess = {
                    // 저장에 성공한 종목만 추천에 남긴다 (입력하다 그만둔 값은 남기지 않음)
                    addRecentWorkoutTypeUseCase(state.workoutType)

                    _uiState.update { it.copy(isLoading = false) }
                    val msg = if (state.isEditMode) "기록을 수정했어요!" else "기록을 저장했어요!"
                    _sideEffect.emit(RecordContract.SideEffect.ShowToast(msg))
                    _sideEffect.emit(RecordContract.SideEffect.NavigateBack)
                },
                onFailure = {
                    _uiState.update { it.copy(isLoading = false) }
                    val msg = if (state.isEditMode) "기록 수정에 실패했어요" else "기록 저장에 실패했어요"
                    _sideEffect.emit(RecordContract.SideEffect.ShowToast(msg))
                }
            )
        }
    }

    private fun loadRecord(recordId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializing = true) }
            getRecordByIdUseCase(recordId).fold(
                onSuccess = { record ->
                    _uiState.update { it.copy(
                        isInitializing = false,
                        workoutType = record.workoutType,
                        workoutDuration = record.workoutDuration.toString(),
                        imageUri = record.imageUrl.ifBlank { null },  // 기존 URL을 imageUri로
                        comment = record.comment
                    )}
                },
                onFailure = {
                    _uiState.update { it.copy(isInitializing = false) }
                    _sideEffect.emit(RecordContract.SideEffect.ShowToast("기록을 불러오지 못했어요"))
                    _sideEffect.emit(RecordContract.SideEffect.NavigateBack)
                }
            )
        }
    }
}