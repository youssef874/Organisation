package com.example.orgcore.internal.account

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.orgdatabase.internal.provider.AccountProvider
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

open class FakeAccountProvider : AccountProvider {
    val accounts = mutableListOf<DBAccount>()
    val attendanceRecords = mutableListOf<DBAttendance>()

    private val accountsFlow = MutableStateFlow<List<DBAccount>>(emptyList())
    private val attendanceFlow = MutableStateFlow<List<DBAttendance>>(emptyList())

    private fun notifyChanges() {
        accountsFlow.value = accounts.toList()
        attendanceFlow.value = attendanceRecords.toList()
    }

    suspend fun addFakeAccount(account: DBAccount) {
        addAccountWithDetails(account)
    }

    override suspend fun addAccountWithDetails(dbAccount: DBAccount): Boolean {
        val existingIndex = accounts.indexOfFirst { it.id == dbAccount.id || (dbAccount.serverId != null && it.serverId == dbAccount.serverId) }
        val id = if (dbAccount.id == 0L) (accounts.maxOfOrNull { it.id } ?: 0L) + 1L else dbAccount.id
        val accountToAdd = dbAccount.copy(id = id)
        if (existingIndex >= 0) {
            accounts[existingIndex] = accountToAdd
        } else {
            accounts.add(accountToAdd)
        }
        notifyChanges()
        return true
    }

    override suspend fun addAccountsWitDetails(accounts: List<DBAccount>): Boolean {
        accounts.forEach { addAccountWithDetails(it) }
        return true
    }

    override suspend fun deleteAccountWithDetails(accountId: Long): Boolean {
        val removed = accounts.removeIf { it.id == accountId }
        attendanceRecords.removeIf { it.accountId == accountId }
        if (removed) notifyChanges()
        return removed
    }

    override suspend fun updateAccount(account: DBAccount): Boolean {
        val index = accounts.indexOfFirst { it.id == account.id }
        if (index >= 0) {
            accounts[index] = account
            notifyChanges()
            return true
        }
        return false
    }

    override suspend fun updateEmails(accountId: Long, emails: List<String>): Boolean {
        val index = accounts.indexOfFirst { it.id == accountId }
        if (index >= 0) {
            accounts[index] = accounts[index].copy(emails = emails)
            notifyChanges()
            return true
        }
        return false
    }

    override suspend fun updatePhoneNumbers(accountId: Long, phoneNumbers: List<String>): Boolean {
        val index = accounts.indexOfFirst { it.id == accountId }
        if (index >= 0) {
            accounts[index] = accounts[index].copy(phoneNumbers = phoneNumbers)
            notifyChanges()
            return true
        }
        return false
    }

    override suspend fun updateAttendances(accountId: Long, attendances: List<DBAttendance>): Boolean {
        attendanceRecords.removeIf { it.accountId == accountId }
        attendanceRecords.addAll(attendances.map { if (it.accountId == 0L) it.copy(accountId = accountId) else it })
        notifyChanges()
        return true
    }

    override suspend fun addAttendance(attendance: DBAttendance): Boolean {
        val id = if (attendance.id == 0L) (attendanceRecords.maxOfOrNull { it.id } ?: 0L) + 1L else attendance.id
        attendanceRecords.add(attendance.copy(id = id))
        notifyChanges()
        return true
    }

    override suspend fun addAttendances(attendances: List<DBAttendance>): Boolean {
        attendances.forEach { addAttendance(it) }
        return true
    }

    override suspend fun updateAttendanceStatus(accountId: Long, date: Long, status: String, requestedStatus: String?): Boolean {
        val index = attendanceRecords.indexOfFirst { it.accountId == accountId && it.date == date }
        if (index >= 0) {
            attendanceRecords[index] = attendanceRecords[index].copy(
                attendanceStatus = status,
                requestedStatus = requestedStatus
            )
            notifyChanges()
            return true
        }
        return false
    }

    override suspend fun getAttendancesByAccountId(accountId: Long): List<DBAttendance> {
        return attendanceRecords.filter { it.accountId == accountId }
    }

    override fun observeAttendancesByAccountId(accountId: Long): Flow<List<DBAttendance>> {
        return attendanceFlow.map { list -> list.filter { it.accountId == accountId } }
    }

    override suspend fun getAttendanceByDate(accountId: Long, date: Long): DBAttendance? {
        return attendanceRecords.find { it.accountId == accountId && it.date == date }
    }

