package com.example.orgcore.internal.attendance

import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.internal.commun.LoggerHelper
import java.util.TimeZone

private const val TAG = "ATTENDANCE"
private const val CLASS_NAME = "AttendanceReportMerger"

/**
 * Merges database records with generated calendar days (weekends/holidays) into
 * a single entry per local day, ascending by date.
 *
 * Database records always win over generated calendar days for the same day.
 * When several records share a day, the last one is kept and a warning is logged.
 */
internal fun mergeAttendanceDays(
    records: List<OrgAttendance>,
    calendarDays: List<OrgAttendance>,
    timeZone: TimeZone = TimeZone.getDefault()
): List<OrgAttendance> {
    val mergedByDay = LinkedHashMap<Long, OrgAttendance>()

    calendarDays.forEach { calendarDay ->
        mergedByDay[calendarDay.date.toDayKey(timeZone)] = calendarDay
    }

    val recordDays = HashSet<Long>()
    records.forEach { record ->
        val dayKey = record.date.toDayKey(timeZone)
        if (!recordDays.add(dayKey)) {
            LoggerHelper.logger.w(
                TAG,
                "$CLASS_NAME|mergeAttendanceDays|duplicate record for dayKey: $dayKey, keeping last"
            )
        }
        mergedByDay[dayKey] = record
    }

    return mergedByDay.entries
        .sortedBy { it.key }
        .map { it.value }
}
