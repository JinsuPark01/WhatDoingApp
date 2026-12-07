package com.jinsupark.helpumta.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jinsupark.helpumta.domain.usecase.group.GetGroupsWithTodayUseCase
import com.jinsupark.helpumta.domain.usecase.plan.GetTodayPlanUseCase
import com.jinsupark.helpumta.domain.usecase.plan.SetPlanItemCheckedUseCase
import com.jinsupark.helpumta.domain.usecase.record.GetMonthActivityUseCase
import com.jinsupark.helpumta.domain.usecase.session.ObserveSessionUseCase
import com.jinsupark.helpumta.domain.usecase.settings.GetHomeLayoutUseCase
import com.jinsupark.helpumta.domain.usecase.user.RegisterFcmTokenUseCase
import com.jinsupark.helpumta.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getGroupsWithTodayUseCase: GetGroupsWithTodayUseCase,
    private val getHomeLayoutUseCase: GetHomeLayoutUseCase,
    private val getMonthActivityUseCase: GetMonthActivityUseCase,
    private val getTodayPlanUseCase: GetTodayPlanUseCase,
    private val setPlanItemCheckedUseCase: SetPlanItemCheckedUseCase,
    private val observeSessionUseCase: ObserveSessionUseCase,
    private val registerFcmTokenUseCase: RegisterFcmTokenUseCase,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeContract.UiState())
    val uiState = _uiState.asStateFlow()

    private val _sideEffect = MutableSharedFlow<HomeContract.SideEffect>()
    val sideEffect = _sideEffect.asSharedFlow()

    // 알림 권한 요청은 세션당 1회만.
    // 안드로이드는 2번 거부당하면 다이얼로그를 영구 차단하므로,
    // 남은 1번은 마이페이지 토글(사용자가 알림을 명확히 원하는 순간)에 남겨둔다.
    private var notificationPermissionAsked = false

    init {
        observeHomeLayout()
        observeSession()
        handleIntent(HomeContract.Intent.LoadGroups)
        registerFcmToken()
        refreshWidgets()
    }

    fun handleIntent(intent: HomeContract.Intent) {
        when (intent) {
            HomeContract.Intent.LoadGroups -> {
                loadGroups()
                loadMonthActivity()
                loadTodayPlan()
            }
            is HomeContract.Intent.NavigateToGroup -> navigateToGroup(intent.groupId)
            HomeContract.Intent.NavigateToCreateGroup -> navigateToCreateGroup()
            is HomeContract.Intent.TogglePlanItem -> togglePlanItem(intent.itemId)
        }
    }

    // 홈은 로그인/회원가입/자동로그인 모든 경로가 거치는 지점 →
    // FCM 토큰 등록을 여기 한 곳에서 처리한다.
    private fun registerFcmToken() {
        viewModelScope.launch {
            registerFcmTokenUseCase()
        }
    }

    // 로그아웃 상태에서 로그인하면 위젯이 "로그인이 필요해요"인 채로 남는다.
    // init은 세션당 1회 수준이라 비용 부담 없이 그 경로를 덮을 수 있다.
    private fun refreshWidgets() {
        viewModelScope.launch {
            widgetUpdater.refresh()
        }
    }

    private fun observeHomeLayout() {
        viewModelScope.launch {
            getHomeLayoutUseCase().collect { layout ->
                _uiState.update { it.copy(homeLayout = layout) }
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            observeSessionUseCase().collect { session ->
                _uiState.update { it.copy(activeSession = session) }
            }
        }
    }

    private fun loadGroups() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            getGroupsWithTodayUseCase().fold(
                onSuccess = { groups ->
                    // 이전 실패의 에러 문구가 성공 뒤에도 남아 목록을 가리던 버그
                    _uiState.update { it.copy(
                        isLoading = false,
                        groups = groups,
                        errorMessage = null
                    )}
                    // 그룹이 생긴 뒤에야 리마인더가 의미를 가짐 → 이 시점에 권한 요청
                    maybeRequestNotificationPermission(hasGroup = groups.isNotEmpty())
                },
                onFailure = { e ->
                    // ON_RESUME마다 다시 부르므로, 잠깐의 네트워크 실패로 멀쩡한 목록을 에러로 덮지 않는다
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = if (state.groups.isEmpty()) {
                                e.message ?: "그룹을 불러올 수 없습니다"
                            } else null
                        )
                    }
                }
            )
        }
    }

    // 실패하면 잔디만 숨긴다 — 부가 정보라 에러를 띄우지 않는다
    private fun loadMonthActivity() {
        viewModelScope.launch {
            getMonthActivityUseCase(System.currentTimeMillis()).onSuccess { activity ->
                _uiState.update { it.copy(monthActivity = activity) }
            }
        }
    }

    // 실패하면 이전 값을 유지한다 — 처음부터 실패면 섹션이 아예 안 보인다
    private fun loadTodayPlan() {
        viewModelScope.launch {
            getTodayPlanUseCase().onSuccess { plan ->
                _uiState.update { it.copy(todayPlan = plan, isPlanLoaded = true) }
            }
        }
    }

    /** 체크는 화면에 먼저 반영하고 저장한다. 실패하면 그 항목만 되돌린다 */
    private fun togglePlanItem(itemId: String) {
        val plan = _uiState.value.todayPlan ?: return
        val nowChecked = itemId !in plan.checked

        applyCheck(itemId, nowChecked)

        viewModelScope.launch {
            setPlanItemCheckedUseCase(plan.dateKey, itemId, nowChecked).onFailure {
                applyCheck(itemId, !nowChecked)
                _sideEffect.emit(HomeContract.SideEffect.ShowToast("체크를 저장하지 못했어요"))
            }
        }
    }

    private fun applyCheck(itemId: String, checked: Boolean) {
        _uiState.update { state ->
            val plan = state.todayPlan ?: return@update state
            state.copy(
                todayPlan = plan.copy(
                    checked = if (checked) plan.checked + itemId else plan.checked - itemId
                )
            )
        }
    }

    private suspend fun maybeRequestNotificationPermission(hasGroup: Boolean) {
        if (!hasGroup || notificationPermissionAsked) return
        notificationPermissionAsked = true
        _sideEffect.emit(HomeContract.SideEffect.RequestNotificationPermission)
    }

    private fun navigateToGroup(groupId: String) {
        viewModelScope.launch {
            _sideEffect.emit(HomeContract.SideEffect.NavigateToGroup(groupId))
        }
    }

    private fun navigateToCreateGroup() {
        viewModelScope.launch {
            _sideEffect.emit(HomeContract.SideEffect.NavigateToCreateGroup)
        }
    }
}
