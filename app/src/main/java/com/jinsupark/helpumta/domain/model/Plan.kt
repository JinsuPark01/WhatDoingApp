package com.jinsupark.helpumta.domain.model

/**
 * 운동마다 계획 단위가 달라서 항목에 종류를 둔다.
 * 근력은 세트×횟수, 유산소는 거리·시간, 수업형(주짓수·요가 등)은 세션 시간만.
 * 다음 버전 세션 모드(타이머)도 이 구분을 따른다.
 */
enum class PlanItemKind { STRENGTH, CARDIO, SESSION }

data class PlanItem(
    val id: String,              // 체크 기록(planLogs)이 이 id를 가리킨다 — 수정해도 바뀌지 않는다
    val name: String,
    val kind: PlanItemKind,
    val sets: Int? = null,
    val reps: String? = null,    // "10", "8-12"
    val minutes: Int? = null,
    val distanceKm: Double? = null,
    val note: String = ""
)

data class PlanDay(
    val weekday: Int,            // 월=0 ... 일=6
    val title: String = "",      // "하체", "러닝" — 나중에 기록 자동 채움의 운동 종류가 된다
    val items: List<PlanItem> = emptyList()
)

data class WeeklyPlan(val days: List<PlanDay> = emptyList()) {

    fun dayOf(weekday: Int): PlanDay? = days.find { it.weekday == weekday }

    fun updateDay(weekday: Int, transform: (PlanDay) -> PlanDay): WeeklyPlan {
        val updated = transform(dayOf(weekday) ?: PlanDay(weekday))
        return copy(days = (days.filterNot { it.weekday == weekday } + updated).sortedBy { it.weekday })
    }
}

data class TodayPlan(
    val dateKey: String,         // "2026-11-30" — planLogs 문서 id
    val weekday: Int,
    val day: PlanDay?,           // null이면 오늘은 계획에 없는 날(쉬는 날)
    val checked: Set<String>
) {
    val items: List<PlanItem> get() = day?.items.orEmpty()
    val isRestDay: Boolean get() = items.isEmpty()
    val doneCount: Int get() = items.count { it.id in checked }
    val totalCount: Int get() = items.size
}

// 서버 함수(structurePlan.ts)에도 같은 값이 있다
object PlanPolicy {
    const val MAX_ITEMS_PER_DAY = 15
    const val MAX_NAME_LENGTH = 30
    const val MAX_TITLE_LENGTH = 15
    const val MAX_NOTE_LENGTH = 100
    const val MAX_REPS_LENGTH = 10
    const val MAX_SETS = 20
    const val MAX_MINUTES = 600
    const val MAX_DISTANCE_KM = 200.0

    const val MIN_IMPORT_TEXT_LENGTH = 10
    const val MAX_IMPORT_TEXT_LENGTH = 4000
    const val DAILY_IMPORT_LIMIT = 5
}