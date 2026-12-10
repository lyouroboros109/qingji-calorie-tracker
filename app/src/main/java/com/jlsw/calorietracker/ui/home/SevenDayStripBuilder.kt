package com.jlsw.calorietracker.ui.home

import java.time.DayOfWeek
import java.time.LocalDate

data class DayRingItem(
    val date: String,
    val weekdayLabel: String,
    val dayOfMonth: Int,
    val eatenKcal: Int,
    val progressFraction: Float,
    val isOverBudget: Boolean,
    val isSelected: Boolean,
    val isToday: Boolean
)

object SevenDayStripBuilder {

    fun build(
        today: LocalDate,
        selectedDate: String,
        kcalByDate: Map<String, Int>,
        targetKcal: Int
    ): List<DayRingItem> {
        val safeTarget = targetKcal.coerceAtLeast(1)
        val todayStr = today.toString()
        return (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val dStr = d.toString()
            val eaten = (kcalByDate[dStr] ?: 0).coerceAtLeast(0)
            val fraction = (eaten.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
            DayRingItem(
                date = dStr,
                weekdayLabel = chineseWeekday(d.dayOfWeek),
                dayOfMonth = d.dayOfMonth,
                eatenKcal = eaten,
                progressFraction = fraction,
                isOverBudget = eaten > safeTarget,
                isSelected = dStr == selectedDate,
                isToday = dStr == todayStr
            )
        }
    }

    private fun chineseWeekday(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "一"
        DayOfWeek.TUESDAY -> "二"
        DayOfWeek.WEDNESDAY -> "三"
        DayOfWeek.THURSDAY -> "四"
        DayOfWeek.FRIDAY -> "五"
        DayOfWeek.SATURDAY -> "六"
        DayOfWeek.SUNDAY -> "日"
    }
}
