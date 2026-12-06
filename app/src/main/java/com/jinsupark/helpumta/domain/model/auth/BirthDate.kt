package com.jinsupark.helpumta.domain.model.auth

import java.util.Calendar
import java.util.TimeZone

object AgePolicy {
    // 개인정보 보호법 제22조의2 — 만 14세 미만은 법정대리인 동의가 필요해서 아예 받지 않는다
    const val MIN_AGE = 14

    val TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Seoul")

    fun isEligible(birthDate: BirthDate, nowMillis: Long = System.currentTimeMillis()): Boolean =
        birthDate.ageAt(nowMillis) >= MIN_AGE
}

data class BirthDate(val year: Int, val month: Int, val day: Int) {

    // 만 나이: 그해 생일이 아직 안 지났으면 한 살 뺀다
    fun ageAt(millis: Long): Int {
        val today = Calendar.getInstance(AgePolicy.TIME_ZONE).apply { timeInMillis = millis }
        val thisYear = today.get(Calendar.YEAR)
        val thisMonth = today.get(Calendar.MONTH) + 1
        val thisDay = today.get(Calendar.DAY_OF_MONTH)
        val hadBirthday = thisMonth > month || (thisMonth == month && thisDay >= day)
        return thisYear - year - if (hadBirthday) 0 else 1
    }

    companion object {
        const val INPUT_LENGTH = 8
        private const val MIN_YEAR = 1900

        // "20080302" → BirthDate. 없는 날짜나 미래 날짜는 null
        fun parse(digits: String, nowMillis: Long = System.currentTimeMillis()): BirthDate? {
            if (digits.length != INPUT_LENGTH || !digits.all { it in '0'..'9' }) return null
            val date = BirthDate(
                year = digits.substring(0, 4).toInt(),
                month = digits.substring(4, 6).toInt(),
                day = digits.substring(6, 8).toInt()
            )
            if (date.year < MIN_YEAR || date.month !in 1..12) return null
            if (date.day !in 1..daysInMonth(date.year, date.month)) return null
            return date.takeIf { it.ageAt(nowMillis) >= 0 }
        }

        private fun daysInMonth(year: Int, month: Int): Int = when (month) {
            2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    }
}