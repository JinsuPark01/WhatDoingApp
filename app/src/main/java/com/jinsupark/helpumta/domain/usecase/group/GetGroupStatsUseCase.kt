package com.jinsupark.helpumta.domain.usecase.group

import com.jinsupark.helpumta.domain.model.group.GoalProgress
import com.jinsupark.helpumta.domain.model.group.GroupStats
import com.jinsupark.helpumta.domain.model.group.MemberStat
import com.jinsupark.helpumta.domain.model.record.WorkoutRecord
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.GroupRepository
import com.jinsupark.helpumta.domain.repository.RecordRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar
import javax.inject.Inject

class GetGroupStatsUseCase @Inject constructor(
    private val recordRepository: RecordRepository,
    private val groupRepository: GroupRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(groupId: String): Result<GroupStats> = coroutineScope {
        val userId = authRepository.getCurrentUserId()
            ?: return@coroutineScope Result.failure(Exception("로그인이 필요합니다"))

        val now = System.currentTimeMillis()
        // 최근 30일 + 이번 주/달을 모두 덮도록 넉넉히 조회 (쿼리 1회로 전 지표 계산)
        val rangeStart = minOf(
            startOfDayBefore(now, 29),
            startOfWeek(now),
            startOfMonth(now)
        )
        val rangeEnd = endOfDay(now)

        // 기록과 목표(그룹 문서)는 서로 의존하지 않으므로 병렬 조회
        val recordsDeferred = async { recordRepository.getRecordsByGroup(groupId, rangeStart, rangeEnd) }
        val groupDeferred = async { groupRepository.getGroupById(groupId) }

        val records = recordsDeferred.await().getOrElse { return@coroutineScope Result.failure(it) }
        // 목표 조회 실패는 통계 전체를 막을 이유가 아니다 → 목표 없이 보여준다
        val goals = groupDeferred.await().getOrNull()?.goals.orEmpty()

        Result.success(buildStats(records, userId, now, goals))
    }

    private fun buildStats(
        records: List<WorkoutRecord>,
        userId: String,
        now: Long,
        goals: Map<String, Int>
    ): GroupStats {
        val weekStart = startOfWeek(now)
        val monthStart = startOfMonth(now)
        val last30Start = startOfDayBefore(now, 29)

        val myRecords = records.filter { it.userId == userId }
        val weekRecords = records.filter { it.createdAt >= weekStart }

        // 이번 주 요일별 (월=0 ... 일=6)
        val weekly = IntArray(7)
        myRecords.filter { it.createdAt >= weekStart }
            .forEach { record ->
                val index = dayIndexInWeek(record.createdAt)
                weekly[index] += record.workoutDuration
            }

        // 이번 달
        val monthRecords = myRecords.filter { it.createdAt >= monthStart }
        val monthlyMinutes = monthRecords.sumOf { it.workoutDuration }
        val monthlyDays = monthRecords.map { dayKey(it.createdAt) }.distinct().size

        // 최근 30일 중 운동한 날
        val activeDays = myRecords
            .filter { it.createdAt >= last30Start }
            .map { dayKey(it.createdAt) }
            .distinct()
            .size

        // 이번 주 그룹원 순위
        val ranking = weekRecords
            .groupBy { it.userId }
            .map { (uid, list) ->
                MemberStat(
                    userId = uid,
                    userName = list.first().userName,
                    totalMinutes = list.sumOf { it.workoutDuration },
                    recordCount = list.size,
                    isMe = uid == userId
                )
            }
            .sortedByDescending { it.totalMinutes }

        // 주간 목표 진행도 — 목표를 켠 멤버 전원 (이번 주 기록이 0일인 사람도 포함)
        val weekDaysByUser = weekRecords
            .groupBy { it.userId }
            .mapValues { (_, list) -> list.map { dayKey(it.createdAt) }.distinct().size }

        val goalProgress = goals
            .map { (uid, goal) ->
                GoalProgress(
                    userId = uid,
                    goal = goal,
                    days = weekDaysByUser[uid] ?: 0,
                    isMe = uid == userId
                )
            }
            // 나 먼저, 그다음 진행률 높은 순
            .sortedWith(compareByDescending<GoalProgress> { it.isMe }.thenByDescending { it.ratio })

        return GroupStats(
            myWeeklyMinutes = weekly.toList(),
            myMonthlyMinutes = monthlyMinutes,
            myMonthlyDays = monthlyDays,
            myActiveDaysLast30 = activeDays,
            memberRanking = ranking,
            myWeeklyGoal = goals[userId],
            goalProgress = goalProgress
        )
    }

    // --- 날짜 헬퍼 ---

    private fun calendarAtStartOfDay(millis: Long): Calendar =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun endOfDay(millis: Long): Long =
        calendarAtStartOfDay(millis).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    private fun startOfDayBefore(millis: Long, days: Int): Long =
        calendarAtStartOfDay(millis).apply { add(Calendar.DAY_OF_MONTH, -days) }.timeInMillis

    // 주 시작 = 월요일
    private fun startOfWeek(millis: Long): Long =
        calendarAtStartOfDay(millis).apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }.timeInMillis

    private fun startOfMonth(millis: Long): Long =
        calendarAtStartOfDay(millis).apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    // 월=0 ... 일=6
    private fun dayIndexInWeek(millis: Long): Int {
        val dow = Calendar.getInstance().apply { timeInMillis = millis }
            .get(Calendar.DAY_OF_WEEK)
        return (dow + 5) % 7   // SUNDAY(1)→6, MONDAY(2)→0 ...
    }

    private fun dayKey(millis: Long): String =
        Calendar.getInstance().apply { timeInMillis = millis }.let {
            "${it.get(Calendar.YEAR)}-${it.get(Calendar.DAY_OF_YEAR)}"
        }
}