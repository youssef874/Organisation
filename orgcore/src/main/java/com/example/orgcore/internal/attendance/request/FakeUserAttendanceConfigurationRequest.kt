package com.example.orgcore.internal.attendance.request

import com.example.orgcore.api.model.NetworkResult
import com.example.orgcore.internal.account.Authentication.provider.AuthenticationProvider
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfiguration
import com.example.orgcore.internal.commun.FakeData
import com.example.orgcore.internal.commun.request.ServerRequest
import java.util.UUID

internal class FakeUserAttendanceConfigurationRequest(
    private val authenticationProvider: AuthenticationProvider,
    var attendanceConfigurationOverride: AttendanceConfiguration? = null,
    var responseCode: Int = 200,
    var shouldThrowException: Boolean = false,
    private var requestUuid: String = UUID.randomUUID().toString()
) : ServerRequest<AttendanceConfiguration> {

    override fun setRequestUuid(uuid: String) {
        requestUuid = uuid
    }

    override fun payload(): String =
        "{\"requestUuid\":\"$requestUuid\",\"requestType\":\"attendance\"," +
            "\"action\":\"${AttendanceActionType.GET_ATTENDANCE_CONFIGURATION}\"}"

    override suspend fun request(): NetworkResult<AttendanceConfiguration> {
        if (shouldThrowException) {
            throw RuntimeException("Unexpected server error")
        }
        if (attendanceConfigurationOverride != null) {
            return NetworkResult.Success(attendanceConfigurationOverride!!)
        }
        val accountType = authenticationProvider.authenticatedUserAccountTypeDataStoreItemProvider
            .getData(-1)
        val data = FakeData.getFakeData(accountType).attendanceConfiguration
        return if (responseCode == 200) {
            NetworkResult.Success(data)
        } else {
            NetworkResult.Error(
                code = responseCode,
                message = "Error"
            )
        }
    }
}
