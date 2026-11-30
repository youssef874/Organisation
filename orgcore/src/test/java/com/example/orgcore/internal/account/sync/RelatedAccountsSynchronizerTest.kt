package com.example.orgcore.internal.account.sync

import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.AccountSettings
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountSetting
import com.example.orgcore.internal.account.model.Account
import com.example.orgcore.internal.account.request.FakeRequestRelatedUserAccount
import com.example.orgcore.internal.commun.cache.OfflineCache
import com.example.orgcore.internal.commun.request.ServerRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RelatedAccountsSynchronizerTest {

    private val authenticationProvider: AuthenticationProvider = FakeAuthenticationProvider()
    private lateinit var relatedRequest: ServerRequest<List<Account>>
    private lateinit var relatedCache: OfflineCache<List<Account>>
    private lateinit var accountSettings: AccountSettings
    private lateinit var synchronizer: RelatedAccountsSynchronizer

    @Before
    fun setUp() {
        relatedRequest = FakeRequestRelatedUserAccount(authenticationProvider)
        relatedCache = FakeCache()
        accountSettings = FakeAccountSetting()
        synchronizer = RelatedAccountsSynchronizer(relatedRequest, relatedCache, accountSettings)
    }

    @Test
    fun `isSynchronized returns false initially`() = runTest {
        assertTrue("Synchronizer should not be synchronized initially", !synchronizer.isSynchronized())
    }

    @Test
    fun `chunks large lists and updates settings`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val largeAccountList = List(205) { index ->
            Account(
                id = index.toString(),
                name = "User $index",
                email = "user$index@gmail.com",
                phoneNumber = "12345678$index",
                image = null,
                type = AccountUserType.WORKER
            )
        }
        (relatedRequest as FakeRequestRelatedUserAccount).accountsOverride = largeAccountList

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        val cache = relatedCache as FakeCache<List<Account>>
        // Verify we have 2 chunks: one of 200 and one of 5
        assertEquals(2, cache.cachedItems.size)
        assertEquals(200, cache.cachedItems[0].size)
        assertEquals(5, cache.cachedItems[1].size)
        assertEquals(largeAccountList, cache.cachedItems.flatten())
        assertTrue(accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }

    @Test
    fun `handles empty list success`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        (relatedRequest as FakeRequestRelatedUserAccount).accountsOverride = emptyList()

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }

    @Test
    fun `handles partial cache failure`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val largeAccountList = List(205) { index ->
            Account(id = index.toString(), name = "User $index", email = "", phoneNumber = "", image = null, type = AccountUserType.WORKER)
        }
        (relatedRequest as FakeRequestRelatedUserAccount).accountsOverride = largeAccountList
        (relatedCache as FakeCache<List<Account>>).failOnCallIndex = 1

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        val cache = relatedCache as FakeCache<List<Account>>
        assertEquals(2, cache.cachedItems.size)
        assertTrue(!accountSettings.isRelatedUserAccountSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }
}
