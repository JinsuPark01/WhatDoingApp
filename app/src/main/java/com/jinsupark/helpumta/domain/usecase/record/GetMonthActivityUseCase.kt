package com.jinsupark.helpumta.domain.usecase.record

import com.jinsupark.helpumta.domain.model.record.MonthActivity
import com.jinsupark.helpumta.domain.repository.AuthRepository
import com.jinsupark.helpumta.domain.repository.RecordRepository
import java.util.Calendar
import javax.inject.Inject

class GetMonthActivityUseCase @Inject constructor(
    private val recordRepository: RecordRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(monthMillis: Long): Result<MonthActivity> {
        val userId = authRepository.getCurrentUserId()
            ?: return Result.failure(Exception("로그인이 필요합니다"))

        val cal = Calendar.getInstance().apply {
            timeInMillis = monthMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7   // SUNDAY(1)→6, MONDAY(2)→0
        val end = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis

        val now = Calendar.getInstance()
        val lastDay = when {
            now.timeInMillis >= end -> daysInMonth
            now.timeInMillis < start -> 0
            else -> now.get(Calendar.DAY_OF_MONTH)
        }

        return recordRepository.getMyRecords(userId, start, end).map { records ->
            MonthActivity(
                monthStart = start,
                year = year,
                month = month,
                daysInMonth = daysInMonth,
                firstDayOffset = firstDayOffset,
                lastDay = lastDay,
                days = records.map { dayOfMonth(it.createdAt) }.toSet(),
                // 같은 사진을 여러 그룹에 올렸을 수 있어 URL 기준으로 중복 제거
                photos = records
                    .sortedByDescending { it.createdAt }
                    .map { it.imageUrl }
                    .filter { it.isNotBlank() }
                    .distinct()
            )
        }
    }

    private fun dayOfMonth(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_MONTH)
}