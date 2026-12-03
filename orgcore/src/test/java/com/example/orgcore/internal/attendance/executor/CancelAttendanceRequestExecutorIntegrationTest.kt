package com.example.orgcore.internal.attendance.executor

import android.content.Context
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.model.NetworkResult
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.attendance.cache.CancelAttendanceCache
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
import com.example.orgcore.internal.attendance.request.FakeCancelAttendanceServerRequest
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerErrorCode
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import com.example.orgdatabase.public.model.DBOfflineRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CancelAttendanceRequestExecutorIntegrationTest {

    private lateinit var context: Context
    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var offlineCache: FakeCache<DBOfflineRequest>
    private lateinit var attendanceCache: CancelAttendanceCache
    private lateinit var executor: CancelAttendanceRequestExecutor
    private var lastServerRequest: FakeCancelAttendanceServerRequest? = null

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        networkMonitor = FakeNetworkMonitor(true)
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        offlineCache = FakeCache()
        attendanceCache = CancelAttendanceCache(accountDataApi)
        lastServerRequest = null

        executor = CancelAttendanceRequestExecutor(
            networkMonitor = networkMonitor,
            accountDataApi = accountDataApi,
            offlineCache = offlineCache,
            serverRequest = { constraints ->
                FakeCancelAttendanceServerRequest(
                    accountId = constraints.accountId,
                    date = constraints.date,
                    accountDataApi = accountDataApi
                ).also { lastServerRequest = it }
            },
            cache = { attendanceCache }
        )
    }

    @Test
    fun `integration cancel attendance succeeds online and updates local database`() = runTest {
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
        )
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        assertTrue(offlineCache.cachedItems.isEmpty())

        val successResult = result as RequestResult.Success
        val returnedDbAttendance = successResult.data

        // Verify server request was invoked and captured
        val serverResult = lastServerRequest?.lastResult
        assertTrue(serverResult is NetworkResult.Success)
        val serverAttendance = (serverResult as NetworkResult.Success).data

        // Verify database cached record matches returned execution data and server request data
        val cachedAttendance = accountDataApi.getAttendanceByDate(1L, 1000L)
        assertNotNull(cachedAttendance)
        assertEquals(serverAttendance.id, cachedAttendance?.serverId)
        assertEquals(serverAttendance.requestedStatus, cachedAttendance?.requestedStatus)
        assertEquals(returnedDbAttendance, cachedAttendance)
    }

    @Test
    fun `integration cancel attendance queues offline when network disconnected`() = runTest {
        networkMonitor.isConnectedVal = false
        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(
            id = 10L,
            accountId = 1L,
            serverId = "att_1",
            date = 1000L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present",
            requestedStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = executor.execute(constraints)


        assertEquals(RequestResult.OfflineQueued, result)
        assertEquals(1, offlineCache.cachedItems.size)

        // Verify optimistic local update
        val updatedAttendance = accountDataApi.getAttendanceByDate(1L, 1000L)
        assertEquals(AttendanceStatus.NONE, updatedAttendance?.requestedStatus)
    }

    @Test
    fun `integration cancel attendance returns CacheFailure when account missing`() = runTest {
        val constraints = CancelAttendanceRequestConstraints(accountId = "nonexistent", date = 1000L)
        val result = executor.execute(constraints)

        assertEquals(RequestResult.CacheFailure, result)
        assertTrue(offlineCache.cachedItems.isEmpty())
    }

    @Test
    fun `integration cancel attendance returns ServerFailure on server error`() = runTest {
        val account = DBAccount(id = 1L, name = "Worker", serverId = "123", accountType = 3, isUser = true)
        fakeAccountProvider.addAccountWithDetails(account)
        val attendance = DBAttendance(
            id = 10L,
            accountId = 1L,
            serverId = "att_1",
            date = 1000L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present"
        )
        fakeAccountProvider.addAttendance(attendance)

        val errorExecutor = CancelAttendanceRequestExecutor(
            networkMonitor = networkMonitor,
            accountDataApi = accountDataApi,
            offlineCache = offlineCache,
            serverRequest = { constraints ->
                FakeCancelAttendanceServerRequest(
                    accountId = constraints.accountId,
                    date = constraints.date,
                    responseCode = ServerErrorCode.UNAUTHORIZED,
                    accountDataApi = accountDataApi
                ).also { lastServerRequest = it }
            },
            cache = { attendanceCache }
        )

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = errorExecutor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(ServerErrorCode.UNAUTHORIZED, (result as RequestResult.ServerFailure).errorCode)
        assertTrue(offlineCache.cachedItems.isEmpty())
        val serverResult = lastServerRequest?.lastResult
        assertTrue(serverResult is NetworkResult.Error)
    }
}
