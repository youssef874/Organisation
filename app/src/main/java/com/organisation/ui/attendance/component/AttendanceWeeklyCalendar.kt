package com.organisation.ui.attendance.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.attendance.model.DateRange
import com.organisation.ui.common.components.CommonWeeklyCalendarWidget
import com.organisation.ui.common.toCalendarEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

@Composable
fun AttendanceWeeklyCalendar(
    modifier: Modifier = Modifier,
    visibleRange: StateFlow<DateRange>,
    currentDay: StateFlow<AttendanceDayRecordUiState>,
    daysMap: StateFlow<Map<LocalDate, AttendanceDayRecordUiState>> = MutableStateFlow(emptyMap()),
    isLoading: StateFlow<Boolean> = MutableStateFlow(false),
    onRecordClick: (AttendanceDayRecordUiState) -> Unit,
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {}
) {
    val visibleRangeState by visibleRange.collectAsStateWithLifecycle()
    val selectedRecord by currentDay.collectAsStateWithLifecycle()
    val daysMapState by daysMap.collectAsStateWithLifecycle()
    val isCalendarLoadingState by isLoading.collectAsStateWithLifecycle()
    val eventsMap = remember(daysMapState) { daysMapState.toCalendarEvents() }
    CommonWeeklyCalendarWidget(
        modifier = modifier,
        visibleRange = visibleRangeState,
        currentDate = selectedRecord.date,
        eventsMap = eventsMap,
        isLoading = isCalendarLoadingState,
        onDateClick = { date ->
            onRecordClick(
                daysMapState[date] ?: AttendanceDayRecordUiState(
                    id = date.toEpochDay(),
                    date = date,
                    status = AttendanceUiState.None
                )
            )
        },
        onNextWeek = onNextWeek,
        onPreviousWeek = onPreviousWeek
    )
}