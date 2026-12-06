package com.jinsupark.helpumta.domain.model.group

data class Group(
    val id: String,
    val name: String,
    val description: String = "",
    val imageUrl: String = "",
    val memberCount: Int,
    // uid → 주간 목표 일수. 목표를 켠 현재 멤버만 들어 있다
    val goals: Map<String, Int> = emptyMap()
)