package com.organisation.ui.attendance.features.requestoff.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.organisation.LoggerHelper
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverage
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestLeaveEvent
import com.organisation.ui.attendance.features.requestoff.model.TimePickerTarget
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiStates
import com.organisation.ui.common.viewmodel.BaseViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@HiltViewModel(assistedFactory = RequestLeaveViewModel.Factory::class)
class RequestLeaveViewModel @AssistedInject constructor(
    @Assisted private val defaultDay: LocalDate?,
    app: Application,
) : BaseViewModel<RequestLeaveEvent>(app) {

    @AssistedFactory
    interface Factory {
        fun create(defaultDay: LocalDate?): RequestLeaveViewModel
    }

    companion object {
        private const val CLASS_NAME = "RequestLeaveViewModel"
        private const val TAG = "REQUEST_OFF"
        const val STOP_TIMEOUT_MS = 5_000L
        const val FAKE_SUBMIT_DELAY_MS = 1_000L

        fun createRecord(date: LocalDate): AttendanceDayRecordUiState =
            dummyRecords[date]?.toAttendanceDayRecordUiState()
                ?: AttendanceDayRecordUiState(
                    date = date,
                    status = AttendanceUiState.None
                )
    }

    private val initialDay: LocalDate = defaultDay ?: LocalDate.now()

    private val _showDatePicker = MutableStateFlow(false)
    val showDatePicker: StateFlow<Boolean> = _showDatePicker.asStateFlow()

    private val _calendarMonth =
        MutableStateFlow(initialDay.withDayOfMonth(1))
    val calendarMonth: StateFlow<LocalDate> = _calendarMonth.asStateFlow()

    private val _calendarDaysMap =
        MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
    val calendarDaysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>> =
        _calendarDaysMap.asStateFlow()

    private val _isCalendarLoading = MutableStateFlow(false)
    val isCalendarLoading: StateFlow<Boolean> = _isCalendarLoading.asStateFlow()

    private val _currentDayRecord =
        MutableStateFlow<AttendanceDayRecordUiState?>(createRecord(initialDay))
    val currentDayRecord: StateFlow<AttendanceDayRecordUiState?> =
        _currentDayRecord.asStateFlow()

    private val _selectedDuration = MutableStateFlow(LeaveDuration.FULL_DAY)
    val selectedDuration: StateFlow<LeaveDuration> = _selectedDuration.asStateFlow()

    private val _startTime = MutableStateFlow(LocalTime.of(13, 0))
    val startTime: StateFlow<LocalTime> = _startTime.asStateFlow()

    private val _endTime = MutableStateFlow(LocalTime.of(17, 0))
    val endTime: StateFlow<LocalTime> = _endTime.asStateFlow()

    private val _timePickerTarget = MutableStateFlow<TimePickerTarget?>(null)
    val timePickerTarget: StateFlow<TimePickerTarget?> = _timePickerTarget.asStateFlow()

    private val _payCoverageOptions = MutableStateFlow<List<PayCoverageOptionUiModel>>(
        listOf(
            PayCoverageOptionUiModel.Paid(remainingValue = 4),
            PayCoverageOptionUiModel.Unpaid(remainingValue = -1)
        )
    )
    val payCoverageOptions: StateFlow<List<PayCoverageOptionUiModel>> =
        _payCoverageOptions.asStateFlow()

    private val _selectedCoverage =
        MutableStateFlow<PayCoverageOptionUiModel>(PayCoverageOptionUiModel.Paid(4))
    val selectedCoverage: StateFlow<PayCoverageOptionUiModel> =
        _selectedCoverage.asStateFlow()

    private val _reason = MutableStateFlow("")
    val reason: StateFlow<String> = _reason.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _isFormLoading = MutableStateFlow(false)
    val isFormLoading: StateFlow<Boolean> = _isFormLoading.asStateFlow()

    val isFormEnabled: StateFlow<Boolean> = combine(
        _currentDayRecord,
        _isSubmitting
    ) { record, submitting ->
        !submitting && record != null &&
            (record.status is AttendanceUiState.None ||
                record.status is AttendanceUiState.InProgress)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = true
    )

    val isSubmitEnabled: StateFlow<Boolean> = isFormEnabled

    override fun handleEvent(event: RequestLeaveEvent) {
        when (event) {
            RequestLeaveEvent.DateSelectorClicked -> {
                _showDatePicker.update { true }
                _timePickerTarget.update { null }
            }

            is RequestLeaveEvent.CalendarDaySelected ->
                handleCalendarDaySelected(event.record)

            RequestLeaveEvent.PreviousMonth ->
                _calendarMonth.update { it.minusMonths(1) }

            RequestLeaveEvent.NextMonth ->
                _calendarMonth.update { it.plusMonths(1) }

            RequestLeaveEvent.DismissDatePicker ->
                _showDatePicker.update { false }

            is RequestLeaveEvent.DurationSelected ->
                _selectedDuration.update { event.duration }

            RequestLeaveEvent.StartTimeClicked -> {
                _timePickerTarget.update { TimePickerTarget.START }
                _showDatePicker.update { false }
            }

            RequestLeaveEvent.EndTimeClicked -> {
                _timePickerTarget.update { TimePickerTarget.END }
                _showDatePicker.update { false }
            }

            RequestLeaveEvent.DismissTimePicker ->
                _timePickerTarget.update { null }

            is RequestLeaveEvent.TimeSelected ->
                handleTimeSelected(event.time)

            is RequestLeaveEvent.CoverageSelected -> {
                if (event.option.enable) {
                    _selectedCoverage.update { event.option }
                }
            }

            is RequestLeaveEvent.ReasonChanged ->
                _reason.update { event.reason }

            RequestLeaveEvent.SubmitClicked ->
                handleSubmit()
        }
    }

    private fun handleTimeSelected(time: LocalTime) {
        val target = _timePickerTarget.value
        LoggerHelper.logger.d(TAG, "$CLASS_NAME|handleTimeSelected|target: $target, time: $time")

        // The picker only offers times inside the target's bounds, so an
        // out-of-range pick here would be a programming error; ignore it
        // instead of breaking the start < end invariant.
        val isValid = when (target) {
            TimePickerTarget.START -> time.isBefore(_endTime.value)
            TimePickerTarget.END -> time.isAfter(_startTime.value)
            null -> false
        }
        if (isValid) {
            when (target) {
                TimePickerTarget.START -> _startTime.update { time }
                TimePickerTarget.END -> _endTime.update { time }
                null -> Unit
            }
        } else {
            LoggerHelper.logger.w(
                TAG, "$CLASS_NAME|handleTimeSelected|ignoring invalid time: $time for $target"
            )
        }
        _timePickerTarget.update { null }
    }

    private fun handleCalendarDaySelected(record: AttendanceDayRecordUiState) {
        LoggerHelper.logger.d(TAG, "$CLASS_NAME|handleCalendarDaySelected|record: $record")

        _currentDayRecord.update { record }
        _calendarMonth.update { record.date.withDayOfMonth(1) }
        _showDatePicker.update { false }
    }

    private fun handleSubmit() {
        val record = _currentDayRecord.value ?: return
        if (!isFormEnabled.value || _isSubmitting.value) return

        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|handleSubmit|date: ${record.date}, " +
                "duration: ${_selectedDuration.value}, " +
                "start: ${_startTime.value}, end: ${_endTime.value}, " +
                "coverage: ${_selectedCoverage.value.coverage}, reason: ${_reason.value}"
        )

        viewModelScope.launch {
            _isSubmitting.update { true }
            try {
                // TODO: replace with AttendanceRepository submit call.
                delay(FAKE_SUBMIT_DELAY_MS)

                val requestedStatus = when (_selectedCoverage.value.coverage) {
                    PayCoverage.PAID ->
                        if (_selectedDuration.value == LeaveDuration.FULL_DAY)
                            AttendanceUiState.PaidLeave
                        else
                            AttendanceUiState.PaidPartialLeave

                    PayCoverage.UNPAID ->
                        if (_selectedDuration.value == LeaveDuration.FULL_DAY)
                            AttendanceUiState.UnpaidLeave
                        else
                            AttendanceUiState.UnpaidPartialLeave
                }

                val updated = record.copy(
                    status = requestedStatus,
                    requestReason = _reason.value.ifBlank { null }
                )
                _currentDayRecord.update { updated }
                _calendarDaysMap.update { it + (updated.date to updated) }
            } finally {
                _isSubmitting.update { false }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        LoggerHelper.logger.i(TAG, "$CLASS_NAME|onCleared")
    }
}
