package com.example.orgcore.internal.attendance.sync

import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.attendance.FakeAttendanceSettings
import com.example.orgcore.internal.attendance.ThrowingDataStoreItemProvider
import com.example.orgcore.internal.attendance.cache.UserAttendanceConfigurationCache
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceConfigurationRequest
import com.example.orgcore.internal.commun.FakeData
import com.example.orgcore.internal.commun.model.ServerErrorCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserAttendanceConfigurationSynchronizerTest {

    private lateinit var authenticationProvider: FakeAuthenticationProvider
    private lateinit var attendanceSettings: FakeAttendanceSettings
    private lateinit var request: FakeUserAttendanceConfigurationRequest
    private lateinit var cache: UserAttendanceConfigurationCache
    private lateinit var synchronizer: UserAttendanceConfigurationSynchronizer

    @Before
    fun setUp() {
        authenticationProvider = FakeAuthenticationProvider()
        attendanceSettings = FakeAttendanceSettings()
        request = FakeUserAttendanceConfigurationRequest(authenticationProvider)
        cache = UserAttendanceConfigurationCache(attendanceSettings)
        synchronizer = UserAttendanceConfigurationSynchronizer(
            request,
            cache,
            attendanceSettings
        )
    }

    @Test
    fun `isSynchronized returns false initially`() = runTest {
        assertFalse(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize stores all keys and flag on success`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val expected = FakeData.Employee.attendanceConfiguration

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertSettingsMatch(expected)
        assertTrue(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns DatabaseError and clears flag when cache fails`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val failingSettings = FakeAttendanceSettings(
            maxPartialDayDurationMillis = ThrowingDataStoreItemProvider()
        )
        failingSettings.isUserAttendanceConfigurationSynchronized.updateData(true)
        val failingSynchronizer = UserAttendanceConfigurationSynchronizer(
            request,
            UserAttendanceConfigurationCache(failingSettings),
            failingSettings
        )

        val result = failingSynchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        assertFalse(
            failingSettings.isUserAttendanceConfigurationSynchronized.getData(false)
        )
        assertFalse(failingSynchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unauthorized on 401 and clears flag`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        request.responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        assertFalse(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertFalse(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns NetworkError on 500 and clears flag`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        request.responseCode = ServerErrorCode.INTERNAL_SERVER_ERROR

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.NetworkError(), result)
        assertFalse(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertFalse(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unknown when request throws and clears flag`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        request.shouldThrowException = true

        val result = synchronizer.synchronize()

        assertTrue(result is SyncResult.Error.Unknown)
        assertEquals(
            "Unexpected server error",
            (result as SyncResult.Error.Unknown).exception?.message
        )
        assertFalse(attendanceSettings.isUserAttendanceConfigurationSynchronized.getData(false))
        assertFalse(synchronizer.isSynchronized())
    }

    private suspend fun assertSettingsMatch(expected: AttendanceConfiguration) {
        assertEquals(expected.weekendDays, attendanceSettings.weekendDays.getData(emptySet()))
        assertEquals(expected.staticHolidays, attendanceSettings.staticHolidays.getData(emptyList()))
        assertEquals(
            expected.dynamicHolidays,
            attendanceSettings.dynamicHolidays.getData(emptyMap())
        )
        assertEquals(
            expected.minPartialDayDurationMillis,
            attendanceSettings.minPartialDayDurationMillis.getData(0L)
        )
        assertEquals(
            expected.maxPartialDayDurationMillis,
            attendanceSettings.maxPartialDayDurationMillis.getData(0L)
        )
        assertEquals(
            expected.workStartMillisOfDay,
            attendanceSettings.workStartMillisOfDay.getData(0L)
        )
        assertEquals(
            expected.workEndMillisOfDay,
            attendanceSettings.workEndMillisOfDay.getData(0L)
        )
    }
}
