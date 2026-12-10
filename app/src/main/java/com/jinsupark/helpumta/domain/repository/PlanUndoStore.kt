package com.jinsupark.helpumta.domain.repository

import com.jinsupark.helpumta.domain.model.plan.PlanSnapshot

// AI 가져오기 직전 상태를 잠깐 들고 있다가 플래너의 되돌리기에서 꺼낸다.
// 앱이 꺼지면 사라져도 되는 값이라 메모리에만 둔다
interface PlanUndoStore {
    fun put(snapshot: PlanSnapshot)
    fun take(): PlanSnapshot?
}
