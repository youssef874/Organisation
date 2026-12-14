package com.organisation.ui.attendance.features.requestoff

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
 * Tablet layout for the Request Day Off-screen.
 *
 * Below the top bar the screen is split into two equal panes divided by a
 * [VerticalDivider]:
 * - Left pane: date selector + selected day info, with the submit button
 *   pinned to the bottom of the pane.
 * - Right pane: duration, pay coverage and reason.
 *
 * Like [RequestOffScreenPortrait] this composable receives every piece of
 * state as a [StateFlow] but never collects any of them itself — each flow
 * is forwarded to the shared collecting wrapper in
 * `RequestOffScreenWrappers.kt` that actually needs it. [isFormEnabled] and
 * [isFormLoading] are the exceptions: they gate the whole form, so they are
 * plain [Boolean]s.
 *
 * The date picker is shown as a centered overlay over the whole screen,
 * same as in Portrait, but width-capped: the monthly calendar's square
 * day cells would otherwise grow huge (and overflow the screen height)
 * at tablet width.
 */
@Composable
fun RequestOffScreenTablet(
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
            .testTag(RequestOffTestTags.TABLET_SCREEN),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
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
                }

                VerticalDivider()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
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
                }
            }
        }

        RequestOffDatePickerOverlay(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 600.dp),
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


@Preview(name = "Tablet", device = "spec:width=1280dp,height=800dp,dpi=240", showSystemUi = true)
@Preview(
    name = "Tablet Dark",
    device = "spec:width=1280dp,height=800dp,dpi=240",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showSystemUi = true
)
annotation class RequestOffTabletPreviews

@Composable
private fun RequestOffScreenTabletPreviewContent(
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
    RequestOffScreenTablet(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletNoDaySelectedPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
            currentDayRecord = null,
            isSubmitEnabled = false
        )
    }
}

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletCalendarOpenPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletCalendarLoadingPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
            showDatePicker = true,
            isCalendarLoading = true,
            calendarMonth = LocalDate.of(2026, 9, 1),
            calendarDaysMap = dummyRecords.toAttendanceDayRecordUiStates()
        )
    }
}

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletPaidFullDayPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletPaidPartialDayPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletPaidFullDayExhaustedPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletPaidPartialDayExhaustedPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletUnpaidOnlyFullDayPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletUnpaidOnlyPartialDayPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletLockedDayPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
            currentDayRecord = AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.PaidLeave
            ),
            isFormEnabled = false,
            isSubmitEnabled = false
        )
    }
}

@RequestOffTabletPreviews
@Composable
private fun RequestOffTabletSubmittingPreview() {
    OrganisationTheme {
        RequestOffScreenTabletPreviewContent(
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

