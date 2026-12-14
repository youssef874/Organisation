package com.organisation.ui.attendance.features.requestoff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiStates
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/**
 * Portrait layout for the Request Day Off-screen.
 *
 * This composable receives every piece of state as a [StateFlow] but never
 * collects any of them itself. Each flow is forwarded to the small private
 * wrapper composable below that actually needs it, and only that wrapper
 * collects it — so a change to one piece of state recomposes only the
 * section that requested it instead of the whole screen.
 *
 * The exceptions are [isFormEnabled] and [isFormLoading]: they gate the
 * whole form, so they are plain [Boolean]s — wrapping them in flows would
 * recompose every section anyway.
 */
@Composable
fun RequestOffScreenPortrait(
    modifier: Modifier = Modifier,
    showDatePicker: StateFlow<Boolean>,
    calendarMonth: StateFlow<LocalDate>,
    calendarDaysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>>,
    isCalendarLoading: StateFlow<Boolean>,
    currentDayRecord: StateFlow<AttendanceDayRecordUiState?>,
    isFormEnabled: Boolean = true,
    isFormLoading: Boolean = false,
    selectedDuration: StateFlow<LeaveDuration>,
    startTime: StateFlow<LocalTime>,
    endTime: StateFlow<LocalTime>,
    payCoverageOptions: StateFlow<List<PayCoverageOptionUiModel>>,
    selectedCoverage: StateFlow<PayCoverageOptionUiModel>,
    reason: StateFlow<String>,
    isSubmitting: StateFlow<Boolean>,
    isSubmitEnabled: StateFlow<Boolean>,
    onBackClick: () -> Unit,
    onDaySelected: () -> Unit,
    onCalendarDaySelected: (AttendanceDayRecordUiState) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDismissDatePicker: () -> Unit,
    onSelectDuration: (LeaveDuration) -> Unit,
    onClickStartTime: () -> Unit,
    onClickEndTime: () -> Unit,
    onSelectCoverage: (PayCoverageOptionUiModel) -> Unit,
    onReasonChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(RequestOffTestTags.PORTRAIT_SCREEN),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = MaterialTheme.colorScheme.background),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RequestOffTopBar(
                modifier = Modifier.testTag(RequestOffTestTags.TOP_BAR),
                isSubmitting = isSubmitting,
                onBackClick = onBackClick
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                RequestOffDateSelectorField(
                    modifier = Modifier.testTag(RequestOffTestTags.DATE_SELECTOR_FIELD),
                    currentDayRecord = currentDayRecord,
                    isLoading = isFormLoading,
                    onDaySelected = onDaySelected
                )
                RequestOffSelectedDayInfoCard(
                    modifier = Modifier.testTag(RequestOffTestTags.SELECTED_DAY_INFO_CARD),
                    currentDayRecord = currentDayRecord,
                    isLoading = isFormLoading
                )
                RequestOffLeaveDurationSection(
                    modifier = Modifier.testTag(RequestOffTestTags.LEAVE_DURATION_SECTION),
                    selectedDuration = selectedDuration,
                    startTime = startTime,
                    endTime = endTime,
                    isFormEnabled = isFormEnabled,
                    isLoading = isFormLoading,
                    onSelectDuration = onSelectDuration,
                    onClickStartTime = onClickStartTime,
                    onClickEndTime = onClickEndTime
                )
                RequestOffPayCoverageSection(
                    modifier = Modifier.testTag(RequestOffTestTags.PAY_COVERAGE_SECTION),
                    selectedDuration = selectedDuration,
                    payCoverageOptions = payCoverageOptions,
                    selectedCoverage = selectedCoverage,
                    isFormEnabled = isFormEnabled,
                    isLoading = isFormLoading,
                    onSelectCoverage = onSelectCoverage
                )
                RequestOffLeaveReasonInput(
                    modifier = Modifier.testTag(RequestOffTestTags.LEAVE_REASON_INPUT),
                    reason = reason,
                    isFormEnabled = isFormEnabled,
                    isLoading = isFormLoading,
                    onReasonChange = onReasonChange
                )
            }

            RequestOffLeaveRequestButton(
                modifier = Modifier.testTag(RequestOffTestTags.SUBMIT_BUTTON),
                isSubmitting = isSubmitting,
                isSubmitEnabled = isSubmitEnabled,
                isFormEnabled = isFormEnabled,
                isLoading = isFormLoading,
                onSubmitClick = onSubmitClick
            )
        }

        RequestOffDatePickerOverlay(
            modifier = Modifier.padding(16.dp),
            showDatePicker = showDatePicker,
            calendarMonth = calendarMonth,
            calendarDaysMap = calendarDaysMap,
            isCalendarLoading = isCalendarLoading,
            currentDayRecord = currentDayRecord,
            onCalendarDaySelected = onCalendarDaySelected,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onDismissDatePicker = onDismissDatePicker
        )
    }
}


