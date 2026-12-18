package com.example.orgcore.internal.attendance.cache

import com.example.orgcore.internal.attendance.AttendanceSettings
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.cache.OfflineCache
import kotlinx.coroutines.CancellationException

internal class UserAttendanceConfigurationCache(
    private val attendanceSettings: AttendanceSettings
) : OfflineCache<AttendanceConfiguration> {

    companion object {
        private const val CLASS_NAME = "UserAttendanceConfigurationCache"
        private const val TAG = "ATTENDANCE"
    }

    override suspend fun cache(data: AttendanceConfiguration): Boolean {
        return try {
            attendanceSettings.weekendDays.updateData(data.weekendDays)
            attendanceSettings.staticHolidays.updateData(data.staticHolidays)
            attendanceSettings.dynamicHolidays.updateData(data.dynamicHolidays)
            attendanceSettings.minPartialDayDurationMillis.updateData(data.minPartialDayDurationMillis)
            attendanceSettings.maxPartialDayDurationMillis.updateData(data.maxPartialDayDurationMillis)
            attendanceSettings.workStartMillisOfDay.updateData(data.workStartMillisOfDay)
            attendanceSettings.workEndMillisOfDay.updateData(data.workEndMillisOfDay)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoggerHelper.logger.e(
                TAG,
                "$CLASS_NAME|cache|Failed to cache attendance configuration: ${e.message}"
            )
            false
        }
    }
}
