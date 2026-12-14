package com.organisation.ui.attendance.features.requestoff

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.components.CommonCalendarTestTags
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class RequestOffScreenPortraitTest {

    @get:Rule
    val rule = createComposeRule()

    private val portraitScreen get() = rule.onNodeWithTag(RequestOffTestTags.PORTRAIT_SCREEN)
    private val topBar get() = rule.onNodeWithTag(RequestOffTestTags.TOP_BAR)
    private val submitButton get() = rule.onNodeWithTag(RequestOffTestTags.SUBMIT_BUTTON)
    private val calendarWidget get() = rule.onNodeWithTag(CommonCalendarTestTags.CALENDAR_WIDGET)

    private fun boundsInRoot(tag: String): Rect =
        rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertSameLeft(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.left - expected.left) <= TOLERANCE_PX)
    }

    private fun assertSameWidth(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.width - expected.width) <= TOLERANCE_PX)
    }

    private fun assertSameRight(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.right - expected.right) <= TOLERANCE_PX)
    }

    private fun assertSameBottom(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.bottom - expected.bottom) <= TOLERANCE_PX)
    }

    @Test
    fun requestOffScreenPortrait_whenLoaded_rendersPortraitLayout() {
        val showDatePicker = MutableStateFlow(false)
        val calendarMonth = MutableStateFlow(LocalDate.now().withDayOfMonth(1))
        val calendarDaysMap = MutableStateFlow(emptyMap<LocalDate, AttendanceDayRecordUiState>())
        val isCalendarLoading = MutableStateFlow(false)
        val currentDayRecord = MutableStateFlow(
            AttendanceDayRecordUiState(
                date = LocalDate.of(2025, 6, 23),
                status = AttendanceUiState.None
            )
        )
        val selectedDuration = MutableStateFlow(LeaveDuration.FULL_DAY)
        val startTime = MutableStateFlow(LocalTime.of(13, 0))
        val endTime = MutableStateFlow(LocalTime.of(17, 0))
        val payCoverageOptions = MutableStateFlow(
            listOf(
                PayCoverageOptionUiModel.Paid(4),
                PayCoverageOptionUiModel.Unpaid(-1)
            )
        )
        val selectedCoverage =
            MutableStateFlow<PayCoverageOptionUiModel>(PayCoverageOptionUiModel.Paid(4))
        val reason = MutableStateFlow("")
        val isSubmitting = MutableStateFlow(false)
        val isSubmitEnabled = MutableStateFlow(true)

        rule.setContent {
            RequestOffScreenPortrait(
                showDatePicker = showDatePicker,
                calendarMonth = calendarMonth,
                calendarDaysMap = calendarDaysMap,
                isCalendarLoading = isCalendarLoading,
                currentDayRecord = currentDayRecord,
                isFormEnabled = true,
                selectedDuration = selectedDuration,
                startTime = startTime,
                endTime = endTime,
                payCoverageOptions = payCoverageOptions,
                selectedCoverage = selectedCoverage,
                reason = reason,
                isSubmitting = isSubmitting,
                isSubmitEnabled = isSubmitEnabled,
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

        // Visible chrome: outside/above the scroll area, always on screen
        portraitScreen.assertIsDisplayed()
        topBar.assertIsDisplayed()
        submitButton.assertIsDisplayed()

        val root = boundsInRoot(RequestOffTestTags.PORTRAIT_SCREEN)
        val topBarBounds = boundsInRoot(RequestOffTestTags.TOP_BAR)
        val dateBounds = boundsInRoot(RequestOffTestTags.DATE_SELECTOR_FIELD)
        val infoCardBounds = boundsInRoot(RequestOffTestTags.SELECTED_DAY_INFO_CARD)
        val durationBounds = boundsInRoot(RequestOffTestTags.LEAVE_DURATION_SECTION)
        val coverageBounds = boundsInRoot(RequestOffTestTags.PAY_COVERAGE_SECTION)
        val reasonBounds = boundsInRoot(RequestOffTestTags.LEAVE_REASON_INPUT)
        val submitBounds = boundsInRoot(RequestOffTestTags.SUBMIT_BUTTON)

        // 1) Single-column vertical stacking, in order, without overlap.
        //    The two-pane Tablet layout would fail this: its duration section
        //    starts at the top of the right pane, above the info card.
        assertTrue(topBarBounds.top < dateBounds.top)
        assertTrue(dateBounds.top < infoCardBounds.top)
        assertTrue(infoCardBounds.top < durationBounds.top)
        assertTrue(durationBounds.top < coverageBounds.top)
        assertTrue(coverageBounds.top < reasonBounds.top)
        assertTrue(infoCardBounds.top >= dateBounds.bottom)
        assertTrue(durationBounds.top >= infoCardBounds.bottom)
        assertTrue(coverageBounds.top >= durationBounds.bottom)
        assertTrue(reasonBounds.top >= coverageBounds.bottom)

        // 2) Same column: identical left edge and width for every scroll section
        for (section in listOf(infoCardBounds, durationBounds, coverageBounds, reasonBounds)) {
            assertSameLeft(section, dateBounds)
            assertSameWidth(section, dateBounds)
        }

        // 3) Not the two-pane layout: duration/coverage are in the left half,
        //    in the same column as the date selector — not a right pane
        assertTrue(durationBounds.left < root.width / 2)
        assertTrue(coverageBounds.left < root.width / 2)

        // 4) Submit is pinned full-width at the bottom of the screen
        //    (in Tablet it occupies only the left pane)
        assertSameLeft(submitBounds, root)
        assertSameRight(submitBounds, root)
        assertSameBottom(submitBounds, root)
        assertTrue(submitBounds.top > topBarBounds.bottom)

        // 5) Calendar overlay is closed: use the calendar's internal tags,
        //    not a RequestOff duplicate
        calendarWidget.assertDoesNotExist()
    }

    private companion object {
        const val TOLERANCE_PX = 4f
    }
}
