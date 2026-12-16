package com.organisation.ui.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.domaine.attendance.sampleStats
import com.organisation.ui.attendance.component.AttendanceActionButtons
import com.organisation.ui.attendance.component.AttendanceRequestItem
import com.organisation.ui.attendance.component.AttendanceWeeklyCalendar
import com.organisation.ui.attendance.component.HorizontalAttendanceHeaderWithStats
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceStat
import com.organisation.ui.attendance.model.AttendanceTestTags
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.attendance.model.DateRange
import com.organisation.ui.attendance.model.toUiState
import com.organisation.ui.pendinglist.component.AttendanceRequestList
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate


@Composable
fun LandscapeAttendanceScreenContent(
    modifier: Modifier = Modifier,
    stats: StateFlow<List<AttendanceStat>>,
    visibleRange: StateFlow<DateRange>,
    selectedDay: StateFlow<AttendanceDayRecordUiState>,
    daysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>>,
    pendingRequests: StateFlow<List<AttendanceDayRecordUiState>>,
    isProcessingRequest: StateFlow<Boolean>,
    isHeaderStatsLoading: StateFlow<Boolean>,
    isCalendarLoading: StateFlow<Boolean>,
    isPendingListLoading: StateFlow<Boolean>,
    isRequestButtonVisible: StateFlow<Boolean>,
    onNewDaySelected: (AttendanceDayRecordUiState) -> Unit,
    onRecordFilterBy: (AttendanceUiState) -> Unit,
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    onRequestOff: () -> Unit,
    cancelRequest: () -> Unit
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(AttendanceTestTags.LANDSCAPE_SCREEN)
            .background(MaterialTheme.colorScheme.background)
    ) {

        HorizontalAttendanceHeaderWithStats(
            stats = stats,
            isLoading = isHeaderStatsLoading,
            onStatCardClicked = onRecordFilterBy
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    AttendanceWeeklyCalendar(
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 4.dp
                        ),
                        visibleRange = visibleRange,
                        currentDay = selectedDay,
                        daysMap = daysMap,
                        isLoading = isCalendarLoading,
                        onRecordClick = onNewDaySelected,
                        onNextWeek = onNextWeek,
                        onPreviousWeek = onPreviousWeek
                    )
                    AttendanceActionButtons(
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 4.dp
                        ),
                        record = selectedDay,
                        isProcessing = isProcessingRequest,
                        isVisible = isRequestButtonVisible,
                        onRequestOff = onRequestOff,
                        isLoading = isCalendarLoading,
                        cancelRequest = cancelRequest
                    )
                }
            }
            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val pendingList by pendingRequests.collectAsStateWithLifecycle()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceRequestItem(
                        modifier = Modifier.testTag(AttendanceTestTags.SELECTED_DATE_DATA),
                        record = selectedDay.collectAsStateWithLifecycle().value,
                        isLoading = isCalendarLoading.collectAsStateWithLifecycle().value
                    )

                    val pendingListLoading by isPendingListLoading.collectAsStateWithLifecycle()

                    if (pendingList.isNotEmpty() || pendingListLoading) {
                        Column {
                            Text(
                                text = stringResource(R.string.pending_requests_label),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(6.dp))
                            AttendanceRequestList(
                                requests = pendingList,
                                isLoading = pendingListLoading,
                                useCardStyle = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OrganisationPreviews
@Composable
private fun LandscapeAttendanceScreenPreview() {
    val stats = remember { MutableStateFlow(sampleStats) }
    val visibleRange = remember {
        MutableStateFlow(
            DateRange(
                LocalDate.of(2025, 6, 1),
                LocalDate.of(2025, 6, 7)
            )
        )
    }
    val selectedDay = remember {
        MutableStateFlow(dummyRecords.values.toList()[2].toAttendanceDayRecordUiState())
    }
    val daysMap = remember { MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates()) }
    val pendingRequests = remember {
        MutableStateFlow(
            dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.REQUEST_LEAVE }.values.toList()
                .toAttendanceDayRecordUiStates()
        )
    }
    val isProcessingRequest = remember { MutableStateFlow(false) }
    val isHeaderStatsLoading = remember { MutableStateFlow(false) }
    val isCalendarLoading = remember { MutableStateFlow(false) }
    val isPendingListLoading = remember { MutableStateFlow(false) }
    val isRequestButtonVisible = remember { MutableStateFlow(true) }

    OrganisationTheme(darkTheme = true) {
        LandscapeAttendanceScreenContent(
            stats = stats,
            visibleRange = visibleRange,
            selectedDay = selectedDay,
            daysMap = daysMap,
            pendingRequests = pendingRequests,
            isProcessingRequest = isProcessingRequest,
            isHeaderStatsLoading = isHeaderStatsLoading,
            isCalendarLoading = isCalendarLoading,
            isPendingListLoading = isPendingListLoading,
            isRequestButtonVisible = isRequestButtonVisible,
            onNewDaySelected = {},
            onRecordFilterBy = {},
            onRequestOff = {},
            cancelRequest = {}
        )
    }
}
