package com.organisation.ui.attendance

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.domaine.attendance.sampleStats
import com.organisation.ui.attendance.component.AttendanceActionButtons
import com.organisation.ui.attendance.component.AttendanceHeaderWithStats
import com.organisation.ui.attendance.component.AttendanceMonthlyCalendar
import com.organisation.ui.attendance.component.AttendanceRequestItem
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceStat
import com.organisation.ui.attendance.model.AttendanceTestTags
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

@Composable
fun PhoneAttendanceScreen(
    modifier: Modifier = Modifier,
    stats: StateFlow<List<AttendanceStat>>,
    month: StateFlow<LocalDate>,
    selectedDayRecord: StateFlow<AttendanceDayRecordUiState>,
    daysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>>,
    isProcessingRequest: StateFlow<Boolean>,
    isHeaderStatsLoading: StateFlow<Boolean>,
    isCalendarLoading: StateFlow<Boolean>,
    isRequestButtonVisible: StateFlow<Boolean>,
    onNewDaySelected: (AttendanceDayRecordUiState) -> Unit,
    onRecordFilterBy: (AttendanceUiState) -> Unit,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onRequestOff: () -> Unit,
    cancelRequest: () -> Unit,
    navigateToPendingRequestScreen: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(AttendanceTestTags.PHONE_SCREEN)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AttendanceHeaderWithStats(
                stats = stats,
                isLoading = isHeaderStatsLoading,
                onStatCardClicked = onRecordFilterBy
            )
            AttendanceMonthlyCalendar(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                month = month,
                currentDay = selectedDayRecord,
                daysMap = daysMap,
                isLoading = isCalendarLoading,
                onRecordClick = onNewDaySelected,
                onNextMonth = onNextMonth,
                onPreviousMonth = onPreviousMonth
            )
            AttendanceActionButtons(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 4.dp
                ),
                record = selectedDayRecord,
                isProcessing = isProcessingRequest,
                isVisible = isRequestButtonVisible,
                onRequestOff = onRequestOff,
                isLoading = isCalendarLoading,
                cancelRequest = cancelRequest
            )
            AttendanceRequestItem(
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                    .testTag(AttendanceTestTags.SELECTED_DATE_DATA),
                record = selectedDayRecord.collectAsStateWithLifecycle().value,
                isLoading = isCalendarLoading.collectAsStateWithLifecycle().value
            )
        }

        if (!isCalendarLoading.collectAsStateWithLifecycle().value) {
            FloatingActionButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .testTag(AttendanceTestTags.PENDING_REQUESTS_FAB),
                onClick = navigateToPendingRequestScreen,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = stringResource(R.string.pending_requests_label)
                )
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OrganisationPreviews
@Composable
private fun PhoneAttendanceScreenPreview() {
    val stats = remember { MutableStateFlow(sampleStats) }
    val month = remember { MutableStateFlow(LocalDate.of(2025, 6, 1)) }
    val selectedDayRecord = remember {
        MutableStateFlow(dummyRecords.values.toList()[2].toAttendanceDayRecordUiState())
    }
    val daysMap = remember { MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates()) }
    val isProcessingRequest = remember { MutableStateFlow(false) }
    val isHeaderStatsLoading = remember { MutableStateFlow(false) }
    val isCalendarLoading = remember { MutableStateFlow(false) }
    val isRequestButtonVisible = remember { MutableStateFlow(true) }

    OrganisationTheme {
        Scaffold {
            PhoneAttendanceScreen(
                stats = stats,
                month = month,
                selectedDayRecord = selectedDayRecord,
                daysMap = daysMap,
                isProcessingRequest = isProcessingRequest,
                isHeaderStatsLoading = isHeaderStatsLoading,
                isCalendarLoading = isCalendarLoading,
                isRequestButtonVisible = isRequestButtonVisible,
                onNewDaySelected = {},
                onRecordFilterBy = {},
                onRequestOff = {},
                cancelRequest = {}
            )
        }
    }
}
