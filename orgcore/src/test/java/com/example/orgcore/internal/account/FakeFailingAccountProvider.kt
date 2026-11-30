package com.example.orgcore.internal.account

import com.example.orgdatabase.public.model.DBAccount
import com.example.orgdatabase.public.model.DBAttendance

class FakeFailingAccountProvider(
    private val failAccountSave: Boolean = false,
    private val failAttendanceSave: Boolean = false
) : FakeAccountProvider() {
    override suspend fun addAccountWithDetails(dbAccount: DBAccount): Boolean {
        if (failAccountSave) return false
        return super.addAccountWithDetails(dbAccount)
    }

    override suspend fun addAccountsWitDetails(accounts: List<DBAccount>): Boolean {
        if (failAccountSave) return false
        return super.addAccountsWitDetails(accounts)
    }

    override suspend fun addAttendances(attendances: List<DBAttendance>): Boolean {
        if (failAttendanceSave) return false
        return super.addAttendances(attendances)
    }
}
