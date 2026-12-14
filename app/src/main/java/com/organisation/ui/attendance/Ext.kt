package com.organisation.ui.attendance

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.organisation.R
import com.organisation.domaine.attendance.model.AttendanceRecord
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.CalenderDisplayMode
import com.organisation.ui.attendance.model.DateRange
import com.organisation.ui.attendance.model.toAttendanceStatus
import com.organisation.ui.attendance.model.toUiState
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters


internal fun LocalDate.startOfPeriod(mode: CalenderDisplayMode): LocalDate = when (mode) {
    CalenderDisplayMode.MONTH -> withDayOfMonth(1)
    CalenderDisplayMode.WEEK  -> weekStart()
}

/**
 * Week start. Defaults to Monday; override with the locale's first day if needed
 * via `WeekFields.of(locale).firstDayOfWeek`.
 */
internal fun LocalDate.weekStart(firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY): LocalDate {
    val diff = (dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    return minusDays(diff.toLong())
}

/** The full range covered by this date's period in the given mode. */
internal fun LocalDate.rangeFor(mode: CalenderDisplayMode): DateRange = when (mode) {
    CalenderDisplayMode.MONTH -> DateRange(this.withDayOfMonth(1), with(TemporalAdjusters.lastDayOfMonth()))
    CalenderDisplayMode.WEEK  -> {
        val start = weekStart()
        DateRange(start, start.plusDays(6))
    }
}

/** Move forward / backward by one period in the given mode. */
internal fun LocalDate.advance(units: Long, mode: CalenderDisplayMode): LocalDate = when (mode) {
    CalenderDisplayMode.MONTH -> plusMonths(units)
    CalenderDisplayMode.WEEK  -> plusWeeks(units)
}

fun AttendanceDayRecordUiState.toAttendanceRecord(): AttendanceRecord = AttendanceRecord(
    id = id,
    date = date,
    checkIn = checkIn,
    checkOut = checkOut,
    status = status.toAttendanceStatus(),
    requestReason = requestReason,
    requestedStatus = requestedStatus
)

fun AttendanceRecord.toAttendanceDayRecordUiState(
    hoursLogged: Duration? = null,
    enable: Boolean = true,
    currentTime: LocalTime = LocalTime.now()
): AttendanceDayRecordUiState {
    val computedHoursLogged = hoursLogged ?: calculateDuration(checkIn, checkOut, date, currentTime)
    return AttendanceDayRecordUiState(
        id = id,
        date = date,
        status = status.toUiState(),
        checkIn = checkIn,
        checkOut = checkOut,
        hoursLogged = computedHoursLogged,
        requestReason = requestReason,
        requestedStatus = requestedStatus,
        enable = enable
    )
}

fun List<AttendanceRecord>.toAttendanceDayRecordUiStates(): List<AttendanceDayRecordUiState> =
    map { it.toAttendanceDayRecordUiState() }

fun Map<LocalDate, AttendanceRecord>.toAttendanceDayRecordUiStates(): Map<LocalDate, AttendanceDayRecordUiState> =
    mapValues { it.value.toAttendanceDayRecordUiState() }

/**
 * Formats a [Duration] into a localized string suitable for UI display.
 * Uses string resources to adapt to the user's language and locale preferences.
 */
@Composable
fun Duration.formatHoursLogged(isSoFar: Boolean = false): String {
    val totalMinutes = toMinutes()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (isSoFar) {
        stringResource(R.string.hours_logged_so_far_format, hours, minutes)
    } else {
        stringResource(R.string.hours_logged_format, hours, minutes)
    }
}

internal fun calculateDuration(
    checkIn: String?,
    checkOut: String?,
    recordDate: LocalDate? = null,
    currentTime: LocalTime = LocalTime.now()
): Duration? {
    if (checkIn.isNullOrBlank()) return null
    return try {
        val inTime = parseLocalTime(checkIn) ?: return null
        val outTime = when {
            !checkOut.isNullOrBlank() -> parseLocalTime(checkOut)
            recordDate == null || recordDate == LocalDate.now() -> currentTime
            else -> null
        } ?: return null
        val duration = Duration.between(inTime, outTime)
        if (duration.isNegative) duration.plusDays(1) else duration
    } catch (_: Exception) {
        null
    }
}

private fun parseLocalTime(timeStr: String): LocalTime? {
    val formatters = listOf(
        DateTimeFormatter.ofPattern("HH:mm"),
        DateTimeFormatter.ofPattern("hh:mm a"),
        DateTimeFormatter.ofPattern("H:mm")
    )
    for (formatter in formatters) {
        try {
            return LocalTime.parse(timeStr.trim(), formatter)
        } catch (_: Exception) { }
    }
    return null
}
