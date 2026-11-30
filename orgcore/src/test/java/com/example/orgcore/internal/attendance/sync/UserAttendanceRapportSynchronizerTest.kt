package com.example.orgcore.internal.attendance.sync

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.account.AccountSettings
import com.example.orgcore.internal.account.Authentication.mapper.toDBAccount
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.account.FakeAccountSetting
import com.example.orgcore.internal.account.FakeFailingAccountProvider
import com.example.orgcore.internal.attendance.cache.UserAttendanceRapportCache
import com.example.orgcore.internal.attendance.model.Attendance
import com.example.orgcore.internal.attendance.request.FakeUserAttendanceRapportRequest
import com.example.orgcore.internal.commun.FakeData
import com.example.orgcore.internal.commun.model.ServerErrorCode
import com.example.orgdatabase.public.api.AccountDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UserAttendanceRapportSynchronizerTest {

    private lateinit var context: Context
    private val authenticationProvider: AuthenticationProvider = FakeAuthenticationProvider()
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var attendanceRequest: FakeUserAttendanceRapportRequest
    private lateinit var attendanceCache: UserAttendanceRapportCache
    private lateinit var accountSettings: AccountSettings
    private lateinit var synchronizer: UserAttendanceRapportSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        attendanceRequest = FakeUserAttendanceRapportRequest(authenticationProvider)
        attendanceCache = UserAttendanceRapportCache(accountDataApi)
        accountSettings = FakeAccountSetting()
        synchronizer = UserAttendanceRapportSynchronizer(attendanceRequest, attendanceCache, accountSettings)
    }

    @Test
    fun `isSynchronized returns false initially`() = runTest {
        assertTrue("Synchronizer should not be synchronized initially", !synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize succeeds when request succeeds and cache succeeds`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns DatabaseError when cache fails`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val failingProvider = FakeFailingAccountProvider(failAttendanceSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingCache = UserAttendanceRapportCache(failingApi)
        val failingSynchronizer = UserAttendanceRapportSynchronizer(attendanceRequest, failingCache, accountSettings)

        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        failingProvider.addFakeAccount(mockAccount)

        val result = failingSynchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(!failingSynchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unauthorized when server returns UNAUTHORIZED`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        attendanceRequest.responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns NetworkError when server returns INTERNAL_SERVER_ERROR`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        attendanceRequest.responseCode = ServerErrorCode.INTERNAL_SERVER_ERROR

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.NetworkError(), result)
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unknown error when unexpected exception is thrown`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        attendanceRequest.shouldThrowException = true

        val result = synchronizer.synchronize()

        assertTrue(result is SyncResult.Error.Unknown)
        assertEquals("Unexpected server error", (result as SyncResult.Error.Unknown).exception?.message)
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `chunks large lists and updates settings`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val largeAttendanceList = List(205) { index ->
            Attendance(
                id = index.toString(),
                serverAccountId = "3",
                checkIn = 1000L,
                checkOut = 2000L,
                date = 1000000L,
                attendanceStatus = com.example.orgcore.api.attendance.model.AttendanceStatus.PRESENT
            )
        }
        attendanceRequest.attendanceOverride = largeAttendanceList

        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }
}
