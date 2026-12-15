package com.organisation.ui.attendance.features.requestoff

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.window.core.layout.WindowSizeClass
import com.organisation.OrganisationPreviews
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.TimePickerTarget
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
 * Adaptive switcher for the Request Day Off-screen.
 *
 * Shows [RequestOffScreenTablet] on expanded-width windows (≥600dp — tablets
 * in either orientation, and wide landscape phones) and in landscape
 * orientation at any width (the two-pane layout suits landscape better, and
 * landscape windows can be narrower than 600dp). [RequestOffScreenPortrait]
 * is shown everywhere else, following the same rule as
 * `AttendanceScreenContent`.
 *
 * This composable collects no state itself: every flow is forwarded by
 * reference to the selected variant, which hands it to the shared collecting
 * wrapper that needs it, keeping each state's recomposition scope limited to
 * its own section.
 *
 * The one exception is the time picker: it is a window dialog rather than an
 * in-layout overlay, so it is hosted here once — above the adaptive switch —
 * instead of inside each variant like the date picker overlay.
 */
@Composable
fun RequestOffScreenContent(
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
    timePickerTarget: StateFlow<TimePickerTarget?>,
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
    onTimeSelected: (LocalTime) -> Unit,
    onDismissTimePicker: () -> Unit,
    onSelectCoverage: (PayCoverageOptionUiModel) -> Unit,
    onReasonChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
) {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpandedWidth = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val isLandscape = LocalConfiguration.current.orientation ==
        Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier.fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background)
    ) {
        if (isExpandedWidth || isLandscape) {
            RequestOffScreenTablet(
                showDatePicker = showDatePicker,
                calendarMonth = calendarMonth,
                calendarDaysMap = calendarDaysMap,
                isCalendarLoading = isCalendarLoading,
                currentDayRecord = currentDayRecord,
                isFormEnabled = isFormEnabled,
                isFormLoading = isFormLoading,
                selectedDuration = selectedDuration,
                startTime = startTime,
                endTime = endTime,
                payCoverageOptions = payCoverageOptions,
                selectedCoverage = selectedCoverage,
                reason = reason,
                isSubmitting = isSubmitting,
                isSubmitEnabled = isSubmitEnabled,
                onBackClick = onBackClick,
                onDaySelected = onDaySelected,
                onCalendarDaySelected = onCalendarDaySelected,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onDismissDatePicker = onDismissDatePicker,
                onSelectDuration = onSelectDuration,
                onClickStartTime = onClickStartTime,
                onClickEndTime = onClickEndTime,
                onSelectCoverage = onSelectCoverage,
                onReasonChange = onReasonChange,
                onSubmitClick = onSubmitClick
            )
        } else {
            RequestOffScreenPortrait(
                showDatePicker = showDatePicker,
                calendarMonth = calendarMonth,
                calendarDaysMap = calendarDaysMap,
                isCalendarLoading = isCalendarLoading,
                currentDayRecord = currentDayRecord,
                isFormEnabled = isFormEnabled,
                isFormLoading = isFormLoading,
                selectedDuration = selectedDuration,
                startTime = startTime,
                endTime = endTime,
                payCoverageOptions = payCoverageOptions,
                selectedCoverage = selectedCoverage,
                reason = reason,
                isSubmitting = isSubmitting,
                isSubmitEnabled = isSubmitEnabled,
                onBackClick = onBackClick,
                onDaySelected = onDaySelected,
                onCalendarDaySelected = onCalendarDaySelected,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onDismissDatePicker = onDismissDatePicker,
                onSelectDuration = onSelectDuration,
                onClickStartTime = onClickStartTime,
                onClickEndTime = onClickEndTime,
                onSelectCoverage = onSelectCoverage,
                onReasonChange = onReasonChange,
                onSubmitClick = onSubmitClick
            )
        }

        RequestOffTimePickerOverlay(
            timePickerTarget = timePickerTarget,
            startTime = startTime,
            endTime = endTime,
            onTimeSelected = onTimeSelected,
            onDismissTimePicker = onDismissTimePicker,
        )
    }
}


@Composable
private fun RequestOffScreenContentPreviewContent(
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
    timePickerTarget: TimePickerTarget? = null,
    payCoverageOptions: List<PayCoverageOptionUiModel> = listOf(
        PayCoverageOptionUiModel.Paid(4),
        PayCoverageOptionUiModel.Unpaid(-1)
    ),
    selectedCoverage: PayCoverageOptionUiModel = PayCoverageOptionUiModel.Paid(4),
    reason: String = "",
    isSubmitting: Boolean = false,
    isSubmitEnabled: Boolean = true,
) {
    RequestOffScreenContent(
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
        timePickerTarget = remember { MutableStateFlow(timePickerTarget) },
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
        onTimeSelected = {},
        onDismissTimePicker = {},
        onSelectCoverage = {},
        onReasonChange = {},
        onSubmitClick = {}
    )
}

@OrganisationPreviews
@Composable
private fun RequestOffContentPaidFullDayPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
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
private fun RequestOffContentPaidPartialDayPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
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
private fun RequestOffContentCalendarOpenPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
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
private fun RequestOffContentCalendarLoadingPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
            showDatePicker = true,
            isCalendarLoading = true,
            isFormLoading = true,
            calendarMonth = LocalDate.of(2026, 9, 1),
            calendarDaysMap = dummyRecords.toAttendanceDayRecordUiStates()
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffContentTimePickerOpenPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
            duration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            timePickerTarget = TimePickerTarget.END,
            reason = "Doctor's appointment came up."
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestOffContentSubmittingPreview() {
    OrganisationTheme {
        RequestOffScreenContentPreviewContent(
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

