package com.khemanthkota.tollywoodtycoon.empire

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private val empireTimeZone = TimeZone.getTimeZone("UTC")

private fun empireCalendar(gameDay: Int) = GregorianCalendar(empireTimeZone, Locale.ENGLISH).apply {
    clear()
    set(2026, Calendar.JANUARY, 1)
    add(Calendar.DAY_OF_YEAR, gameDay)
}

internal fun empireCalendarYear(gameDay: Int): Int = empireCalendar(gameDay).get(Calendar.YEAR)

internal fun empireCalendarDayOfYear(gameDay: Int): Int = empireCalendar(gameDay).get(Calendar.DAY_OF_YEAR)

internal fun empireCalendarDate(gameDay: Int): String =
    SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).apply { timeZone = empireTimeZone }
        .format(empireCalendar(gameDay).time)
