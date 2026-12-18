package com.example.orgcore.internal.attendance

import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.internal.datastore.DataStoreItemProvider
import com.example.orgcore.internal.internal.datastore.DataStoreProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Default [AttendanceSettings] implementation backed by typed DataStore providers.
 *
 * Providers are created by the composition root so this class stays independent of
 * `Context`, JSON routing, and DataStore construction details.
 */
internal class AttendanceSettingsImpl(
    weekendDaysProvider: DataStoreProvider<Set<@WeekendDay Int>>,
    staticHolidaysProvider: DataStoreProvider<List<HolidayDetail>>,
    dynamicHolidaysProvider: DataStoreProvider<Map<Int, Map<Int, List<HolidayDetail>>>>,
    longDataStoreProvider: DataStoreProvider<Long>,
    booleanDataStoreProvider: DataStoreProvider<Boolean>
) : AttendanceSettings {

    companion object {
        private const val ATTENDANCE_WEEKEND_DAYS = "attendance_weekend_days"
        private const val ATTENDANCE_STATIC_HOLIDAYS = "attendance_static_holidays"
        private const val ATTENDANCE_DYNAMIC_HOLIDAYS = "attendance_dynamic_holidays"
        private const val ATTENDANCE_MIN_PARTIAL_DAY_MILLIS = "attendance_min_partial_day_millis"
        private const val ATTENDANCE_MAX_PARTIAL_DAY_MILLIS = "attendance_max_partial_day_millis"
        private const val ATTENDANCE_WORK_START_MILLIS = "attendance_work_start_millis"
        private const val ATTENDANCE_WORK_END_MILLIS = "attendance_work_end_millis"
        private const val IS_USER_ATTENDANCE_CONFIGURATION_CACHED =
            "is_user_attendance_configuration_cached"
    }

    override val weekendDays: DataStoreItemProvider<Set<@WeekendDay Int>> =
        itemProvider(ATTENDANCE_WEEKEND_DAYS, weekendDaysProvider)

    override val staticHolidays: DataStoreItemProvider<List<HolidayDetail>> =
        itemProvider(ATTENDANCE_STATIC_HOLIDAYS, staticHolidaysProvider)

    override val dynamicHolidays: DataStoreItemProvider<Map<Int, Map<Int, List<HolidayDetail>>>> =
        itemProvider(ATTENDANCE_DYNAMIC_HOLIDAYS, dynamicHolidaysProvider)

    override val minPartialDayDurationMillis: DataStoreItemProvider<Long> =
        itemProvider(ATTENDANCE_MIN_PARTIAL_DAY_MILLIS, longDataStoreProvider)

    override val maxPartialDayDurationMillis: DataStoreItemProvider<Long> =
        itemProvider(ATTENDANCE_MAX_PARTIAL_DAY_MILLIS, longDataStoreProvider)

    override val workStartMillisOfDay: DataStoreItemProvider<Long> =
        itemProvider(ATTENDANCE_WORK_START_MILLIS, longDataStoreProvider)

    override val workEndMillisOfDay: DataStoreItemProvider<Long> =
        itemProvider(ATTENDANCE_WORK_END_MILLIS, longDataStoreProvider)

    override val isUserAttendanceConfigurationSynchronized: DataStoreItemProvider<Boolean> =
        itemProvider(IS_USER_ATTENDANCE_CONFIGURATION_CACHED, booleanDataStoreProvider)

    private fun <T> itemProvider(
        key: String,
        provider: DataStoreProvider<T>
    ): DataStoreItemProvider<T> = object : DataStoreItemProvider<T> {

        override suspend fun updateData(data: T) {
            provider.put(key, data)
        }

        override fun listenToDataChanges(defaultData: T): Flow<T> {
            return provider.observe(key, defaultData)
        }

        override suspend fun getData(defaultData: T): T {
            return provider.observe(key, defaultData).first()
        }

        override suspend fun remove(): T? {
            return provider.remove(key)
        }
    }
}
