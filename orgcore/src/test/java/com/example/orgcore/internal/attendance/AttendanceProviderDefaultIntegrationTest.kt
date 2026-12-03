package com.example.orgcore.internal.attendance

import android.content.Context
import com.example.orgcore.api.attendance.event.CancelAttendanceRequestTaken
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.FakeOfflineRequestProvider
import com.example.orgcore.internal.commun.event.FakeOrgEventNotifier
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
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
class AttendanceProviderDefaultIntegrationTest {

    private lateinit var context: Context
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var fakeOfflineRequestProvider: FakeOfflineRequestProvider
    private lateinit var offlineRequestDataApi: OfflineRequestDataApi
    private lateinit var fakeAuthProvider: FakeAuthenticationProvider
    private lateinit var fakeEventNotifier: FakeOrgEventNotifier
    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var attendanceProvider: AttendanceProviderDefault

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        fakeOfflineRequestProvider = FakeOfflineRequestProvider()
        offlineRequestDataApi = OfflineRequestDataApi(context, fakeOfflineRequestProvider)
        fakeAuthProvider = FakeAuthenticationProvider()
        fakeEventNotifier = FakeOrgEventNotifier()
        networkMonitor = FakeNetworkMonitor(true)

        attendanceProvider = AttendanceProviderDefault(
            context = context,
            accountDataApi = accountDataApi,
            authenticationProvider = fakeAuthProvider,
            networkMonitor = networkMonitor,
            attendanceEventNotifier = fakeEventNotifier,
            offlineRequestDataApi = offlineRequestDataApi
        )
    }

    @Test
    fun `integration getAttendanceRapportByAccountId retrieves records from database`() = runTest {
        val accountId = 15L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_100",
            date = 1000L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present"
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.getAttendanceRapportByAccountId(accountId)
        assertEquals(1, result.size)
        assertEquals(1L, result[0].id)
    }

    @Test
    fun `integration getUserAttendanceRapport resolves user and returns attendance list`() = runTest {
        val serverId = "server_worker_1"
        val localAccountId = 42L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Worker One",
            isUser = true,
            accountType = 3,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)

        val dbAttendance = DBAttendance(
            id = 5L,
            accountId = localAccountId,
            serverId = "att_worker_1",
            date = 2000L,
            checkIn = 200L,
            checkOut = 600L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.getUserAttendanceRapport()
        assertEquals(1, result.size)
        assertEquals(5L, result[0].id)
    }

    @Test
    fun `integration cancelUserAttendanceRequest successfully executes online and triggers notification`() = runTest {
        val serverId = "server_worker_1"
        val localAccountId = 42L
        val date = 3000L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Worker One",
            isUser = true,
            accountType = 3,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)
        networkMonitor.isConnectedVal = true

        val mockAttendance = DBAttendance(
            id = 7L,
            accountId = localAccountId,
            serverId = "att_cancel",
            date = date,
            checkIn = 100L,
            checkOut = 400L,
            attendanceStatus = AttendanceStatus.PAID_LEAVE,
            requestedStatus = AttendanceStatus.PAID_LEAVE
        )
        fakeAccountProvider.addAttendance(mockAttendance)

        val result = attendanceProvider.cancelUserAttendanceRequest(date)

        assertTrue(result)
        val event = fakeEventNotifier.lastEvent as? CancelAttendanceRequestTaken
        assertNotNull(event)
        assertEquals(localAccountId, event?.attendanceAccountId)
        assertEquals(date, event?.day)

        val updated = accountDataApi.getAttendanceByDate(localAccountId, date)
        assertEquals(AttendanceStatus.NONE, updated?.requestedStatus)
    }

    @Test
    fun `integration cancelUserAttendanceRequest queues offline when network disconnected`() = runTest {
        val serverId = "server_worker_1"
        val localAccountId = 42L
        val date = 3000L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Worker One",
            isUser = true,
            accountType = 3,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)
        networkMonitor.isConnectedVal = false

        val mockAttendance = DBAttendance(
            id = 7L,
            accountId = localAccountId,
            serverId = "att_cancel",
            date = date,
            checkIn = 100L,
            checkOut = 400L,
            attendanceStatus = AttendanceStatus.PAID_LEAVE,
            requestedStatus = AttendanceStatus.PAID_LEAVE
        )
        fakeAccountProvider.addAttendance(mockAttendance)

        val result = attendanceProvider.cancelUserAttendanceRequest(date)

        assertTrue(result)
        val event = fakeEventNotifier.lastEvent as? CancelAttendanceRequestTaken
        assertNotNull(event)
        assertEquals(localAccountId, event?.attendanceAccountId)
        assertEquals(date, event?.day)

        val queuedRequests = offlineRequestDataApi.getNextBatchToSync(10)
        assertEquals(1, queuedRequests.size)
    }
}
