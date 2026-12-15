package com.organisation.ui.attendance.features.requestoff.model

import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import java.time.LocalTime

sealed class RequestLeaveEvent {
    data object DateSelectorClicked : RequestLeaveEvent()
    data class CalendarDaySelected(val record: AttendanceDayRecordUiState) : RequestLeaveEvent()
    data object PreviousMonth : RequestLeaveEvent()
    data object NextMonth : RequestLeaveEvent()
    data object DismissDatePicker : RequestLeaveEvent()

    data class DurationSelected(val duration: LeaveDuration) : RequestLeaveEvent()
    data object StartTimeClicked : RequestLeaveEvent()
    data object EndTimeClicked : RequestLeaveEvent()
    data object DismissTimePicker : RequestLeaveEvent()
    data class TimeSelected(val time: LocalTime) : RequestLeaveEvent()

    data class CoverageSelected(val option: PayCoverageOptionUiModel) : RequestLeaveEvent()
    data class ReasonChanged(val reason: String) : RequestLeaveEvent()

    data object SubmitClicked : RequestLeaveEvent()
}
