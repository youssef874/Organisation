package com.example.orgcore.internal.commun.executor

import com.example.orgcore.internal.account.Authentication.executor.FakeAuthRequestExecutor
import com.example.orgcore.internal.account.Authentication.model.LoginRequestConstrains
import com.example.orgcore.internal.attendance.executor.AttendanceRequestExecutor
import com.example.orgcore.internal.attendance.executor.FakeCancelAttendanceRequestExecutor
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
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
    fun `AppRequestExecutor routes AuthenticationRequestConstraint to auth executor`() = runTest {
        val constraint = LoginRequestConstrains(username = "admin", password = "password")
        val result = appRequestExecutor.execute(constraint)

        assertTrue(authExecutor.executed)
        assertEquals(constraint, authExecutor.lastConstraint)
        assertTrue(result is RequestResult.Success)
        assertEquals("auth_success", (result as RequestResult.Success).data)
    }

    @Test
    fun `AppRequestExecutor routes CancelAttendanceRequestConstraints through AttendanceRequestExecutor tree`() = runTest {
        val constraint = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = appRequestExecutor.execute(constraint)

        assertTrue(cancelExecutor.executed)
        assertEquals(constraint, cancelExecutor.lastConstraint)
        assertTrue(result is RequestResult.Success)
    }

    @Test
    fun `AppRequestExecutor returns ServerFailure for unknown constraint`() = runTest {
        val unknownConstraint = object : com.example.orgcore.internal.commun.model.RequestConstraint {
            override val requestType: String = "unknown"
            override val businessType: String = "unknown"
            override val priority: Int = 1
        }
        val result = appRequestExecutor.execute(unknownConstraint)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(ServerRequestErrorType.UNKNOWN_ERROR, (result as RequestResult.ServerFailure).errorCode)
    }
}
