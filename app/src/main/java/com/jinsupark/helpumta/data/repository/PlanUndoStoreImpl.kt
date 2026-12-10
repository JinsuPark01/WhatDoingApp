package com.jinsupark.helpumta.data.repository

import com.jinsupark.helpumta.domain.model.plan.PlanSnapshot
import com.jinsupark.helpumta.domain.repository.PlanUndoStore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlanUndoStoreImpl @Inject constructor() : PlanUndoStore {

    private var snapshot: PlanSnapshot? = null

    @Synchronized
    override fun put(snapshot: PlanSnapshot) {
        this.snapshot = snapshot
    }

    // 한 번 꺼내면 비운다 — 되돌리기를 두 번 눌러도 두 번 되돌리지 않게
    @Synchronized
    override fun take(): PlanSnapshot? = snapshot.also { snapshot = null }
}
