package com.example.orgcore.internal.attendance

import android.content.Context
import com.example.orgcore.api.attendance.event.CancelAttendanceRequestTaken
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.FakeOfflineRequestProvider
import com.example.orgcore.internal.commun.event.FakeOrgEventNotifier
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AttendanceProviderDefaultTest {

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
    fun `getAttendanceRapportByAccountId retrieves attendance records from database`() = runTest {
        val accountId = 10L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_1",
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
    fun `observeAttendanceRapportByAccountId emits attendance records from database`() = runTest {
        val accountId = 10L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_1",
            date = 1000L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present"
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.observeAttendanceRapportByAccountId(accountId).first()
        assertEquals(1, result.size)
        assertEquals(1L, result[0].id)
    }

    @Test
    fun `getAttendanceRapportByRange retrieves records within date range`() = runTest {
        val accountId = 10L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_1",
            date = 1500L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present"
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.getAttendanceRapportByRange(accountId, 1000L, 2000L)
        assertEquals(1, result.size)
        assertEquals(1500L, result[0].date)
    }

    @Test
    fun `getAttendanceRapportForDay retrieves record for specific date`() = runTest {
        val accountId = 10L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_1",
            date = 1500L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = "present"
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.getAttendanceRapportForDay(accountId, 1500L)
        assertNotNull(result)
        assertEquals(1500L, result?.date)
    }

    @Test
    fun `getAttendanceStatusCountForRange counts records matching status and date range`() = runTest {
        val accountId = 10L
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = accountId,
            serverId = "att_1",
            date = 1500L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val count = attendanceProvider.getAttendanceStatusCountForRange(accountId, 1000L, 2000L, AttendanceStatus.PRESENT)
        assertEquals(1, count)
    }

    @Test
    fun `getUserAttendanceRapport resolves serverId and accountId from providers and delegates`() = runTest {
        val serverId = "server_user_1"
        val localAccountId = 99L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Test User",
            isUser = true,
            accountType = 2,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)
        val dbAttendance = DBAttendance(
            id = 1L,
            accountId = localAccountId,
            serverId = "att_1",
            date = 1500L,
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(dbAttendance)

        val result = attendanceProvider.getUserAttendanceRapport()

        assertEquals(1, result.size)
        assertEquals(1L, result[0].id)
    }

    @Test
    fun `getUserAttendanceRapport returns empty list when no user is authenticated`() = runTest {
        val result = attendanceProvider.getUserAttendanceRapport()

        assertEquals(emptyList<OrgAttendance>(), result)
    }

    @Test
    fun `cancelUserAttendanceRequest returns false when no user is authenticated`() = runTest {
        val result = attendanceProvider.cancelUserAttendanceRequest(1500L)
        assertFalse(result)
    }

    @Test
    fun `cancelUserAttendanceRequest succeeds when user is authenticated and network connected`() = runTest {
        val serverId = "server_user_1"
        val localAccountId = 99L
        val date = 1500L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Test User",
            isUser = true,
            accountType = 2,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)
        networkMonitor.isConnectedVal = true

        val mockAttendance = DBAttendance(
            id = 1L,
            accountId = localAccountId,
            serverId = "att_1",
            date = date,
            checkIn = 0L,
            checkOut = 0L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(mockAttendance)

        val result = attendanceProvider.cancelUserAttendanceRequest(date)

        assertTrue(result)
        val event = fakeEventNotifier.lastEvent as? CancelAttendanceRequestTaken
        assertEquals(localAccountId, event?.attendanceAccountId)
        assertEquals(date, event?.day)
    }

    @Test
    fun `cancelUserAttendanceRequest succeeds and queues offline when network is disconnected`() = runTest {
        val serverId = "server_user_1"
        val localAccountId = 99L
        val date = 1500L
        val mockAccount = DBAccount(
            id = localAccountId,
            name = "Test User",
            isUser = true,
            accountType = 2,
            serverId = serverId
        )

        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        fakeAccountProvider.addAccountWithDetails(mockAccount)
        networkMonitor.isConnectedVal = false

        val mockAttendance = DBAttendance(
            id = 1L,
            accountId = localAccountId,
            serverId = "att_1",
            date = date,
            checkIn = 0L,
            checkOut = 0L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(mockAttendance)

        val result = attendanceProvider.cancelUserAttendanceRequest(date)

        assertTrue(result)
        val event = fakeEventNotifier.lastEvent as? CancelAttendanceRequestTaken
        assertEquals(localAccountId, event?.attendanceAccountId)
        assertEquals(date, event?.day)
    }

    @Test
    fun `cancelUserAttendanceRequest returns false when account missing`() = runTest {
        val serverId = "server_user_1"
        fakeAuthProvider.authenticatedUserServerIdDataStoreItemProvider.updateData(serverId)
        networkMonitor.isConnectedVal = true

        val result = attendanceProvider.cancelUserAttendanceRequest(1500L)

        assertFalse(result)
    }
}
