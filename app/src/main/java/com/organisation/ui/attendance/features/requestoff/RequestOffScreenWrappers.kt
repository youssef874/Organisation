package com.organisation.ui.attendance.features.requestoff

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.R
import com.organisation.ui.attendance.component.AttendanceMonthlyCalendar
import com.organisation.ui.attendance.features.requestoff.components.LeaveDurationSection
import com.organisation.ui.attendance.features.requestoff.components.LeaveReasonInput
import com.organisation.ui.attendance.features.requestoff.components.LeaveRequestButton
import com.organisation.ui.attendance.features.requestoff.components.PayCoverageSection
import com.organisation.ui.attendance.features.requestoff.components.RequestLeaveTopBar
import com.organisation.ui.attendance.features.requestoff.components.SelectedDayInfoCard
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.TimePickerTarget
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.components.DateSelectorField
import com.organisation.ui.common.components.OrgTimePickerDialog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.LocalTime

/**
 * Collecting wrappers shared by the Request Day Off screens (Portrait and
 * Tablet). Each wrapper receives its state as a [StateFlow] and collects only
 * the flows its leaf composable needs, keeping the recomposition scope of
 * every piece of state limited to the section that requested it.
 */

@Composable
internal fun RequestOffTopBar(
    modifier: Modifier = Modifier,
    isSubmitting: StateFlow<Boolean>,
    onBackClick: () -> Unit,
) {
    val submitting by isSubmitting.collectAsStateWithLifecycle()
    RequestLeaveTopBar(
        modifier = modifier,
        onBackClick = onBackClick,
        isBackEnabled = !submitting
    )
}

@Composable
internal fun RequestOffDateSelectorField(
    modifier: Modifier = Modifier,
    currentDayRecord: StateFlow<AttendanceDayRecordUiState?>,
    isLoading: Boolean = false,
    onDaySelected: () -> Unit,
) {
    val record by currentDayRecord.collectAsStateWithLifecycle()
    DateSelectorField(
        modifier = modifier,
        selectedDate = record?.date,
        enabled = true,
        isLoading = isLoading,
        onClick = onDaySelected
    )
}

@Composable
internal fun RequestOffSelectedDayInfoCard(
    modifier: Modifier = Modifier,
    currentDayRecord: StateFlow<AttendanceDayRecordUiState?>,
    isLoading: Boolean = false,
) {
    val record by currentDayRecord.collectAsStateWithLifecycle()
    SelectedDayInfoCard(
        modifier = modifier,
        dayRecord = record,
        isLoading = isLoading
    )
}

@Composable
internal fun RequestOffLeaveDurationSection(
    modifier: Modifier = Modifier,
    selectedDuration: StateFlow<LeaveDuration>,
    startTime: StateFlow<LocalTime>,
    endTime: StateFlow<LocalTime>,
    isFormEnabled: Boolean,
    isLoading: Boolean = false,
    onSelectDuration: (LeaveDuration) -> Unit,
    onClickStartTime: () -> Unit,
    onClickEndTime: () -> Unit,
) {
    val duration by selectedDuration.collectAsStateWithLifecycle()
    val start by startTime.collectAsStateWithLifecycle()
    val end by endTime.collectAsStateWithLifecycle()
    LeaveDurationSection(
        modifier = modifier,
        selectedDuration = duration,
        startTime = start,
        endTime = end,
        enabled = isFormEnabled,
        isLoading = isLoading,
        onSelectDuration = onSelectDuration,
        onClickStartTime = onClickStartTime,
        onClickEndTime = onClickEndTime
    )
}

@Composable
internal fun RequestOffPayCoverageSection(
    modifier: Modifier = Modifier,
    selectedDuration: StateFlow<LeaveDuration>,
    payCoverageOptions: StateFlow<List<PayCoverageOptionUiModel>>,
    selectedCoverage: StateFlow<PayCoverageOptionUiModel>,
    isFormEnabled: Boolean,
    isLoading: Boolean = false,
    onSelectCoverage: (PayCoverageOptionUiModel) -> Unit,
) {
    val duration by selectedDuration.collectAsStateWithLifecycle()
    val options by payCoverageOptions.collectAsStateWithLifecycle()
    PayCoverageSection(
        modifier = modifier,
        duration = duration,
        options = options,
        selectedCoverage = selectedCoverage,
        enabled = isFormEnabled,
        isLoading = isLoading,
        onSelectCoverage = onSelectCoverage
    )
}

