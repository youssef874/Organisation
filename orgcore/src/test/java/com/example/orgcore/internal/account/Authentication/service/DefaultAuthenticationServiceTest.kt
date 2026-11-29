package com.example.orgcore.internal.account.Authentication.service

import android.content.Context
import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.api.account.model.AuthenticationErrorType
import com.example.orgcore.api.model.Result
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.Authentication.provider.FakeFailingAuthenticationProvider
import com.example.orgcore.internal.account.FakeAccountProvider
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.FakeOfflineRequestProvider
import com.example.orgdatabase.public.api.AccountDataApi
import com.example.orgdatabase.public.api.OfflineRequestDataApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DefaultAuthenticationServiceTest {

    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var authenticationProvider: FakeAuthenticationProvider
    private lateinit var fakeAccountProvider: FakeAccountProvider
    private lateinit var fakeOfflineRequestProvider: FakeOfflineRequestProvider
    private lateinit var service: DefaultAuthenticationService
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication().applicationContext
        networkMonitor = FakeNetworkMonitor(true)
        authenticationProvider = FakeAuthenticationProvider()
        fakeAccountProvider = FakeAccountProvider()
        fakeOfflineRequestProvider = FakeOfflineRequestProvider()
        service = DefaultAuthenticationService(
            authenticationProvider = authenticationProvider,
            networkMonitor = networkMonitor,
            offlineRequestDataApi = OfflineRequestDataApi(context, fakeOfflineRequestProvider),
            accountDataApi = AccountDataApi(context, fakeAccountProvider)
        )
    }

    @Test
    fun `requestAuthentication returns ALREADY_AUTHENTICATED error when already logged in`() = runTest {
        authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.updateData("existing_id")
        assertTrue(service.isAuthenticated())

        val result = service.requestAuthentication("admin", "any")

        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.ALREADY_AUTHENTICATED, (result as Result.Error).error.errorCode)
    }

    @Test
    fun `requestAuthentication returns NO_NETWORK error when disconnected`() = runTest {
        networkMonitor.isConnectedVal = false
        assertFalse(service.isAuthenticated())

        val result = service.requestAuthentication("admin", "any")

        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.NO_NETWORK, (result as Result.Error).error.errorCode)
    }

    @Test
    fun `requestAuthentication returns error when username is blank`() = runTest {
        networkMonitor.isConnectedVal = true
        assertFalse(service.isAuthenticated())

        val result = service.requestAuthentication("", "password")

        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.AUTHENTICATION_REQUEST_NOT_VALIDATED, (result as Result.Error).error.errorCode)
    }

    @Test
    fun `requestAuthentication returns error when password is blank`() = runTest {
        networkMonitor.isConnectedVal = true
        assertFalse(service.isAuthenticated())

        val result = service.requestAuthentication("admin", "")

        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.AUTHENTICATION_REQUEST_NOT_VALIDATED, (result as Result.Error).error.errorCode)
    }

    @Test
    fun `requestAuthentication returns UNKNOWN_ERROR when cache fails`() = runTest {
        networkMonitor.isConnectedVal = true
        val failingProvider = FakeFailingAuthenticationProvider()

        val failingService = DefaultAuthenticationService(
            authenticationProvider = failingProvider,
            networkMonitor = networkMonitor,
            offlineRequestDataApi = OfflineRequestDataApi(context, fakeOfflineRequestProvider),
            accountDataApi = AccountDataApi(context, fakeAccountProvider)
        )

        val result = failingService.requestAuthentication("admin", "password")

        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.UNKNOWN_ERROR, (result as Result.Error).error.errorCode)
    }

    @Test
    fun `requestAuthentication returns success and updates provider when admin logs in`() = runTest {
        networkMonitor.isConnectedVal = true
        
        val result = service.requestAuthentication("admin", "any")
        
        assertTrue(result is Result.Success)
        val account = (result as Result.Success).data
        assertEquals(AccountUserType.BOSS, account.type)
        
        // Verify provider updated
        assertEquals("1", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(AccountUserType.BOSS, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `requestAuthentication returns success and updates provider when manager logs in`() = runTest {
        networkMonitor.isConnectedVal = true
        
        val result = service.requestAuthentication("manager", "any")
        
        assertTrue(result is Result.Success)
        val account = (result as Result.Success).data
        assertEquals(AccountUserType.MANAGER, account.type)
        
        assertEquals("2", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(AccountUserType.MANAGER, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `requestAuthentication returns success and updates provider when worker logs in`() = runTest {
        networkMonitor.isConnectedVal = true
        
        val result = service.requestAuthentication("worker", "any")
        
        assertTrue(result is Result.Success)
        val account = (result as Result.Success).data
        assertEquals(AccountUserType.WORKER, account.type)
        
        assertEquals("3", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(AccountUserType.WORKER, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `requestAuthentication returns error when invalid user logs in`() = runTest {
        networkMonitor.isConnectedVal = true
        
        val result = service.requestAuthentication("unknown", "any")
        
        assertTrue(result is Result.Error)
        assertEquals(AuthenticationErrorType.AUTHENTICATION_REQUEST_NOT_VALIDATED, (result as Result.Error).error.errorCode)
    }
}
