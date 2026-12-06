package com.jinsupark.helpumta.domain.model.plan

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

/**
 * 하루에 운동을 여러 번 할 수 있다 (아침 헬스, 저녁 러닝).
 * 그룹마다 기록을 따로 남기는 사람이 있어서, 기록 하나에 대응하는 단위를 블록으로 둔다.
 */
data class PlanBlock(
    val id: String,
    val title: String = "",      // "헬스", "러닝" — 기록 작성 시 운동 종류로 채워진다
    val items: List<PlanItem> = emptyList()
)

data class PlanDay(
    val weekday: Int,            // 월=0 ... 일=6
    val blocks: List<PlanBlock> = emptyList()
) {
    val items: List<PlanItem> get() = blocks.flatMap { it.items }
}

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
    val blocks: List<PlanBlock> get() = day?.blocks.orEmpty()
    val items: List<PlanItem> get() = blocks.flatMap { it.items }
    // 항목 없이 이름만 있는 블록("러닝")도 계획으로 본다
    val isRestDay: Boolean get() = blocks.isEmpty()
    val doneCount: Int get() = items.count { it.id in checked }
    val totalCount: Int get() = items.size
}

// 서버 함수(structurePlan.ts)에도 같은 값이 있다
object PlanPolicy {
    const val MAX_BLOCKS_PER_DAY = 3
    const val MAX_ITEMS_PER_BLOCK = 15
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