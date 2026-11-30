package com.example.orgcore.internal.account.service

import android.content.Context
import com.example.orgcore.api.account.event.AccountFetchDataResult
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.ServicesProvider
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.event.OrgEventNotifier
import com.example.orgcore.internal.commun.sync.Synchronizer
import com.example.orgcore.internal.network.NetworkMonitor

internal class AccountServiceImpl internal constructor(
    private val accountSynchronizer: Synchronizer,
    private val networkMonitor: NetworkMonitor,
    private val accountEventNotifier: OrgEventNotifier,
): AccountService {

    companion object{
        private const val CLASS_NAME = "AccountServiceImpl"
        private const val TAG = "ACCOUNT"

        private var INSTANCE: AccountService? = null

        fun getInstance(context: Context): AccountService = INSTANCE?:synchronized(this){
            AccountServiceImpl(
                accountSynchronizer = ServicesProvider.getAccountSynchronizer(context),
                networkMonitor = ServicesProvider.getNetworkMonitor(),
                accountEventNotifier = ServicesProvider.getAccountEventsDispatcher(),
            )
        }
    }

    override suspend fun requestData() {
        if (accountSynchronizer.isSynchronized()){
            LoggerHelper.logger.i(
                TAG,
                "$CLASS_NAME|requestData|Already synchronized"
            )
            accountEventNotifier.notify(
                AccountFetchDataResult(
                    result = SyncResult.Success
                )
            )
            return
        }
        if (!networkMonitor.isConnected()){
            LoggerHelper.logger.e(
                TAG,
                "$CLASS_NAME|requestData| not connected"
            )
            accountEventNotifier.notify(
                AccountFetchDataResult(
                    result = SyncResult.Error.NetworkError()
                )
            )
            return
        }
        val result = accountSynchronizer.synchronize()
        accountEventNotifier.notify(
            AccountFetchDataResult(
                result = result
            )
        )
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|requestData| result: $result"
        )
    }
}
