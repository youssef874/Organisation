package com.example.orgcore.internal.account.Authentication.provider

import com.example.orgcore.internal.internal.datastore.DataStoreItemProvider
import kotlinx.coroutines.flow.flowOf

internal class FakeFailingAuthenticationProvider : AuthenticationProvider {
    override val authenticatedUserServerIdDataStoreItemProvider = object : DataStoreItemProvider<String> {
        override suspend fun updateData(data: String) { throw RuntimeException("Cache write failed") }
        override fun listenToDataChanges(defaultData: String) = flowOf(defaultData)
        override suspend fun getData(defaultData: String) = defaultData
        override suspend fun remove() = ""
    }
    override val authenticatedUserAccountTypeDataStoreItemProvider = object : DataStoreItemProvider<Int> {
        override suspend fun updateData(data: Int) { throw RuntimeException("Cache write failed") }
        override fun listenToDataChanges(defaultData: Int) = flowOf(defaultData)
        override suspend fun getData(defaultData: Int) = defaultData
        override suspend fun remove() = 0
    }
    override suspend fun clear() {}
}
