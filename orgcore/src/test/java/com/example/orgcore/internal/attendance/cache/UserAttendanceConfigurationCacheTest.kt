package com.example.orgcore.internal.attendance.cache

import com.example.orgcore.internal.attendance.FakeAttendanceSettings
import com.example.orgcore.internal.attendance.ThrowingDataStoreItemProvider
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.commun.FakeData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserAttendanceConfigurationCacheTest {

    private val configuration = FakeData.Employee.attendanceConfiguration

    @Test
    fun `cache writes all seven configuration properties and returns true`() = runTest {
        val settings = FakeAttendanceSettings()
        val cache = UserAttendanceConfigurationCache(settings)

        val result = cache.cache(configuration)

        assertTrue(result)
        assertSettingsMatch(settings, configuration)
    }

    @Test
    fun `cache returns false when first property update throws and no exception escapes`() = runTest {
        val settings = FakeAttendanceSettings(
            weekendDays = ThrowingDataStoreItemProvider()
        )
        val cache = UserAttendanceConfigurationCache(settings)

        val result = cache.cache(configuration)

        assertFalse(result)
        assertEquals(emptySet<Int>(), settings.weekendDays.getData(emptySet()))
        assertEquals(emptyList<Any>(), settings.staticHolidays.getData(emptyList()))
    }

    @Test
    fun `cache returns false when a later property update throws and keeps earlier writes`() = runTest {
        val settings = FakeAttendanceSettings(
            maxPartialDayDurationMillis = ThrowingDataStoreItemProvider()
        )
        val cache = UserAttendanceConfigurationCache(settings)

        val result = cache.cache(configuration)

        assertFalse(result)
        assertEquals(configuration.weekendDays, settings.weekendDays.getData(emptySet()))
        assertEquals(configuration.staticHolidays, settings.staticHolidays.getData(emptyList()))
        assertEquals(configuration.dynamicHolidays, settings.dynamicHolidays.getData(emptyMap()))
        assertEquals(
            configuration.minPartialDayDurationMillis,
            settings.minPartialDayDurationMillis.getData(0L)
        )
        assertEquals(0L, settings.maxPartialDayDurationMillis.getData(0L))
        assertEquals(0L, settings.workStartMillisOfDay.getData(0L))
        assertEquals(0L, settings.workEndMillisOfDay.getData(0L))
    }

    private suspend fun assertSettingsMatch(
        settings: FakeAttendanceSettings,
        expected: AttendanceConfiguration
    ) {
        assertEquals(expected.weekendDays, settings.weekendDays.getData(emptySet()))
        assertEquals(expected.staticHolidays, settings.staticHolidays.getData(emptyList()))
        assertEquals(expected.dynamicHolidays, settings.dynamicHolidays.getData(emptyMap()))
        assertEquals(
            expected.minPartialDayDurationMillis,
            settings.minPartialDayDurationMillis.getData(0L)
        )
        assertEquals(
            expected.maxPartialDayDurationMillis,
            settings.maxPartialDayDurationMillis.getData(0L)
        )
        assertEquals(expected.workStartMillisOfDay, settings.workStartMillisOfDay.getData(0L))
        assertEquals(expected.workEndMillisOfDay, settings.workEndMillisOfDay.getData(0L))
    }
}
