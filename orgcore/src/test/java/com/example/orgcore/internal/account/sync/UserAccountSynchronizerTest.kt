package com.example.orgcore.internal.account.sync

import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.AccountSettings
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountSetting
import com.example.orgcore.internal.account.model.Account
import com.example.orgcore.internal.account.request.FakeAccountOwnerRequest
import com.example.orgcore.internal.commun.FakeData
import com.example.orgcore.internal.commun.cache.OfflineCache
import com.example.orgcore.internal.commun.model.ServerErrorCode
import com.example.orgcore.internal.commun.request.ServerRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserAccountSynchronizerTest {

    private val authenticationProvider: AuthenticationProvider = FakeAuthenticationProvider()
    private lateinit var userRequest: ServerRequest<Account>
    private lateinit var userCache: OfflineCache<Account>
    private lateinit var accountSettings: AccountSettings
    private lateinit var synchronizer: UserAccountSynchronizer

    @Before
    fun setUp() {
        userRequest = FakeAccountOwnerRequest(authenticationProvider)
        userCache = FakeCache()
        accountSettings = FakeAccountSetting()
        synchronizer = UserAccountSynchronizer(userRequest, userCache, accountSettings)
    }

    @Test
    fun `isSynchronized returns false initially`() = runTest {
        assertTrue("Synchronizer should not be synchronized initially", !synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize succeeds when request succeeds and cache succeeds`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val account = FakeData.getFakeData(AccountUserType.WORKER).account

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        val cache = userCache as FakeCache<Account>
        assertEquals(1, cache.cachedItems.size)
        assertEquals(account, cache.cachedItems.first())
        assertTrue(accountSettings.isUserAccountSynchronized.getData(false))
        assertTrue(synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns DatabaseError when cache fails`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        (userCache as FakeCache<Account>).isCached = false

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        val cache = userCache as FakeCache<Account>
        assertNotNull(cache.cache)
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unauthorized when server returns UNAUTHORIZED`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        (userRequest as FakeAccountOwnerRequest).responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        val cache = userCache as FakeCache<Account>
        assertTrue(cache.cachedItems.isEmpty())
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns NetworkError when server returns INTERNAL_SERVER_ERROR`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        (userRequest as FakeAccountOwnerRequest).responseCode = ServerErrorCode.INTERNAL_SERVER_ERROR

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.NetworkError(), result)
        val cache = userCache as FakeCache<Account>
        assertTrue(cache.cachedItems.isEmpty())
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }

    @Test
    fun `synchronize returns Unknown error when unexpected exception is thrown`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        (userRequest as FakeAccountOwnerRequest).shouldThrowException = true

        val result = synchronizer.synchronize()

        assertTrue(result is SyncResult.Error.Unknown)
        assertEquals("Unexpected server error", (result as SyncResult.Error.Unknown).exception?.message)
        val cache = userCache as FakeCache<Account>
        assertTrue(cache.cachedItems.isEmpty())
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))
        assertTrue(!synchronizer.isSynchronized())
    }
}
