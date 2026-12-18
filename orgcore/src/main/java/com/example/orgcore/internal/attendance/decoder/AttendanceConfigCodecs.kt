package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.commun.processor.JsonCodec

/**
 * Typed factories for attendance configuration codecs.
 *
 * Shared by the JSON router and DataStore wiring so codec selection has one
 * definition and fresh leaf codecs can be created on demand.
 */
internal object AttendanceConfigCodecs {

    fun weekendDays(): JsonCodec<Set<@WeekendDay Int>> = WeekendDaysCodec()

    fun staticHolidays(): JsonCodec<List<HolidayDetail>> = StaticHolidaysCodec()

    fun dynamicHolidays(): JsonCodec<Map<Int, Map<Int, List<HolidayDetail>>>> =
        DynamicHolidaysCodec()
}
