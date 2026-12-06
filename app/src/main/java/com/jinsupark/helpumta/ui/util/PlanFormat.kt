package com.jinsupark.helpumta.ui.util

import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanItemKind

internal val WEEKDAY_SHORT = listOf("월", "화", "수", "목", "금", "토", "일")
internal val WEEKDAY_FULL = listOf("월요일", "화요일", "수요일", "목요일", "금요일", "토요일", "일요일")

internal fun PlanItemKind.label(): String = when (this) {
    PlanItemKind.STRENGTH -> "근력"
    PlanItemKind.CARDIO -> "유산소"
    PlanItemKind.SESSION -> "기타"
}

// 홈 체크리스트와 플래너가 같이 쓴다
fun PlanItem.detailText(): String = when (kind) {
    PlanItemKind.STRENGTH -> listOfNotNull(
        sets?.let { "${it}세트" },
        reps?.let { "${it}회" }
    ).joinToString(" × ")
    PlanItemKind.CARDIO -> listOfNotNull(
        distanceKm?.let { "${formatNumber(it)}km" },
        minutes?.let { "${it}분" }
    ).joinToString(" · ")
    PlanItemKind.SESSION -> minutes?.let { "${it}분" }.orEmpty()
}

internal fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()