package com.jinsupark.helpumta.domain.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DayKeys {

    // 월=0 ... 일=6 (Calendar는 일=1 시작)
    fun weekdayIndex(millis: Long): Int =
        (Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_WEEK) + 5) % 7

    // 문서 id로 쓰는 키라 기기 언어와 무관하게 숫자가 나오도록 Locale.US
    fun dayKey(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    // 그 주 월요일의 dayKey — 이번 주 계획 문서 id
    fun weekKey(millis: Long): String {
        val monday = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, -weekdayIndex(millis))
        }
        return dayKey(monday.timeInMillis)
    }

    fun previousWeekKey(millis: Long): String {
        val lastWeek = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, -7)
        }
        return weekKey(lastWeek.timeInMillis)
    }
}
