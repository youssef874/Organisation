package com.example.orgcore.internal.attendance.executor

import com.example.orgcore.internal.attendance.model.AttendanceRequestOperation
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestOperation
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.executor.RequestExecutor
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerRequestErrorType
import com.example.orgdatabase.public.model.DBAttendance

internal class AttendanceRequestExecutor(
    private val cancelAttendanceRequestExecutor: (CancelAttendanceRequestOperation)
    -> RequestExecutor<DBAttendance, CancelAttendanceRequestOperation>
) : RequestExecutor<Any, AttendanceRequestOperation> {

    companion object {
        private const val CLASS_NAME = "AttendanceRequestExecutor"
        private const val TAG = "ATTENDANCE"
    }

    override suspend fun execute(constraint: AttendanceRequestOperation): RequestResult<Any> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|execute|featureType: ${constraint.featureType}, actionType: ${constraint.actionType}"
        )
        return when (constraint) {
            is CancelAttendanceRequestOperation -> {
                LoggerHelper.logger.i(
                    TAG,
                    "$CLASS_NAME|execute|routing to cancel attendance request executor"
                )
                cancelAttendanceRequestExecutor(constraint).execute(constraint)
            }

            else -> {
                LoggerHelper.logger.e(
                    TAG,
                    "$CLASS_NAME|execute|unknown or unsupported attendance request operation type: ${constraint::class.java.name}"
                )
                RequestResult.ServerFailure(ServerRequestErrorType.UNKNOWN_ERROR)
            }
        }
    }
}
