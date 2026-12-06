package com.jinsupark.helpumta.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.jinsupark.helpumta.data.mapper.toFirestoreMap
import com.jinsupark.helpumta.data.mapper.toWeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.PlanRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PlanRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PlanRepository {

    // 탈퇴 시 cleanupDeletedUser의 recursiveDelete(users/{uid})가 하위 컬렉션째 지운다
    private fun planDoc(userId: String) =
        firestore.collection("users").document(userId).collection("plans").document(CURRENT_PLAN)

    private fun logDoc(userId: String, dateKey: String) =
        firestore.collection("users").document(userId).collection("planLogs").document(dateKey)

    override suspend fun getPlan(userId: String): Result<WeeklyPlan?> = runSuspend {
        planDoc(userId).get().await().toWeeklyPlan()
    }

    override suspend fun savePlan(userId: String, plan: WeeklyPlan): Result<Unit> = runSuspend {
        planDoc(userId).set(plan.toFirestoreMap()).await()
        Unit
    }

    override suspend fun getCheckedItems(userId: String, dateKey: String): Result<Set<String>> = runSuspend {
        (logDoc(userId, dateKey).get().await().get("checked") as? List<*>)
            ?.filterIsInstance<String>()
            ?.toSet()
            .orEmpty()
    }

    // 배열 전체를 덮어쓰지 않고 원소 하나만 넣고 뺀다 — 연타로 요청이 겹쳐도 서로 덮어쓰지 않는다.
    // merge라서 그날 첫 체크면 문서가 새로 생긴다
    override suspend fun setItemChecked(
        userId: String,
        dateKey: String,
        itemId: String,
        checked: Boolean
    ): Result<Unit> = runSuspend {
        logDoc(userId, dateKey).set(
            mapOf(
                "checked" to if (checked) FieldValue.arrayUnion(itemId) else FieldValue.arrayRemove(itemId),
                "updatedAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        ).await()
        Unit
    }

    // runCatching은 취소 예외까지 삼켜서 뒤따르는 작업이 조용히 사라진다 → 취소는 다시 던진다
    private inline fun <T> runSuspend(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private companion object {
        // 지금은 계획 하나 — 여러 개를 두게 되면 문서를 늘린다
        const val CURRENT_PLAN = "current"
    }
}