package com.example.orgcore.internal.attendance.decoder

import java.util.Calendar

internal fun testDateToMillis(year: Int, month: Int, day: Int): Long {
    val calendar = Calendar.getInstance()
    calendar.set(year, month - 1, day, 12, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}
