package com.nestcat.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object DateUtils {

    private val KEY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun todayKey(): String = keyOf(LocalDate.now())

    fun keyOf(date: LocalDate): String = date.format(KEY_FORMAT)

    fun parseKey(key: String): LocalDate = LocalDate.parse(key, KEY_FORMAT)

    /** 去年同一天(闰年 2/29 自动落到 2/28) */
    fun lastYearKey(key: String): String = keyOf(parseKey(key).minusYears(1))

    /** 「12月2日 星期二」 */
    fun displayDate(key: String): String {
        val d = parseKey(key)
        return "${d.monthValue}月${d.dayOfMonth}日 星期${weekdayCn(d.dayOfWeek)}"
    }

    fun timeText(millis: Long): String =
        TIME_FORMAT.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

    /** 日期选择器用:yyyy-MM-dd ↔ UTC 零点毫秒 */
    fun keyToMillis(key: String): Long = parseKey(key).toEpochDay() * 86_400_000L

    fun millisToKey(millis: Long): String =
        keyOf(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())

    fun weekdayCn(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "一"
        DayOfWeek.TUESDAY -> "二"
        DayOfWeek.WEDNESDAY -> "三"
        DayOfWeek.THURSDAY -> "四"
        DayOfWeek.FRIDAY -> "五"
        DayOfWeek.SATURDAY -> "六"
        else -> "日"
    }
}
