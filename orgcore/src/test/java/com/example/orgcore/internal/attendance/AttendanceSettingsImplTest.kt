package com.example.orgcore.internal.attendance

import com.example.orgcore.internal.FakeDataStoreProvider
import com.example.orgcore.internal.attendance.decoder.AttendanceConfigCodecs
import com.example.orgcore.internal.attendance.decoder.testDateToMillis
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.datastore.JsonDataStoreProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceSettingsImplTest {

    private lateinit var weekendDaysProvider: FakeDataStoreProvider<Set<Int>>
    private lateinit var staticHolidaysProvider: FakeDataStoreProvider<List<HolidayDetail>>
    private lateinit var dynamicHolidaysProvider:
        FakeDataStoreProvider<Map<Int, Map<Int, List<HolidayDetail>>>>
    private lateinit var longDataStoreProvider: FakeDataStoreProvider<Long>
    private lateinit var booleanDataStoreProvider: FakeDataStoreProvider<Boolean>

    private lateinit var settings: AttendanceSettingsImpl

    @Before
    fun setUp() {
        weekendDaysProvider = FakeDataStoreProvider()
        staticHolidaysProvider = FakeDataStoreProvider()
        dynamicHolidaysProvider = FakeDataStoreProvider()
        longDataStoreProvider = FakeDataStoreProvider()
        booleanDataStoreProvider = FakeDataStoreProvider()
        settings = AttendanceSettingsImpl(
            weekendDaysProvider = weekendDaysProvider,
            staticHolidaysProvider = staticHolidaysProvider,
            dynamicHolidaysProvider = dynamicHolidaysProvider,
            longDataStoreProvider = longDataStoreProvider,
            booleanDataStoreProvider = booleanDataStoreProvider
        )
    }

    @Test
    fun `absent keys return caller defaults`() = runTest {
        assertEquals(emptySet<Int>(), settings.weekendDays.getData(emptySet()))
        assertEquals(emptyList<HolidayDetail>(), settings.staticHolidays.getData(emptyList()))
        assertEquals(emptyMap<Int, Map<Int, List<HolidayDetail>>>(), settings.dynamicHolidays.getData(emptyMap()))
        assertEquals(0L, settings.minPartialDayDurationMillis.getData(0L))
        assertEquals(0L, settings.maxPartialDayDurationMillis.getData(0L))
        assertEquals(0L, settings.workStartMillisOfDay.getData(0L))
        assertEquals(0L, settings.workEndMillisOfDay.getData(0L))
        assertFalse(settings.isUserAttendanceConfigurationSynchronized.getData(false))
    }

    @Test
    fun `updateData then getData round trips every property and uses planned keys`() = runTest {
        val staticHoliday = HolidayDetail(testDateToMillis(2026, 1, 1), "New Year")
        val dynamicHoliday = HolidayDetail(testDateToMillis(2026, 3, 20), "Eid al-Fitr")

        settings.weekendDays.updateData(setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY))
        settings.staticHolidays.updateData(listOf(staticHoliday))
        settings.dynamicHolidays.updateData(
            mapOf(2026 to mapOf(3 to listOf(dynamicHoliday)))
        )
        settings.minPartialDayDurationMillis.updateData(1_000L)
        settings.maxPartialDayDurationMillis.updateData(2_000L)
        settings.workStartMillisOfDay.updateData(28_800_000L)
        settings.workEndMillisOfDay.updateData(61_200_000L)
        settings.isUserAttendanceConfigurationSynchronized.updateData(true)

        assertEquals(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY),
            settings.weekendDays.getData(emptySet())
        )
        assertEquals(listOf(staticHoliday), settings.staticHolidays.getData(emptyList()))
        assertEquals(
            mapOf(2026 to mapOf(3 to listOf(dynamicHoliday))),
            settings.dynamicHolidays.getData(emptyMap())
        )
        assertEquals(1_000L, settings.minPartialDayDurationMillis.getData(0L))
        assertEquals(2_000L, settings.maxPartialDayDurationMillis.getData(0L))
        assertEquals(28_800_000L, settings.workStartMillisOfDay.getData(0L))
        assertEquals(61_200_000L, settings.workEndMillisOfDay.getData(0L))
        assertTrue(settings.isUserAttendanceConfigurationSynchronized.getData(false))

        assertEquals(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY),
            weekendDaysProvider.get("attendance_weekend_days")
        )
        assertEquals(listOf(staticHoliday), staticHolidaysProvider.get("attendance_static_holidays"))
        assertEquals(
            mapOf(2026 to mapOf(3 to listOf(dynamicHoliday))),
            dynamicHolidaysProvider.get("attendance_dynamic_holidays")
        )
        assertEquals(1_000L, longDataStoreProvider.get("attendance_min_partial_day_millis"))
        assertEquals(2_000L, longDataStoreProvider.get("attendance_max_partial_day_millis"))
        assertEquals(28_800_000L, longDataStoreProvider.get("attendance_work_start_millis"))
        assertEquals(61_200_000L, longDataStoreProvider.get("attendance_work_end_millis"))
        assertEquals(
            true,
            booleanDataStoreProvider.get("is_user_attendance_configuration_cached")
        )
    }

    @Test
    fun `listenToDataChanges emits initial default and updates`() = runTest {
        val results = mutableListOf<Set<Int>>()

        val job = launch(UnconfinedTestDispatcher()) {
            settings.weekendDays.listenToDataChanges(emptySet()).collect { results.add(it) }
        }

        settings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))
        settings.weekendDays.updateData(setOf(WeekendDay.SUNDAY))

        assertEquals(
            listOf(emptySet(), setOf(WeekendDay.SATURDAY), setOf(WeekendDay.SUNDAY)),
            results
        )
        job.cancel()
    }

    @Test
    fun `remove clears the key and returns the previous value`() = runTest {
        settings.workStartMillisOfDay.updateData(28_800_000L)

        assertEquals(28_800_000L, settings.workStartMillisOfDay.remove())
        assertNull(longDataStoreProvider.get("attendance_work_start_millis"))
        assertEquals(0L, settings.workStartMillisOfDay.getData(0L))
        assertNull(settings.workStartMillisOfDay.remove())
    }

    @Test
    fun `sync flag update get observe and remove works`() = runTest {
        val results = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher()) {
            settings.isUserAttendanceConfigurationSynchronized
                .listenToDataChanges(false)
                .collect { results.add(it) }
        }

        settings.isUserAttendanceConfigurationSynchronized.updateData(true)
        assertTrue(settings.isUserAttendanceConfigurationSynchronized.getData(false))

        assertEquals(listOf(false, true), results)
        assertTrue(settings.isUserAttendanceConfigurationSynchronized.remove() == true)
        assertFalse(settings.isUserAttendanceConfigurationSynchronized.getData(false))
        job.cancel()
    }

    @Test
    fun `corrupt JSON values fall back to defaults`() = runTest {
        val stringProvider = FakeDataStoreProvider<String>()
        val jsonSettings = AttendanceSettingsImpl(
            weekendDaysProvider = JsonDataStoreProvider(
                stringProvider,
                AttendanceConfigCodecs.weekendDays(),
                AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)
            ),
            staticHolidaysProvider = JsonDataStoreProvider(
                stringProvider,
                AttendanceConfigCodecs.staticHolidays(),
                AttendanceConfigOperation(AttendanceActionType.STATIC_HOLIDAYS)
            ),
            dynamicHolidaysProvider = JsonDataStoreProvider(
                stringProvider,
                AttendanceConfigCodecs.dynamicHolidays(),
                AttendanceConfigOperation(AttendanceActionType.DYNAMIC_HOLIDAYS)
            ),
            longDataStoreProvider = longDataStoreProvider,
            booleanDataStoreProvider = booleanDataStoreProvider
        )
        stringProvider.put("attendance_weekend_days", "not-json")
        stringProvider.put("attendance_static_holidays", "{")
        stringProvider.put("attendance_dynamic_holidays", "[]")

        assertEquals(emptySet<Int>(), jsonSettings.weekendDays.getData(emptySet()))
        assertEquals(emptyList<HolidayDetail>(), jsonSettings.staticHolidays.getData(emptyList()))
        assertEquals(
            emptyMap<Int, Map<Int, List<HolidayDetail>>>(),
            jsonSettings.dynamicHolidays.getData(emptyMap())
        )
    }
}
