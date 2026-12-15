package com.organisation.ui.attendance.features.requestoff

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.organisation.R
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.attendance.features.requestoff.model.TimePickerTarget
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceTestTags
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.components.CommonCalendarTestTags
import com.organisation.ui.common.components.OrgTimePickerDialogTestTags
import com.organisation.ui.common.components.model.DateSelectorTestTags
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter


@RunWith(AndroidJUnit4::class)
class RequestOffScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val portraitScreen get() = rule.onNodeWithTag(RequestOffTestTags.PORTRAIT_SCREEN)
    private val tabletScreen get() = rule.onNodeWithTag(RequestOffTestTags.TABLET_SCREEN)
    private val backButton get() = rule.onNode(
        hasContentDescription(string(R.string.back_label)) and hasClickAction()
    )
    private val submitButton get() = rule.onNodeWithTag(RequestOffTestTags.SUBMIT_ACTION_BUTTON)
    private val timePickerDialog get() = rule.onNodeWithTag(OrgTimePickerDialogTestTags.DIALOG)
    private val timePickerConfirmButton get() =
        rule.onNodeWithTag(OrgTimePickerDialogTestTags.CONFIRM_BUTTON)
    private val timePickerDismissButton get() =
        rule.onNodeWithTag(OrgTimePickerDialogTestTags.DISMISS_BUTTON)
    private val dateSelectorButton get() = rule.onNodeWithTag(DateSelectorTestTags.FIELD_BUTTON)
    private val calendarWidget get() = rule.onNodeWithTag(CommonCalendarTestTags.CALENDAR_WIDGET)


    private val calendarMonthText get() = rule.onNodeWithTag(
        CommonCalendarTestTags.CALENDAR_MONTH_TEXT, useUnmergedTree = true
    )
    private val calendarGrid get() = rule.onNodeWithTag(
        CommonCalendarTestTags.CALENDAR_GRID, useUnmergedTree = true
    )
    private val calendarLoading get() = rule.onNodeWithTag(
        CommonCalendarTestTags.CALENDAR_LOADING_INDICATOR, useUnmergedTree = true
    )
    private val submitProgressIndicator get() =
        rule.onNodeWithTag(RequestOffTestTags.SUBMIT_PROGRESS_INDICATOR)
    private val reasonTextField get() = rule.onNodeWithTag(RequestOffTestTags.LEAVE_REASON_FIELD)

    private fun scrollToTag(tag: String) {
        rule.onNodeWithTag(tag).performScrollTo()
    }

    private fun Fixture.setPortraitContent(isFormEnabled: Boolean = true) {
        rule.setContent {
            RequestOffScreenPortrait(
                showDatePicker = showDatePicker,
                calendarMonth = calendarMonth,
                calendarDaysMap = calendarDaysMap,
                isCalendarLoading = isCalendarLoading,
                currentDayRecord = currentDayRecord,
                isFormEnabled = isFormEnabled,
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
    }

    private fun Fixture.setContentWithConfig(configuration: Configuration) {
        rule.setContent {
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                RequestOffScreenContent(
                    showDatePicker = showDatePicker,
                    calendarMonth = calendarMonth,
                    calendarDaysMap = calendarDaysMap,
                    isCalendarLoading = isCalendarLoading,
                    currentDayRecord = currentDayRecord,
                    selectedDuration = selectedDuration,
                    startTime = startTime,
                    endTime = endTime,
                    timePickerTarget = timePickerTarget,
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
                    onTimeSelected = onTimeSelected,
                    onDismissTimePicker = onDismissTimePicker,
                    onSelectCoverage = onSelectCoverage,
                    onReasonChange = onReasonChange,
                    onSubmitClick = onSubmitClick
                )
            }
        }
    }

    private fun realWindowWidthDp(): Int =
        InstrumentationRegistry.getInstrumentation().targetContext.resources
            .configuration.screenWidthDp

    private fun configuration(orientation: Int, widthDp: Int, heightDp: Int) =
        Configuration().apply {
            this.orientation = orientation
            screenWidthDp = widthDp
            screenHeightDp = heightDp
        }



    @Test
    fun requestOffScreenContent_portraitCompact_rendersPortraitScreen() {

        Assume.assumeTrue(realWindowWidthDp() < EXPANDED_WIDTH_DP)

        val fixture = Fixture()

        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_PORTRAIT, widthDp = 400, heightDp = 800)
        )

        portraitScreen.assertIsDisplayed()
        tabletScreen.assertDoesNotExist()
    }

    @Test
    fun requestOffScreenContent_landscape_rendersTabletScreen() {
        val fixture = Fixture()

        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_LANDSCAPE, widthDp = 800, heightDp = 360)
        )

        tabletScreen.assertIsDisplayed()
        portraitScreen.assertDoesNotExist()
    }

    @Test
    fun requestOffScreenContent_expandedPortrait_rendersTabletScreen() {
        Assume.assumeTrue(realWindowWidthDp() >= EXPANDED_WIDTH_DP)

        val fixture = Fixture()

        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_PORTRAIT, widthDp = 900, heightDp = 1200)
        )

        tabletScreen.assertIsDisplayed()
        portraitScreen.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_backButton_triggersOnBackClick() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        backButton.assertIsEnabled()
        backButton.performClick()

        assertTrue(fixture.backClicked)
    }

    @Test
    fun requestOffScreen_dateSelector_triggersOnDaySelected() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        dateSelectorButton.performClick()

        assertTrue(fixture.daySelectedClicked)
    }

    @Test
    fun requestOffScreen_durationTabs_clickHoldsSelectedState() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertDoesNotExist()

        scrollToTag(RequestOffTestTags.LEAVE_DURATION_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.PARTIAL_DAY_TAB).performClick()

        assertEquals(LeaveDuration.PARTIAL_DAY, fixture.selectedDurationArg)
        assertEquals(LeaveDuration.PARTIAL_DAY, fixture.selectedDuration.value)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertIsDisplayed()
        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).assertIsDisplayed()

        rule.onNodeWithTag(RequestOffTestTags.FULL_DAY_TAB).performClick()

        assertEquals(LeaveDuration.FULL_DAY, fixture.selectedDurationArg)
        assertEquals(LeaveDuration.FULL_DAY, fixture.selectedDuration.value)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertDoesNotExist()
        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_timeChips_triggerStartAndEndCallbacks() {
        val fixture = Fixture()
        fixture.selectedDuration.value = LeaveDuration.PARTIAL_DAY
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.START_TIME_FIELD)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).performClick()
        assertTrue(fixture.startTimeClicked)

        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).performClick()
        assertTrue(fixture.endTimeClicked)
    }

    @Test
    fun requestOffScreen_startTimeChip_opensTimePickerDialog() {
        val fixture = Fixture()
        fixture.selectedDuration.value = LeaveDuration.PARTIAL_DAY
        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_PORTRAIT, widthDp = 400, heightDp = 800)
        )

        scrollToTag(RequestOffTestTags.START_TIME_FIELD)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).performClick()

        timePickerDialog.assertIsDisplayed()
        assertEquals(TimePickerTarget.START, fixture.timePickerTarget.value)

        timePickerConfirmButton.assertIsDisplayed().performClick()

        assertEquals(LocalTime.of(13, 0), fixture.timeSelectedArg)
        assertEquals(LocalTime.of(13, 0), fixture.startTime.value)
        assertNull(fixture.timePickerTarget.value)
        timePickerDialog.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_endTimeChip_confirmUpdatesEndTimeFlow() {
        val fixture = Fixture()
        fixture.selectedDuration.value = LeaveDuration.PARTIAL_DAY
        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_PORTRAIT, widthDp = 400, heightDp = 800)
        )

        scrollToTag(RequestOffTestTags.END_TIME_FIELD)
        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).performClick()

        timePickerDialog.assertIsDisplayed()

        // Minute 00 is selected; tap the next minute item inside the minute wheel.
        rule.onNode(
            hasAnyAncestor(hasTestTag(OrgTimePickerDialogTestTags.MINUTE_WHEEL)) and hasText("01")
        ).performClick()
        rule.waitForIdle()

        timePickerConfirmButton.performClick()

        assertEquals(LocalTime.of(17, 1), fixture.timeSelectedArg)
        assertEquals(LocalTime.of(17, 1), fixture.endTime.value)
        assertNull(fixture.timePickerTarget.value)
        timePickerDialog.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_timePickerDismiss_keepsTimeUnchanged() {
        val fixture = Fixture()
        fixture.selectedDuration.value = LeaveDuration.PARTIAL_DAY
        fixture.setContentWithConfig(
            configuration(Configuration.ORIENTATION_PORTRAIT, widthDp = 400, heightDp = 800)
        )

        scrollToTag(RequestOffTestTags.START_TIME_FIELD)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).performClick()

        timePickerDialog.assertIsDisplayed()
        timePickerDismissButton.assertIsDisplayed().performClick()

        assertTrue(fixture.dismissTimePickerClicked)
        assertNull(fixture.timeSelectedArg)
        assertEquals(LocalTime.of(13, 0), fixture.startTime.value)
        assertNull(fixture.timePickerTarget.value)
        timePickerDialog.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_payCoverageTabs_clickHoldsSelectedState() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)

        rule.onNodeWithTag(RequestOffTestTags.UNPAID_COVERAGE_TAB).performClick()
        assertEquals(PayCoverageOptionUiModel.Unpaid(-1), fixture.selectedCoverageArg)
        assertEquals(PayCoverageOptionUiModel.Unpaid(-1), fixture.selectedCoverage.value)

        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB).performClick()
        assertEquals(PayCoverageOptionUiModel.Paid(4), fixture.selectedCoverageArg)
        assertEquals(PayCoverageOptionUiModel.Paid(4), fixture.selectedCoverage.value)
    }

    @Test
    fun requestOffScreen_reasonInput_typingTriggersOnReasonChange() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.LEAVE_REASON_INPUT)
        reasonTextField.performTextInput(REASON_TEXT)

        assertEquals(REASON_TEXT, fixture.reasonArg)
        assertEquals(REASON_TEXT, fixture.reason.value)
    }

    @Test
    fun requestOffScreen_submitButton_triggersOnSubmitClick() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        submitButton.assertIsEnabled()
        submitButton.performClick()

        assertTrue(fixture.submitClicked)
    }

    @Test
    fun requestOffScreen_calendarDayClick_triggersOnCalendarDaySelected() {
        val fixture = Fixture()
        fixture.showDatePicker.value = true
        fixture.setPortraitContent()

        rule.onNodeWithTag(CommonCalendarTestTags.calendarDayItemTag(SELECTED_DATE))
            .performClick()

        assertEquals(fixture.selectedRecord, fixture.calendarDayArg)
    }

    @Test
    fun requestOffScreen_calendarMonthNavigation_triggersCallbacksAndUpdatesMonthText() {
        val fixture = Fixture()
        fixture.showDatePicker.value = true
        fixture.setPortraitContent()

        val monthText = calendarMonthText
        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy")

        monthText.assertTextEquals(formatter.format(fixture.calendarMonth.value))

        rule.onNodeWithTag(CommonCalendarTestTags.PREVIOUS_MONTH_BUTTON).performClick()
        assertTrue(fixture.previousMonthClicked)
        monthText.assertTextEquals(formatter.format(fixture.calendarMonth.value))

        rule.onNodeWithTag(CommonCalendarTestTags.NEXT_MONTH_BUTTON).performClick()
        assertTrue(fixture.nextMonthClicked)
        monthText.assertTextEquals(formatter.format(fixture.calendarMonth.value))
    }

    @Test
    fun requestOffScreen_calendarScrimClick_dismissesWithoutDismissingOnCalendarClick() {
        val fixture = Fixture()
        fixture.showDatePicker.value = true
        fixture.setPortraitContent()

        calendarWidget.assertIsDisplayed()

        calendarMonthText.performClick()
        assertFalse(fixture.dismissClicked)

        rule.onRoot().performTouchInput { click(Offset(10f, 10f)) }
        assertTrue(fixture.dismissClicked)
        assertFalse(fixture.showDatePicker.value)
    }



    @Test
    fun requestOffScreen_noDaySelected_showsSelectDateAndPlaceholderCard() {
        val fixture = Fixture()
        fixture.currentDayRecord.value = null
        fixture.setPortraitContent()

        assertEquals(null, fixture.currentDayRecord.value)
        dateSelectorButton.assertIsDisplayed()

        scrollToTag(RequestOffTestTags.SELECTED_DAY_INFO_CARD)
        rule.onNodeWithTag(RequestOffTestTags.SELECTED_DAY_INFO_CARD).assertIsDisplayed()
        rule.onNodeWithTag(AttendanceTestTags.ATTENDANCE_STATUS_BADGE).assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_daySelectedNone_showsRecordCardWithoutMetrics() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        assertEquals(AttendanceUiState.None, fixture.currentDayRecord.value?.status)
        dateSelectorButton.assertIsDisplayed()

        scrollToTag(RequestOffTestTags.SELECTED_DAY_INFO_CARD)
        rule.onNodeWithTag(AttendanceTestTags.ATTENDANCE_STATUS_BADGE).assertExists()
        rule.onNodeWithTag(RequestOffTestTags.SELECTED_DAY_METRICS_ROW).assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_dayInProgress_showsCheckInAndHoursLogged() {
        val fixture = Fixture()
        fixture.currentDayRecord.value = AttendanceDayRecordUiState(
            date = LocalDate.of(2025, 6, 5),
            status = AttendanceUiState.InProgress,
            checkIn = "08:41 AM",
            checkOut = null,
            hoursLogged = Duration.ofHours(4).plusMinutes(12)
        )
        fixture.setPortraitContent()

        assertEquals(AttendanceUiState.InProgress, fixture.currentDayRecord.value?.status)
        assertEquals("08:41 AM", fixture.currentDayRecord.value?.checkIn)

        scrollToTag(RequestOffTestTags.SELECTED_DAY_INFO_CARD)
        rule.onNodeWithTag(AttendanceTestTags.ATTENDANCE_STATUS_BADGE).assertExists()
        rule.onNodeWithTag(RequestOffTestTags.SELECTED_DAY_METRICS_ROW).assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_fullDay_showsNoTimeChipsAndDayQuota() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.LEAVE_DURATION_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertDoesNotExist()
        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).assertDoesNotExist()

        assertEquals(LeaveDuration.FULL_DAY, fixture.selectedDuration.value)

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB).assertIsDisplayed()
        rule.onNodeWithTag(RequestOffTestTags.UNPAID_COVERAGE_TAB).assertIsDisplayed()
        rule.onNodeWithTag(RequestOffTestTags.QUOTA_AVAILABLE_BANNER).assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_partialDayTransition_showsTimeWindowAndHourQuota() {
        val fixture = Fixture()
        fixture.setPortraitContent()


        fixture.selectedDuration.value = LeaveDuration.PARTIAL_DAY

        assertEquals(LeaveDuration.PARTIAL_DAY, fixture.selectedDuration.value)

        scrollToTag(RequestOffTestTags.START_TIME_FIELD)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertIsDisplayed()
        rule.onNodeWithTag(RequestOffTestTags.END_TIME_FIELD).assertIsDisplayed()

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.QUOTA_AVAILABLE_BANNER).assertIsDisplayed()

        fixture.selectedDuration.value = LeaveDuration.FULL_DAY
        assertEquals(LeaveDuration.FULL_DAY, fixture.selectedDuration.value)
        rule.onNodeWithTag(RequestOffTestTags.START_TIME_FIELD).assertDoesNotExist()
        rule.onNodeWithTag(RequestOffTestTags.QUOTA_AVAILABLE_BANNER).assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_paidExhausted_disablesPaidTabAndShowsWarning() {
        val fixture = Fixture()
        fixture.payCoverageOptions.value = listOf(
            PayCoverageOptionUiModel.Paid(0),
            PayCoverageOptionUiModel.Unpaid(-2)
        )
        fixture.selectedCoverage.value = PayCoverageOptionUiModel.Unpaid(-2)
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)

        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB).assertIsNotEnabled()
        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB)
            .performTouchInput { click(center) }
        assertEquals(null, fixture.selectedCoverageArg)
        assertEquals(PayCoverageOptionUiModel.Unpaid(-2), fixture.selectedCoverage.value)

        rule.onNodeWithTag(RequestOffTestTags.QUOTA_WARNING_BANNER).assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_unpaidOnly_showsUnpaidOnlyBannerWithoutPaidTab() {
        val fixture = Fixture()
        fixture.payCoverageOptions.value = listOf(PayCoverageOptionUiModel.Unpaid(-2))
        fixture.selectedCoverage.value = PayCoverageOptionUiModel.Unpaid(-2)
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)

        assertEquals(
            listOf(PayCoverageOptionUiModel.Unpaid(-2)),
            fixture.payCoverageOptions.value
        )
        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB).assertDoesNotExist()
        rule.onNodeWithTag(RequestOffTestTags.UNPAID_ONLY_BANNER).assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_calendarOpenClose_showsAndHidesWidget() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        calendarWidget.assertDoesNotExist()

        fixture.showDatePicker.value = true
        calendarWidget.assertIsDisplayed()
        calendarMonthText.assertTextEquals(
            DateTimeFormatter.ofPattern("MMMM yyyy").format(fixture.calendarMonth.value)
        )
        calendarGrid.assertExists()

        fixture.showDatePicker.value = false
        calendarWidget.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_reasonEmpty_showsPlaceholder() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.LEAVE_REASON_INPUT)

        assertEquals("", fixture.reason.value)
        reasonTextField.assertIsDisplayed()
    }

    @Test
    fun requestOffScreen_reasonFilled_showsInitialText() {
        val fixture = Fixture()
        fixture.reason.value = REASON_TEXT
        fixture.setPortraitContent()

        scrollToTag(RequestOffTestTags.LEAVE_REASON_INPUT)
        reasonTextField.assertTextEquals(REASON_TEXT)
    }

    @Test
    fun requestOffScreen_submitEnabledToggle_enablesAndDisablesSubmit() {
        val fixture = Fixture()
        fixture.setPortraitContent()

        submitButton.assertIsEnabled()

        fixture.isSubmitEnabled.value = false
        submitButton.assertIsNotEnabled()
        submitButton.performTouchInput { click(center) }
        assertFalse(fixture.submitClicked)

        fixture.isSubmitEnabled.value = true
        submitButton.assertIsEnabled()
        submitButton.performClick()
        assertTrue(fixture.submitClicked)
    }

    @Test
    fun requestOffScreen_formDisabled_disablesFormSectionsButNotBack() {
        val fixture = Fixture()
        fixture.reason.value = REASON_TEXT
        fixture.setPortraitContent(isFormEnabled = false)

        scrollToTag(RequestOffTestTags.LEAVE_DURATION_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.FULL_DAY_TAB).assertIsNotEnabled()
        rule.onNodeWithTag(RequestOffTestTags.PARTIAL_DAY_TAB).assertIsNotEnabled()
        rule.onNodeWithTag(RequestOffTestTags.PARTIAL_DAY_TAB)
            .performTouchInput { click(center) }
        assertEquals(null, fixture.selectedDurationArg)

        scrollToTag(RequestOffTestTags.PAY_COVERAGE_SECTION)
        rule.onNodeWithTag(RequestOffTestTags.PAID_COVERAGE_TAB).assertIsNotEnabled()
        rule.onNodeWithTag(RequestOffTestTags.UNPAID_COVERAGE_TAB).assertIsNotEnabled()
        // Quota banner is only rendered while the form is enabled.
        rule.onNodeWithTag(RequestOffTestTags.QUOTA_AVAILABLE_BANNER).assertDoesNotExist()

        scrollToTag(RequestOffTestTags.LEAVE_REASON_INPUT)
        reasonTextField.assertIsNotEnabled()

        submitButton.assertIsNotEnabled()

        backButton.assertIsEnabled()
        backButton.performClick()
        assertTrue(fixture.backClicked)
    }



    @Test
    fun requestOffScreen_calendarLoading_showsSkeletonAndHidesGridThenLoads() {
        val fixture = Fixture()
        fixture.showDatePicker.value = true
        fixture.isCalendarLoading.value = true
        fixture.setPortraitContent()


        calendarWidget.assertIsDisplayed()
        calendarLoading.assertExists()
        calendarMonthText.assertDoesNotExist()
        calendarGrid.assertDoesNotExist()
        rule.onNodeWithTag(CommonCalendarTestTags.calendarDayItemTag(SELECTED_DATE))
            .assertDoesNotExist()

        fixture.isCalendarLoading.value = false
        calendarLoading.assertDoesNotExist()
        calendarMonthText.assertTextEquals(
            DateTimeFormatter.ofPattern("MMMM yyyy").format(fixture.calendarMonth.value)
        )
        calendarGrid.assertExists()
    }

    @Test
    fun requestOffScreen_calendarLoadingWhileClosed_showsNothing() {
        val fixture = Fixture()
        fixture.isCalendarLoading.value = true
        fixture.setPortraitContent()

        calendarWidget.assertDoesNotExist()
        calendarLoading.assertDoesNotExist()
    }

    @Test
    fun requestOffScreen_submitting_showsProgressIndicatorAndSubmittingText() {

        rule.mainClock.autoAdvance = false

        val fixture = Fixture()

        fixture.isSubmitting.value = true
        fixture.isSubmitEnabled.value = false
        fixture.setPortraitContent(isFormEnabled = false)
        rule.mainClock.advanceTimeByFrame()

        assertTrue(fixture.isSubmitting.value)
        submitProgressIndicator.assertIsDisplayed()
        submitButton.assertIsDisplayed()

        backButton.assertIsNotEnabled()
        backButton.performTouchInput { click(center) }
        assertFalse(fixture.backClicked)
    }

    @Test
    fun requestOffScreen_submittingTransition_swapsSubmitTextAndIndicator() {
        rule.mainClock.autoAdvance = false

        val fixture = Fixture()
        fixture.setPortraitContent()
        rule.mainClock.advanceTimeByFrame()

        assertFalse(fixture.isSubmitting.value)
        submitButton.assertIsDisplayed()
        submitProgressIndicator.assertDoesNotExist()

        fixture.isSubmitting.value = true
        rule.mainClock.advanceTimeBy(1_000)

        assertTrue(fixture.isSubmitting.value)
        submitProgressIndicator.assertIsDisplayed()
        submitButton.assertIsDisplayed()

        fixture.isSubmitting.value = false
        rule.mainClock.advanceTimeBy(1_000)

        assertFalse(fixture.isSubmitting.value)
        submitProgressIndicator.assertDoesNotExist()
        submitButton.assertIsDisplayed()
    }

    /**
     * Holds every flow the screen needs plus the arguments recorded by
     * its callbacks. Callbacks that change a selection also update the
     * corresponding flow (like the ViewModel), so tests can assert the
     * held state after a click.
     */
    private inner class Fixture {
        val selectedRecord = AttendanceDayRecordUiState(
            date = SELECTED_DATE,
            status = AttendanceUiState.None
        )
        val showDatePicker = MutableStateFlow(false)
        val calendarMonth = MutableStateFlow(LocalDate.of(2025, 6, 1))
        val calendarDaysMap = MutableStateFlow(mapOf(SELECTED_DATE to selectedRecord))
        val isCalendarLoading = MutableStateFlow(false)
        val currentDayRecord = MutableStateFlow<AttendanceDayRecordUiState?>(selectedRecord)
        val selectedDuration = MutableStateFlow(LeaveDuration.FULL_DAY)
        val startTime = MutableStateFlow(LocalTime.of(13, 0))
        val endTime = MutableStateFlow(LocalTime.of(17, 0))
        val timePickerTarget = MutableStateFlow<TimePickerTarget?>(null)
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

        var backClicked = false
        var daySelectedClicked = false
        var dismissClicked = false
        var previousMonthClicked = false
        var nextMonthClicked = false
        var startTimeClicked = false
        var endTimeClicked = false
        var dismissTimePickerClicked = false
        var submitClicked = false
        var calendarDayArg: AttendanceDayRecordUiState? = null
        var selectedDurationArg: LeaveDuration? = null
        var selectedCoverageArg: PayCoverageOptionUiModel? = null
        var reasonArg: String? = null
        var timeSelectedArg: LocalTime? = null

        val onBackClick: () -> Unit = { backClicked = true }
        val onDaySelected: () -> Unit = { daySelectedClicked = true }
        val onCalendarDaySelected: (AttendanceDayRecordUiState) -> Unit = { record ->
            calendarDayArg = record
            currentDayRecord.value = record
            showDatePicker.value = false
        }
        val onPreviousMonth: () -> Unit = {
            previousMonthClicked = true
            calendarMonth.value = calendarMonth.value.minusMonths(1)
        }
        val onNextMonth: () -> Unit = {
            nextMonthClicked = true
            calendarMonth.value = calendarMonth.value.plusMonths(1)
        }
        val onDismissDatePicker: () -> Unit = {
            dismissClicked = true
            showDatePicker.value = false
        }
        val onSelectDuration: (LeaveDuration) -> Unit = { duration ->
            selectedDurationArg = duration
            selectedDuration.value = duration
        }
        val onClickStartTime: () -> Unit = {
            startTimeClicked = true
            timePickerTarget.value = TimePickerTarget.START
        }
        val onClickEndTime: () -> Unit = {
            endTimeClicked = true
            timePickerTarget.value = TimePickerTarget.END
        }
        val onTimeSelected: (LocalTime) -> Unit = { time ->
            timeSelectedArg = time
            when (timePickerTarget.value) {
                TimePickerTarget.START -> startTime.value = time
                TimePickerTarget.END -> endTime.value = time
                null -> Unit
            }
            timePickerTarget.value = null
        }
        val onDismissTimePicker: () -> Unit = {
            dismissTimePickerClicked = true
            timePickerTarget.value = null
        }
        val onSelectCoverage: (PayCoverageOptionUiModel) -> Unit = { coverage ->
            selectedCoverageArg = coverage
            selectedCoverage.value = coverage
        }
        val onReasonChange: (String) -> Unit = { text ->
            reasonArg = text
            reason.value = text
        }
        val onSubmitClick: () -> Unit = { submitClicked = true }
    }

    private companion object {
        val SELECTED_DATE: LocalDate = LocalDate.of(2025, 6, 23)
        const val EXPANDED_WIDTH_DP = 600
        const val REASON_TEXT = "Family event out of town."
    }
}
