package com.example.orgcore.internal.account.cache

import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.commun.FakeData
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.model.DBAccount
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
class UserAccountCacheTest {

    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var accountDataApi: AccountDataApi
    private lateinit var userAccountCache: UserAccountCache

    @Before
    fun setUp() {
        fakeAccountProvider = FakeAccountProvider()
        accountDataApi = AccountDataApi(RuntimeEnvironment.getApplication(), fakeAccountProvider)
        userAccountCache = UserAccountCache(accountDataApi)
    }

    @Test
    fun `cache maps account correctly and calls database with isUser true`() = runTest {
        val account = FakeData.Manager.account.copy(image = "photo_uri")

        val result = userAccountCache.cache(account)

        assertTrue(result)
        val dbAccount = fakeAccountProvider.getUserAccount()
        assertNotNull(dbAccount)
        assertEquals(account.id, dbAccount?.serverId)
        assertEquals(account.name, dbAccount?.name)
        assertEquals(listOf(account.email), dbAccount?.emails)
        assertEquals(listOf(account.phoneNumber), dbAccount?.phoneNumbers)
        assertEquals(account.image, dbAccount?.photoUri)
        assertEquals(account.type, dbAccount?.accountType)
        assertTrue(dbAccount?.isUser == true)
    }

    @Test
    fun `cache returns false when database call fails`() = runTest {
        val failingProvider = object : FakeAccountProvider() {
            override suspend fun addAccountWithDetails(dbAccount: DBAccount): Boolean = false
        }
        val failingApi = AccountDataApi(RuntimeEnvironment.getApplication(), failingProvider)
        val failingCache = UserAccountCache(failingApi)

        val account = FakeData.Employee.account.copy(email = null, phoneNumber = null, image = null)
        val result = failingCache.cache(account)

        assertTrue(!result)
        assertNull(failingProvider.getUserAccount())
    }
}
