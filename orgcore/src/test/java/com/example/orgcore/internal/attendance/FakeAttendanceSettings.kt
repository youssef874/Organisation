package com.example.orgcore.internal.attendance

import com.example.orgcore.internal.FakeDataStoreItemProvider
import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.internal.datastore.DataStoreItemProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal class FakeAttendanceSettings(
    override val weekendDays: DataStoreItemProvider<Set<@WeekendDay Int>> =
        FakeDataStoreItemProvider(),
    override val staticHolidays: DataStoreItemProvider<List<HolidayDetail>> =
        FakeDataStoreItemProvider(),
    override val dynamicHolidays: DataStoreItemProvider<Map<Int, Map<Int, List<HolidayDetail>>>> =
        FakeDataStoreItemProvider(),
    override val minPartialDayDurationMillis: DataStoreItemProvider<Long> =
        FakeDataStoreItemProvider(),
    override val maxPartialDayDurationMillis: DataStoreItemProvider<Long> =
        FakeDataStoreItemProvider(),
    override val workStartMillisOfDay: DataStoreItemProvider<Long> =
        FakeDataStoreItemProvider(),
    override val workEndMillisOfDay: DataStoreItemProvider<Long> =
        FakeDataStoreItemProvider(),
    override val isUserAttendanceConfigurationSynchronized: DataStoreItemProvider<Boolean> =
        FakeDataStoreItemProvider()
) : AttendanceSettings

internal class ThrowingDataStoreItemProvider<T> : DataStoreItemProvider<T> {

    override suspend fun updateData(data: T) {
        throw RuntimeException("Cache write failed")
    }

    override fun listenToDataChanges(defaultData: T): Flow<T> = flowOf(defaultData)

    override suspend fun getData(defaultData: T): T = defaultData

    override suspend fun remove(): T? = null
}
