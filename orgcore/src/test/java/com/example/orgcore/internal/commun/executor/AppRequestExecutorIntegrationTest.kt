package com.example.orgcore.internal.commun.executor

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.Authentication.cache.AuthenticationLoginCache
import com.example.orgcore.internal.account.Authentication.executor.LoginRequestExecutor
import com.example.orgcore.internal.account.Authentication.model.AuthenticationRequestConstraint
import com.example.orgcore.internal.account.Authentication.model.LoginRequestConstrains
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.Authentication.request.FakeAuthenticationRequest
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.attendance.cache.CancelAttendanceCache
import com.example.orgcore.internal.attendance.executor.AttendanceRequestExecutor
import com.example.orgcore.internal.attendance.executor.CancelAttendanceRequestExecutor
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
import com.example.orgcore.internal.attendance.request.FakeCancelAttendanceServerRequest
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import com.example.orgdatabase.public.model.DBOfflineRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppRequestExecutorIntegrationTest {

    private lateinit var context: Context
    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var offlineCache: FakeCache<DBOfflineRequest>
    private lateinit var loginCache: AuthenticationLoginCache
    private lateinit var attendanceCache: CancelAttendanceCache
    private lateinit var loginRequestExecutor: LoginRequestExecutor
    private lateinit var cancelAttendanceRequestExecutor: CancelAttendanceRequestExecutor
    private lateinit var attendanceRequestExecutor: AttendanceRequestExecutor
    private lateinit var appRequestExecutor: AppRequestExecutor

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        networkMonitor = FakeNetworkMonitor(true)
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        offlineCache = FakeCache()
        loginCache = AuthenticationLoginCache(authenticationProvider)
        attendanceCache = CancelAttendanceCache(accountDataApi)

        loginRequestExecutor = LoginRequestExecutor(
            networkMonitor = networkMonitor,
            serverRequest = { constraints ->
                FakeAuthenticationRequest(
                    networkMonitor = networkMonitor,
                    userName = constraints.username,
                    psw = constraints.password
                )
            },
            cache = { loginCache }
        )

        cancelAttendanceRequestExecutor = CancelAttendanceRequestExecutor(
            networkMonitor = networkMonitor,
            accountDataApi = accountDataApi,
            offlineCache = offlineCache,
            serverRequest = { constraints ->
                FakeCancelAttendanceServerRequest(
                    accountId = constraints.accountId,
                    date = constraints.date,
                    accountDataApi = accountDataApi
                )
            },
            cache = { attendanceCache }
        )

        attendanceRequestExecutor = AttendanceRequestExecutor(
            cancelAttendanceRequestExecutor = { cancelAttendanceRequestExecutor }
        )

        appRequestExecutor = AppRequestExecutor(
            authentificationRequestExecutor = {
                @Suppress("UNCHECKED_CAST")
                loginRequestExecutor as RequestExecutor<Any, AuthenticationRequestConstraint>
            },
            attendanceRequestExecutor = { attendanceRequestExecutor }
        )
    }

    @Test
    fun `AppRequestExecutor routes LoginRequestConstrains to LoginRequestExecutor successfully`() = runTest {
        val constraints = LoginRequestConstrains(username = "admin", password = "password")
        val result = appRequestExecutor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        assertEquals("1", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(AccountUserType.BOSS, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `AppRequestExecutor routes CancelAttendanceRequestConstraints through AttendanceRequestExecutor to CancelAttendanceRequestExecutor successfully`() = runTest {
        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(
            id = 10L,
            accountId = 1L,
            serverId = "att_1",
            date = 1000L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = AttendanceStatus.PAID_LEAVE,
            requestedStatus = AttendanceStatus.PAID_LEAVE
        )
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = appRequestExecutor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        val updatedAttendance = accountDataApi.getAttendanceByDate(1L, 1000L)
        assertEquals(AttendanceStatus.NONE, updatedAttendance?.requestedStatus)
    }
}
