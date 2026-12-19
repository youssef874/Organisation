package com.example.orgcore.internal.attendance

import android.content.Context
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.orgcore.api.attendance.event.AttendanceRequestFailReason
import com.example.orgcore.api.attendance.event.CancelAttendanceDenied
import com.example.orgcore.api.attendance.event.CancelAttendanceRequestTaken
import com.example.orgcore.api.attendance.model.AttendanceStatus
import com.example.orgcore.api.attendance.model.OrgAttendance
import com.example.orgcore.api.model.OrgEvent
import com.example.orgcore.internal.ServicesProvider
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.attendance.mapper.toAttendanceFailReason
import com.example.orgcore.internal.attendance.mapper.toOrgAttendance
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestOperation
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.RequestExecutorProvider
import com.example.orgcore.internal.commun.event.OrgEventListener
import com.example.orgcore.internal.commun.event.OrgEventNotifier
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.network.NetworkMonitor
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
internal class AttendanceProviderDefault(
    private val context: Context,
    private val attendanceSettings: AttendanceSettings,
    private val accountDataApi: AccountDataApi = AccountDataApi(context),
    private val authenticationProvider: AuthenticationProvider = ServicesProvider.getAuthenticationProvider(
        context
    ),
    private val networkMonitor: NetworkMonitor = ServicesProvider.getNetworkMonitor(),
    private val attendanceEventNotifier: OrgEventNotifier = ServicesProvider.getAttendanceEventsDispatcher(),
    private val orgEventListener: OrgEventListener = ServicesProvider.getAttendanceEventsListener(),
    private val offlineRequestDataApi: OfflineRequestDataApi = OfflineRequestDataApi((context))
) : AttendanceProvider {

    companion object {
        private const val TAG = "ATTENDANCE"
        private const val CLASS_NAME = "AttendanceProviderDefault"
    }

    private val collectorFailureBudget = CollectorFailureBudget()

    override suspend fun getAttendanceRapportByRange(
        accountId: Long,
        startRange: Long,
        endRange: Long
    ): List<OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getAttendanceRapportByRange|accountId: $accountId, startRange: $startRange, endRange: $endRange"
        )
        return getMergedRange(accountId, startRange, endRange)
    }

    override suspend fun getAttendanceRapportByRangeChunked(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        page: Int,
        pageSize: Int
    ): List<OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getAttendanceRapportByRangeChunked|accountId: $accountId, page: $page, pageSize: $pageSize"
        )
        val window = computePageWindow(startRange, endRange, page, pageSize)
            ?: return emptyList()
        return getMergedRange(
            accountId = accountId,
            startRange = window.startMillis,
            endRange = window.endMillis
        )
    }

    override fun observeAttendanceRapportByRangeChunked(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        page: Int,
        pageSize: Int
    ): Flow<List<OrgAttendance>> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeAttendanceRapportByRangeChunked|accountId: $accountId, page: $page, pageSize: $pageSize"
        )
        val window = computePageWindow(startRange, endRange, page, pageSize)
            ?: return flowOf(emptyList())
        return observeMergedRange(
            accountId = accountId,
            startRange = window.startMillis,
            endRange = window.endMillis
        ) { it }
    }

    override fun getAttendanceRapportByRangePaged(
        accountId: Long,
        startRange: Long,
        endRange: Long
    ): PagingSource<Int, OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getAttendanceRapportByRangePaged|accountId: $accountId"
        )
        return MonthAttendancePagingSource(accountId, startRange, endRange)
    }

    override fun observeAttendanceRapportByRange(
        accountId: Long,
        startRange: Long,
        endRange: Long
    ): Flow<List<OrgAttendance>> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeAttendanceRapportByRange|accountId: $accountId"
        )
        return observeMergedRange(accountId, startRange, endRange) { it }
    }

    override suspend fun getAttendanceRapportForDay(
        accountId: Long,
        date: Long
    ): OrgAttendance? {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getAttendanceRapportForDay|accountId: $accountId, date: $date"
        )
        val record = accountDataApi.getAttendanceByDate(accountId, date)?.toOrgAttendance()
        if (record != null) return record
        val configuration = loadCalendarConfiguration()
        return generateCalendarDays(
            startRange = date,
            endRange = date,
            configuration = configuration,
            accountId = accountId
        ).firstOrNull()
    }

    override fun observeAttendanceRapportForDay(
        accountId: Long,
        date: Long
    ): Flow<OrgAttendance?> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeAttendanceRapportForDay|accountId: $accountId, date: $date"
        )
        return combine(
            accountDataApi.observeAttendanceByDate(accountId, date)
                .map { it?.toOrgAttendance() },
            observeCalendarConfiguration()
        ) { record, configuration ->
            record
                ?: generateCalendarDays(
                    startRange = date,
                    endRange = date,
                    configuration = configuration,
                    accountId = accountId
                ).firstOrNull()
        }
    }

    override suspend fun getAttendanceStatusCountForRange(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        attendanceStatus: @AttendanceStatus String
    ): Int {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getAttendanceStatusCountForRange|accountId: $accountId, status: $attendanceStatus"
        )
        return getMergedRange(accountId, startRange, endRange)
            .count { it.attendanceStatus == attendanceStatus }
    }

    override fun observeAttendanceStatusCountForRange(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        attendanceStatus: @AttendanceStatus String
    ): Flow<Int> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeAttendanceStatusCountForRange|accountId: $accountId, status: $attendanceStatus"
        )
        return observeMergedRange(accountId, startRange, endRange) { merged ->
            merged.count { it.attendanceStatus == attendanceStatus }
        }
    }

    private suspend fun getMergedRange(
        accountId: Long,
        startRange: Long,
        endRange: Long
    ): List<OrgAttendance> {
        val records = accountDataApi.getAttendancesByDateRange(accountId, startRange, endRange)
            .map { it.toOrgAttendance() }
        val configuration = loadCalendarConfiguration()
        return withContext(Dispatchers.Default) {
            mergeRange(accountId, startRange, endRange, configuration, records)
        }
    }

    private fun <T> observeMergedRange(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        transform: (List<OrgAttendance>) -> T
    ): Flow<T> = combine(
        accountDataApi.observeAttendancesByDateRange(accountId, startRange, endRange)
            .map { list -> list.map { it.toOrgAttendance() } },
        observeCalendarConfiguration()
    ) { records, configuration ->
        records to configuration
    }.mapLatest { (records, configuration) ->
        withContext(Dispatchers.Default) {
            transform(mergeRange(accountId, startRange, endRange, configuration, records))
        }
    }

    /**
     * Window of `pageSize` days for chunked paging, converted to inclusive millis bounds.
     *
     * The window is clipped to the requested range: it never starts before the
     * start day nor ends after the end day. Only this window is queried/generated,
     * so chunked calls never load the whole range.
     */
    private data class PageWindow(
        val startMillis: Long,
        val endMillis: Long
    )

    private fun computePageWindow(
        startRange: Long,
        endRange: Long,
        page: Int,
        pageSize: Int
    ): PageWindow? {
        if (page < 0 || pageSize <= 0) return null
        val startDayKey = startRange.toDayKey()
        val endDayKey = endRange.toDayKey()
        if (endDayKey < startDayKey) return null
        val windowStartDayKey = startDayKey + page.toLong() * pageSize
        if (windowStartDayKey > endDayKey) return null
        val windowEndDayKey = minOf(windowStartDayKey + pageSize - 1L, endDayKey)
        return PageWindow(
            startMillis = dayKeyToLocalDayStartMillis(windowStartDayKey),
            // Exclusive start of the next day minus 1: DST-safe and keeps any
            // non-midnight timestamp on the last day inside the window.
            endMillis = dayKeyToLocalDayStartMillis(windowEndDayKey + 1) - 1
        )
    }

    private fun mergeRange(
        accountId: Long,
        startRange: Long,
        endRange: Long,
        configuration: AttendanceConfiguration,
        records: List<OrgAttendance>
    ): List<OrgAttendance> {
        val calendarDays = generateCalendarDays(
            startRange = startRange,
            endRange = endRange,
            configuration = configuration,
            accountId = accountId
        )
        return mergeAttendanceDays(records, calendarDays)
    }

    private fun observeCalendarConfiguration(): Flow<AttendanceConfiguration> =
        combine(
            attendanceSettings.weekendDays.listenToDataChanges(emptySet()),
            attendanceSettings.staticHolidays.listenToDataChanges(emptyList()),
            attendanceSettings.dynamicHolidays.listenToDataChanges(emptyMap())
        ) { weekendDays, staticHolidays, dynamicHolidays ->
            AttendanceConfiguration(
                weekendDays = weekendDays,
                staticHolidays = staticHolidays,
                dynamicHolidays = dynamicHolidays
            )
        }

    private suspend fun loadCalendarConfiguration(): AttendanceConfiguration =
        AttendanceConfiguration(
            weekendDays = attendanceSettings.weekendDays.getData(emptySet()),
            staticHolidays = attendanceSettings.staticHolidays.getData(emptyList()),
            dynamicHolidays = attendanceSettings.dynamicHolidays.getData(emptyMap())
        )

    private suspend fun getAuthenticatedUserAccountId(): Long? {
        val serverId =
            authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData("")
        if (serverId.isBlank()) {
            LoggerHelper.logger.w(
                TAG,
                "$CLASS_NAME|getAuthenticatedUserAccountId|no authenticated user server id found"
            )
            return null
        }
        val account = accountDataApi.getAccountByServerId(serverId)
        if (account == null) {
            LoggerHelper.logger.w(
                TAG,
                "$CLASS_NAME|getAuthenticatedUserAccountId|no account found for server id: $serverId"
            )
            return null
        }
        return account.id
    }

    private fun <T> flowWithUserAccountId(
        defaultIfNoUser: T,
        block: (Long) -> Flow<T>
    ): Flow<T> = flow {
        val accountId = getAuthenticatedUserAccountId()
        if (accountId == null) {
            emit(defaultIfNoUser)
        } else {
            emitAll(block(accountId))
        }
    }

    override suspend fun getUserAttendanceRapportByRange(
        startRange: Long,
        endRange: Long
    ): List<OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getUserAttendanceRapportByRange|startRange: $startRange, endRange: $endRange"
        )
        val accountId = getAuthenticatedUserAccountId() ?: return emptyList()
        return getAttendanceRapportByRange(accountId, startRange, endRange)
    }

    override suspend fun getUserAttendanceRapportByRangeChunked(
        startRange: Long,
        endRange: Long,
        page: Int,
        pageSize: Int
    ): List<OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getUserAttendanceRapportByRangeChunked|page: $page, pageSize: $pageSize"
        )
        val accountId = getAuthenticatedUserAccountId() ?: return emptyList()
        return getAttendanceRapportByRangeChunked(accountId, startRange, endRange, page, pageSize)
    }

    override fun observeUserAttendanceRapportByRangeChunked(
        startRange: Long,
        endRange: Long,
        page: Int,
        pageSize: Int
    ): Flow<List<OrgAttendance>> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeUserAttendanceRapportByRangeChunked|page: $page, pageSize: $pageSize"
        )
        return flowWithUserAccountId(emptyList()) { accountId ->
            observeAttendanceRapportByRangeChunked(accountId, startRange, endRange, page, pageSize)
        }
    }

    override fun getUserAttendanceRapportByRangePaged(
        startRange: Long,
        endRange: Long
    ): PagingSource<Int, OrgAttendance> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getUserAttendanceRapportByRangePaged|startRange: $startRange, endRange: $endRange"
        )
        return UserAttendancePagingSource(
            getAccountId = { getAuthenticatedUserAccountId() },
            createDelegate = { accountId ->
                getAttendanceRapportByRangePaged(accountId, startRange, endRange)
            }
        )
    }

    override fun observeUserAttendanceRapportByRange(
        startRange: Long,
        endRange: Long
    ): Flow<List<OrgAttendance>> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeUserAttendanceRapportByRange|startRange: $startRange, endRange: $endRange"
        )
        return flowWithUserAccountId(emptyList()) { accountId ->
            observeAttendanceRapportByRange(accountId, startRange, endRange)
        }
    }

    override suspend fun getUserAttendanceRapportForDay(
        date: Long
    ): OrgAttendance? {
        LoggerHelper.logger.i(TAG, "$CLASS_NAME|getUserAttendanceRapportForDay|date: $date")
        val accountId = getAuthenticatedUserAccountId() ?: return null
        return getAttendanceRapportForDay(accountId, date)
    }

    override fun observeUserAttendanceRapportForDay(
        date: Long
    ): Flow<OrgAttendance?> {
        LoggerHelper.logger.i(TAG, "$CLASS_NAME|observeUserAttendanceRapportForDay|date: $date")
        return flow {
            val accountId = getAuthenticatedUserAccountId()
            if (accountId != null) {
                emitAll(observeAttendanceRapportForDay(accountId, date))
            } else {
                emit(null)
            }
        }
    }

    override suspend fun getUserAttendanceStatusCountForRange(
        startRange: Long,
        endRange: Long,
        attendanceStatus: @AttendanceStatus String
    ): Int {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|getUserAttendanceStatusCountForRange|status: $attendanceStatus"
        )
        val accountId = getAuthenticatedUserAccountId() ?: return 0
        return getAttendanceStatusCountForRange(accountId, startRange, endRange, attendanceStatus)
    }

    override fun observeUserAttendanceStatusCountForRange(
        startRange: Long,
        endRange: Long,
        attendanceStatus: @AttendanceStatus String
    ): Flow<Int> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|observeUserAttendanceStatusCountForRange|status: $attendanceStatus"
        )
        return flowWithUserAccountId(0) { accountId ->
            observeAttendanceStatusCountForRange(accountId, startRange, endRange, attendanceStatus)
        }
    }


    override suspend fun cancelUserAttendanceRequest(
        date: Long
    ): Boolean {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|cancelUserAttendanceRequest|date: $date"
        )
        val serverId = authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData("")
        if (serverId.isBlank()) return false


        val constraint = CancelAttendanceRequestOperation(
            accountId = serverId,
            date = date
        )

        val appRequestExecutor = RequestExecutorProvider.getAppRequestExecutor(
            networkMonitor = networkMonitor,
            authenticationProvider = authenticationProvider,
            offlineRequestDataApi = offlineRequestDataApi,
            accountDataApi = accountDataApi
        )

        val userAccountId = getAuthenticatedUserAccountId() ?: return false
        return when (val result = appRequestExecutor.execute(constraint)) {
            is RequestResult.Success -> {
                attendanceEventNotifier.notify(
                    CancelAttendanceRequestTaken(
                        attendanceAccountId = userAccountId,
                        day = date
                    )
                )
                true
            }

            is RequestResult.OfflineQueued -> {
                attendanceEventNotifier.notify(
                    CancelAttendanceRequestTaken(
                        attendanceAccountId = userAccountId,
                        day = date
                    )
                )
                true
            }

            is RequestResult.ServerFailure -> {
                attendanceEventNotifier.notify(
                    CancelAttendanceDenied(
                        attendanceAccountId = userAccountId,
                        day = date,
                        failReason = result.errorCode.toAttendanceFailReason()
                    )
                )
                false
            }

            is RequestResult.ConnectionLost -> {
                attendanceEventNotifier.notify(
                    CancelAttendanceDenied(
                        attendanceAccountId = userAccountId,
                        day = date,
                        failReason = AttendanceRequestFailReason.NO_CONNECTION
                    )
                )
                false
            }

            is RequestResult.CacheFailure -> {
                attendanceEventNotifier.notify(
                    CancelAttendanceDenied(
                        attendanceAccountId = userAccountId,
                        day = date,
                        failReason = AttendanceRequestFailReason.DATABASE_ERROR
                    )
                )
                false
            }
        }
    }

    override fun observeAttendanceEvents(eventType: String): Flow<OrgEvent> {
        return orgEventListener.observe(eventType)
    }

    /**
     * Pages the merged attendance report by calendar month.
     *
     * Page key = month index relative to the month of `startRange` (`0` = start month).
     * Each page covers one clipped month window: the DB query and calendar generation
     * for a page never leave that month nor the requested range.
     */
    private inner class MonthAttendancePagingSource(
        private val accountId: Long,
        startRange: Long,
        endRange: Long
    ) : PagingSource<Int, OrgAttendance>() {

        private val startDayKey = startRange.toDayKey()
        private val endDayKey = endRange.toDayKey()
        private val hasValidRange = endDayKey >= startDayKey
        private val firstMonthAbsolute =
            if (hasValidRange) dayKeyToAbsoluteMonth(startDayKey) else 0
        private val lastMonthAbsolute =
            if (hasValidRange) dayKeyToAbsoluteMonth(endDayKey) else -1
        private val monthCount =
            if (hasValidRange) lastMonthAbsolute - firstMonthAbsolute + 1 else 0
        private val rangeStartMillis =
            if (hasValidRange) dayKeyToLocalDayStartMillis(startDayKey) else 0L
        private val rangeEndMillis =
            if (hasValidRange) dayKeyToLocalDayStartMillis(endDayKey + 1) - 1 else 0L

        private val invalidationScope = CoroutineScope(
            SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, throwable ->
                LoggerHelper.logger.e(
                    throwable,
                    TAG,
                    "$CLASS_NAME|MonthAttendancePagingSource|invalidation observer failed"
                )
            }
        )
        private var observersStarted = false

        init {
            registerInvalidatedCallback { invalidationScope.cancel() }
        }

        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, OrgAttendance> {
            if (invalid) return LoadResult.Invalid()
            collectorFailureBudget.consumePendingError()?.let { throwable ->
                return LoadResult.Error(throwable)
            }
            if (!hasValidRange) return LoadResult.Page(emptyList(), null, null)
            val monthKey = params.key ?: 0
            if (monthKey !in 0 until monthCount) {
                return LoadResult.Page(emptyList(), null, null)
            }

            val monthDayKeys = monthDayKeyRange(firstMonthAbsolute + monthKey)
            val windowStartDayKey = maxOf(monthDayKeys.first, startDayKey)
            val windowEndDayKey = minOf(monthDayKeys.last, endDayKey)
            val windowStartMillis = dayKeyToLocalDayStartMillis(windowStartDayKey)
            val windowEndMillis = dayKeyToLocalDayStartMillis(windowEndDayKey + 1) - 1

            val records = accountDataApi
                .getAttendancesByDateRange(accountId, windowStartMillis, windowEndMillis)
                .map { it.toOrgAttendance() }
            val configuration = loadCalendarConfiguration()
            startObservingChanges(configuration)
            val data = mergeRange(accountId, windowStartMillis, windowEndMillis, configuration, records)

            return LoadResult.Page(
                data = data,
                prevKey = if (monthKey > 0) monthKey - 1 else null,
                nextKey = if (monthKey < monthCount - 1) monthKey + 1 else null
            )
        }

        override fun getRefreshKey(state: PagingState<Int, OrgAttendance>): Int? {
            val anchorPosition = state.anchorPosition ?: return null
            val anchorPage = state.closestPageToPosition(anchorPosition) ?: return null
            return anchorPage.prevKey?.plus(1) ?: anchorPage.nextKey?.minus(1) ?: 0
        }

        /**
         * Invalidates this source when attendance configuration or DB rows in the
         * range change, so Paging reloads pages with the new data.
         */
        private fun startObservingChanges(configuration: AttendanceConfiguration) {
            if (observersStarted) return
            observersStarted = true

            invalidationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                observeCalendarConfiguration()
                    .distinctUntilChanged()
                    .dropWhile { it == configuration }
                    .catch { onCollectorFailure(it) }
                    .collect { onObservedChange() }
            }
            invalidationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                accountDataApi.observeAttendancesByDateRange(
                    accountId,
                    rangeStartMillis,
                    rangeEndMillis
                ).drop(1)
                    .catch { onCollectorFailure(it) }
                    .collect { onObservedChange() }
            }
        }

        private fun onCollectorFailure(throwable: Throwable) {
            LoggerHelper.logger.e(
                throwable,
                TAG,
                "$CLASS_NAME|MonthAttendancePagingSource|attendance observer failed"
            )
            collectorFailureBudget.recordFailure(throwable)
            invalidate()
        }

        private fun onObservedChange() {
            collectorFailureBudget.reset()
            invalidate()
        }
    }
}

