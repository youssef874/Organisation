package com.organisation.domaine.attendance

import com.organisation.domaine.attendance.model.AttendanceRecord
import com.organisation.domaine.attendance.model.AttendanceStatus
import com.organisation.ui.attendance.model.AttendanceStat
import com.organisation.ui.theme.AppAbsentColor
import com.organisation.ui.theme.AppLeaveColor
import com.organisation.ui.theme.AppPendingColor
import com.organisation.ui.theme.AppPresentColor
import java.time.LocalDate

val sampleStats = listOf(
    AttendanceStat("18", "PRESENT", AppPresentColor),
    AttendanceStat("2", "ABSENT", AppAbsentColor),
    AttendanceStat("3", "OFF DAYS", AppLeaveColor),
    AttendanceStat("1", "IN PROGRESS", AppPendingColor)
)

val dummyRecords = mapOf(
    LocalDate.of(2026, 9, 1) to
            AttendanceRecord(
                id = 1L,
                date = LocalDate.of(2026, 9, 1),
                status = AttendanceStatus.Holiday
            ),
    LocalDate.of(2026, 9, 2) to
            AttendanceRecord(
                id = 2L,
                date = LocalDate.of(2026, 9, 2),
                status = AttendanceStatus.Holiday
            ),
    LocalDate.of(2026, 9, 3) to
            AttendanceRecord(
                id = 3L,
                date = LocalDate.of(2026, 9, 3),
                checkIn = "09:00",
                checkOut = "17:30",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026, 9, 4) to
            AttendanceRecord(
                id = 4L,
                date = LocalDate.of(2026, 9, 4),
                checkIn = "08:55",
                checkOut = "18:00",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026, 9, 5) to
            AttendanceRecord(
                id = 5L,
                date = LocalDate.of(2026, 9, 5),
                status = AttendanceStatus.Absent
            ),
    LocalDate.of(2026, 9, 6) to
            AttendanceRecord(
                id = 6L,
                date = LocalDate.of(2026, 9, 6),
                checkIn = "09:10",
                checkOut = null,
                status = AttendanceStatus.PaidPartialLeave,
                requestReason = "Doctor Appointment"
    ),
    LocalDate.of(2026, 9, 7) to AttendanceRecord(
        id = 7L,
        date = LocalDate.of(2026, 9, 7),
        status = AttendanceStatus.None,
        requestReason = "Vacation Request"
    ),
    LocalDate.of(2026, 9, 8) to
            AttendanceRecord(
                id = 8L,
                date = LocalDate.of(2026, 9, 8),
                status = AttendanceStatus.Holiday
            ),
    LocalDate.of(2026, 9, 9) to
            AttendanceRecord(
                id = 9L,
                date = LocalDate.of(2026, 9, 9),
                status = AttendanceStatus.Holiday
            ),
    LocalDate.of(2026, 9, 10) to
            AttendanceRecord(
                id = 10L,
                date = LocalDate.of(2026, 9, 10),
                checkIn = "08:45",
                checkOut = "17:15",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026, 9, 11) to
            AttendanceRecord(
                id = 11L,
                date = LocalDate.of(2026, 9, 11),
                checkIn = "09:00",
                checkOut = "17:30",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026, 9, 24) to
            AttendanceRecord(
                id = 24L,
                date = LocalDate.of(2026, 9, 24),
                checkIn = "09:00",
                checkOut = "17:30",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026,9,25) to
            AttendanceRecord(
                id = 25L,
                date = LocalDate.of(2026, 9, 25),
                checkIn = "08:55",
                checkOut = "18:00",
                status = AttendanceStatus.Present
            ),
    LocalDate.of(2026,9,26) to
            AttendanceRecord(
                id = 26L,
                date = LocalDate.of(2026, 9, 26),
                checkIn = null,
                checkOut = null,
                status = AttendanceStatus.Absent
            ),
    LocalDate.of(2026,9,27) to
            AttendanceRecord(
                id = 27L,
                date = LocalDate.of(2026, 9, 27),
                checkIn = "09:10",
                checkOut = null,
                status = AttendanceStatus.PaidPartialLeave,
                requestReason = "Family Event"
            ),
    LocalDate.of(2026,9,28) to
            AttendanceRecord(
                id = 28L,
                date = LocalDate.of(2026, 9, 28),
                checkIn = null,
                checkOut = null,
                status = AttendanceStatus.None,
                requestReason = "Personal Leave"
            ),
    LocalDate.of(2026,9,29) to
            AttendanceRecord(
                id = 29L,
                date = LocalDate.of(2026, 9, 29),
                checkIn = null,
                checkOut = null,
                status = AttendanceStatus.Holiday
            ),
    LocalDate.of(2026,9,30) to
            AttendanceRecord(
                id = 30L,
                date = LocalDate.of(2026, 9, 30),
                checkIn = null,
                checkOut = null,
                status = AttendanceStatus.Holiday
            )
)
