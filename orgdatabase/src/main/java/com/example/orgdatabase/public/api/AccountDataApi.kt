package com.example.orgdatabase.public.api

import android.content.Context
import com.example.orgdatabase.internal.DataProvider
import com.example.orgdatabase.internal.provider.AccountProvider
import com.example.orgdatabase.public.model.AttendanceStatusType
import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance
import kotlinx.coroutines.flow.Flow


/**
 * Api to retrieve all cashed data related to Account
 */
class AccountDataApi(
    private val context: Context,
    private val accountProvider: AccountProvider? = null
) {

    private val provider: AccountProvider
        get() = accountProvider ?: DataProvider.getAccountProvider(context)

    /**
     * Add new account to database
     * @param dbAccount: The account to be added [DBAccount]
     * @return true if the account added successfully otherwise return false
     */
    suspend fun addAccountWithDetails(dbAccount: DBAccount): Boolean =
        provider.addAccountWithDetails(dbAccount)

    /**
     * Add List of account to database
     * @param dbAccounts: The account list to be added [DBAccount]
     * @return true if the account list added successfully otherwise return false
     */
    suspend fun addAccountsWithDetails(dbAccounts: List<DBAccount>): Boolean =
        provider.addAccountsWitDetails(dbAccounts)

    /**
     * Delete account from database
     * @param accountId: The account id to be removed this will
     * include all related data emails, phone number ...
     * @return true if the remove is success otherwise return false
     */
    suspend fun deleteAccountWithDetails(accountId: Long): Boolean =
        provider.deleteAccountWithDetails(accountId)

    /**
     * update the account with the new data
     * @param account: new [DBAccount] instance contain all the changes
     * @return true if the update was successful
     */
    suspend fun updateAccount(account: DBAccount): Boolean =
        provider.updateAccount(account)

    /**
     * Update the account emails
     * @param accountId: the id of the account emails to be updated
     * @param emails: list of the account emails to be updated
     * @return true if the update was success otherwise return false
     */
    suspend fun updateEmails(accountId: Long, emails: List<String>): Boolean =
        provider.updateEmails(accountId, emails)

    /**
     * Update the account phone numbers
     * @param accountId: the id of the account phone numbers to be updated
     * @param phoneNumbers: list of the account phone numbers to be updated
     * @return true if the update was success otherwise return false
     */
    suspend fun updatePhoneNumbers(accountId: Long, phoneNumbers: List<String>): Boolean =
        provider.updatePhoneNumbers(accountId, phoneNumbers)

    /**
     * Update the account attendance records
     * @param accountId: the id of the account attendance records to be updated
     * @param attendances: list of the account attendance records to be updated
     * @return true if the update was success otherwise return false
     */
    suspend fun updateAttendances(accountId: Long, attendances: List<DBAttendance>): Boolean =
        provider.updateAttendances(accountId, attendances)

    /**
     * Adds a single attendance record.
     *
     * @param attendance The [DBAttendance] record to be added.
     * @return `true` if added successfully, `false` otherwise.
     */
    suspend fun addAttendance(attendance: DBAttendance): Boolean =
        provider.addAttendance(attendance)

    /**
     * Adds a list of attendance records in a batch.
     *
     * @param attendances The list of [DBAttendance] records to be added.
     * @return `true` if all records were added successfully, `false` otherwise.
     */
    suspend fun addAttendances(attendances: List<DBAttendance>): Boolean =
        provider.addAttendances(attendances)

    /**
     * Update the attendance status for a specific account on a given date.
     *
     * @param accountId The ID of the account.
     * @param date The timestamp/epoch date for which to update the status.
     * @param status The new attendance status, restricted to valid values defined in [AttendanceStatusType].
     * @param requestedStatus The requested attendance status if in progress (default null).
     * @return `true` if the update was successful, `false` otherwise.
     */
    suspend fun updateAttendanceStatus(accountId: Long, date: Long, @AttendanceStatusType status: String, requestedStatus: String? = null): Boolean =
        provider.updateAttendanceStatus(accountId, date, status, requestedStatus)

    /**
     * Retrieves the attendance record for a specific account on a given date.
     *
     * @param accountId The ID of the account.
     * @param date The timestamp/epoch date.
     * @return The [DBAttendance] record if found, or `null` otherwise.
     */
    suspend fun getAttendanceByDate(accountId: Long, date: Long): DBAttendance? =
        provider.getAttendanceByDate(accountId, date)

    /**
     * Retrieves the attendance record for a specific account (identified by its server ID) on a given date.
     *
     * @param date The timestamp/epoch date.
     * @param accountServerId The server ID of the account.
     * @return The [DBAttendance] record if found, or `null` otherwise.
     */
    suspend fun getAttendanceByDateAndAccountServerId(date: Long, accountServerId: String): DBAttendance? =
        provider.getAttendanceByDateAndAccountServerId(date, accountServerId)

    /**
     * Observes the attendance record for a specific account on a given date.
     *
     * @param accountId The ID of the account.
     * @param date The timestamp/epoch date.
     * @return A [Flow] emitting the [DBAttendance] record or `null` whenever changes occur.
     */
    fun observeAttendanceByDate(accountId: Long, date: Long): Flow<DBAttendance?> =
        provider.observeAttendanceByDate(accountId, date)

    /**
     * Retrieves attendance records for a specific account within a date range.
     *
     * @param accountId The ID of the account.
     * @param startDate The start timestamp/epoch date (inclusive).
     * @param endDate The end timestamp/epoch date (inclusive).
     * @return A list of [DBAttendance] records falling within the specified range.
     */
    suspend fun getAttendancesByDateRange(accountId: Long, startDate: Long, endDate: Long): List<DBAttendance> =
        provider.getAttendancesByDateRange(accountId, startDate, endDate)

    /**
     * Observes attendance records for a specific account within a date range.
     *
     * @param accountId The ID of the account.
     * @param startDate The start timestamp/epoch date (inclusive).
     * @param endDate The end timestamp/epoch date (inclusive).
     * @return A [Flow] emitting a list of [DBAttendance] records within the range whenever changes occur.
     */
    fun observeAttendancesByDateRange(accountId: Long, startDate: Long, endDate: Long): Flow<List<DBAttendance>> =
        provider.observeAttendancesByDateRange(accountId, startDate, endDate)

    /**
     * return one shot account by id
     * @param accountId: the id of the account requested
     * @return the requested account in  [DBAccount] or null if the no cashed account by the requested id
     */
    suspend fun getAccountWithDetailsById(accountId: Long): DBAccount? =
        provider.getAccountWithDetailsById(accountId)

    /**
     * return the account by id the observe any changes occurs to requested account
     * @param accountId: the id of the account requested
     * @return the requested account in [Flow] of [DBAccount] or null if the no cashed account by the requested id
     */
    fun observeAccountWithDetailsById(accountId: Long): Flow<DBAccount?> =
        provider.observeAccountWithDetailsById(accountId)

    /**
     * get all accounts by chunk
     * @param page: the page number to be requested
     * @param pageSize: the number of accounts per page
     * @return the requested page of accounts in [List] of [DBAccount]
     */
    suspend fun getAccountsByChunk(page: Int, pageSize: Int): List<DBAccount> =
        provider.getAccountsByChunk(page, pageSize)

    /**
     * Retrieves an account by its server ID.
     *
     * @param serverId The server ID of the account.
     * @return The [DBAccount] if found, or `null` otherwise.
     */
    suspend fun getAccountByServerId(serverId: String): DBAccount? =
        provider.getAccountByServerId(serverId)

    /**
     * Retrieves the current user account.
     *
     * @return The [DBAccount] marked as user, or `null` if not found.
     */
    suspend fun getUserAccount(): DBAccount? =
        provider.getUserAccount()

    /**
     * Retrieves an attendance record by its server ID.
     *
     * @param serverId The server ID of the attendance record.
     * @return The [DBAttendance] if found, or `null` otherwise.
     */
    suspend fun getAttendanceByServerId(serverId: String): DBAttendance? =
        provider.getAttendanceByServerId(serverId)

}
