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
import com.example.orgcore.internal.account.cache.UserAccountCache
import com.example.orgcore.internal.account.request.FakeAccountOwnerRequest
import com.example.orgcore.internal.commun.FakeData
import com.example.orgcore.internal.commun.model.ServerErrorCode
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
class UserAccountSynchronizerIntegrationTest {

    private lateinit var context: Context
    private lateinit var authenticationProvider: AuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var userAccountCache: UserAccountCache
    private lateinit var accountSettings: AccountSettingsImpl
    private lateinit var dataStoreProvider: FakeDataStoreProvider<Boolean>
    private lateinit var userRequest: FakeAccountOwnerRequest
    private lateinit var synchronizer: UserAccountSynchronizer

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(context, fakeAccountProvider)
        userAccountCache = UserAccountCache(accountDataApi)
        dataStoreProvider = FakeDataStoreProvider()
        accountSettings = AccountSettingsImpl(dataStoreProvider)
        userRequest = FakeAccountOwnerRequest(authenticationProvider)
        synchronizer = UserAccountSynchronizer(userRequest, userAccountCache, accountSettings)
    }

    @Test
    fun `integration sync successfully fetches from server and persists to database and settings`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val expectedAccount = FakeData.getFakeData(AccountUserType.WORKER).account

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Success, result)
        assertTrue(synchronizer.isSynchronized())
        assertTrue(accountSettings.isUserAccountSynchronized.getData(false))

        val savedUserAccount = fakeAccountProvider.getUserAccount()
        assertNotNull(savedUserAccount)
        assertEquals(expectedAccount.id, savedUserAccount?.serverId)
        assertEquals(expectedAccount.name, savedUserAccount?.name)
        assertTrue(savedUserAccount?.isUser == true)
    }

    @Test
    fun `integration sync handles server unauthorized error and does not persist user account`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        userRequest.responseCode = ServerErrorCode.UNAUTHORIZED

        val result = synchronizer.synchronize()

        assertEquals(SyncResult.Error.Unauthorized("Error"), result)
        assertTrue(!synchronizer.isSynchronized())
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))

        val savedUserAccount = fakeAccountProvider.getUserAccount()
        assertNull(savedUserAccount)
    }

    @Test
    fun `integration sync when server request succeeds and cache fails results in database error and no cached data`() = runTest {
        authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.updateData(
            AccountUserType.WORKER
        )
        val failingProvider = FakeFailingAccountProvider(failAccountSave = true)
        val failingApi = AccountDataApi(context, failingProvider)
        val failingCache = UserAccountCache(failingApi)
        val failingSynchronizer = UserAccountSynchronizer(userRequest, failingCache, accountSettings)

        val result = failingSynchronizer.synchronize()

        assertEquals(SyncResult.Error.DatabaseError(), result)
        assertTrue(!failingSynchronizer.isSynchronized())
        assertTrue(!accountSettings.isUserAccountSynchronized.getData(false))
        assertNull(failingProvider.getUserAccount())
    }
}
