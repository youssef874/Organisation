package com.organisation.domaine.attendance.model

enum class AttendanceStatus {
    Present, Absent, PaidLeave, PaidPartialLeave, UnpaidLeave, UnpaidPartialLeave,
    Holiday, PersonalHoliday, None, InProgress, Weekend
}
