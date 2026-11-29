package com.example.orgcore.internal.account.Authentication.executor

import com.example.orgcore.api.account.model.AuthenticationErrorType
import com.example.orgcore.api.model.NetworkResult
import com.example.orgcore.internal.FakeCache
import com.example.orgcore.internal.account.Authentication.model.LoginRequestConstrains
import com.example.orgcore.internal.account.Authentication.request.FakeAuthenticationRequest
import com.example.orgcore.internal.commun.FakeNetworkMonitor
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerRequestErrorType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LoginRequestExecutorTest {

    private lateinit var networkMonitor: FakeNetworkMonitor
    private lateinit var fakeCache: FakeCache<com.example.orgcore.internal.account.model.Account>
    private lateinit var executor: LoginRequestExecutor
    private lateinit var lastAuthenticationRequest: FakeAuthenticationRequest

    @Before
    fun setUp() {
        networkMonitor = FakeNetworkMonitor(true)
        fakeCache = FakeCache()
        executor = LoginRequestExecutor(
            networkMonitor = networkMonitor,
            serverRequest = { constraints ->
                FakeAuthenticationRequest(
                    networkMonitor = networkMonitor,
                    userName = constraints.username,
                    psw = constraints.password
                ).also { lastAuthenticationRequest = it }
            },
            cache = { fakeCache }
        )
    }

    @Test
    fun `execute with blank username returns ServerFailure with AUTHENTICATION_REQUEST_NOT_VALIDATED`() = runTest {
        val constraints = LoginRequestConstrains(username = "", password = "password")
        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(AuthenticationErrorType.AUTHENTICATION_REQUEST_NOT_VALIDATED, (result as RequestResult.ServerFailure).errorCode)
        assertFalse(::lastAuthenticationRequest.isInitialized)
        assertTrue(fakeCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute with blank password returns ServerFailure with AUTHENTICATION_REQUEST_NOT_VALIDATED`() = runTest {
        val constraints = LoginRequestConstrains(username = "admin", password = "")
        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(AuthenticationErrorType.AUTHENTICATION_REQUEST_NOT_VALIDATED, (result as RequestResult.ServerFailure).errorCode)
        assertFalse(::lastAuthenticationRequest.isInitialized)
        assertTrue(fakeCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute when network is disconnected returns ConnectionLost`() = runTest {
        networkMonitor.isConnectedVal = false
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = executor.execute(constraints)

        assertEquals(RequestResult.ConnectionLost, result)
        assertFalse(::lastAuthenticationRequest.isInitialized)
        assertTrue(fakeCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute when server request fails returns ServerFailure`() = runTest {
        networkMonitor.isConnectedVal = true
        val constraints = LoginRequestConstrains(username = "unknown_user", password = "password")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        val requestError = lastAuthenticationRequest.request() as NetworkResult.Error
        assertEquals(requestError.code, (result as RequestResult.ServerFailure).errorCode)
        assertTrue(lastAuthenticationRequest.requestCalled)
        assertTrue(fakeCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute when exception is thrown returns ServerFailure with UNKNOWN_ERROR`() = runTest {
        networkMonitor.isConnectedVal = true
        val throwingExecutor = LoginRequestExecutor(
            networkMonitor = networkMonitor,
            serverRequest = { constraints ->
                FakeAuthenticationRequest(
                    networkMonitor = networkMonitor,
                    userName = constraints.username,
                    psw = constraints.password,
                    shouldThrowException = true
                ).also { lastAuthenticationRequest = it }
            },
            cache = { fakeCache }
        )
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = throwingExecutor.execute(constraints)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(ServerRequestErrorType.UNKNOWN_ERROR, (result as RequestResult.ServerFailure).errorCode)
        assertTrue(lastAuthenticationRequest.requestCalled)
        assertTrue(fakeCache.cachedItems.isEmpty())
    }

    @Test
    fun `execute when server request succeeds and cache succeeds returns Success`() = runTest {
        networkMonitor.isConnectedVal = true
        fakeCache.isCached = true
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = executor.execute(constraints)

        assertTrue(result is RequestResult.Success)
        assertTrue(lastAuthenticationRequest.requestCalled)
        assertEquals(1, fakeCache.cachedItems.size)
    }

    @Test
    fun `execute when server request succeeds and cache fails returns CacheFailure`() = runTest {
        networkMonitor.isConnectedVal = true
        fakeCache.isCached = false // Simulate cache failure
        val constraints = LoginRequestConstrains(username = "admin", password = "password")

        val result = executor.execute(constraints)

        assertEquals(RequestResult.CacheFailure, result)
        assertTrue(lastAuthenticationRequest.requestCalled)
        assertNotNull(fakeCache.cache)
    }
}