    override suspend fun getAttendanceByDateAndAccountServerId(date: Long, accountServerId: String): DBAttendance? {
        val account = getAccountByServerId(accountServerId) ?: return null
        return getAttendanceByDate(account.id, date)
    }

    override fun observeAttendanceByDate(accountId: Long, date: Long): Flow<DBAttendance?> {
        return attendanceFlow.map { list -> list.find { it.accountId == accountId && it.date == date } }
    }

    override suspend fun getAttendancesByDateRange(accountId: Long, startDate: Long, endDate: Long): List<DBAttendance> {
        return attendanceRecords.filter { it.accountId == accountId && it.date in startDate..endDate }
    }

    override suspend fun getAttendanceCountByStatusAndDateRange(accountId: Long, attendanceStatus: String, startDate: Long, endDate: Long): Int {
        return attendanceRecords.count { it.accountId == accountId && it.attendanceStatus == attendanceStatus && it.date in startDate..endDate }
    }

    override fun observeAttendancesByDateRange(accountId: Long, startDate: Long, endDate: Long): Flow<List<DBAttendance>> {
        return attendanceFlow.map { list -> list.filter { it.accountId == accountId && it.date in startDate..endDate } }
    }

    override suspend fun getAttendancesByDateRangeChunked(accountId: Long, startDate: Long, endDate: Long, page: Int, pageSize: Int): List<DBAttendance> {
        val filtered = getAttendancesByDateRange(accountId, startDate, endDate)
        val start = page * pageSize
        if (start >= filtered.size) return emptyList()
        return filtered.drop(start).take(pageSize)
    }

    override fun observeAttendancesByDateRangeChunked(accountId: Long, startDate: Long, endDate: Long, page: Int, pageSize: Int): Flow<List<DBAttendance>> {
        return observeAttendancesByDateRange(accountId, startDate, endDate).map { list ->
            val start = page * pageSize
            if (start >= list.size) emptyList() else list.drop(start).take(pageSize)
        }
    }

    override fun getAttendancesByDateRangePaged(accountId: Long, startDate: Long, endDate: Long): PagingSource<Int, DBAttendance> {
        val items = attendanceRecords.filter { it.accountId == accountId && it.date in startDate..endDate }
        return FakePagingSource(items)
    }

    override suspend fun getAttendancesByAccountIdChunked(accountId: Long, page: Int, pageSize: Int): List<DBAttendance> {
        val filtered = getAttendancesByAccountId(accountId)
        val start = page * pageSize
        if (start >= filtered.size) return emptyList()
        return filtered.drop(start).take(pageSize)
    }

    override fun getAttendancesPaged(accountId: Long): PagingSource<Int, DBAttendance> {
        val items = attendanceRecords.filter { it.accountId == accountId }
        return FakePagingSource(items)
    }

    override suspend fun getAccountWithDetailsById(accountId: Long): DBAccount? {
        return accounts.find { it.id == accountId }
    }

    override suspend fun getAccountByServerId(serverId: String): DBAccount? {
        return accounts.find { it.serverId == serverId }
    }

    override suspend fun getUserAccount(): DBAccount? {
        return accounts.find { it.isUser }
    }

    override suspend fun getAttendanceByServerId(serverId: String): DBAttendance? {
        return attendanceRecords.find { it.serverId == serverId }
    }

    override fun observeAccountWithDetailsById(accountId: Long): Flow<DBAccount?> {
        return accountsFlow.map { list -> list.find { it.id == accountId } }
    }

    override suspend fun getAccountsByChunk(page: Int, pageSize: Int): List<DBAccount> {
        val start = page * pageSize
        if (start >= accounts.size) return emptyList()
        return accounts.drop(start).take(pageSize)
    }

    override fun getAccountsPaged(): PagingSource<Int, DBAccount> {
        return FakePagingSource(accounts)
    }
}

private class FakePagingSource<Value : Any>(
    private val items: List<Value>
) : PagingSource<Int, Value>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Value> {
        val position = params.key ?: 0
        val loadSize = params.loadSize
        val clampedPosition = position.coerceAtLeast(0)
        val sublist = items.drop(clampedPosition).take(loadSize)
        val nextKey = if (clampedPosition + loadSize < items.size) clampedPosition + loadSize else null
        val prevKey = if (position > 0) (position - loadSize).coerceAtLeast(0) else null

        return LoadResult.Page(
            data = sublist,
            prevKey = prevKey,
            nextKey = nextKey
        )
    }

    override fun getRefreshKey(state: PagingState<Int, Value>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }
}
