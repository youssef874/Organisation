package com.organisation.ui.common.components

import java.time.LocalDate

/**
 * Test tags owned by the common calendar components and applied directly
 * inside them (in `CommonCalendar.kt` / `CommonWeeklyCalendar.kt`), so
 * callers do not set calendar tags and do not pass tag strings through the
 * common widget APIs. This is the single source for monthly/weekly
 * calendar tags — tests must use these constants, not duplicates elsewhere.
 */
object CommonCalendarTestTags {
    const val CALENDAR_WIDGET = "calendarWidget"
    const val WEEKLY_CALENDAR_WIDGET = "weeklyCalendarWidget"
    const val PREVIOUS_MONTH_BUTTON = "previousMonthButton"
    const val NEXT_MONTH_BUTTON = "nextMonthButton"
    const val PREVIOUS_WEEK_BUTTON = "previousWeekButton"
    const val NEXT_WEEK_BUTTON = "nextWeekButton"
    const val CALENDAR_MONTH_TEXT = "calendarMonthText"
    const val CALENDAR_WEEK_TEXT = "calendarWeekText"
    const val CALENDAR_GRID = "calendarGrid"
    const val CALENDAR_LOADING_INDICATOR = "calendarLoadingIndicator"
    const val WEEKLY_CALENDAR_LOADING_INDICATOR = "weeklyCalendarLoadingIndicator"
    const val CALENDAR_DAY_ITEM = "calendarDayItem"

    /**
     * Dynamic per-day tag: the [CALENDAR_DAY_ITEM] base tag with the
     * date appended, e.g. `"calendarDayItem_2026-09-02"`. Every day item
     * in the common grids generates this tag from its own [LocalDate], so
     * tests can address a specific day directly via
     * `onNodeWithTag(CommonCalendarTestTags.calendarDayItemTag(date))`
     * instead of matching non-unique day-of-month text or list positions.
     */
    fun calendarDayItemTag(date: LocalDate): String = "${CALENDAR_DAY_ITEM}_$date"
}
