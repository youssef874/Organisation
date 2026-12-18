package com.example.orgcore.internal.attendance

import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.internal.datastore.DataStoreItemProvider

/**
 * DataStore-backed attendance configuration settings.
 *
 * Every property exposes a single configuration item with update/get/observe/remove
 * semantics. Defaults are supplied by callers.
 */
internal interface AttendanceSettings {

    val weekendDays: DataStoreItemProvider<Set<@WeekendDay Int>>

    val staticHolidays: DataStoreItemProvider<List<HolidayDetail>>

    val dynamicHolidays: DataStoreItemProvider<Map<Int, Map<Int, List<HolidayDetail>>>>

    val minPartialDayDurationMillis: DataStoreItemProvider<Long>

    val maxPartialDayDurationMillis: DataStoreItemProvider<Long>

    val workStartMillisOfDay: DataStoreItemProvider<Long>

    val workEndMillisOfDay: DataStoreItemProvider<Long>

    val isUserAttendanceConfigurationSynchronized: DataStoreItemProvider<Boolean>
}
