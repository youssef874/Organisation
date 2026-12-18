package com.example.orgcore.internal.attendance.model

/**
 * Attendance configuration synchronized from the server and persisted in DataStore.
 *
 * @property weekendDays set of [WeekendDay] constants that are considered weekends.
 * @property staticHolidays holidays that recur every year (matched by month + day; year ignored).
 * @property dynamicHolidays holidays grouped by year then month for direct extraction.
 * @property minPartialDayDurationMillis minimum duration allowed for a partial-day request.
 * @property maxPartialDayDurationMillis maximum duration allowed for a partial-day request.
 * @property workStartMillisOfDay work start time as milliseconds since midnight (e.g. 08:00 = 28_800_000L).
 * @property workEndMillisOfDay work end time as milliseconds since midnight.
 */
internal data class AttendanceConfiguration(
    val weekendDays: Set<@WeekendDay Int> = emptySet(),
    val staticHolidays: List<HolidayDetail> = emptyList(),
    val dynamicHolidays: Map<Int, Map<Int, List<HolidayDetail>>> = emptyMap(),
    val minPartialDayDurationMillis: Long = 0L,
    val maxPartialDayDurationMillis: Long = 0L,
    val workStartMillisOfDay: Long = 0L,
    val workEndMillisOfDay: Long = 0L
)
