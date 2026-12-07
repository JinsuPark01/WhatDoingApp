package com.jinsupark.helpumta.ui.screen.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.usecase.plan.GetTodayPlanUseCase
import com.jinsupark.helpumta.domain.usecase.session.AdjustRestUseCase
import com.jinsupark.helpumta.domain.usecase.session.CancelRestUseCase
import com.jinsupark.helpumta.domain.usecase.session.CompleteSetUseCase
import com.jinsupark.helpumta.domain.usecase.session.FinishSessionUseCase
import com.jinsupark.helpumta.domain.usecase.session.ObserveSessionUseCase
import com.jinsupark.helpumta.domain.usecase.session.SelectItemUseCase
import com.jinsupark.helpumta.domain.usecase.session.SessionUpdate
import com.jinsupark.helpumta.domain.usecase.session.SetRestSecondsUseCase
import com.jinsupark.helpumta.domain.usecase.session.StartRestUseCase
import com.jinsupark.helpumta.domain.usecase.session.StartSessionUseCase
import com.jinsupark.helpumta.domain.usecase.session.UndoSetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeSessionUseCase: ObserveSessionUseCase,
    private val startSessionUseCase: StartSessionUseCase,
    private val completeSetUseCase: CompleteSetUseCase,
    private val undoSetUseCase: UndoSetUseCase,
    private val selectItemUseCase: SelectItemUseCase,
    private val startRestUseCase: StartRestUseCase,
    private val setRestSecondsUseCase: SetRestSecondsUseCase,
    private val adjustRestUseCase: AdjustRestUseCase,
    private val cancelRestUseCase: CancelRestUseCase,
    private val finishSessionUseCase: FinishSessionUseCase,
    private val getTodayPlanUseCase: GetTodayPlanUseCase
) : ViewModel() {

    // 홈의 시작 버튼으로 오면 블록 id가 있고, 알림·홈 배너로 돌아오면 없다
    private val requestedBlockId: String? = savedStateHandle[ARG_BLOCK_ID]

    private var blocks: List<PlanBlock> = emptyList()

    // 세트 완료를 빠르게 연달아 눌러도 읽고-쓰기가 겹쳐 한 번이 사라지지 않게 순서대로 처리한다
    private val sessionMutex = Mutex()

    private val _uiState = MutableStateFlow(SessionContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<SessionContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    init {
        load()
    }

    fun handleIntent(intent: SessionContract.Intent) {
        when (intent) {
            is SessionContract.Intent.CompleteSet -> launchWithCheck { completeSetUseCase(plan(), intent.itemId) }
            is SessionContract.Intent.UndoSet -> launchWithCheck { undoSetUseCase(plan(), intent.itemId) }
            is SessionContract.Intent.SelectItem -> launchLocked { selectItemUseCase(plan(), intent.itemId) }
            SessionContract.Intent.SkipItem -> skipItem()
            is SessionContract.Intent.SetRestSeconds -> launchLocked { setRestSecondsUseCase(intent.seconds) }
            SessionContract.Intent.StartRest -> launchLocked { startRestUseCase() }
            is SessionContract.Intent.AdjustRest -> launchLocked { adjustRestUseCase(intent.deltaSeconds) }
            SessionContract.Intent.CancelRest -> launchLocked { cancelRestUseCase() }
            SessionContract.Intent.Finish -> finish()
        }
    }

    private fun load() {
        viewModelScope.launch {
            getTodayPlanUseCase().onSuccess { plan ->
                blocks = plan?.blocks.orEmpty()
                _uiState.update {
                    it.copy(dateKey = plan?.dateKey.orEmpty(), checked = plan?.checked.orEmpty())
                }
            }

            blocks.find { it.id == requestedBlockId }?.let { block ->
                startSessionUseCase(block, _uiState.value.checked)
            }

            observeSessionUseCase().collect { session ->
                if (session == null) {
                    // 끝내기로 비워진 거면 이미 나가는 중이다
                    if (_uiState.value.isFinishing) return@collect
                    if (requestedBlockId != null) {
                        _sideEffect.emit(SessionContract.SideEffect.ShowToast("운동을 시작하지 못했어요"))
                    }
                    _sideEffect.emit(SessionContract.SideEffect.NavigateBack)
                    return@collect
                }
                _uiState.update {
                    it.copy(session = session, block = blocks.find { b -> b.id == session.blockId })
                }
            }
        }
    }

    private fun plan() = _uiState.value.plan

    private fun launchLocked(action: suspend () -> Unit) {
        viewModelScope.launch { sessionMutex.withLock { action() } }
    }

    // 체크가 바뀌는 동작 — 결과로 받은 체크를 화면에 반영하고, 계획 저장이 실패했으면 알린다
    private fun launchWithCheck(action: suspend () -> SessionUpdate) {
        viewModelScope.launch {
            // 다음 동작이 바뀐 체크를 읽도록 잠금 안에서 반영한다
            val result = sessionMutex.withLock {
                action().also { r -> _uiState.update { it.copy(checked = r.checked) } }
            }
            if (result.syncFailed) {
                _sideEffect.emit(SessionContract.SideEffect.ShowToast("오늘 계획 체크를 저장하지 못했어요"))
            }
        }
    }

    private fun skipItem() {
        val state = _uiState.value
        val session = state.session ?: return
        val current = state.currentItem ?: return
        val index = state.items.indexOf(current)
        val next = (state.items.drop(index + 1) + state.items.take(index))
            .firstOrNull { !session.isDone(it, state.checked) }
            ?: return
        launchLocked { selectItemUseCase(plan(), next.id) }
    }

    private fun finish() {
        if (_uiState.value.isFinishing) return
        _uiState.update { it.copy(isFinishing = true) }

        viewModelScope.launch {
            val finished = sessionMutex.withLock { finishSessionUseCase() }
            if (finished != null) {
                _sideEffect.emit(
                    SessionContract.SideEffect.ShowToast(
                        "${finished.title} ${finished.minutes}분 · ${finished.completedSets}세트 끝!"
                    )
                )
            }
            _sideEffect.emit(SessionContract.SideEffect.NavigateBack)
        }
    }

    companion object {
        // NavGraph의 세션 화면 인자 이름과 같아야 한다
        const val ARG_BLOCK_ID = "blockId"
    }
}
