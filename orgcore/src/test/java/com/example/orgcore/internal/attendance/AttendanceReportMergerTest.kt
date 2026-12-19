package com.example.orgcore.internal.attendance

import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.attendance.model.WeekendDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AttendanceReportMergerTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun date(year: Int, month: Int, day: Int, hour: Int = 0): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
        }.timeInMillis

    private fun record(
        id: Long,
        date: Long,
        status: String = AttendanceStatus.PRESENT,
        accountId: Long = 10L
    ) = OrgAttendance(
        id = id,
        date = date,
        checkOut = 0L,
        checkIn = 0L,
        attendanceStatus = status,
        accountId = accountId
    )

    private fun calendarDay(
        dayKey: Long,
        status: String,
        accountId: Long = 10L
    ) = OrgAttendance(
        id = -dayKey,
        date = dayKeyToLocalDayStartMillis(dayKey, utc),
        checkOut = 0L,
        checkIn = 0L,
        attendanceStatus = status,
        accountId = accountId
    )

    @Test
    fun `merge returns empty list when both inputs are empty`() {
        assertTrue(mergeAttendanceDays(emptyList(), emptyList(), utc).isEmpty())
    }

    @Test
    fun `merge returns records when no calendar days are present`() {
        val records = listOf(
            record(1L, date(2026, 12, 15)),
            record(2L, date(2026, 12, 10))
        )

        val result = mergeAttendanceDays(records, emptyList(), utc)

        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    fun `merge returns calendar days when no records are present`() {
        val saturday = date(2026, 12, 19).toDayKey(utc)
        val sunday = date(2026, 12, 20).toDayKey(utc)
        val calendarDays = listOf(
            calendarDay(sunday, AttendanceStatus.WEEKEND),
            calendarDay(saturday, AttendanceStatus.WEEKEND)
        )

        val result = mergeAttendanceDays(emptyList(), calendarDays, utc)

        assertEquals(
            listOf(AttendanceStatus.WEEKEND, AttendanceStatus.WEEKEND),
            result.map { it.attendanceStatus }
        )
        assertEquals(
            listOf(date(2026, 12, 19), date(2026, 12, 20)),
            result.map { it.date }
        )
    }

    @Test
    fun `record overrides generated weekend for the same day`() {
        val saturdayMillis = date(2026, 12, 19)
        val saturdayKey = saturdayMillis.toDayKey(utc)
        val overtime = record(5L, date(2026, 12, 19, hour = 9), AttendanceStatus.PRESENT)

        val result = mergeAttendanceDays(
            records = listOf(overtime),
            calendarDays = listOf(calendarDay(saturdayKey, AttendanceStatus.WEEKEND)),
            timeZone = utc
        )

        assertEquals(1, result.size)
        assertEquals(overtime, result[0])
        assertEquals(AttendanceStatus.PRESENT, result[0].attendanceStatus)
        assertEquals(5L, result[0].id)
    }

    @Test
    fun `record overrides generated holiday for the same day`() {
        val holidayMillis = date(2026, 12, 25)
        val holidayKey = holidayMillis.toDayKey(utc)
        val worked = record(7L, holidayMillis, AttendanceStatus.IN_PROGRESS)

        val result = mergeAttendanceDays(
            records = listOf(worked),
            calendarDays = listOf(calendarDay(holidayKey, AttendanceStatus.HOLIDAY)),
            timeZone = utc
        )

        assertEquals(listOf(worked), result)
    }

    @Test
    fun `merge combines disjoint days sorted ascending by date`() {
        val friday = date(2026, 12, 18)
        val saturday = date(2026, 12, 19)
        val sunday = date(2026, 12, 20)
        val monday = date(2026, 12, 21)
        val fridayRecord = record(1L, friday, AttendanceStatus.PRESENT)
        val mondayRecord = record(2L, monday, AttendanceStatus.ABSENT)
        val saturdayDay = calendarDay(saturday.toDayKey(utc), AttendanceStatus.WEEKEND)
        val sundayDay = calendarDay(sunday.toDayKey(utc), AttendanceStatus.WEEKEND)

        val result = mergeAttendanceDays(
            records = listOf(mondayRecord, fridayRecord),
            calendarDays = listOf(sundayDay, saturdayDay),
            timeZone = utc
        )

        assertEquals(
            listOf(fridayRecord, saturdayDay, sundayDay, mondayRecord),
            result
        )
    }

    @Test
    fun `duplicate records on the same day keep the last one`() {
        val morning = record(1L, date(2026, 12, 15, hour = 8), AttendanceStatus.PRESENT)
        val evening = record(2L, date(2026, 12, 15, hour = 18), AttendanceStatus.ABSENT)

        val result = mergeAttendanceDays(
            records = listOf(morning, evening),
            calendarDays = emptyList(),
            timeZone = utc
        )

        assertEquals(1, result.size)
        assertEquals(2L, result[0].id)
        assertEquals(AttendanceStatus.ABSENT, result[0].attendanceStatus)
    }

    @Test
    fun `record keeps its original date millis when overriding a calendar day`() {
        val saturdayKey = date(2026, 12, 19).toDayKey(utc)
        val recordMillis = date(2026, 12, 19, hour = 10)
        val overtime = record(3L, recordMillis, AttendanceStatus.PRESENT)

        val result = mergeAttendanceDays(
            records = listOf(overtime),
            calendarDays = listOf(calendarDay(saturdayKey, AttendanceStatus.WEEKEND)),
            timeZone = utc
        )

        assertEquals(recordMillis, result.single().date)
        assertEquals(3L, result.single().id)
    }

    @Test
    fun `synthetic day key generation stays aligned with merge keys`() {
        val day = date(2026, 12, 19).toDayKey(utc)
        val generated = generateCalendarDays(
            startRange = date(2026, 12, 19),
            endRange = date(2026, 12, 19),
            configuration = AttendanceConfiguration(
                weekendDays = setOf(WeekendDay.SATURDAY)
            ),
            accountId = 10L,
            timeZone = utc
        )

        assertEquals(1, generated.size)
        assertEquals(day, generated[0].date.toDayKey(utc))
    }
}
