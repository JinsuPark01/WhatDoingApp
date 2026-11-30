package com.jinsupark.helpumta.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.jinsupark.helpumta.domain.model.PlanDay
import com.jinsupark.helpumta.domain.model.PlanItem
import com.jinsupark.helpumta.domain.model.PlanItemKind
import com.jinsupark.helpumta.domain.model.WeeklyPlan

fun DocumentSnapshot.toWeeklyPlan(): WeeklyPlan? {
    if (!exists()) return null
    val days = (get("days") as? List<*>).orEmpty()
        .mapNotNull { (it as? Map<*, *>)?.toPlanDay() }
        .filter { it.weekday in 0..6 }
        .distinctBy { it.weekday }
        .sortedBy { it.weekday }
    return WeeklyPlan(days)
}

fun WeeklyPlan.toFirestoreMap(): Map<String, Any> = mapOf(
    "days" to days.map { day ->
        mapOf(
            "weekday" to day.weekday,
            "title" to day.title,
            "items" to day.items.map { it.toMap() }
        )
    },
    "updatedAt" to System.currentTimeMillis()
)

private fun Map<*, *>.toPlanDay(): PlanDay? {
    val weekday = (this["weekday"] as? Number)?.toInt() ?: return null
    return PlanDay(
        weekday = weekday,
        title = this["title"] as? String ?: "",
        items = (this["items"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toPlanItem() }
    )
}

// 모르는 종류(구버전 앱이 못 읽는 새 값)는 SESSION으로 — 항목 자체를 버리지 않는다
private fun Map<*, *>.toPlanItem(): PlanItem? {
    val id = this["id"] as? String ?: return null
    val name = this["name"] as? String ?: return null
    return PlanItem(
        id = id,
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

private fun PlanItem.toMap(): Map<String, Any> = buildMap {
    put("id", id)
    put("name", name)
    put("kind", kind.name)
    sets?.let { put("sets", it) }
    reps?.let { put("reps", it) }
    minutes?.let { put("minutes", it) }
    distanceKm?.let { put("distanceKm", it) }
    if (note.isNotBlank()) put("note", note)
}