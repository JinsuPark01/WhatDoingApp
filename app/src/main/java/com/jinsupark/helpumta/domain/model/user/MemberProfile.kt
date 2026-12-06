package com.jinsupark.helpumta.domain.model.user

data class MemberProfile(
    val uid: String,
    val nickname: String,
    val photoUrl: String = ""
)