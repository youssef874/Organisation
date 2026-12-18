package com.example.orgcore.internal.attendance.model

import androidx.annotation.IntDef

@IntDef(
    WeekendDay.MONDAY,
    WeekendDay.TUESDAY,
    WeekendDay.WEDNESDAY,
    WeekendDay.THURSDAY,
    WeekendDay.FRIDAY,
    WeekendDay.SATURDAY,
    WeekendDay.SUNDAY
)
@Target(AnnotationTarget.TYPE, AnnotationTarget.VALUE_PARAMETER)
annotation class WeekendDay {
    companion object {
        const val MONDAY = 1001
        const val TUESDAY = 1002
        const val WEDNESDAY = 1003
        const val THURSDAY = 1004
        const val FRIDAY = 1005
        const val SATURDAY = 1006
        const val SUNDAY = 1007
    }
}
