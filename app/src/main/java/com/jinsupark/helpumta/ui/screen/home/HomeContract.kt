package com.jinsupark.helpumta.ui.screen.home

import com.jinsupark.helpumta.domain.model.group.GroupToday
import com.jinsupark.helpumta.domain.model.plan.TodayPlan
import com.jinsupark.helpumta.domain.model.record.MonthActivity
import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import com.jinsupark.helpumta.domain.model.settings.HomeLayout

object HomeContract {

    data class UiState(
        val isLoading: Boolean = false,
        val groups: List<GroupToday> = emptyList(),
        val homeLayout: HomeLayout = HomeLayout.GRID,
        val monthActivity: MonthActivity? = null,   // null이면 잔디를 숨긴다 (로드 전·실패)
        val todayPlan: TodayPlan? = null,           // null = 계획 없음
        val isPlanLoaded: Boolean = false,          // 로드 전에 '계획 짜기'가 잠깐 보였다 바뀌지 않게
        val activeSession: WorkoutSession? = null,  // 진행 중인 운동 — 있으면 배너를 띄우고 시작 버튼을 숨긴다
        val errorMessage: String? = null
    )

    sealed interface Intent {
        data object LoadGroups : Intent
        data class NavigateToGroup(val groupId: String) : Intent
        data object NavigateToCreateGroup : Intent
        data class TogglePlanItem(val itemId: String) : Intent
    }

    sealed interface SideEffect {
        data class NavigateToGroup(val groupId: String) : SideEffect
        data object NavigateToCreateGroup : SideEffect
        data object RequestNotificationPermission : SideEffect
        data class ShowToast(val message: String) : SideEffect
    }
}
