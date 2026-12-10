package com.jinsupark.helpumta.domain.model.plan

// 플래너 탭 — 이번 주만 바꿀지, 매주 깔리는 기본 루틴을 바꿀지
enum class PlanScope { WEEK, ROUTINE }

// 저장 위치. 이번 주 계획은 그 주 월요일 날짜("2026-12-07")를 문서 id로 쓴다
sealed interface PlanTarget {
    data object Routine : PlanTarget
    data class Week(val weekKey: String) : PlanTarget
}

// AI 가져오기 적용 방식 — 기본은 결과에 있는 요일만 바꿔서 다른 요일을 지키는 쪽
enum class ApplyMode { REPLACE_DAYS, REPLACE_ALL }

/**
 * routine: 매주 깔리는 기본 루틴. 만든 적 없으면 null
 * week: 이번 주만 따로 바꾼 계획. null이면 이번 주는 루틴을 그대로 따른다.
 *       빈 계획이면 "이번 주는 비움" — 루틴이 있어도 이번 주엔 아무것도 깔지 않는다
 */
data class PlannerPlans(
    val weekKey: String,
    val routine: WeeklyPlan?,
    val week: WeeklyPlan?
) {
    val thisWeek: WeeklyPlan? get() = week ?: routine
}

// AI 가져오기 되돌리기용 — previous가 null이면 적용 전엔 그 자리에 계획이 없었다
data class PlanSnapshot(
    val target: PlanTarget,
    val previous: WeeklyPlan?
)

fun WeeklyPlan.replaceDaysWith(other: WeeklyPlan): WeeklyPlan {
    val replaced = other.days.map { it.weekday }.toSet()
    return WeeklyPlan((days.filterNot { it.weekday in replaced } + other.days).sortedBy { it.weekday })
}

// 블록 id를 그대로 옮긴다 — 진행 화면·체크 기록이 블록과 항목 id를 기준으로 이어진다
fun WeeklyPlan.swapDays(a: Int, b: Int): WeeklyPlan {
    val blocksA = dayOf(a)?.blocks.orEmpty()
    val blocksB = dayOf(b)?.blocks.orEmpty()
    return updateDay(a) { it.copy(blocks = blocksB) }
        .updateDay(b) { it.copy(blocks = blocksA) }
}

val WeeklyPlan.isEmpty: Boolean get() = days.all { it.blocks.isEmpty() }