@Composable
internal fun RequestOffLeaveReasonInput(
    modifier: Modifier = Modifier,
    reason: StateFlow<String>,
    isFormEnabled: Boolean,
    isLoading: Boolean = false,
    onReasonChange: (String) -> Unit,
) {
    val reasonText by reason.collectAsStateWithLifecycle()
    LeaveReasonInput(
        modifier = modifier,
        reason = reasonText,
        enabled = isFormEnabled,
        isLoading = isLoading,
        onReasonChange = onReasonChange
    )
}

@Composable
internal fun RequestOffLeaveRequestButton(
    modifier: Modifier = Modifier,
    isSubmitting: StateFlow<Boolean>,
    isSubmitEnabled: StateFlow<Boolean>,
    isFormEnabled: Boolean,
    isLoading: Boolean = false,
    onSubmitClick: () -> Unit,
) {
    val submitting by isSubmitting.collectAsStateWithLifecycle()
    val submitEnabled by isSubmitEnabled.collectAsStateWithLifecycle()
    LeaveRequestButton(
        modifier = modifier,
        isEnabled = submitEnabled && isFormEnabled,
        isSubmitting = submitting,
        isLoading = isLoading,
        onClick = onSubmitClick
    )
}

@Composable
internal fun RequestOffDatePickerOverlay(
    modifier: Modifier = Modifier,
    showDatePicker: StateFlow<Boolean>,
    calendarMonth: StateFlow<LocalDate>,
    calendarDaysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>>,
    isCalendarLoading: StateFlow<Boolean>,
    currentDayRecord: StateFlow<AttendanceDayRecordUiState?>,
    onCalendarDaySelected: (AttendanceDayRecordUiState) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDismissDatePicker: () -> Unit,
) {
    val show by showDatePicker.collectAsStateWithLifecycle()
    if (!show) return
    val record by currentDayRecord.collectAsStateWithLifecycle()
    val fallbackRecord = remember(record) {
        MutableStateFlow(
            record ?: AttendanceDayRecordUiState(
                id = LocalDate.now().toEpochDay(),
                date = LocalDate.now(),
                status = AttendanceUiState.None
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismissDatePicker
            ),
        contentAlignment = Alignment.Center
    ) {
        AttendanceMonthlyCalendar(
            modifier = modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            month = calendarMonth,
            currentDay = fallbackRecord,
            daysMap = calendarDaysMap,
            isLoading = isCalendarLoading,
            onRecordClick = onCalendarDaySelected,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )
    }
}

/**
 * Time picker dialog for the partial-day start/end fields.
 *
 * Unlike the date picker overlay — an in-layout box that each variant hosts
 * and sizes itself — the time picker is a window dialog, so it is hosted
 * once by `RequestOffScreenContent` above the adaptive switch.
 *
 * The strict start < end rule is translated here into the picker's
 * inclusive bounds: the start picker may not reach the end time and the
 * end picker may not reach back to the start time.
 */
@Composable
internal fun RequestOffTimePickerOverlay(
    timePickerTarget: StateFlow<TimePickerTarget?>,
    startTime: StateFlow<LocalTime>,
    endTime: StateFlow<LocalTime>,
    onTimeSelected: (LocalTime) -> Unit,
    onDismissTimePicker: () -> Unit,
) {
    val targetState by timePickerTarget.collectAsStateWithLifecycle()
    val target = targetState ?: return
    val start by startTime.collectAsStateWithLifecycle()
    val end by endTime.collectAsStateWithLifecycle()

    // Fresh dialog state per field, so spinning one wheel never leaks into
    // the other field's opening position.
    key(target) {
        when (target) {
            TimePickerTarget.START -> OrgTimePickerDialog(
                title = stringResource(R.string.select_start_time_label),
                initialTime = start,
                maxTime = end.minusMinutes(1),
                onConfirm = onTimeSelected,
                onDismiss = onDismissTimePicker,
            )

            TimePickerTarget.END -> OrgTimePickerDialog(
                title = stringResource(R.string.select_end_time_label),
                initialTime = end,
                minTime = start.plusMinutes(1),
                onConfirm = onTimeSelected,
                onDismiss = onDismissTimePicker,
            )
        }
    }
}
