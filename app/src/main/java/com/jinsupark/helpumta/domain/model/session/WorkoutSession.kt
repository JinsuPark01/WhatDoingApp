package com.jinsupark.helpumta.domain.model.session

import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanItemKind

data class WorkoutSession(
    val blockId: String,
    val title: String,
    val startedAt: Long,
    val restEndsAt: Long? = null,
    val restSeconds: Int = SessionPolicy.DEFAULT_REST_SECONDS,
    val currentItemId: String? = null,
    val completedSets: Map<String, Int> = emptyMap()   // 항목 id → 끝낸 세트 수
) {
    // 홈에서 체크한 항목은 세트를 다 한 것으로 본다 — 두 화면이 같은 체크 데이터를 쓰기 때문
    fun doneSets(item: PlanItem, checked: Set<String>): Int {
        val target = item.targetSets()
        if (item.id in checked) return target
        return (completedSets[item.id] ?: 0).coerceIn(0, target)
    }

    fun isDone(item: PlanItem, checked: Set<String>): Boolean =
        doneSets(item, checked) >= item.targetSets()

    // 고른 항목이 남아 있으면 그것, 끝났으면 목록에서 그 뒤로 남은 첫 항목 (끝까지 가면 앞에서부터)
    fun currentItem(items: List<PlanItem>, checked: Set<String>): PlanItem? {
        items.find { it.id == currentItemId }
            ?.takeIf { !isDone(it, checked) }
            ?.let { return it }
        val start = items.indexOfFirst { it.id == currentItemId }.coerceAtLeast(0)
        return (items.drop(start) + items.take(start)).firstOrNull { !isDone(it, checked) }
    }

    fun statusText(items: List<PlanItem>, checked: Set<String>): String {
        val item = currentItem(items, checked) ?: return "모든 운동 완료"
        val target = item.targetSets()
        return if (target > 1) "${item.name} · ${doneSets(item, checked) + 1}/${target}세트" else item.name
    }
}

// 진행 화면이 다루는 오늘 계획 — 유스케이스가 체크와 진행을 같이 맞추려고 한 묶음으로 받는다
data class SessionPlan(
    val dateKey: String,
    val items: List<PlanItem>,
    val checked: Set<String>
)

data class FinishedSession(
    val title: String,
    val minutes: Int,
    val completedSets: Int
)

// 세트 개념이 없는 운동(유산소·수업, 세트를 안 적은 근력)은 1세트짜리로 다룬다 — 완료 한 번이면 끝
fun PlanItem.targetSets(): Int =
    sets?.takeIf { kind == PlanItemKind.STRENGTH && it > 0 } ?: 1

object SessionPolicy {
    // 휴식 타이머는 shortService(약 3분 제한)로 돌아서 그보다 짧게만 둔다
    val REST_SECONDS = listOf(60, 90, 120)
    const val DEFAULT_REST_SECONDS = 90
    const val REST_STEP_SECONDS = 15
    const val MIN_REST_SECONDS = 15
    const val MAX_REST_SECONDS = 150
    const val DEFAULT_TITLE = "운동"
}
