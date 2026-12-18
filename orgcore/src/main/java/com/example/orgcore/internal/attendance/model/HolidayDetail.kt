package com.example.orgcore.internal.attendance.model

/**
 * A single holiday entry.
 *
 * @property day epoch millis of the holiday date; year/month/day-of-month are extracted from it.
 * @property name display name of the holiday.
 */
internal data class HolidayDetail(
    val day: Long,
    val name: String
) {
    companion object {
        const val HOLIDAY_DAY_KEY = "holidayDay"
        const val HOLIDAY_NAME_KEY = "holidayName"
    }
}
