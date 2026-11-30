package com.example.orgcore.internal.account.sync

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.FakeDataStoreProvider
import com.example.orgcore.internal.account.AccountSettingsImpl
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.account.FakeFailingAccountProvider
import com.example.orgcore.internal.account.cache.RelatedUserAccountCache
import com.example.orgcore.internal.account.model.Account
import com.example.orgcore.internal.account.request.FakeRequestRelatedUserAccount
import com.example.orgcore.internal.commun.model.ServerErrorCode
import com.example.orgdatabase.public.api.AccountDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RelatedAccountsSynchronizerIntegrationTest {

    private lateinit var context: Context
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var relatedUserAccountCache: RelatedUserAccountCache
    private lateinit var accountSettings: AccountSettingsImpl
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var relatedRequest: FakeRequestRelatedUserAccount
    private lateinit var synchronizer: RelatedAccountsSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        relatedUserAccountCache = RelatedUserAccountCache(accountDataApi)
        dataStoreProvider = FakeDataStoreProvider()
        accountSettings = AccountSettingsImpl(dataStoreProvider)
        relatedRequest = FakeRequestRelatedUserAccount(authenticationProvider)
        synchronizer = RelatedAccountsSynchronizer(relatedRequest, relatedUserAccountCache, accountSettings)
    }

    @Test
    fun `integration sync successfully fetches related accounts and persists them to database and settings`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val largeAccountList = List(205) { index ->
            Account(
                id = index.toString(),
                name = "Related User $index",
                email = "related$index@example.com",
                phoneNumber = "12345678$index",
                image = null,
                type = AccountUserType.WORKER
            )
        }
        relatedRequest.accountsOverride = largeAccountList

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(synchronizer.isSynchronized())
        assertTrue(accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertEquals(205, fakeAccountProvider.accounts.size)
    }

    @Test
    fun `integration sync handles server unauthorized error and does not persist related accounts`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        relatedRequest.responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        assertTrue(!synchronizer.isSynchronized())
        assertTrue(!accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertEquals(0, fakeAccountProvider.accounts.size)
    }

    @Test
    fun `integration sync when cache fails results in database error and no synchronized state`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val failingProvider = FakeFailingAccountProvider(failAccountSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingCache = RelatedUserAccountCache(failingApi)
        val failingSynchronizer = RelatedAccountsSynchronizer(relatedRequest, failingCache, accountSettings)

        val largeAccountList = List(10) { index ->
            Account(id = index.toString(), name = "User $index", email = "", phoneNumber = "", image = null, type = AccountUserType.WORKER)
        }
        relatedRequest.accountsOverride = largeAccountList

        val result = failingSynchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        assertTrue(!failingSynchronizer.isSynchronized())
        assertTrue(!accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertEquals(0, failingProvider.accounts.size)
    }
}
