package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.session.WorkoutSession

// 화면 밖에서도 보여야 하는 부분(진행 중 알림, 휴식 타이머)을 플랫폼에 맡기는 경계
interface SessionNotifier {
    // status: 알림 본문에 보일 지금 할 운동 (예: "스쿼트 · 2/4세트")
    fun showOngoing(session: WorkoutSession, status: String?)
    fun startRest(session: WorkoutSession, endsAt: Long)
    fun cancelRest()
    fun clear()
}