private class UserAttendancePagingSource(
    private val getAccountId: suspend () -> Long?,
    private val createDelegate: (Long) -> PagingSource<Int, OrgAttendance>
) : PagingSource<Int, OrgAttendance>() {
    private var delegate: PagingSource<Int, OrgAttendance>? = null

    init {
        registerInvalidatedCallback { delegate?.invalidate() }
    }

    override fun getRefreshKey(state: PagingState<Int, OrgAttendance>): Int? {
        return delegate?.getRefreshKey(state)
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, OrgAttendance> {
        val accountId = getAccountId() ?: return LoadResult.Page(emptyList(), null, null)
        val activeDelegate = delegate ?: createDelegate(accountId).also {
            delegate = it
            it.registerInvalidatedCallback { invalidate() }
        }
        return activeDelegate.load(params)
    }

    override val jumpingSupported: Boolean get() = delegate?.jumpingSupported ?: false
    override val keyReuseSupported: Boolean get() = delegate?.keyReuseSupported ?: false
}

private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
private val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")

/**
 * Absolute month index (`year * 12 + zero-based month`) of the local day at [dayKey].
 */
private fun dayKeyToAbsoluteMonth(dayKey: Long): Int {
    val calendar = Calendar.getInstance(UTC_TIME_ZONE).apply {
        clear()
        timeInMillis = dayKey * MILLIS_PER_DAY
    }
    return calendar.get(Calendar.YEAR) * 12 + calendar.get(Calendar.MONTH)
}

/**
 * All day keys belonging to the given absolute month.
 */
private fun monthDayKeyRange(absoluteMonth: Int): LongRange {
    val startDayKey = firstDayKeyOfMonth(absoluteMonth)
    val nextStartDayKey = firstDayKeyOfMonth(absoluteMonth + 1)
    return startDayKey..<nextStartDayKey
}

private fun firstDayKeyOfMonth(absoluteMonth: Int): Long {
    val year = Math.floorDiv(absoluteMonth, 12)
    val monthZeroBased = Math.floorMod(absoluteMonth, 12)
    val utc = Calendar.getInstance(UTC_TIME_ZONE).apply {
        clear()
        set(year, monthZeroBased, 1, 0, 0, 0)
    }
    return Math.floorDiv(utc.timeInMillis, MILLIS_PER_DAY)
}
