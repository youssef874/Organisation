package com.organisation.domaine.attendance.model

import java.time.LocalDate

data class AttendanceRecord(
    val id: Long,
    val date: LocalDate = LocalDate.now(),
    val checkIn: String? = null,
    val checkOut: String? = null,
    val status: AttendanceStatus,
    val requestReason: String? = null,
    val requestedStatus: AttendanceStatus? = null
)
