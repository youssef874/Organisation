package com.example.orgcore.internal.commun.sync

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
import com.example.orgcore.internal.account.cache.UserAccountCache
import com.example.orgcore.internal.account.model.Account
import com.example.orgcore.internal.account.request.FakeAccountOwnerRequest
import com.example.orgcore.internal.account.request.FakeRequestRelatedUserAccount
import com.example.orgcore.internal.account.sync.RelatedAccountsSynchronizer
import com.example.orgcore.internal.account.sync.UserAccountSynchronizer
import com.example.orgcore.internal.commun.FakeData
import com.example.orgdatabase.public.api.AccountDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AccountCompositeSynchronizerIntegrationTest {

    private lateinit var context: Context
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var userAccountCache: UserAccountCache
    private lateinit var relatedUserAccountCache: RelatedUserAccountCache
    private lateinit var accountSettings: AccountSettingsImpl
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var userRequest: FakeAccountOwnerRequest
    private lateinit var relatedRequest: FakeRequestRelatedUserAccount
    private lateinit var userSynchronizer: UserAccountSynchronizer
    private lateinit var relatedSynchronizer: RelatedAccountsSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        userAccountCache = UserAccountCache(accountDataApi)
        relatedUserAccountCache = RelatedUserAccountCache(accountDataApi)
        dataStoreProvider = FakeDataStoreProvider()
        accountSettings = AccountSettingsImpl(dataStoreProvider)
        userRequest = FakeAccountOwnerRequest(authenticationProvider)
        relatedRequest = FakeRequestRelatedUserAccount(authenticationProvider)

        userSynchronizer = UserAccountSynchronizer(userRequest, userAccountCache, accountSettings)
        relatedSynchronizer = RelatedAccountsSynchronizer(relatedRequest, relatedUserAccountCache, accountSettings)
    }

    @Test
    fun `composite synchronizer succeeds when all synchronizers succeed`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val expectedUserAccount = FakeData.getFakeData(AccountUserType.WORKER).account
        val relatedList = listOf(
            Account(id = "rel_1", name = "Related User", email = "rel@example.com", phoneNumber = "1234", image = null, type = AccountUserType.WORKER)
        )
        relatedRequest.accountsOverride = relatedList

        val composite = AccountCompositeSynchronizer(listOf(userSynchronizer, relatedSynchronizer))
        val result = composite.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(composite.isSynchronized())

        // Verify user account data is correctly cached in fake provider
        val savedUserAccount = fakeAccountProvider.getUserAccount()
        assertNotNull(savedUserAccount)
        assertEquals(expectedUserAccount.id, savedUserAccount?.serverId)
        assertEquals(expectedUserAccount.name, savedUserAccount?.name)

        // Verify related accounts data is correctly cached in fake provider
        val savedRelated = fakeAccountProvider.accounts.find { it.serverId == "rel_1" }
        assertNotNull(savedRelated)
        assertEquals("Related User", savedRelated?.name)
    }

    @Test
    fun `composite synchronizer returns partial success when one synchronizer fails`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        // Make user sync fail by forcing a cache failure
        val failingProvider = FakeFailingAccountProvider(failAccountSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingUserCache = UserAccountCache(failingApi)
        val failingUserSync = UserAccountSynchronizer(userRequest, failingUserCache, accountSettings)

        relatedRequest.accountsOverride = listOf(
            Account(id = "1", name = "Related", email = "", phoneNumber = "", image = null, type = AccountUserType.WORKER)
        )

        val composite = AccountCompositeSynchronizer(listOf(failingUserSync, relatedSynchronizer))
        val result = composite.synchronize()

        assertTrue(result is SyncResult.PartialSuccess)
        assertTrue(!composite.isSynchronized())
    }

    @Test
    fun `composite synchronizer returns error when all synchronizers fail`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        // Make both user sync and related sync fail by forcing cache failure
        val failingProvider = FakeFailingAccountProvider(failAccountSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingUserCache = UserAccountCache(failingApi)
        val failingRelatedCache = RelatedUserAccountCache(failingApi)

        val failingUserSync = UserAccountSynchronizer(userRequest, failingUserCache, accountSettings)
        val failingRelatedSync = RelatedAccountsSynchronizer(relatedRequest, failingRelatedCache, accountSettings)

        relatedRequest.accountsOverride = listOf(
            Account(id = "1", name = "Related", email = "", phoneNumber = "", image = null, type = AccountUserType.WORKER)
        )

        val composite = AccountCompositeSynchronizer(listOf(failingUserSync, failingRelatedSync))
        val result = composite.synchronize()

        assertTrue(result is SyncResult.Error)
        assertTrue(!composite.isSynchronized())
        // Verify no data was persisted to database
        assertTrue(failingProvider.accounts.isEmpty())
        assertNull(failingProvider.getUserAccount())
    }
}
