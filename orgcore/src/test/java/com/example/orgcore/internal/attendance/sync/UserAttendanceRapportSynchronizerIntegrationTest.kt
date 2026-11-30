package com.example.orgcore.internal.attendance.sync

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.FakeDataStoreProvider
import com.example.orgcore.internal.account.AccountSettingsImpl
import com.example.orgcore.internal.account.Authentication.mapper.toDBAccount
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.account.FakeFailingAccountProvider
import com.example.orgcore.internal. attendance.cache.UserAttendanceRapportCache
import com.example.orgcore.internal. attendance.request.FakeUserAttendanceRapportRequest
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
class UserAttendanceRapportSynchronizerIntegrationTest {

    private lateinit var context: Context
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var attendanceCache: UserAttendanceRapportCache
    private lateinit var accountSettings: AccountSettingsImpl
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var attendanceRequest: FakeUserAttendanceRapportRequest
    private lateinit var synchronizer: UserAttendanceRapportSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        attendanceCache = UserAttendanceRapportCache(accountDataApi)
        dataStoreProvider = FakeDataStoreProvider()
        accountSettings = AccountSettingsImpl(dataStoreProvider)
        attendanceRequest = FakeUserAttendanceRapportRequest(authenticationProvider)
        synchronizer = UserAttendanceRapportSynchronizer(attendanceRequest, attendanceCache, accountSettings)
    }

    @Test
    fun `integration sync successfully fetches attendance rapport and persists to database and settings`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val mockAccount = FakeData.Employee.account.toDBAccount(isUser = true).copy(id = 1L, serverId = "3")
        fakeAccountProvider.addFakeAccount(mockAccount)

        val expectedAttendances = FakeData.getFakeData(AccountUserType.WORKER).attendance

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(synchronizer.isSynchronized())
        assertTrue(accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertEquals(expectedAttendances.size, fakeAccountProvider.attendanceRecords.size)
    }

    @Test
    fun `integration sync handles server unauthorized error and does not persist attendance`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        attendanceRequest.responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        assertTrue(!synchronizer.isSynchronized())
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(fakeAccountProvider.attendanceRecords.isEmpty())
    }

    @Test
    fun `integration sync when cache fails results in database error and no attendance persisted`() = runTest {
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
        assertTrue(!failingSynchronizer.isSynchronized())
        assertTrue(!accountSettings.isUserAttendanceRapportSynchronized.getData(false))
        assertTrue(failingProvider.attendanceRecords.isEmpty())
    }
}
