package com.organisation.ui.attendance.model

sealed class AttendanceEvent {
    data class NewDaySelected(val record: AttendanceDayRecordUiState) : AttendanceEvent()
    data class FilterRecordsBy(val status: AttendanceUiState) : AttendanceEvent()

    data object NextPeriod : AttendanceEvent()

    data object PreviousPeriod : AttendanceEvent()

    data class OnOrientationChanges(val newMode: CalenderDisplayMode) : AttendanceEvent()

    data object RequestOff : AttendanceEvent()
    data object CancelRequest : AttendanceEvent()
}
