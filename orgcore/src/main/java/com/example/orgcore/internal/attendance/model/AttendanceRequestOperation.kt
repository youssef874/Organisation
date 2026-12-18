package com.example.orgcore.internal.attendance.model

import com.example.orgcore.internal.commun.model.FeatureType
import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestPriority

internal abstract class AttendanceRequestOperation(
    override val featureType: @FeatureType String = FeatureType.ATTENDANCE,
    val serverAccountId: String
) : RequestOperation

internal data class CancelAttendanceRequestOperation(
    override val actionType: String = AttendanceActionType.CANCEL_ATTENDANCE_REQUEST,
    override val priority: Int = RequestPriority.PRIORITY_HIGH,
    val accountId: String,
    val date: Long,
) : AttendanceRequestOperation(
    serverAccountId = accountId
)
