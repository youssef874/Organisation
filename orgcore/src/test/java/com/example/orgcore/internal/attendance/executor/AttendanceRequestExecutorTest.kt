package com.example.orgcore.internal.attendance.executor

import com.example.orgcore.internal.attendance.model.AttendanceRequestConstraints
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerRequestErrorType
import com.example.orgdatabase.public.model.DBAttendance
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AttendanceRequestExecutorTest {

    private lateinit var cancelExecutor: FakeCancelAttendanceRequestExecutor
    private lateinit var attendanceRequestExecutor: AttendanceRequestExecutor

    @Before
    fun setUp() {
        cancelExecutor = FakeCancelAttendanceRequestExecutor(
            result = RequestResult.Success(
                DBAttendance(accountId = 1L, checkIn = 0L, checkOut = 0L, date = 1000L, attendanceStatus = "present")
            )
        )
        attendanceRequestExecutor = AttendanceRequestExecutor(
            cancelAttendanceRequestExecutor = { cancelExecutor }
        )
    }

    @Test
    fun `AttendanceRequestExecutor routes CancelAttendanceRequestConstraints to cancel executor`() = runTest {
        val constraints = CancelAttendanceRequestConstraints(accountId = "123", date = 1000L)
        val result = attendanceRequestExecutor.execute(constraints)

        assertTrue(cancelExecutor.executed)
        assertEquals(constraints, cancelExecutor.lastConstraint)
        assertTrue(result is RequestResult.Success)
    }

    @Test
    fun `AttendanceRequestExecutor returns ServerFailure for unknown constraint`() = runTest {
        val unknownConstraint = object : AttendanceRequestConstraints(serverAccountId = "123") {
            override val businessType: String = "unknown"
            override val priority: Int = 1
        }
        val result = attendanceRequestExecutor.execute(unknownConstraint)

        assertTrue(result is RequestResult.ServerFailure)
        assertEquals(ServerRequestErrorType.UNKNOWN_ERROR, (result as RequestResult.ServerFailure).errorCode)
    }
}
