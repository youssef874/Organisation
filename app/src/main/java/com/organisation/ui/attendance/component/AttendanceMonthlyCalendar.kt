package com.organisation.ui.attendance.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.components.CommonCalendarWidget
import com.organisation.ui.common.toCalendarEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

@Composable
fun AttendanceMonthlyCalendar(
    modifier: Modifier = Modifier,
    month: StateFlow<LocalDate> = MutableStateFlow(LocalDate.now()),
    currentDay: StateFlow<AttendanceDayRecordUiState>,
    daysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>> = MutableStateFlow(emptyMap()),
    isLoading: StateFlow<Boolean> = MutableStateFlow(false),
    onRecordClick: (AttendanceDayRecordUiState) -> Unit,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {}
) {
    val currentMonth by month.collectAsStateWithLifecycle()
    val selectedRecord by currentDay.collectAsStateWithLifecycle()
    val daysMapState by daysMap.collectAsStateWithLifecycle()
    val isCalendarLoadingState by isLoading.collectAsStateWithLifecycle()
    val eventsMap = remember(daysMapState) { daysMapState.toCalendarEvents() }

    CommonCalendarWidget(
        modifier = modifier,
        month = currentMonth,
        currentDate = selectedRecord.date,
        eventsMap = eventsMap,
        isLoading = isCalendarLoadingState,
        showPreviousAndNextDays = false,
        onDateClick = { date ->
            onRecordClick(
                daysMapState[date] ?: AttendanceDayRecordUiState(
                    id = date.toEpochDay(),
                    date = date,
                    status = AttendanceUiState.None
                )
            )
        },
        onNextMonth = onNextMonth,
        onPreviousMonth = onPreviousMonth
    )

}