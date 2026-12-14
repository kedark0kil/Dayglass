package com.dayglass.app.ui.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object DateTimeUtils {

    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    fun formatTimeMinutes(minutes: Int?): String {
        if (minutes == null) return "Anytime"
        val clamped = minutes.coerceIn(0, 1439)
        val time = LocalTime.of(clamped / 60, clamped % 60)
        return time.format(timeFormatter)
    }

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning!"
        in 12..16 -> "Good afternoon!"
        else -> "Good evening!"
    }

    fun motivationalSubtext(completionPercent: Int, totalTasks: Int): String = when {
        totalTasks == 0 -> "A clear slate. Add what matters today."
        completionPercent >= 100 -> "Everything planned is complete. Well done."
        completionPercent >= 60 -> "Strong momentum—keep going."
        completionPercent > 0 -> "Steady progress. One step at a time."
        else -> "Let's make today count."
    }

    fun startOfWeek(date: LocalDate, weekStart: DayOfWeek): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(weekStart))
    }

    fun weekDays(weekStartDate: LocalDate): List<LocalDate> {
        return (0L..6L).map { weekStartDate.plusDays(it) }
    }
}
