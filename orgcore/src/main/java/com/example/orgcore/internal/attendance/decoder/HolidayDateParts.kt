package com.example.orgcore.internal.attendance.decoder

import java.util.Calendar

internal data class HolidayDateParts(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
)

/**
 * Extracts the calendar date parts from an epoch-millis timestamp.
 *
 * Uses [Calendar] instead of `java.time` because `orgcore` has `minSdk = 24`.
 *
 * @return the extracted parts, or `null` when [epochMillis] is not a usable timestamp.
 */
internal fun extractHolidayDateParts(epochMillis: Long): HolidayDateParts? {
    if (epochMillis <= 0L) return null
    return try {
        val calendar = Calendar.getInstance().apply { timeInMillis = epochMillis }
        HolidayDateParts(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
        )
    } catch (_: Exception) {
        null
    }
}
