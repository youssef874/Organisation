package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.attendance.decoder.AttendanceConfigCodecs
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.processor.CancelAttendanceRequestJsonProcessor
import com.example.orgcore.internal.commun.model.FeatureType

/**
 * Composition root for the JSON router and all leaf processors.
 */
internal object JsonProcessorProvider {

    val appJsonCodec: JsonCodec<Any> by lazy {
        val routes: Map<RouteKey, () -> JsonProcessor<*>> = mapOf(
            RouteKey(FeatureType.ATTENDANCE, AttendanceActionType.WEEKEND_DAYS) to
                { AttendanceConfigCodecs.weekendDays() },
            RouteKey(FeatureType.ATTENDANCE, AttendanceActionType.STATIC_HOLIDAYS) to
                { AttendanceConfigCodecs.staticHolidays() },
            RouteKey(FeatureType.ATTENDANCE, AttendanceActionType.DYNAMIC_HOLIDAYS) to
                { AttendanceConfigCodecs.dynamicHolidays() },
            RouteKey(FeatureType.ATTENDANCE, AttendanceActionType.CANCEL_ATTENDANCE_REQUEST) to
                { CancelAttendanceRequestJsonProcessor() }
        )
        AppJsonCodec(routes)
    }
}
