package com.jinsupark.helpumta.data.mapper

import com.jinsupark.helpumta.domain.model.plan.ImportedPlan
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanDay
import com.jinsupark.helpumta.domain.model.plan.PlanImportException
import com.jinsupark.helpumta.domain.model.plan.PlanImportException.Reason
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanItemKind
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import java.util.UUID

fun Any?.toImportedPlan(): ImportedPlan {
    val map = this as? Map<*, *> ?: throw PlanImportException(Reason.UNKNOWN)
    if (map["isWorkoutPlan"] != true) throw PlanImportException(Reason.NOT_A_PLAN)

    val days = (map["days"] as? List<*>).orEmpty()
        .mapNotNull { (it as? Map<*, *>)?.toImportedDay() }
        .distinctBy { it.weekday }
        .sortedBy { it.weekday }
    if (days.isEmpty()) throw PlanImportException(Reason.NOT_A_PLAN)

    return ImportedPlan(
        plan = WeeklyPlan(days),
        autoAssignedWeekdays = map["autoAssigned"] == true
    )
}

private fun Map<*, *>.toImportedDay(): PlanDay? {
    val weekday = (this["weekday"] as? Number)?.toInt()?.takeIf { it in 0..6 } ?: return null
    val blocks = (this["blocks"] as? List<*>)
        ?.mapNotNull { (it as? Map<*, *>)?.toImportedBlock() }
    // 서버가 블록 이전 형식(요일마다 title + items)으로 주면 요일 자체를 블록 하나로 읽는다
        ?: listOfNotNull(toImportedBlock())
    if (blocks.isEmpty()) return null
    return PlanDay(weekday = weekday, blocks = blocks)
}

// 서버는 id를 모른다 — 체크 기록이 가리킬 id를 여기서 새로 만든다
private fun Map<*, *>.toImportedBlock(): PlanBlock? {
    val items = (this["items"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toImportedItem() }
    if (items.isEmpty()) return null
    return PlanBlock(
        id = UUID.randomUUID().toString(),
        title = this["title"] as? String ?: "",
        items = items
    )
}

private fun Map<*, *>.toImportedItem(): PlanItem? {
    val name = (this["name"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    return PlanItem(
        id = UUID.randomUUID().toString(),
        name = name,
        kind = (this["kind"] as? String)
            ?.let { runCatching { PlanItemKind.valueOf(it) }.getOrNull() }
            ?: PlanItemKind.SESSION,
        sets = (this["sets"] as? Number)?.toInt(),
        reps = this["reps"] as? String,
        minutes = (this["minutes"] as? Number)?.toInt(),
        distanceKm = (this["distanceKm"] as? Number)?.toDouble(),
        note = this["note"] as? String ?: ""
    )
}