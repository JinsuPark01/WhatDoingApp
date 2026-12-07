package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.session.WorkoutSession
import kotlinx.coroutines.flow.Flow

// 진행 중인 운동은 기기에만 둔다 — 시작 시각만 있으면 앱이 꺼졌다 켜져도 경과 시간을 다시 계산할 수 있다
interface SessionRepository {
    val session: Flow<WorkoutSession?>
    suspend fun save(session: WorkoutSession)
    suspend fun clear()
}
