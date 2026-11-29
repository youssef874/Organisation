package com.example.orgcore.internal.attendance.executor

import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestConstraints
import com.example.orgcore.internal.commun.executor.RequestExecutor
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgdatabase.public.model.DBAttendance

internal class FakeCancelAttendanceRequestExecutor(
    var result: RequestResult<DBAttendance> = RequestResult.Success(
        DBAttendance(accountId = 1L, checkIn = 0L, checkOut = 0L, date = 0L, attendanceStatus = "present")
    )
) : RequestExecutor<DBAttendance, CancelAttendanceRequestConstraints> {
    var executed = false
    var lastConstraint: CancelAttendanceRequestConstraints? = null

    override suspend fun execute(constraint: CancelAttendanceRequestConstraints): RequestResult<DBAttendance> {
        executed = true
        lastConstraint = constraint
        return result
    }
}
