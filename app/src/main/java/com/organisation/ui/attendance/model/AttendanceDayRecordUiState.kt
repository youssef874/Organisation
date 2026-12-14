package com.organisation.ui.attendance.model

import androidx.compose.runtime.Immutable
import com.organisation.domaine.attendance.model.AttendanceStatus
import java.time.Duration
import java.time.LocalDate

@Immutable
data class AttendanceDayRecordUiState(
    val id: Long = 0L,
    val date: LocalDate,
    val status: AttendanceUiState,
    val checkIn: String? = null,
    val checkOut: String? = null,
    val hoursLogged: Duration? = null,
    val requestReason: String? = null,
    val requestedStatus: AttendanceStatus? = null,
    val enable: Boolean = true
)
