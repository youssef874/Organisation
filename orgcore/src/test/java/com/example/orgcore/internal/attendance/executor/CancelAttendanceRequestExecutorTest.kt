package com.example.orgcore.internal.attendance.executor

import android.content.Context
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.model.NetworkResult
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.attendance.cache.CancelAttendanceCache
import com.example.orgcore.internal.attendance.model.Attendance
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
import com.example.orgcore.internal.attendance.request.FakeCancelAttendanceServerRequest
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.FakeServerRequest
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
class CancelAttendanceRequestExecutorTest {

    private lateinit var context: Context
    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var offlineCache: FakeCache<DBOfflineRequest>
    private lateinit var attendanceCache: CancelAttendanceCache
    private lateinit var executor: CancelAttendanceRequestExecutor

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        networkMonitor = FakeNetworkMonitor(true)
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        offlineCache = FakeCache()
        attendanceCache = CancelAttendanceCache(accountDataApi)

        executor = CancelAttendanceRequestExecutor(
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
    }

    @Test
    fun `execute succeeds when network connected and server succeeds`() = runTest {
        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(id = 1L, accountId = 1L, serverId = "att_1", date = 1000L, checkIn = 100L, checkOut = 500L, attendanceStatus = "present")
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        assertTrue(offlineCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute returns CacheFailure when account not found`() = runTest {
        val constraints = CancelAttendanceRequestConstraints(accountId = "nonexistent", date = 1000L)
        val result = executor.execute(constraints)

        assertEquals(RequestResult.CacheFailure, result)
    }

    @Test
    fun `execute returns ServerFailure when network connected and server returns error`() = runTest {
        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(id = 1L, accountId = 1L, serverId = "att_1", date = 1000L, checkIn = 100L, checkOut = 500L, attendanceStatus = "present")
        fakeAccountProvider.addAttendance(attendance)

        val fakeServerRequest = FakeServerRequest<Attendance>(
            NetworkResult.Error(code = 401, message = "Unauthorized")
        )
        val fakeAttendanceCache = FakeCache<Attendance>()

        val errorExecutor = CancelAttendanceRequestExecutor(
            networkMonitor = networkMonitor,
            accountDataApi = accountDataApi,
            offlineCache = offlineCache,
            serverRequest = { fakeServerRequest },
            cache = { fakeAttendanceCache }
        )

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = errorExecutor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(401, (result as RequestResult.ServerFailure).errorCode)
        assertTrue(fakeServerRequest.requested)
        assertTrue(fakeAttendanceCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute queues offline when network disconnected`() = runTest {
        networkMonitor.isConnectedVal = false
        val fakeServerRequest = FakeServerRequest(
            NetworkResult.Success(
                Attendance(
                    id = "1",
                    serverAccountId = "123",
                    checkIn = 0,
                    checkOut = 0,
                    date = 1000L,
                    attendanceStatus = AttendanceStatus.PRESENT
                )
            )
        )
        val offlineExecutor = CancelAttendanceRequestExecutor(
            networkMonitor = networkMonitor,
            accountDataApi = accountDataApi,
            offlineCache = offlineCache,
            serverRequest = { fakeServerRequest },
            cache = { attendanceCache }
        )

        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(id = 1L, accountId = 1L, serverId = "att_1", date = 1000L, checkIn = 100L, checkOut = 500L, attendanceStatus = "present")
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = offlineExecutor.execute(constraints)

        assertEquals(RequestResult.OfflineQueued, result)
        assertEquals(1, offlineCache.cachedItems.size)
        assertTrue(!fakeServerRequest.requested)
    }
}
