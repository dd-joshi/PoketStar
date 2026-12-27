package com.lab.gharboard.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Dates {
    fun today(): String = LocalDate.now().toString()

    fun weekStart(dateKey: String): String {
        val d = LocalDate.parse(dateKey)
        return d.minusDays(((d.dayOfWeek.value + 6) % 7).toLong()).toString()
    }

    fun weekDates(dateKey: String): List<String> {
        val start = LocalDate.parse(weekStart(dateKey))
        return (0..6).map { start.plusDays(it.toLong()).toString() }
    }

    fun addDays(dateKey: String, days: Long): String = LocalDate.parse(dateKey).plusDays(days).toString()

    fun dayIndex(dateKey: String): Int = LocalDate.parse(dateKey).dayOfWeek.value - 1

    fun dayLabel(dateKey: String): String {
        val names = listOf("સોમ", "મંગળ", "બુધ", "ગુરુ", "શુક્ર", "શનિ", "રવિ")
        return names[dayIndex(dateKey)]
    }

    fun dateNum(dateKey: String): String = LocalDate.parse(dateKey).dayOfMonth.toString()

    fun monthLabel(dateKey: String): String =
        LocalDate.parse(dateKey).format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))

    fun dateOf(ts: Long): LocalDate =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()
}