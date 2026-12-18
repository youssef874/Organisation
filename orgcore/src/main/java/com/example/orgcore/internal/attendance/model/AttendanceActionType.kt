package com.example.orgcore.internal.attendance.model

import androidx.annotation.StringDef

/**
 * Defines every attendance action handled by JSON routing or request execution.
 */
@StringDef(
    AttendanceActionType.CANCEL_ATTENDANCE_REQUEST,
    AttendanceActionType.GET_ATTENDANCE_CONFIGURATION,
    AttendanceActionType.WEEKEND_DAYS,
    AttendanceActionType.STATIC_HOLIDAYS,
    AttendanceActionType.DYNAMIC_HOLIDAYS
)
@Target(AnnotationTarget.TYPE, AnnotationTarget.VALUE_PARAMETER)
annotation class AttendanceActionType {
    companion object {
        /** Action type for cancelling an attendance request. */
        const val CANCEL_ATTENDANCE_REQUEST = "cancel_attendance_request"

        /** Action type for fetching the user's attendance configuration. */
        const val GET_ATTENDANCE_CONFIGURATION = "get_attendance_configuration"

        /** Config action for weekend days. */
        const val WEEKEND_DAYS = "weekend_days"

        /** Config action for recurring static holidays. */
        const val STATIC_HOLIDAYS = "static_holidays"

        /** Config action for year/month dynamic holidays. */
        const val DYNAMIC_HOLIDAYS = "dynamic_holidays"
    }
}
