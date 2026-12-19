package com.example.orgcore.internal.attendance

import android.content.Context
import androidx.paging.PagingSource
import com.example.orgcore.api.attendance.event.CancelAttendanceRequestTaken
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.FakeOfflineRequestProvider
import com.example.orgcore.internal.commun.event.FakeOrgEventNotifier
import com.example.orgcore.internal.internal.datastore.DataStoreItemProvider
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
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
import java.util.Calendar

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
    private lateinit var attendanceSettings: FakeAttendanceSettings
    private lateinit var attendanceProvider: AttendanceProviderDefault

    private fun date(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
        }.timeInMillis

    private suspend fun PagingSource<Int, OrgAttendance>.loadPage(
        key: Int?
    ): PagingSource.LoadResult.Page<Int, OrgAttendance> {
        val result = load(
            PagingSource.LoadParams.Refresh(
                key = key,
                loadSize = 10,
                placeholdersEnabled = false
            )
        )
        assertTrue(result is PagingSource.LoadResult.Page)
        return result as PagingSource.LoadResult.Page<Int, OrgAttendance>
    }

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
        attendanceSettings = FakeAttendanceSettings()

        attendanceProvider = AttendanceProviderDefault(
            context = context,
            attendanceSettings = attendanceSettings,
            accountDataApi = accountDataApi,
            authenticationProvider = fakeAuthProvider,
            networkMonitor = networkMonitor,
            attendanceEventNotifier = fakeEventNotifier,
            offlineRequestDataApi = offlineRequestDataApi
        )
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

    @Test
    fun `getAttendanceRapportByRange merges weekend days from configuration`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18), // Friday
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val result = attendanceProvider.getAttendanceRapportByRange(
            accountId = accountId,
            startRange = date(2026, 12, 18),
            endRange = date(2026, 12, 20)
        )

        assertEquals(
            listOf(
                date(2026, 12, 18) to AttendanceStatus.PRESENT,
                date(2026, 12, 19) to AttendanceStatus.WEEKEND,
                date(2026, 12, 20) to AttendanceStatus.WEEKEND
            ),
            result.map { it.date to it.attendanceStatus }
        )
        assertEquals(
            listOf(
                -date(2026, 12, 19).toDayKey(),
                -date(2026, 12, 20).toDayKey()
            ),
            result.drop(1).map { it.id }
        )
        assertTrue(result.all { it.accountId == accountId })
    }

    @Test
    fun `getAttendanceRapportByRange merges static and dynamic holidays`() = runTest {
        val accountId = 10L
        attendanceSettings.staticHolidays.updateData(
            listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
        )
        attendanceSettings.dynamicHolidays.updateData(
            mapOf(
                2026 to mapOf(
                    12 to listOf(HolidayDetail(day = date(2026, 12, 24), name = "Local"))
                )
            )
        )

        val result = attendanceProvider.getAttendanceRapportByRange(
            accountId = accountId,
            startRange = date(2026, 12, 23),
            endRange = date(2026, 12, 25)
        )

        assertEquals(
            listOf(
                date(2026, 12, 24) to AttendanceStatus.HOLIDAY,
                date(2026, 12, 25) to AttendanceStatus.HOLIDAY
            ),
            result.map { it.date to it.attendanceStatus }
        )
    }

    @Test
    fun `getAttendanceRapportByRange record overrides generated weekend and holiday`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))
        attendanceSettings.staticHolidays.updateData(
            listOf(HolidayDetail(day = date(2026, 12, 19), name = "Special"))
        )
        val workedSaturday = DBAttendance(
            id = 5L,
            accountId = accountId,
            serverId = "att_saturday",
            date = date(2026, 12, 19),
            checkIn = 100L,
            checkOut = 500L,
            attendanceStatus = AttendanceStatus.PRESENT
        )
        fakeAccountProvider.addAttendance(workedSaturday)

        val result = attendanceProvider.getAttendanceRapportByRange(
            accountId = accountId,
            startRange = date(2026, 12, 19),
            endRange = date(2026, 12, 19)
        )

        assertEquals(1, result.size)
        assertEquals(5L, result[0].id)
        assertEquals(AttendanceStatus.PRESENT, result[0].attendanceStatus)
    }

    @Test
    fun `getAttendanceRapportForDay returns null when no record and no calendar day`() = runTest {
        val result = attendanceProvider.getAttendanceRapportForDay(
            accountId = 10L,
            date = date(2026, 12, 15) // Tuesday, no configuration
        )

        assertEquals(null, result)
    }

    @Test
    fun `getAttendanceRapportForDay returns generated weekend day`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))

        val result = attendanceProvider.getAttendanceRapportForDay(
            accountId = accountId,
            date = date(2026, 12, 19) // Saturday
        )

        assertNotNull(result)
        assertEquals(AttendanceStatus.WEEKEND, result?.attendanceStatus)
        assertEquals(date(2026, 12, 19), result?.date)
        assertEquals(accountId, result?.accountId)
    }

    @Test
    fun `getAttendanceRapportForDay prefers record over generated calendar day`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 8L,
                accountId = accountId,
                serverId = "att_saturday",
                date = date(2026, 12, 19),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val result = attendanceProvider.getAttendanceRapportForDay(
            accountId = accountId,
            date = date(2026, 12, 19)
        )

        assertEquals(8L, result?.id)
        assertEquals(AttendanceStatus.PRESENT, result?.attendanceStatus)
    }

    @Test
    fun `observeAttendanceRapportByRange emits merged records and weekend days`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val result = attendanceProvider.observeAttendanceRapportByRange(
            accountId = accountId,
            startRange = date(2026, 12, 18),
            endRange = date(2026, 12, 20)
        ).first()

        assertEquals(
            listOf(
                date(2026, 12, 18) to AttendanceStatus.PRESENT,
                date(2026, 12, 19) to AttendanceStatus.WEEKEND,
                date(2026, 12, 20) to AttendanceStatus.WEEKEND
            ),
            result.map { it.date to it.attendanceStatus }
        )
    }

    @Test
    fun `observeAttendanceRapportByRange emits updated report when configuration changes`() = runTest {
        val accountId = 10L
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val firstEmission = CompletableDeferred<List<OrgAttendance>>()
        val secondEmission = CompletableDeferred<List<OrgAttendance>>()
        val job = launch {
            attendanceProvider.observeAttendanceRapportByRange(
                accountId = accountId,
                startRange = date(2026, 12, 18),
                endRange = date(2026, 12, 20)
            ).collect { list ->
                if (!firstEmission.isCompleted) {
                    firstEmission.complete(list)
                } else if (!secondEmission.isCompleted) {
                    secondEmission.complete(list)
                }
            }
        }

        val initial = firstEmission.await()
        assertEquals(1, initial.size)
        assertEquals(AttendanceStatus.PRESENT, initial[0].attendanceStatus)

        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val updated = secondEmission.await()
        assertEquals(
            listOf(
                AttendanceStatus.PRESENT,
                AttendanceStatus.WEEKEND,
                AttendanceStatus.WEEKEND
            ),
            updated.map { it.attendanceStatus }
        )
        job.cancel()
    }

    @Test
    fun `observeAttendanceRapportForDay emits generated holiday when no record exists`() = runTest {
        val accountId = 10L
        attendanceSettings.staticHolidays.updateData(
            listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
        )

        val result = attendanceProvider.observeAttendanceRapportForDay(
            accountId = accountId,
            date = date(2026, 12, 25)
        ).first()

        assertNotNull(result)
        assertEquals(AttendanceStatus.HOLIDAY, result?.attendanceStatus)
        assertEquals(date(2026, 12, 25), result?.date)
    }

    @Test
    fun `observeAttendanceRapportForDay emits null when no record and no calendar day`() = runTest {
        val result = attendanceProvider.observeAttendanceRapportForDay(
            accountId = 10L,
            date = date(2026, 12, 15)
        ).first()

        assertEquals(null, result)
    }

    @Test
    fun `observeAttendanceRapportForDay prefers record over generated calendar day`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 8L,
                accountId = accountId,
                serverId = "att_saturday",
                date = date(2026, 12, 19),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val result = attendanceProvider.observeAttendanceRapportForDay(
            accountId = accountId,
            date = date(2026, 12, 19)
        ).first()

        assertEquals(8L, result?.id)
        assertEquals(AttendanceStatus.PRESENT, result?.attendanceStatus)
    }

    @Test
    fun `getAttendanceStatusCountForRange counts merged records weekend and holiday days`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        attendanceSettings.staticHolidays.updateData(
            listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val start = date(2026, 12, 18)
        val end = date(2026, 12, 28)

        assertEquals(
            1,
            attendanceProvider.getAttendanceStatusCountForRange(
                accountId, start, end, AttendanceStatus.PRESENT
            )
        )
        assertEquals(
            4,
            attendanceProvider.getAttendanceStatusCountForRange(
                accountId, start, end, AttendanceStatus.WEEKEND
            )
        )
        assertEquals(
            1,
            attendanceProvider.getAttendanceStatusCountForRange(
                accountId, start, end, AttendanceStatus.HOLIDAY
            )
        )
    }

    @Test
    fun `getAttendanceStatusCountForRange counts record on Saturday as present not weekend`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 5L,
                accountId = accountId,
                serverId = "att_saturday",
                date = date(2026, 12, 19),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val day = date(2026, 12, 19)
        assertEquals(
            1,
            attendanceProvider.getAttendanceStatusCountForRange(
                accountId, day, day, AttendanceStatus.PRESENT
            )
        )
        assertEquals(
            0,
            attendanceProvider.getAttendanceStatusCountForRange(
                accountId, day, day, AttendanceStatus.WEEKEND
            )
        )
    }

    @Test
    fun `observeAttendanceStatusCountForRange updates count when configuration changes`() = runTest {
        val accountId = 10L
        val firstEmission = CompletableDeferred<Int>()
        val secondEmission = CompletableDeferred<Int>()
        val job = launch {
            attendanceProvider.observeAttendanceStatusCountForRange(
                accountId = accountId,
                startRange = date(2026, 12, 18),
                endRange = date(2026, 12, 20),
                attendanceStatus = AttendanceStatus.WEEKEND
            ).collect { count ->
                if (!firstEmission.isCompleted) {
                    firstEmission.complete(count)
                } else if (!secondEmission.isCompleted) {
                    secondEmission.complete(count)
                }
            }
        }

        val initial = firstEmission.await()
        assertEquals(0, initial)

        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val updated = secondEmission.await()
        assertEquals(2, updated)
        job.cancel()
    }

    @Test
    fun `getAttendanceRapportByRangeChunked pages day windows clipped to the range`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        attendanceSettings.staticHolidays.updateData(
            listOf(HolidayDetail(day = date(2026, 12, 25), name = "Xmas"))
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val start = date(2026, 12, 18)
        val end = date(2026, 12, 28)

        val page0 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 0, 2)
        val page1 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 1, 2)
        val page2 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 2, 2)
        val page3 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 3, 2)
        val page4 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 4, 2)
        val page5 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 5, 2)
        val page6 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 6, 2)

        // page 0: Dec 18-19
        assertEquals(
            listOf(
                date(2026, 12, 18) to AttendanceStatus.PRESENT,
                date(2026, 12, 19) to AttendanceStatus.WEEKEND
            ),
            page0.map { it.date to it.attendanceStatus }
        )
        // page 1: Dec 20-21
        assertEquals(
            listOf(date(2026, 12, 20) to AttendanceStatus.WEEKEND),
            page1.map { it.date to it.attendanceStatus }
        )
        // page 2: Dec 22-23, working days without data -> empty window
        assertTrue(page2.isEmpty())
        // page 3: Dec 24-25
        assertEquals(
            listOf(date(2026, 12, 25) to AttendanceStatus.HOLIDAY),
            page3.map { it.date to it.attendanceStatus }
        )
        // page 4: Dec 26-27
        assertEquals(
            listOf(
                date(2026, 12, 26) to AttendanceStatus.WEEKEND,
                date(2026, 12, 27) to AttendanceStatus.WEEKEND
            ),
            page4.map { it.date to it.attendanceStatus }
        )
        // page 5: Dec 28 only (clipped), no data -> empty; page 6 is past the end
        assertTrue(page5.isEmpty())
        assertTrue(page6.isEmpty())

        val pages = listOf(page0, page1, page2, page3, page4, page5)
        pages.forEachIndexed { index, page ->
            val windowStart = date(2026, 12, 18 + index * 2)
            val windowEnd = date(2026, 12, minOf(18 + index * 2 + 1, 28))
            assertTrue(page.all { it.date in windowStart..windowEnd })
        }
        val allDates = pages.flatten().map { it.date }
        assertEquals(allDates.size, allDates.toSet().size)
    }

    @Test
    fun `getAttendanceRapportByRangeChunked keeps clipped last day when end is not midnight`() = runTest {
        val accountId = 10L
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 2L,
                accountId = accountId,
                serverId = "att_sunday",
                date = date(2026, 12, 20),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val start = date(2026, 12, 19)
        val end = date(2026, 12, 20) + 23L * 60L * 60L * 1000L

        val page0 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 0, 10)
        val page1 = attendanceProvider.getAttendanceRapportByRangeChunked(accountId, start, end, 1, 10)

        assertEquals(
            listOf(date(2026, 12, 20) to AttendanceStatus.PRESENT),
            page0.map { it.date to it.attendanceStatus }
        )
        assertTrue(page1.isEmpty())
    }

    @Test
    fun `getAttendanceRapportByRangeChunked returns empty for invalid page arguments`() = runTest {
        val start = date(2026, 12, 18)
        val end = date(2026, 12, 20)

        assertTrue(
            attendanceProvider.getAttendanceRapportByRangeChunked(10L, start, end, -1, 2).isEmpty()
        )
        assertTrue(
            attendanceProvider.getAttendanceRapportByRangeChunked(10L, start, end, 0, 0).isEmpty()
        )
    }

    @Test
    fun `observeAttendanceRapportByRangeChunked returns day window and re-emits on config change`() = runTest {
        val accountId = 10L
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val firstEmission = CompletableDeferred<List<OrgAttendance>>()
        val secondEmission = CompletableDeferred<List<OrgAttendance>>()
        val job = launch {
            attendanceProvider.observeAttendanceRapportByRangeChunked(
                accountId = accountId,
                startRange = date(2026, 12, 18),
                endRange = date(2026, 12, 20),
                page = 0,
                pageSize = 2
            ).collect { list ->
                if (!firstEmission.isCompleted) {
                    firstEmission.complete(list)
                } else if (!secondEmission.isCompleted) {
                    secondEmission.complete(list)
                }
            }
        }

        val initial = firstEmission.await()
        assertEquals(listOf(date(2026, 12, 18)), initial.map { it.date })

        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val updated = secondEmission.await()
        assertEquals(
            listOf(
                date(2026, 12, 18) to AttendanceStatus.PRESENT,
                date(2026, 12, 19) to AttendanceStatus.WEEKEND
            ),
            updated.map { it.date to it.attendanceStatus }
        )
        job.cancel()
    }

    @Test
    fun `observeAttendanceRapportByRangeChunked returns requested page`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val page1 = attendanceProvider.observeAttendanceRapportByRangeChunked(
            accountId = accountId,
            startRange = date(2026, 12, 18),
            endRange = date(2026, 12, 20),
            page = 1,
            pageSize = 2
        ).first()

        assertEquals(1, page1.size)
        assertEquals(date(2026, 12, 20), page1[0].date)
        assertEquals(AttendanceStatus.WEEKEND, page1[0].attendanceStatus)
    }

    @Test
    fun `observeAttendanceRapportByRangeChunked emits empty list for a window without data`() = runTest {
        val result = attendanceProvider.observeAttendanceRapportByRangeChunked(
            accountId = 10L,
            startRange = date(2026, 12, 18),
            endRange = date(2026, 12, 28),
            page = 2, // Dec 22-23
            pageSize = 2
        ).first()

        assertTrue(result.isEmpty())
    }

    @Test
    fun `getAttendanceRapportByRangePaged pages clipped calendar months with records overriding generated days`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )
        attendanceSettings.staticHolidays.updateData(
            listOf(
                HolidayDetail(day = date(2026, 12, 25), name = "Xmas"),
                HolidayDetail(day = date(2027, 1, 1), name = "New Year")
            )
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 1L,
                accountId = accountId,
                serverId = "att_friday",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )
        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 2L,
                accountId = accountId,
                serverId = "att_saturday",
                date = date(2026, 12, 19),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = accountId,
            startRange = date(2026, 11, 29),
            endRange = date(2027, 1, 3)
        )

        // key 0 = Nov 2026 clipped to Nov 29-30
        val november = source.loadPage(0)
        assertEquals(
            listOf(date(2026, 11, 29) to AttendanceStatus.WEEKEND),
            november.data.map { it.date to it.attendanceStatus }
        )
        assertEquals(null, november.prevKey)
        assertEquals(1, november.nextKey)

        // key 1 = Dec 2026 (full middle month)
        val december = source.loadPage(1)
        assertEquals(
            listOf(
                date(2026, 12, 5) to AttendanceStatus.WEEKEND,
                date(2026, 12, 6) to AttendanceStatus.WEEKEND,
                date(2026, 12, 12) to AttendanceStatus.WEEKEND,
                date(2026, 12, 13) to AttendanceStatus.WEEKEND,
                date(2026, 12, 18) to AttendanceStatus.PRESENT,
                date(2026, 12, 19) to AttendanceStatus.PRESENT,
                date(2026, 12, 20) to AttendanceStatus.WEEKEND,
                date(2026, 12, 25) to AttendanceStatus.HOLIDAY,
                date(2026, 12, 26) to AttendanceStatus.WEEKEND,
                date(2026, 12, 27) to AttendanceStatus.WEEKEND
            ),
            december.data.map { it.date to it.attendanceStatus }
        )
        assertEquals(1L, december.data.first { it.date == date(2026, 12, 18) }.id)
        assertEquals(0, december.prevKey)
        assertEquals(2, december.nextKey)

        // key 2 = Jan 2027 clipped to Jan 1-3
        val january = source.loadPage(2)
        assertEquals(
            listOf(
                date(2027, 1, 1) to AttendanceStatus.HOLIDAY,
                date(2027, 1, 2) to AttendanceStatus.WEEKEND,
                date(2027, 1, 3) to AttendanceStatus.WEEKEND
            ),
            january.data.map { it.date to it.attendanceStatus }
        )
        assertEquals(1, january.prevKey)
        assertEquals(null, january.nextKey)

        // past last month, negative key, and default key (null -> 0)
        assertTrue(source.loadPage(3).data.isEmpty())
        assertTrue(source.loadPage(-1).data.isEmpty())
        assertEquals(november.data, source.loadPage(null).data)
        source.invalidate()
    }

    @Test
    fun `getAttendanceRapportByRangePaged month with only weekends returns generated days`() = runTest {
        val accountId = 10L
        attendanceSettings.weekendDays.updateData(
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = accountId,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )
        val page = source.loadPage(0)

        assertEquals(
            listOf(
                date(2026, 12, 5),
                date(2026, 12, 6),
                date(2026, 12, 12),
                date(2026, 12, 13),
                date(2026, 12, 19),
                date(2026, 12, 20),
                date(2026, 12, 26),
                date(2026, 12, 27)
            ),
            page.data.map { it.date }
        )
        assertTrue(page.data.all { it.attendanceStatus == AttendanceStatus.WEEKEND })
        assertEquals(null, page.prevKey)
        assertEquals(null, page.nextKey)
        source.invalidate()
    }

    @Test
    fun `getAttendanceRapportByRangePaged invalidates when configuration changes`() = runTest {
        val accountId = 10L
        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = accountId,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )
        val invalidated = CompletableDeferred<Unit>()
        source.registerInvalidatedCallback { invalidated.complete(Unit) }

        assertTrue(source.loadPage(0).data.isEmpty())

        attendanceSettings.weekendDays.updateData(setOf(WeekendDay.SATURDAY))

        invalidated.await()

        val reloadedSource = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = accountId,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )
        val page = reloadedSource.loadPage(0)
        assertEquals(
            listOf(
                date(2026, 12, 5),
                date(2026, 12, 12),
                date(2026, 12, 19),
                date(2026, 12, 26)
            ),
            page.data.map { it.date }
        )
        assertTrue(page.data.all { it.attendanceStatus == AttendanceStatus.WEEKEND })
        reloadedSource.invalidate()
    }

    @Test
    fun `getAttendanceRapportByRangePaged invalidates when attendance rows change`() = runTest {
        val accountId = 10L
        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = accountId,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )
        val invalidated = CompletableDeferred<Unit>()
        source.registerInvalidatedCallback { invalidated.complete(Unit) }

        assertTrue(source.loadPage(0).data.isEmpty())

        fakeAccountProvider.addAttendance(
            DBAttendance(
                id = 7L,
                accountId = accountId,
                serverId = "att_december",
                date = date(2026, 12, 18),
                checkIn = 100L,
                checkOut = 500L,
                attendanceStatus = AttendanceStatus.PRESENT
            )
        )

        invalidated.await()
    }

    @Test
    fun `getAttendanceRapportByRangePaged returns empty page for reversed range`() = runTest {
        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = 10L,
            startRange = date(2026, 12, 20),
            endRange = date(2026, 12, 19)
        )

        val page = source.loadPage(0)

        assertTrue(page.data.isEmpty())
        assertEquals(null, page.prevKey)
        assertEquals(null, page.nextKey)
        source.invalidate()
    }

    @Test
    fun `getAttendanceRapportByRangePaged invalidates without crash when configuration flow throws`() = runTest {
        val failingWeekendDays = object : DataStoreItemProvider<Set<Int>> {
            override suspend fun updateData(data: Set<Int>) = Unit
            override fun listenToDataChanges(defaultData: Set<Int>): Flow<Set<Int>> = flow {
                throw IllegalStateException("configuration failure")
            }
            override suspend fun getData(defaultData: Set<Int>): Set<Int> = defaultData
            override suspend fun remove(): Set<Int>? = null
        }
        val failingSettings = FakeAttendanceSettings(weekendDays = failingWeekendDays)
        val failingProvider = AttendanceProviderDefault(
            context = context,
            attendanceSettings = failingSettings,
            accountDataApi = accountDataApi,
            authenticationProvider = fakeAuthProvider,
            networkMonitor = networkMonitor,
            attendanceEventNotifier = fakeEventNotifier,
            offlineRequestDataApi = offlineRequestDataApi
        )

        val source = failingProvider.getAttendanceRapportByRangePaged(
            accountId = 10L,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )
        val invalidated = CompletableDeferred<Unit>()
        source.registerInvalidatedCallback { invalidated.complete(Unit) }

        val page = source.loadPage(0)

        assertTrue(page.data.isEmpty())
        invalidated.await()
    }

    @Test
    fun `getAttendanceRapportByRangePaged stops reload loop with error after max collector failures`() = runTest {
        val failingWeekendDays = object : DataStoreItemProvider<Set<Int>> {
            override suspend fun updateData(data: Set<Int>) = Unit
            override fun listenToDataChanges(defaultData: Set<Int>): Flow<Set<Int>> = flow {
                throw IllegalStateException("configuration failure")
            }
            override suspend fun getData(defaultData: Set<Int>): Set<Int> = defaultData
            override suspend fun remove(): Set<Int>? = null
        }
        val failingSettings = FakeAttendanceSettings(weekendDays = failingWeekendDays)
        val failingProvider = AttendanceProviderDefault(
            context = context,
            attendanceSettings = failingSettings,
            accountDataApi = accountDataApi,
            authenticationProvider = fakeAuthProvider,
            networkMonitor = networkMonitor,
            attendanceEventNotifier = fakeEventNotifier,
            offlineRequestDataApi = offlineRequestDataApi
        )

        var errorResult: PagingSource.LoadResult<Int, OrgAttendance>? = null
        var attempts = 0
        while (attempts < 10 && errorResult == null) {
            val source = failingProvider.getAttendanceRapportByRangePaged(
                accountId = 10L,
                startRange = date(2026, 12, 1),
                endRange = date(2026, 12, 31)
            )
            val invalidated = CompletableDeferred<Unit>()
            source.registerInvalidatedCallback { invalidated.complete(Unit) }
            val result = source.load(
                PagingSource.LoadParams.Refresh(
                    key = 0,
                    loadSize = 10,
                    placeholdersEnabled = false
                )
            )
            attempts++
            if (result is PagingSource.LoadResult.Error) {
                errorResult = result
                break
            }
            assertTrue(result is PagingSource.LoadResult.Page)
            invalidated.await()
        }

        assertTrue(errorResult is PagingSource.LoadResult.Error)
        assertEquals(CollectorFailureBudget.MAX_COLLECTOR_FAILURES + 2, attempts)
    }

    @Test
    fun `getAttendanceRapportByRangePaged load returns invalid after invalidation`() = runTest {
        val source = attendanceProvider.getAttendanceRapportByRangePaged(
            accountId = 10L,
            startRange = date(2026, 12, 1),
            endRange = date(2026, 12, 31)
        )

        source.invalidate()

        val result = source.load(
            PagingSource.LoadParams.Refresh(
                key = 0,
                loadSize = 10,
                placeholdersEnabled = false
            )
        )
        assertTrue(result is PagingSource.LoadResult.Invalid)
    }
}
