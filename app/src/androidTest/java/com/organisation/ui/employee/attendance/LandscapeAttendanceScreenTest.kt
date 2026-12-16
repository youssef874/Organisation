package com.organisation.ui.employee.attendance

import android.content.res.Configuration
import android.view.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.organisation.domaine.attendance.dummyRecords
import com.organisation.domaine.attendance.sampleStats
import com.organisation.ui.attendance.LandscapeAttendanceScreenContent
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceTestTags
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.attendance.model.DateRange
import com.organisation.ui.attendance.model.toUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiState
import com.organisation.ui.attendance.toAttendanceDayRecordUiStates
import com.organisation.ui.common.components.CommonCalendarTestTags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@RunWith(AndroidJUnit4::class)
class LandscapeAttendanceScreenTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        val uiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        if (uiDevice.displayRotation == Surface.ROTATION_0 || uiDevice.displayRotation == Surface.ROTATION_180) {
            uiDevice.setOrientationLandscape()
        }
    }

    @After
    fun tearDown() {
        val uiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        uiDevice.setOrientationNatural()
    }

    private val weeklyCalendarWidget get() = rule.onNodeWithTag(CommonCalendarTestTags.WEEKLY_CALENDAR_WIDGET)
    private val attendanceHeader get() = rule.onNodeWithTag(AttendanceTestTags.ATTENDANCE_HEADER)
    private val previousWeekButton get() = rule.onNode(hasTestTag(CommonCalendarTestTags.PREVIOUS_WEEK_BUTTON) and hasClickAction(), useUnmergedTree = true)
    private val nextWeekButton get() = rule.onNode(hasTestTag(CommonCalendarTestTags.NEXT_WEEK_BUTTON) and hasClickAction(), useUnmergedTree = true)
    private val requestOffButton get() = rule.onNodeWithTag(AttendanceTestTags.REQUEST_OFF_BUTTON)
    private val cancelRequestButton get() = rule.onNodeWithTag(AttendanceTestTags.CANCEL_REQUEST_BUTTON)
    private val weeklyCalendarLoadingIndicator get() = rule.onNodeWithTag(CommonCalendarTestTags.WEEKLY_CALENDAR_LOADING_INDICATOR)

    private val actionButton get() = rule.onNodeWithTag(AttendanceTestTags.ACTION_BUTTONS)
    private val selectedDateData get() = rule.onNodeWithTag(AttendanceTestTags.SELECTED_DATE_DATA)
    private val actionButtonLoadingIndicator get() = rule.onNodeWithTag(AttendanceTestTags.ACTION_BUTTONS_LOADING_INDICATOR)

    private val landscapeScreen get() = rule.onNodeWithTag(AttendanceTestTags.LANDSCAPE_SCREEN)
    private val statsLoadingIndicators get() = rule.onAllNodesWithTag(AttendanceTestTags.STATS_LOADING_INDICATOR)

    @Test
    fun landscapeAttendanceScreen_whenLoaded_displaysCorrectComponents() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 2)
        ).toAttendanceDayRecordUiState())
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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

        landscapeScreen.assertIsDisplayed()
        attendanceHeader.assertIsDisplayed()
        weeklyCalendarWidget.assertIsDisplayed()
        actionButton.assertIsDisplayed()
        selectedDateData.assertIsDisplayed()
    }

    @Test
    fun landscapeAttendanceScreen_whenLoading_showsLoadingState() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 2)
        ).toAttendanceDayRecordUiState())
        val pendingRequests = MutableStateFlow(emptyList<AttendanceDayRecordUiState>())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(true)
        val isCalendarLoading = MutableStateFlow(true)
        val isPendingListLoading = MutableStateFlow(true)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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

        weeklyCalendarLoadingIndicator.assertIsDisplayed()
        actionButtonLoadingIndicator.assertIsDisplayed()
        statsLoadingIndicators.assertCountEquals(4)
    }

    @Test
    fun landscapeAttendanceScreen_weekNavigation_triggersCallbacks() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 2)
        ).toAttendanceDayRecordUiState())
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        var previousWeekClicked = false
        var nextWeekClicked = false

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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
                    onPreviousWeek = {
                        previousWeekClicked = true
                        visibleRange.update { DateRange(it.start.minusWeeks(1), it.end.minusWeeks(1)) }
                    },
                    onNextWeek = {
                        nextWeekClicked = true
                        visibleRange.update { DateRange(it.start.plusWeeks(1), it.end.plusWeeks(1)) }
                    },
                    onRequestOff = {},
                    cancelRequest = {}
                )
            }
        }

        val weekText = rule.onNodeWithTag(CommonCalendarTestTags.CALENDAR_WEEK_TEXT)
        val startFormatter = DateTimeFormatter.ofPattern("dd/MM")
        val endFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

        previousWeekButton.performClick()
        assertTrue(previousWeekClicked)
        weekText.assertTextEquals(
            "${visibleRange.value.start.format(startFormatter)} - ${visibleRange.value.end.format(endFormatter)}"
        )

        nextWeekButton.performClick()
        assertTrue(nextWeekClicked)
        weekText.assertTextEquals(
            "${visibleRange.value.start.format(startFormatter)} - ${visibleRange.value.end.format(endFormatter)}"
        )
    }

    @Test
    fun landscapeAttendanceScreen_requestOffButton_triggersCallback() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 2)
        ).toAttendanceDayRecordUiState())
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        var requestOffClicked = false

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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
                    onRequestOff = { requestOffClicked = true },
                    cancelRequest = {}
                )
            }
        }

        requestOffButton.performClick()
        assertTrue(requestOffClicked)
    }

    @Test
    fun landscapeAttendanceScreen_cancelRequestButton_triggersCallback() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 7)
        ).toAttendanceDayRecordUiState()) // Pending
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))
        var cancelRequestClicked = false

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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
                    cancelRequest = { cancelRequestClicked = true }
                )
            }
        }

        cancelRequestButton.performClick()
        assertTrue(cancelRequestClicked)
    }

    @Test
    fun landscapeAttendanceScreen_pendingRequestsList_isDisplayed() {
        val stats = MutableStateFlow(sampleStats)
        val selectedDay = MutableStateFlow(dummyRecords.getValue(
            LocalDate.of(2026, 9, 7)
        ).toAttendanceDayRecordUiState()) // Pending
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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

        rule.onNodeWithText("Pending Requests").assertIsDisplayed()
    }

    @Test
    fun landscapeAttendanceScreen_daySelection_triggersCallback() {
        val stats = MutableStateFlow(sampleStats)
        val targetDate = LocalDate.now()
        val selectedDay = MutableStateFlow(
            AttendanceDayRecordUiState(
                id = 1L,
                date = targetDate,
                status = AttendanceUiState.Present
            )
        )
        val pendingRequests = MutableStateFlow(dummyRecords.filter { it.value.status.toUiState().actions == AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE }.values.toList().toAttendanceDayRecordUiStates())
        val daysMap = MutableStateFlow(dummyRecords.toAttendanceDayRecordUiStates())
        val isProcessingRequest = MutableStateFlow(false)
        val isHeaderStatsLoading = MutableStateFlow(false)
        val isCalendarLoading = MutableStateFlow(false)
        val isPendingListLoading = MutableStateFlow(false)
        val isRequestButtonVisible = MutableStateFlow(true)
        val initialStart = targetDate.minusDays((targetDate.dayOfWeek.value - 1).toLong())
        val visibleRange = MutableStateFlow(DateRange(initialStart, initialStart.plusDays(6)))

        var selectedRecord: AttendanceDayRecordUiState? = null

        val configuration = Configuration().apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
            screenWidthDp = 1024
            screenHeightDp = 720
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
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
                    onNewDaySelected = { selectedRecord = it },
                    onRecordFilterBy = {},
                    onRequestOff = {},
                    cancelRequest = {}
                )
            }
        }
        rule.onNodeWithTag(CommonCalendarTestTags.calendarDayItemTag(targetDate)).performClick()
        assertTrue(selectedRecord != null)
    }
}
