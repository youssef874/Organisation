package com.organisation.ui.attendance.features.requestoff

import android.content.res.Configuration
import android.view.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.components.CommonCalendarTestTags
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class RequestOffScreenTabletTest {

    @get:Rule
    val rule = createComposeRule()

    private val tabletScreen get() = rule.onNodeWithTag(RequestOffTestTags.TABLET_SCREEN)
    private val topBar get() = rule.onNodeWithTag(RequestOffTestTags.TOP_BAR)
    private val submitButton get() = rule.onNodeWithTag(RequestOffTestTags.SUBMIT_BUTTON)
    private val portraitScreen get() = rule.onNodeWithTag(RequestOffTestTags.PORTRAIT_SCREEN)
    private val calendarWidget get() = rule.onNodeWithTag(CommonCalendarTestTags.CALENDAR_WIDGET)


    private val isTabletDevice: Boolean
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext.resources.configuration.smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP

    private var rotatedToLandscape = false

    @Before
    fun setUp() {
        if (isTabletDevice) return
        val uiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        if (uiDevice.displayRotation == Surface.ROTATION_0 ||
            uiDevice.displayRotation == Surface.ROTATION_180
        ) {
            uiDevice.setOrientationLandscape()
            rotatedToLandscape = true
        }
    }

    @After
    fun tearDown() {
        if (rotatedToLandscape) {
            UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).setOrientationNatural()
            rotatedToLandscape = false
        }
    }

    private fun boundsInRoot(tag: String): Rect =
        rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertSameLeft(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.left - expected.left) <= TOLERANCE_PX)
    }

    private fun assertSameWidth(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.width - expected.width) <= TOLERANCE_PX)
    }

    private fun assertSameTop(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.top - expected.top) <= TOLERANCE_PX)
    }

    private fun assertSameBottom(actual: Rect, expected: Rect) {
        assertTrue(abs(actual.bottom - expected.bottom) <= TOLERANCE_PX)
    }

    @Test
    fun requestOffScreenTablet_whenLoaded_rendersTabletLayout() {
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

        val providedConfiguration = if (isTabletDevice) {
            InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        } else {
            Configuration().apply {
                orientation = Configuration.ORIENTATION_LANDSCAPE
                screenWidthDp = 1024
                screenHeightDp = 720
            }
        }

        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides providedConfiguration) {
                RequestOffScreenTablet(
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
        }

        // Visible chrome: top bar and the submit button pinned to a pane bottom
        tabletScreen.assertIsDisplayed()
        topBar.assertIsDisplayed()
        submitButton.assertIsDisplayed()

        // The portrait variant is not composed here
        portraitScreen.assertDoesNotExist()

        val root = boundsInRoot(RequestOffTestTags.TABLET_SCREEN)

        // On a regular phone the setup must have rotated the window to
        // landscape; on a tablet the natural orientation is left untouched
        if (!isTabletDevice) {
            assertTrue(root.width > root.height)
        }
        val topBarBounds = boundsInRoot(RequestOffTestTags.TOP_BAR)
        val dateBounds = boundsInRoot(RequestOffTestTags.DATE_SELECTOR_FIELD)
        val infoCardBounds = boundsInRoot(RequestOffTestTags.SELECTED_DAY_INFO_CARD)
        val durationBounds = boundsInRoot(RequestOffTestTags.LEAVE_DURATION_SECTION)
        val coverageBounds = boundsInRoot(RequestOffTestTags.PAY_COVERAGE_SECTION)
        val reasonBounds = boundsInRoot(RequestOffTestTags.LEAVE_REASON_INPUT)
        val submitBounds = boundsInRoot(RequestOffTestTags.SUBMIT_BUTTON)

        // 1) Two panes side by side: the right pane starts after the left pane
        //    ends. The single-column Portrait layout would fail every line here.
        assertTrue(topBarBounds.top < dateBounds.top)
        assertTrue(dateBounds.right < durationBounds.left)
        assertTrue(dateBounds.right < root.width / 2)
        assertTrue(durationBounds.left > root.width / 2)

        // 2) Both panes start at the same top, below the top bar with the same
        //    padding. In Portrait, duration sits far below the date selector.
        assertSameTop(durationBounds, dateBounds)

        // 3) Each pane stacks its sections vertically, in order, without overlap
        assertTrue(dateBounds.top < infoCardBounds.top)
        assertTrue(infoCardBounds.top >= dateBounds.bottom)
        assertTrue(durationBounds.top < coverageBounds.top)
        assertTrue(coverageBounds.top < reasonBounds.top)
        assertTrue(coverageBounds.top >= durationBounds.bottom)
        assertTrue(reasonBounds.top >= coverageBounds.bottom)

        // 4) Within-pane alignment: same left edge and width per pane
        assertSameLeft(infoCardBounds, dateBounds)
        assertSameWidth(infoCardBounds, dateBounds)
        for (section in listOf(coverageBounds, reasonBounds)) {
            assertSameLeft(section, durationBounds)
            assertSameWidth(section, durationBounds)
        }

        // 5) Submit lives in the LEFT pane only: pinned to the bottom of the
        //    screen but ending before mid-screen (in Portrait it spans the
        //    full width, so assertSameRight(submit, root) would fail there)
        assertSameLeft(submitBounds, root)
        assertSameBottom(submitBounds, root)
        assertTrue(submitBounds.right < root.width / 2)
        assertTrue(submitBounds.top > infoCardBounds.top)

        // 6) Calendar overlay is closed: use the calendar's internal tags,
        //    not a RequestOff duplicate
        calendarWidget.assertDoesNotExist()
    }

    private companion object {
        const val TOLERANCE_PX = 4f
        const val TABLET_SMALLEST_WIDTH_DP = 600
    }
}
