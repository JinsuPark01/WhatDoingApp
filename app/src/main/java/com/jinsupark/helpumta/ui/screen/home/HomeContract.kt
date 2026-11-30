package com.jinsupark.helpumta.ui.screen.home

import com.jinsupark.helpumta.domain.model.GroupToday
import com.jinsupark.helpumta.domain.model.HomeLayout
import com.jinsupark.helpumta.domain.model.MonthActivity

object HomeContract {

    data class UiState(
        val isLoading: Boolean = false,
        val groups: List<GroupToday> = emptyList(),
        val homeLayout: HomeLayout = HomeLayout.GRID,
        val monthActivity: MonthActivity? = null,   // null이면 잔디를 숨긴다 (로드 전·실패)
        val errorMessage: String? = null
    )

    sealed interface Intent {
        data object LoadGroups : Intent
        data class NavigateToGroup(val groupId: String) : Intent
        data object NavigateToCreateGroup : Intent
    }

    sealed interface SideEffect {
        data class NavigateToGroup(val groupId: String) : SideEffect
        data object NavigateToCreateGroup : SideEffect
        data object RequestNotificationPermission : SideEffect
    }
}