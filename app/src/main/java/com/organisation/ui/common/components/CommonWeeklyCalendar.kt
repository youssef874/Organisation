package com.organisation.ui.common.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.attendance.model.DateRange
import com.organisation.ui.common.components.model.CalendarEvent
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CommonWeeklyCalendarWidget(
    modifier: Modifier = Modifier,
    visibleRange: DateRange,
    currentDate: LocalDate = LocalDate.now(),
    eventsMap: Map<LocalDate, CalendarEvent> = emptyMap(),
    isLoading: Boolean = false,
    onDateClick: (LocalDate) -> Unit,
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {}
) {

    val colorScheme = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surface,
            contentColor = colorScheme.onSurface
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(CommonCalendarTestTags.WEEKLY_CALENDAR_WIDGET),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            if (isLoading) {
                CommonWeeklyCalendarSkeleton()
            } else {
                CommonWeeklyCalendarNavigator(
                    visibleRange = visibleRange,
                    onPreviousWeek = onPreviousWeek,
                    onNextWeek = onNextWeek
                )
                Spacer(Modifier.height(12.dp))
                CommonCalendarHeader()
                Spacer(Modifier.height(8.dp))
                CommonWeeklyCalendarGrid(
                    visibleRange = visibleRange,
                    currentDate = currentDate,
                    eventsMap = eventsMap,
                    onDateClick = onDateClick
                )
            }
        }
    }
}

@Composable
fun CommonWeeklyCalendarNavigator(
    modifier: Modifier = Modifier,
    visibleRange: DateRange,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val weekRangeText = remember(visibleRange) {
        val startFormatter = DateTimeFormatter.ofPattern("dd/MM")
        val endFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        "${visibleRange.start.format(startFormatter)} - ${visibleRange.end.format(endFormatter)}"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPreviousWeek,
            modifier = Modifier.testTag(CommonCalendarTestTags.PREVIOUS_WEEK_BUTTON)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_week_label),
                tint = colorScheme.onSurface
            )
        }

        Text(
            modifier = Modifier.testTag(CommonCalendarTestTags.CALENDAR_WEEK_TEXT),
            text = weekRangeText,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )

        IconButton(
            onClick = onNextWeek,
            modifier = Modifier.testTag(CommonCalendarTestTags.NEXT_WEEK_BUTTON)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_week_label),
                tint = colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CommonWeeklyCalendarGrid(
    modifier: Modifier = Modifier,
    visibleRange: DateRange,
    currentDate: LocalDate,
    eventsMap: Map<LocalDate, CalendarEvent>,
    onDateClick: (LocalDate) -> Unit
) {
    val weekDays = remember(visibleRange) {
        (0..6).map { visibleRange.start.plusDays(it.toLong()) }
    }

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false
    ) {
        items(weekDays, key = { it.toEpochDay() }) { date ->
            val event = eventsMap[date] ?: CalendarEvent(localDate = date)
            val isSelected = date == currentDate

            Box(modifier = Modifier.fillParentMaxWidth(1f / 7f)) {
                CommonCalendarDayItem(
                    dayOfMonth = date.dayOfMonth,
                    event = event,
                    isSelected = isSelected,
                    isCurrentMonth = true,
                    onClick = { if (event.isEnable) onDateClick(date) }
                )
            }
        }
    }
}

@Composable
fun CommonWeeklyCalendarSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CommonCalendarTestTags.WEEKLY_CALENDAR_LOADING_INDICATOR)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .shimmerEffect()
            )
            Box(
                modifier = Modifier
                    .size(120.dp, 20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .shimmerEffect()
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .shimmerEffect()
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(7) {
                Box(
                    modifier = Modifier
                        .size(30.dp, 12.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .shimmerEffect()
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(7) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .shimmerEffect()
                )
            }
        }
    }
}

private fun previewWeekStart(date: LocalDate = LocalDate.now()): LocalDate =
    date.minusDays((date.dayOfWeek.value - 1).toLong())

private fun previewWeekRange(): DateRange {
    val start = previewWeekStart()
    return DateRange(start, start.plusDays(6))
}

private fun previewEventsMap(weekStart: LocalDate = previewWeekStart()): Map<LocalDate, CalendarEvent> =
    mapOf(
        weekStart.plusDays(1) to CalendarEvent(
            localDate = weekStart.plusDays(1),
            containerColor = Color(0xFFE0F2FE),
            eventColor = Color(0xFF0284C7)
        ),
        weekStart.plusDays(3) to CalendarEvent(
            localDate = weekStart.plusDays(3),
            containerColor = Color(0xFFFEE2E2),
            eventColor = Color(0xFFDC2626)
        )
    )

@Composable
private fun CommonWeeklyCalendarPreviewContent(
    eventsMap: Map<LocalDate, CalendarEvent> = emptyMap(),
    isLoading: Boolean = false,
    visibleRange: DateRange = previewWeekRange(),
    initialSelectedDate: LocalDate = LocalDate.now()
) {
    var selectedDate by remember(initialSelectedDate) { mutableStateOf(initialSelectedDate) }

    CommonWeeklyCalendarWidget(
        visibleRange = visibleRange,
        currentDate = selectedDate,
        eventsMap = eventsMap,
        isLoading = isLoading,
        onDateClick = { selectedDate = it }
    )
}

@OrganisationPreviews
@Composable
fun CommonWeeklyCalendarWidgetPreview() {
    OrganisationTheme {
        CommonWeeklyCalendarPreviewContent(eventsMap = previewEventsMap())
    }
}

@OrganisationPreviews
@Composable
fun CommonWeeklyCalendarWidgetLoadingPreview() {
    OrganisationTheme {
        CommonWeeklyCalendarPreviewContent(isLoading = true)
    }
}

@OrganisationPreviews
@Composable
fun CommonWeeklyCalendarWidgetEmptyPreview() {
    OrganisationTheme {
        CommonWeeklyCalendarPreviewContent()
    }
}

@OrganisationPreviews
@Composable
fun CommonWeeklyCalendarWidgetDisabledEventPreview() {
    OrganisationTheme {
        val weekStart = previewWeekStart()
        CommonWeeklyCalendarPreviewContent(
            eventsMap = mapOf(
                weekStart.plusDays(1) to CalendarEvent(
                    localDate = weekStart.plusDays(1),
                    containerColor = Color(0xFFE0F2FE),
                    eventColor = Color(0xFF0284C7)
                ),
                weekStart.plusDays(4) to CalendarEvent(
                    localDate = weekStart.plusDays(4),
                    containerColor = Color(0xFFFEF3C7),
                    eventColor = Color(0xFFD97706),
                    isEnable = false
                )
            )
        )
    }
}

@OrganisationPreviews
@Composable
fun CommonWeeklyCalendarWidgetMonthCrossingPreview() {
    OrganisationTheme {
        val lastDayOfMonth = LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1)
        val weekStart = previewWeekStart(lastDayOfMonth)
        CommonWeeklyCalendarPreviewContent(
            eventsMap = previewEventsMap(weekStart),
            visibleRange = DateRange(weekStart, weekStart.plusDays(6)),
            initialSelectedDate = lastDayOfMonth
        )
    }
}
