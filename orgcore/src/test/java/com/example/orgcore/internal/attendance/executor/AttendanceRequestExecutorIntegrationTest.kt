package com.example.orgcore.internal.attendance.executor

import android.content.Context
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.attendance.cache.CancelAttendanceCache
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
class AttendanceRequestExecutorIntegrationTest {

    private lateinit var context: Context
    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var offlineCache: FakeCache<DBOfflineRequest>
    private lateinit var attendanceCache: CancelAttendanceCache
    private lateinit var cancelExecutor: CancelAttendanceRequestExecutor
    private lateinit var attendanceRequestExecutor: AttendanceRequestExecutor

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        networkMonitor = FakeNetworkMonitor(true)
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        offlineCache = FakeCache()
        attendanceCache = CancelAttendanceCache(accountDataApi)

        cancelExecutor = CancelAttendanceRequestExecutor(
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
            cancelAttendanceRequestExecutor = { cancelExecutor }
        )
    }

    @Test
    fun `AttendanceRequestExecutor integrates with CancelAttendanceRequestExecutor to successfully execute cancellation online`() = runTest {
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
        val result = attendanceRequestExecutor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        assertTrue(offlineCache.cachedItems.isEmpty())
        val updatedAttendance = accountDataApi.getAttendanceByDate(1L, 1000L)
        assertTrue(((result as RequestResult.Success).data as DBAttendance).date == updatedAttendance?.date)
        assertEquals(AttendanceStatus.NONE, updatedAttendance?.requestedStatus)
    }

    @Test
    fun `AttendanceRequestExecutor integrates with CancelAttendanceRequestExecutor to queue offline when network disconnected`() = runTest {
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
            attendanceStatus = AttendanceStatus.PRESENT,
            requestedStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(attendance)

        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = attendanceRequestExecutor.execute(constraints)

        assertEquals(RequestResult.OfflineQueued, result)
        assertEquals(1, offlineCache.cachedItems.size)
        val updatedAttendance = accountDataApi.getAttendanceByDate(1L, 1000L)
        assertEquals(AttendanceStatus.NONE, updatedAttendance?.requestedStatus)
    }
}
