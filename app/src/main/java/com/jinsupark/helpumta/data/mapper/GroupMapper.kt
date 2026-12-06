package com.jinsupark.helpumta.data.mapper

import com.jinsupark.helpumta.domain.model.group.Group
import com.jinsupark.helpumta.domain.model.group.GroupPolicy
import com.google.firebase.firestore.DocumentSnapshot

fun DocumentSnapshot.toGroup(): Group? {
    val members = (get("members") as? List<*>)?.filterIsInstance<String>().orEmpty()

    // 나간 멤버의 키는 문서에 남을 수 있다 (나가기 규칙이 members 필드만 허용).
    // 현재 멤버의 목표만, 정책 범위 안의 값만 읽는다.
    val goals = (get("goals") as? Map<*, *>)
        ?.mapNotNull { (key, value) ->
            val uid = key as? String ?: return@mapNotNull null
            // Firestore 정수는 Long으로 온다
            val goal = (value as? Number)?.toInt() ?: return@mapNotNull null
            if (uid in members &&
                goal in GroupPolicy.MIN_WEEKLY_GOAL..GroupPolicy.MAX_WEEKLY_GOAL
            ) uid to goal else null
        }
        ?.toMap()
        .orEmpty()

    return Group(
        id = id,
        name = getString("name") ?: return null,
        description = getString("description").orEmpty(),
        imageUrl = getString("imageUrl").orEmpty(),
        memberCount = members.size,
        goals = goals
    )
}