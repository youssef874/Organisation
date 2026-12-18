package com.example.orgcore.internal.attendance.sync

import com.example.orgcore.internal.attendance.AttendanceSettings
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.commun.cache.OfflineCache
import com.example.orgcore.internal.commun.request.ServerRequest
import com.example.orgcore.internal.commun.sync.BaseSynchronizer

internal class UserAttendanceConfigurationSynchronizer(
    userAttendanceConfigurationRequest: ServerRequest<AttendanceConfiguration>,
    private val userAttendanceConfigurationCache: OfflineCache<AttendanceConfiguration>,
    private val attendanceSettings: AttendanceSettings
) : BaseSynchronizer<AttendanceConfiguration>(userAttendanceConfigurationRequest) {

    override val className: String
        get() = "UserAttendanceConfigurationSynchronizer"

    override val tag: String
        get() = "ATTENDANCE"

    override suspend fun updateIsSynchronized(isSynchronized: Boolean) {
        attendanceSettings.isUserAttendanceConfigurationSynchronized.updateData(isSynchronized)
    }

    override suspend fun performCaching(data: AttendanceConfiguration): Boolean {
        return userAttendanceConfigurationCache.cache(data)
    }

    override suspend fun isSynchronized(): Boolean {
        return attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false)
    }
}
