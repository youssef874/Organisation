package com.example.orgcore.internal.attendance

import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AttendanceCalendarTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun date(year: Int, month: Int, day: Int, hour: Int = 0, tz: TimeZone = utc): Long =
        Calendar.getInstance(tz).apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
        }.timeInMillis

    private fun dayKey(year: Int, month: Int, day: Int, tz: TimeZone = utc): Long =
        date(year, month, day, tz = tz).toDayKey(tz)

    @Test
    fun `toDayKey normalizes timestamps of the same local day and round-trips`() {
        val startOfDay = date(2026, 12, 19, hour = 0)
        val endOfDay = date(2026, 12, 19, hour = 23)

        assertEquals(dayKey(2026, 12, 19), startOfDay.toDayKey(utc))
        assertEquals(startOfDay.toDayKey(utc), endOfDay.toDayKey(utc))
        assertEquals(startOfDay, dayKeyToLocalDayStartMillis(startOfDay.toDayKey(utc), utc))
    }

    @Test
    fun `toDayKey uses the supplied time zone`() {
        val tokyo = TimeZone.getTimeZone("GMT+9")
        val instant = date(2026, 12, 25, hour = 1, tz = tokyo) // 2026-12-24 16:00 UTC

        assertEquals(dayKey(2026, 12, 24, utc), instant.toDayKey(utc))
        assertEquals(dayKey(2026, 12, 25, tokyo), instant.toDayKey(tokyo))
    }

    @Test
    fun `isWeekend maps WeekendDay constants to calendar days`() {
        val saturdayConfig = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        assertTrue(saturdayConfig.isWeekend(dayKey(2026, 12, 19))) // Saturday
        assertTrue(saturdayConfig.isWeekend(dayKey(2026, 12, 20))) // Sunday
        assertFalse(saturdayConfig.isWeekend(dayKey(2026, 12, 21))) // Monday

        val mondayConfig = AttendanceConfiguration(weekendDays = setOf(WeekendDay.MONDAY))
        assertTrue(mondayConfig.isWeekend(dayKey(2026, 12, 21))) // Monday
        assertFalse(mondayConfig.isWeekend(dayKey(2026, 12, 20))) // Sunday

        val fridayConfig = AttendanceConfiguration(weekendDays = setOf(WeekendDay.FRIDAY))
        assertTrue(fridayConfig.isWeekend(dayKey(2026, 12, 25))) // Friday
    }

    @Test
    fun `isWeekend returns false when no weekend days configured`() {
        val configuration = AttendanceConfiguration()
        assertFalse(configuration.isWeekend(dayKey(2026, 12, 19)))
    }

    @Test
    fun `isHoliday matches static holidays by month and day ignoring year`() {
        val configuration = AttendanceConfiguration(
            staticHolidays = listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
        )

        assertTrue(configuration.isHoliday(dayKey(2026, 12, 25), utc))
        assertTrue(configuration.isHoliday(dayKey(2027, 12, 25), utc))
        assertTrue(configuration.isHoliday(dayKey(2030, 12, 25), utc))
        assertFalse(configuration.isHoliday(dayKey(2026, 12, 24), utc))
    }

    @Test
    fun `isHoliday matches dynamic holidays by year, month and day`() {
        val configuration = AttendanceConfiguration(
            dynamicHolidays = mapOf(
                2026 to mapOf(
                    3 to listOf(HolidayDetail(day = date(2026, 3, 15), name = "Local"))
                )
            )
        )

        assertTrue(configuration.isHoliday(dayKey(2026, 3, 15), utc))
        assertFalse(configuration.isHoliday(dayKey(2027, 3, 15), utc))
        assertFalse(configuration.isHoliday(dayKey(2026, 4, 15), utc))
        assertFalse(configuration.isHoliday(dayKey(2026, 3, 14), utc))
    }

    @Test
    fun `isHoliday ignores invalid holiday entries`() {
        val configuration = AttendanceConfiguration(
            staticHolidays = listOf(HolidayDetail(day = 0L, name = "Broken"))
        )
        assertFalse(configuration.isHoliday(dayKey(2026, 12, 25), utc))
    }

    @Test
    fun `generateCalendarDays returns empty when configuration is empty`() {
        val result = generateCalendarDays(
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31),
            configuration = AttendanceConfiguration(),
            accountId = 10L,
            timeZone = utc
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `generateCalendarDays emits only weekends and holidays in range ascending`() {
        val configuration = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY),
            dynamicHolidays = mapOf(
                2026 to mapOf(
                    12 to listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
                )
            )
        )

        val result = generateCalendarDays(
            startRange = date(2026, 12, 18), // Friday
            endRange = date(2026, 12, 28),   // Monday
            configuration = configuration,
            accountId = 10L,
            timeZone = utc
        )

        assertEquals(
            listOf(
                date(2026, 12, 19) to AttendanceStatus.WEEKEND, // Saturday
                date(2026, 12, 20) to AttendanceStatus.WEEKEND, // Sunday
                date(2026, 12, 25) to AttendanceStatus.HOLIDAY, // Friday holiday
                date(2026, 12, 26) to AttendanceStatus.WEEKEND, // Saturday
                date(2026, 12, 27) to AttendanceStatus.WEEKEND  // Sunday
            ),
            result.map { it.date to it.attendanceStatus }
        )
    }

    @Test
    fun `generateCalendarDays prefers holiday over weekend on the same day`() {
        val configuration = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY),
            staticHolidays = listOf(HolidayDetail(day = date(2026, 12, 19), name = "Special"))
        )

        val result = generateCalendarDays(
            startRange = date(2026, 12, 18),
            endRange = date(2026, 12, 20),
            configuration = configuration,
            accountId = 10L,
            timeZone = utc
        )

        assertEquals(
            listOf(
                date(2026, 12, 19) to AttendanceStatus.HOLIDAY,
                date(2026, 12, 20) to AttendanceStatus.WEEKEND
            ),
            result.map { it.date to it.attendanceStatus }
        )
    }

    @Test
    fun `generateCalendarDays fills synthetic attendance fields`() {
        val saturday = dayKey(2026, 12, 19)
        val configuration = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY)
        )

        val entry = generateCalendarDays(
            startRange = date(2026, 12, 19),
            endRange = date(2026, 12, 19),
            configuration = configuration,
            accountId = 42L,
            timeZone = utc
        ).single()

        assertEquals(-saturday, entry.id)
        assertEquals(date(2026, 12, 19), entry.date)
        assertEquals(0L, entry.checkIn)
        assertEquals(0L, entry.checkOut)
        assertEquals(AttendanceStatus.WEEKEND, entry.attendanceStatus)
        assertEquals(42L, entry.accountId)
        assertEquals(null, entry.requestedStatus)
    }

    @Test
    fun `generateCalendarDays normalizes non-midnight range bounds to local days`() {
        val configuration = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val result = generateCalendarDays(
            startRange = date(2026, 12, 18, hour = 18), // Friday evening
            endRange = date(2026, 12, 20, hour = 2),    // Sunday early morning
            configuration = configuration,
            accountId = 10L,
            timeZone = utc
        )

        assertEquals(
            listOf(date(2026, 12, 19), date(2026, 12, 20)),
            result.map { it.date }
        )
    }

    @Test
    fun `generateCalendarDays returns empty when end is before start`() {
        val configuration = AttendanceConfiguration(
            weekendDays = setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val result = generateCalendarDays(
            startRange = date(2026, 12, 31),
            endRange = date(2026, 12, 1),
            configuration = configuration,
            accountId = 10L,
            timeZone = utc
        )
        assertTrue(result.isEmpty())
    }
}
