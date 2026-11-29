package com.example.orgcore.internal.account.Authentication.executor

import com.example.orgcore.api.account.model.AccountUserType
import com.example.orgcore.internal.account.Authentication.cache.AuthenticationLoginCache
import com.example.orgcore.internal.account.Authentication.model.LoginRequestConstrains
import com.example.orgcore.internal.account.Authentication.provider.FakeAuthenticationProvider
import com.example.orgcore.internal.account.Authentication.request.FakeAuthenticationRequest
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.model.RequestResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LoginRequestExecutorIntegrationTest {

    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var authenticationProvider: FakeAuthenticationProvider
    private lateinit var loginCache: AuthenticationLoginCache
    private lateinit var executor: LoginRequestExecutor

    @Before
    fun setUp() {
        networkMonitor = FakeNetworkMonitor(true)
        authenticationProvider = FakeAuthenticationProvider()
        loginCache = AuthenticationLoginCache(authenticationProvider)
        executor = LoginRequestExecutor(
            networkMonitor = networkMonitor,
            serverRequest = { constraints ->
                FakeAuthenticationRequest(
                    networkMonitor = networkMonitor,
                    userName = constraints.username,
                    psw = constraints.password
                )
            },
            cache = { loginCache }
        )
    }

    @Test
    fun `integration test admin login executes server request and updates authentication cache successfully`() = runTest {
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        // Verify authentication provider (DataStore cache) was successfully updated
        assertEquals("1", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(AccountUserType.BOSS, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `integration test unknown user login returns server failure and does not update cache`() = runTest {
        val constraints = LoginRequestConstrains(username = "unknown", password = "password")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals("", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(-1, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `integration test empty username returns server failure and does not update cache`() = runTest {
        val constraints = LoginRequestConstrains(username = "", password = "password")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals("", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(-1, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `integration test empty password returns server failure and does not update cache`() = runTest {
        val constraints = LoginRequestConstrains(username = "admin", password = "")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals("", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(-1, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }

    @Test
    fun `integration test offline login returns connection lost`() = runTest {
        networkMonitor.isConnectedVal = false
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = executor.execute(constraints)

        assertEquals(RequestResult.ConnectionLost, result)
        assertEquals("", authenticationProvider.authenticatedUserServerIdDataStoreItemProvider.getData(""))
        assertEquals(-1, authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider.getData(-1))
    }
}
