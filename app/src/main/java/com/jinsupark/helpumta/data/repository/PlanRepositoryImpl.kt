package com.jinsupark.helpumta.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.jinsupark.helpumta.data.mapper.toFirestoreMap
import com.jinsupark.helpumta.data.mapper.toWeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.PlanTarget
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.repository.PlanRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class PlanRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PlanRepository {

    // 탈퇴 시 cleanupDeletedUser의 recursiveDelete(users/{uid})가 하위 컬렉션째 지운다
    private fun plans(userId: String) =
        firestore.collection("users").document(userId).collection("plans")

    // 루틴은 "routine", 주별 계획은 그 주 월요일 날짜 — 둘이 겹칠 일이 없다
    private fun planDoc(userId: String, target: PlanTarget) = plans(userId).document(
        when (target) {
            PlanTarget.Routine -> ROUTINE
            is PlanTarget.Week -> target.weekKey
        }
    )

    private fun logDoc(userId: String, dateKey: String) =
        firestore.collection("users").document(userId).collection("planLogs").document(dateKey)

    // 루틴 문서가 생기기 전(개발 중) 계획은 "current"에 있다 — 루틴을 처음 저장하면 그 뒤로는 안 읽힌다
    override suspend fun getRoutine(userId: String): Result<WeeklyPlan?> = runSuspend {
        plans(userId).document(ROUTINE).get().await().toWeeklyPlan()
            ?: plans(userId).document(LEGACY_CURRENT).get().await().toWeeklyPlan()
    }

    override suspend fun getWeek(userId: String, weekKey: String): Result<WeeklyPlan?> = runSuspend {
        planDoc(userId, PlanTarget.Week(weekKey)).get().await().toWeeklyPlan()
    }

    override suspend fun savePlan(userId: String, target: PlanTarget, plan: WeeklyPlan): Result<Unit> = runSuspend {
        planDoc(userId, target).set(plan.toFirestoreMap()).await()
        Unit
    }

    override suspend fun deletePlan(userId: String, target: PlanTarget): Result<Unit> = runSuspend {
        planDoc(userId, target).delete().await()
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
        const val ROUTINE = "routine"
        const val LEGACY_CURRENT = "current"
    }
}
