package com.example.orgcore.internal.attendance

import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.internal.attendance.decoder.HolidayDateParts
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import java.util.Calendar
import java.util.TimeZone

private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

/**
 * Local calendar date without time-of-day.
 *
 * @property month 1..12
 *
 * @property year 2026 ...
 *
 * @property dayOfMonth 1..31
 */
private data class LocalDay(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) {

    fun toDayKey(): Long {
        val utc = Calendar.getInstance(UTC).apply {
            clear()
            set(year, month - 1, dayOfMonth, 0, 0, 0)
        }
        return Math.floorDiv(utc.timeInMillis, MILLIS_PER_DAY)
    }

    fun toLocalStartOfDayMillis(timeZone: TimeZone): Long =
        Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, dayOfMonth, 0, 0, 0)
        }.timeInMillis

    companion object {
        fun fromEpochMillis(epochMillis: Long, timeZone: TimeZone): LocalDay {
            val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
            return LocalDay(
                year = calendar.get(Calendar.YEAR),
                month = calendar.get(Calendar.MONTH) + 1,
                dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromDayKey(dayKey: Long): LocalDay {
            val utc = Calendar.getInstance(UTC).apply {
                clear()
                timeInMillis = dayKey * MILLIS_PER_DAY
            }
            return LocalDay(
                year = utc.get(Calendar.YEAR),
                month = utc.get(Calendar.MONTH) + 1,
                dayOfMonth = utc.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

/**
 * Normalizes an epoch-millis timestamp to its local day key (days since epoch).
 */
internal fun Long.toDayKey(timeZone: TimeZone = TimeZone.getDefault()): Long =
    LocalDay.fromEpochMillis(this, timeZone).toDayKey()

/**
 * Converts a local day key back to the local start-of-day epoch millis.
 */
internal fun dayKeyToLocalDayStartMillis(
    dayKey: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): Long = LocalDay.fromDayKey(dayKey).toLocalStartOfDayMillis(timeZone)

internal fun AttendanceConfiguration.isWeekend(dayKey: Long): Boolean {
    if (weekendDays.isEmpty()) return false
    val weekendDaysMondayZeroBased = weekendDays
        .mapNotNull { weekendDayToMondayZeroBased(it) }
        .toSet()
    return dayKeyToMondayZeroBased(dayKey) in weekendDaysMondayZeroBased
}

internal fun AttendanceConfiguration.isHoliday(
    dayKey: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): Boolean {
    val localDay = LocalDay.fromDayKey(dayKey)
    return (localDay.month * 100 + localDay.dayOfMonth) in staticHolidayKeys(timeZone) || (localDay.year * 10000 + localDay.month * 100 + localDay.dayOfMonth) in
            dynamicHolidayKeys(timeZone)
}

/**
 * Generates the synthetic calendar days (weekends and holidays only) for the
 * requested period. Generated days are never persisted; callers merge them
 * with database records at read time. A day that is both a holiday and a
 * weekend is reported as [AttendanceStatus.HOLIDAY].
 *
 * @return ascending-by-date synthetic attendances with `id = -dayKey`,
 * `date` at local start of day, and zero check-in/check-out.
 */
internal fun generateCalendarDays(
    startRange: Long,
    endRange: Long,
    configuration: AttendanceConfiguration,
    accountId: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): List<OrgAttendance> {
    val startDayKey = startRange.toDayKey(timeZone)
    val endDayKey = endRange.toDayKey(timeZone)
    if (endDayKey < startDayKey) return emptyList()

    val staticHolidayKeys = configuration.staticHolidayKeys(timeZone)
    val dynamicHolidayKeys = configuration.dynamicHolidayKeys(timeZone)
    val weekendDays = configuration.weekendDays
        .mapNotNull { weekendDayToMondayZeroBased(it) }
        .toSet()
    if (staticHolidayKeys.isEmpty() && dynamicHolidayKeys.isEmpty() && weekendDays.isEmpty()) {
        return emptyList()
    }

    // Single UTC calendar advanced day by day: UTC has no DST, so day stepping is exact.
    val utcCalendar = Calendar.getInstance(UTC).apply {
        clear()
        timeInMillis = startDayKey * MILLIS_PER_DAY
    }

    val days = ArrayList<OrgAttendance>()
    var dayKey = startDayKey
    while (dayKey <= endDayKey) {
        val year = utcCalendar.get(Calendar.YEAR)
        val month = utcCalendar.get(Calendar.MONTH) + 1
        val dayOfMonth = utcCalendar.get(Calendar.DAY_OF_MONTH)
        val status = when {
            (month * 100 + dayOfMonth) in staticHolidayKeys ||
                (year * 10000 + month * 100 + dayOfMonth) in dynamicHolidayKeys ->
                AttendanceStatus.HOLIDAY
            dayKeyToMondayZeroBased(dayKey) in weekendDays -> AttendanceStatus.WEEKEND
            else -> null
        }
        if (status != null) {
            days.add(
                OrgAttendance(
                    id = -dayKey,
                    date = dayKeyToLocalDayStartMillis(dayKey, timeZone),
                    checkOut = 0L,
                    checkIn = 0L,
                    attendanceStatus = status,
                    accountId = accountId,
                    requestedStatus = null
                )
            )
        }
        dayKey++
        utcCalendar.add(Calendar.DAY_OF_MONTH, 1)
    }
    return days
}

/**
 * Maps a [WeekendDay] constant (1001 Monday .. 1007 Sunday) to its
 * Monday-zero-based day index (0 Monday .. 6 Sunday).
 */
private fun weekendDayToMondayZeroBased(weekendDay: Int): Long? = when (weekendDay) {
    WeekendDay.MONDAY -> 0L
    WeekendDay.TUESDAY -> 1L
    WeekendDay.WEDNESDAY -> 2L
    WeekendDay.THURSDAY -> 3L
    WeekendDay.FRIDAY -> 4L
    WeekendDay.SATURDAY -> 5L
    WeekendDay.SUNDAY -> 6L
    else -> null
}

/**
 * Epoch day 0 (1970-01-01) is a Thursday (index 3 when Monday = 0).
 */
private fun dayKeyToMondayZeroBased(dayKey: Long): Long = Math.floorMod(dayKey + 3L, 7L)

/**
 * Keyed by `month * 100 + dayOfMonth`; year is ignored because static holidays recur yearly.
 */
private fun AttendanceConfiguration.staticHolidayKeys(timeZone: TimeZone): Set<Int> =
    staticHolidays.mapNotNull { holiday ->
        val parts = holiday.dateParts(timeZone) ?: return@mapNotNull null
        parts.month * 100 + parts.dayOfMonth
    }.toSet()

/**
 * Keyed by `year * 10000 + month * 100 + dayOfMonth`.
 * Entries whose date parts disagree with their year/month map keys are ignored.
 */
private fun AttendanceConfiguration.dynamicHolidayKeys(timeZone: TimeZone): Set<Int> =
    dynamicHolidays.flatMap { (year, months) ->
        months.flatMap { (month, holidays) ->
            holidays.mapNotNull { holiday ->
                val parts = holiday.dateParts(timeZone) ?: return@mapNotNull null
                if (parts.year == year && parts.month == month) {
                    parts.year * 10000 + parts.month * 100 + parts.dayOfMonth
                } else {
                    null
                }
            }
        }
    }.toSet()

private fun HolidayDetail.dateParts(timeZone: TimeZone): HolidayDateParts? {
    if (day <= 0L) return null
    val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = day }
    return HolidayDateParts(
        year = calendar.get(Calendar.YEAR),
        month = calendar.get(Calendar.MONTH) + 1,
        dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
    )
}
