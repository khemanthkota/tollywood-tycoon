package com.khemanthkota.tollywoodtycoon.empire

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

internal fun empireCalendarDate(gameDay: Int): String {
    val utc = TimeZone.getTimeZone("UTC")
    val date = GregorianCalendar(utc, Locale.ENGLISH).apply {
        clear()
        set(2026, Calendar.JANUARY, 1)
        add(Calendar.DAY_OF_YEAR, gameDay)
    }
    return SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).apply { timeZone = utc }.format(date.time)
}
