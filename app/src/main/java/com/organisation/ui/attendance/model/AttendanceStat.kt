package com.organisation.ui.attendance.model

import androidx.compose.ui.graphics.Color

data class AttendanceStat(
    val value: String,
    val label: String = "",
    val valueColor: Color = Color.Black,
    val attendanceStatus: AttendanceUiState = AttendanceUiState.None
)
