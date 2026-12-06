package com.jinsupark.helpumta.domain.model.record

/**
 * 한 달 동안 '운동한 날'. 그룹 상관없이 날짜 기준으로 중복을 없앤다.
 * 같은 운동을 여러 그룹에 올리면 시간 합산은 부풀지만 날짜 여부는 부풀지 않는다 → 시간은 집계하지 않는다.
 */
data class MonthActivity(
    val monthStart: Long,
    val year: Int,
    val month: Int,                // 1~12
    val daysInMonth: Int,
    val firstDayOffset: Int,       // 1일의 요일 (월=0 ... 일=6)
    val lastDay: Int,              // 이번 달이면 오늘, 지난 달이면 말일
    val days: Set<Int>,            // 운동한 날 (1~31)
    val photos: List<String>       // 이 달 내 기록 사진 — 최근 순, 중복 제거
) {
    val activeDays: Int get() = days.size
    val weekCount: Int get() = (firstDayOffset + daysInMonth + 6) / 7

    fun isActive(day: Int): Boolean = day in days
    fun isFuture(day: Int): Boolean = day > lastDay

    /** 달력 칸 위치 → 날짜. 그 달이 아닌 칸이면 null */
    fun dayAt(week: Int, weekday: Int): Int? {
        val day = week * 7 + weekday - firstDayOffset + 1
        return day.takeIf { it in 1..daysInMonth }
    }
}