@Composable
private fun RequestOffScreenPortraitPreviewContent(
    showDatePicker: Boolean = false,
    calendarMonth: LocalDate = LocalDate.now().withDayOfMonth(1),
    calendarDaysMap: Map<LocalDate, AttendanceDayRecordUiState> = emptyMap(),
    isCalendarLoading: Boolean = false,
    currentDayRecord: AttendanceDayRecordUiState? = AttendanceDayRecordUiState(
        date = LocalDate.of(2025, 6, 23),
        status = AttendanceUiState.None
    ),
    isFormEnabled: Boolean = true,
    isFormLoading: Boolean = false,
    duration: LeaveDuration = LeaveDuration.FULL_DAY,
    startTime: LocalTime = LocalTime.of(13, 0),
    endTime: LocalTime = LocalTime.of(17, 0),
    payCoverageOptions: List<PayCoverageOptionUiModel> = listOf(
        PayCoverageOptionUiModel.Paid(4),
        PayCoverageOptionUiModel.Unpaid(-1)
    ),
    selectedCoverage: PayCoverageOptionUiModel = PayCoverageOptionUiModel.Paid(4),
    reason: String = "",
    isSubmitting: Boolean = false,
    isSubmitEnabled: Boolean = true,
) {
    RequestOffScreenPortrait(
        showDatePicker = remember { MutableStateFlow(showDatePicker) },
        calendarMonth = remember { MutableStateFlow(calendarMonth) },
        calendarDaysMap = remember { MutableStateFlow(calendarDaysMap) },
        isCalendarLoading = remember { MutableStateFlow(isCalendarLoading) },
        currentDayRecord = remember { MutableStateFlow(currentDayRecord) },
        isFormEnabled = isFormEnabled,
        isFormLoading = isFormLoading,
        selectedDuration = remember { MutableStateFlow(duration) },
        startTime = remember { MutableStateFlow(startTime) },
        endTime = remember { MutableStateFlow(endTime) },
        payCoverageOptions = remember { MutableStateFlow(payCoverageOptions) },
        selectedCoverage = remember { MutableStateFlow(selectedCoverage) },
        reason = remember { MutableStateFlow(reason) },
        isSubmitting = remember { MutableStateFlow(isSubmitting) },
        isSubmitEnabled = remember { MutableStateFlow(isSubmitEnabled) },
        onBackClick = {},
        onDaySelected = {},
        onCalendarDaySelected = {},
        onPreviousMonth = {},
        onNextMonth = {},
        onDismissDatePicker = {},
        onSelectDuration = {},
        onClickStartTime = {},
        onClickEndTime = {},
        onSelectCoverage = {},
        onReasonChange = {},
        onSubmitClick = {}
    )
}

@OrganisationPreviews
@Composable
private fun RequestOffNoDaySelectedPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = null,
            isSubmitEnabled = false
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffCalendarOpenPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            showDatePicker = true,
            calendarMonth = LocalDate.of(2026, 9, 1),
            calendarDaysMap = dummyRecords.toAttendanceDayRecordUiStates(),
            currentDayRecord = dummyRecords
                .getValue(LocalDate.of(2026, 9, 2))
                .toAttendanceDayRecordUiState(),
            reason = "Family event out of town."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffCalendarLoadingPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            showDatePicker = true,
            isCalendarLoading = true,
            calendarMonth = LocalDate.of(2026, 9, 1),
            calendarDaysMap = dummyRecords.toAttendanceDayRecordUiStates()
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffPaidFullDayPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.None
            ),
            duration = LeaveDuration.FULL_DAY,
            selectedCoverage = PayCoverageOptionUiModel.Paid(4),
            reason = "Family event out of town."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffPaidPartialDayPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 5),
                status = AttendanceUiState.InProgress,
                checkIn = "08:41 AM",
                hoursLogged = Duration.ofHours(4).plusMinutes(12)
            ),
            duration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            payCoverageOptions = listOf(
                PayCoverageOptionUiModel.Paid(6),
                PayCoverageOptionUiModel.Unpaid(-1)
            ),
            selectedCoverage = PayCoverageOptionUiModel.Paid(6),
            reason = "Doctor's appointment came up."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffPaidFullDayExhaustedPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.None
            ),
            duration = LeaveDuration.FULL_DAY,
            payCoverageOptions = listOf(
                PayCoverageOptionUiModel.Paid(0),
                PayCoverageOptionUiModel.Unpaid(-2)
            ),
            selectedCoverage = PayCoverageOptionUiModel.Unpaid(-2),
            reason = "Personal errand."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffPaidPartialDayExhaustedPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 5),
                status = AttendanceUiState.InProgress,
                checkIn = "08:41 AM",
                hoursLogged = Duration.ofHours(4).plusMinutes(12)
            ),
            duration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(14, 0),
            endTime = LocalTime.of(17, 0),
            payCoverageOptions = listOf(
                PayCoverageOptionUiModel.Paid(0),
                PayCoverageOptionUiModel.Unpaid(-2)
            ),
            selectedCoverage = PayCoverageOptionUiModel.Unpaid(-2),
            reason = "Afternoon appointment."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffUnpaidOnlyFullDayPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.None
            ),
            duration = LeaveDuration.FULL_DAY,
            payCoverageOptions = listOf(PayCoverageOptionUiModel.Unpaid(-2)),
            selectedCoverage = PayCoverageOptionUiModel.Unpaid(-2),
            reason = "Unpaid leave request."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffUnpaidOnlyPartialDayPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 5),
                status = AttendanceUiState.InProgress,
                checkIn = "08:41 AM",
                hoursLogged = Duration.ofHours(4).plusMinutes(12)
            ),
            duration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(15, 0),
            endTime = LocalTime.of(17, 0),
            payCoverageOptions = listOf(PayCoverageOptionUiModel.Unpaid(-2)),
            selectedCoverage = PayCoverageOptionUiModel.Unpaid(-2),
            reason = "Leaving two hours early."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffLockedDayPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.PaidLeave
            ),
            isFormEnabled = false,
            isSubmitEnabled = false
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffSubmittingPreview() {
    OrganisationTheme {
        RequestOffScreenPortraitPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.None
            ),
            isFormEnabled = false,
            reason = "Family event out of town.",
            isSubmitting = true,
            isSubmitEnabled = false
        )
    }
}

