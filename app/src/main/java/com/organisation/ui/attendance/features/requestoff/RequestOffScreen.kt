package com.organisation.ui.attendance.features.requestoff

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.ui.attendance.features.requestoff.model.RequestLeaveEvent
import com.organisation.ui.attendance.features.requestoff.viewmodel.RequestLeaveViewModel
import java.time.LocalDate

/**
 * Stateful Request Day Off-screen.
 *
 * Production callers omit [viewModel] and Hilt creates it via the assisted
 * factory using [defaultDay]. Tests may supply their own [viewModel]
 * instance — in that case this screen's [defaultDay] argument is ignored
 * (it only feeds the default value) and the day must be set on the
 * ViewModel itself.
 */
@Composable
fun RequestOffScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    defaultDay: LocalDate? = null,
    viewModel: RequestLeaveViewModel =
        hiltViewModel<RequestLeaveViewModel, RequestLeaveViewModel.Factory>(
            creationCallback = { factory -> factory.create(defaultDay) }
        ),
) {
    val isFormEnabled by viewModel.isFormEnabled.collectAsStateWithLifecycle()
    val isFormLoading by viewModel.isFormLoading.collectAsStateWithLifecycle()

    RequestOffScreenContent(
        modifier = modifier,
        showDatePicker = viewModel.showDatePicker,
        calendarMonth = viewModel.calendarMonth,
        calendarDaysMap = viewModel.calendarDaysMap,
        isCalendarLoading = viewModel.isCalendarLoading,
        currentDayRecord = viewModel.currentDayRecord,
        isFormEnabled = isFormEnabled,
        isFormLoading = isFormLoading,
        selectedDuration = viewModel.selectedDuration,
        startTime = viewModel.startTime,
        endTime = viewModel.endTime,
        timePickerTarget = viewModel.timePickerTarget,
        payCoverageOptions = viewModel.payCoverageOptions,
        selectedCoverage = viewModel.selectedCoverage,
        reason = viewModel.reason,
        isSubmitting = viewModel.isSubmitting,
        isSubmitEnabled = viewModel.isSubmitEnabled,
        onBackClick = onBackClick,
        onDaySelected = { viewModel.onEvent(RequestLeaveEvent.DateSelectorClicked) },
        onCalendarDaySelected = {
            viewModel.onEvent(RequestLeaveEvent.CalendarDaySelected(it))
        },
        onPreviousMonth = { viewModel.onEvent(RequestLeaveEvent.PreviousMonth) },
        onNextMonth = { viewModel.onEvent(RequestLeaveEvent.NextMonth) },
        onDismissDatePicker = { viewModel.onEvent(RequestLeaveEvent.DismissDatePicker) },
        onSelectDuration = {
            viewModel.onEvent(RequestLeaveEvent.DurationSelected(it))
        },
        onClickStartTime = { viewModel.onEvent(RequestLeaveEvent.StartTimeClicked) },
        onClickEndTime = { viewModel.onEvent(RequestLeaveEvent.EndTimeClicked) },
        onTimeSelected = { viewModel.onEvent(RequestLeaveEvent.TimeSelected(it)) },
        onDismissTimePicker = { viewModel.onEvent(RequestLeaveEvent.DismissTimePicker) },
        onSelectCoverage = {
            viewModel.onEvent(RequestLeaveEvent.CoverageSelected(it))
        },
        onReasonChange = { viewModel.onEvent(RequestLeaveEvent.ReasonChanged(it)) },
        onSubmitClick = { viewModel.onEvent(RequestLeaveEvent.SubmitClicked) },
    )
}
