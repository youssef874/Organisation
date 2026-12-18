package com.example.orgcore.internal.commun.executor

import com.example.orgcore.internal.account.Authentication.model.AuthenticationRequestOperation
import com.example.orgcore.internal.attendance.model.AttendanceRequestOperation
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestResult
import com.example.orgcore.internal.commun.model.ServerRequestErrorType

internal class AppRequestExecutor(
    private val authentificationRequestExecutor: (AuthenticationRequestOperation) -> RequestExecutor<Any, AuthenticationRequestOperation>,
    private val attendanceRequestExecutor: (AttendanceRequestOperation) -> RequestExecutor<Any, AttendanceRequestOperation>
): RequestExecutor<Any, RequestOperation> {

    companion object {
        private const val CLASS_NAME = "AppRequestExecutor"
        private const val TAG = "APPLICATION"
    }

    override suspend fun execute(constraint: RequestOperation): RequestResult<Any> {
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|execute|featureType: ${constraint.featureType}, actionType: ${constraint.actionType}"
        )
        return when (constraint) {
            is AuthenticationRequestOperation -> {
                LoggerHelper.logger.i(TAG, "$CLASS_NAME|execute|routing to authentication executor")
                authentificationRequestExecutor(constraint).execute(constraint)
            }
            is AttendanceRequestOperation -> {
                LoggerHelper.logger.i(TAG, "$CLASS_NAME|execute|routing to attendance executor")
                attendanceRequestExecutor(constraint).execute(constraint)
            }
            else -> {
                LoggerHelper.logger.e(
                    TAG,
                    "$CLASS_NAME|execute|unknown or unsupported request operation type: ${constraint::class.java.name}"
                )
                RequestResult.ServerFailure(ServerRequestErrorType.UNKNOWN_ERROR)
            }
        }
    }
}
