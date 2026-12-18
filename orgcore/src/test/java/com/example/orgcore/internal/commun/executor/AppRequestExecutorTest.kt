package com.example.orgcore.internal.commun.executor

import com.example.orgcore.internal.account.Authentication.executor.FakeAuthRequestExecutor
import com.example.orgcore.internal.account.Authentication.model.LoginRequestOperation
import com.example.orgcore.internal.attendance.executor.AttendanceRequestExecutor
import com.example.orgcore.internal.attendance.executor.FakeCancelAttendanceRequestExecutor
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestOperation
import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerRequestErrorType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRequestExecutorTest {

    private lateinit var appRequestExecutor: AppRequestExecutor
    private lateinit var authExecutor: FakeAuthRequestExecutor
    private lateinit var cancelExecutor: FakeCancelAttendanceRequestExecutor

    @Before
    fun setUp() {
        authExecutor = FakeAuthRequestExecutor()
        cancelExecutor = FakeCancelAttendanceRequestExecutor()

        val attendanceExecutor = AttendanceRequestExecutor(
            cancelAttendanceRequestExecutor = { cancelExecutor }
        )

        appRequestExecutor = AppRequestExecutor(
            authentificationRequestExecutor = { authExecutor },
            attendanceRequestExecutor = { attendanceExecutor }
        )
    }

    @Test
    fun `AppRequestExecutor routes AuthenticationRequestOperation to auth executor`() = runTest {
        val operation = LoginRequestOperation(username = "admin", password = "password")
        val result = appRequestExecutor.execute(operation)

        assertTrue(authExecutor.executed)
        assertEquals(operation, authExecutor.lastConstraint)
        assertTrue(result is RequestResult.Success)
        assertEquals("auth_success", (result as RequestResult.Success).data)
    }

    @Test
    fun `AppRequestExecutor routes CancelAttendanceRequestOperation through AttendanceRequestExecutor tree`() = runTest {
        val operation = CancelAttendanceRequestOperation(accountId = "123", date = 1000L)
        val result = appRequestExecutor.execute(operation)

        assertTrue(cancelExecutor.executed)
        assertEquals(operation, cancelExecutor.lastConstraint)
        assertTrue(result is RequestResult.Success)
    }

    @Test
    fun `AppRequestExecutor returns ServerFailure for unknown operation`() = runTest {
        val unknownOperation = object : RequestOperation {
            override val featureType: String = "unknown"
            override val actionType: String = "unknown"
            override val priority: Int = 1
        }
        val result = appRequestExecutor.execute(unknownOperation)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(ServerRequestErrorType.UNKNOWN_ERROR, (result as RequestResult.ServerFailure).errorCode)
    }
}
