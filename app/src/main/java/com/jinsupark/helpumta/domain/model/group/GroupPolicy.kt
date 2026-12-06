package com.jinsupark.helpumta.domain.model.group

object GroupPolicy {
    const val MAX_MEMBERS = 4
    const val MAX_NAME_LENGTH = 20
    const val MAX_DESCRIPTION_LENGTH = 100

    // 주간 목표 = 일주일(월~일) 중 기록한 날 수. 하루 1회 기록 구조라 7이 상한
    const val MIN_WEEKLY_GOAL = 1
    const val MAX_WEEKLY_GOAL = 7
    // 목표를 처음 켤 때 미리 골라두는 값
    const val DEFAULT_WEEKLY_GOAL = 3
}