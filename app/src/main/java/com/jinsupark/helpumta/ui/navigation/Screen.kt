package com.jinsupark.helpumta.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    // 인증
    object Login : Screen("login")
    object SignUp : Screen("signup")
    object AgeVerify : Screen("age_verify")

    // 메인
    object Home : Screen("home")

    object WriteRecord : Screen("record/{groupId}?recordId={recordId}") {
        fun createRoute(groupId: String, recordId: String? = null) =
            if (recordId != null) "record/$groupId?recordId=$recordId"
            else "record/$groupId"
    }
    object MyPage : Screen("mypage")

    // 그룹
    // groupId가 있으면 수정 모드 (WriteRecord의 recordId와 같은 방식)
    object GroupCreate : Screen("group_create?groupId={groupId}") {
        fun createRoute(groupId: String? = null) =
            if (groupId != null) "group_create?groupId=$groupId"
            else "group_create"
    }
    object GroupJoin : Screen("group_join/{groupId}") {
        fun createRoute(groupId: String) = "group_join/$groupId"
    }
    object GroupDetail : Screen("group_detail/{groupId}") {
        fun createRoute(groupId: String) = "group_detail/$groupId"
    }

    // 추출
    object Extract : Screen("extract/{groupId}/{dateMillis}") {
        fun createRoute(groupId: String, dateMillis: Long) = "extract/$groupId/$dateMillis"
    }
    // 개인 운동 카드 — 그룹과 무관해 인자가 없다 (달은 화면 안에서 이동)
    object ExtractPersonal : Screen("extract_personal")

    // 플래너 — 개인 주간 계획
    object Planner : Screen("planner")
    object PlanImport : Screen("plan_import")

    // 운동 진행 — 홈의 시작 버튼은 blockId를 넘기고, 알림·배너로 돌아올 때는 없다
    object Session : Screen("session?blockId={blockId}") {
        fun createRoute(blockId: String? = null) =
            if (blockId != null) "session?blockId=${Uri.encode(blockId)}" else "session"
    }
}
