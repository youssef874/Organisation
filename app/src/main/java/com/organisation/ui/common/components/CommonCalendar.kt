package com.organisation.ui.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.common.components.model.CalendarEvent
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CommonCalendarWidget(
    modifier: Modifier = Modifier,
    month: LocalDate = LocalDate.now(),
    currentDate: LocalDate = LocalDate.now(),
    eventsMap: Map<LocalDate, CalendarEvent> = emptyMap(),
    isLoading: Boolean = false,
    showPreviousAndNextDays: Boolean = false,
    onDateClick: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {}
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
            .testTag(CommonCalendarTestTags.CALENDAR_WIDGET),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            if (isLoading) {
                CommonCalendarSkeleton()
            } else {
                CommonCalendarMonthNavigator(
                    currentMonthDate = month,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
                Spacer(Modifier.height(24.dp))
                CommonCalendarHeader()
                Spacer(Modifier.height(16.dp))
                CommonCalendarGrid(
                    month = month,
                    currentDate = currentDate,
                    eventsMap = eventsMap,
                    showPreviousAndNextDays = showPreviousAndNextDays,
                    onDateClick = onDateClick
                )
            }
        }
    }
}

@Composable
fun CommonCalendarMonthNavigator(
    modifier: Modifier = Modifier,
    currentMonthDate: LocalDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val monthYearText = remember(currentMonthDate) {
        val formatter = DateTimeFormatter.ofPattern("MMMM yyyy")
        currentMonthDate.format(formatter)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPreviousMonth,
            modifier = Modifier.testTag(CommonCalendarTestTags.PREVIOUS_MONTH_BUTTON)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_month_label),
                tint = colorScheme.onSurface
            )
        }

        Text(
            modifier = Modifier.testTag(CommonCalendarTestTags.CALENDAR_MONTH_TEXT),
            text = monthYearText,
            style = MaterialTheme.typography.titleMedium,
            color = colorScheme.onSurface
        )

        IconButton(
            onClick = onNextMonth,
            modifier = Modifier.testTag(CommonCalendarTestTags.NEXT_MONTH_BUTTON)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_month_label),
                tint = colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CommonCalendarHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        listOf(
            stringResource(R.string.mon_label),
            stringResource(R.string.tue_label),
            stringResource(R.string.wed_label),
            stringResource(R.string.thu_string),
            stringResource(R.string.fri_label),
            stringResource(R.string.sat_label),
            stringResource(R.string.sun_label)
        ).forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CommonCalendarGrid(
    month: LocalDate,
    currentDate: LocalDate,
    eventsMap: Map<LocalDate, CalendarEvent>,
    modifier: Modifier = Modifier,
    showPreviousAndNextDays: Boolean = true,
    onDateClick: (LocalDate) -> Unit
) {
    val yearMonth = remember(month) { YearMonth.from(month) }
    val daysInMonth = remember(yearMonth) { yearMonth.lengthOfMonth() }

    val paddingDays = remember(month) {
        val firstDayOfMonth = yearMonth.atDay(1)
        val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value
        firstDayOfWeek - 1
    }

    val prevYearMonth = remember(yearMonth) { yearMonth.minusMonths(1) }
    val nextYearMonth = remember(yearMonth) { yearMonth.plusMonths(1) }

    val trailingDays = remember(paddingDays, daysInMonth) {
        (7 - ((paddingDays + daysInMonth) % 7)) % 7
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag(CommonCalendarTestTags.CALENDAR_GRID),
        userScrollEnabled = false
    ) {
        // Previous month padding days
        if (showPreviousAndNextDays) {
            val prevMonthLength = prevYearMonth.lengthOfMonth()
            for (i in 0 until paddingDays) {
                val dayNum = prevMonthLength - paddingDays + 1 + i
                val date = prevYearMonth.atDay(dayNum)
                item(key = "prev_$date") {
                    val event = eventsMap[date] ?: CalendarEvent(localDate = date)
                    val isSelected = date == currentDate
                    CommonCalendarDayItem(
                        dayOfMonth = dayNum,
                        event = event,
                        isSelected = isSelected,
                        isCurrentMonth = false,
                        onClick = { if (event.isEnable) onDateClick(date) }
                    )
                }
            }
        } else {
            repeat(paddingDays) {
                item(key = "padding_$it") { Spacer(Modifier.size(36.dp)) }
            }
        }

        for (day in 1..daysInMonth) {
            item(key = day) {
                val date = yearMonth.atDay(day)
                val event = eventsMap[date] ?: CalendarEvent(localDate = date)
                val isSelected = date == currentDate

                CommonCalendarDayItem(
                    dayOfMonth = day,
                    event = event,
                    isSelected = isSelected,
                    isCurrentMonth = true,
                    onClick = { if (event.isEnable) onDateClick(date) }
                )
            }
        }

        // Next month trailing days
        if (showPreviousAndNextDays) {
            for (i in 1..trailingDays) {
                val date = nextYearMonth.atDay(i)
                item(key = "next_$date") {
                    val event = eventsMap[date] ?: CalendarEvent(localDate = date)
                    val isSelected = date == currentDate
                    CommonCalendarDayItem(
                        dayOfMonth = i,
                        event = event,
                        isSelected = isSelected,
                        isCurrentMonth = false,
                        onClick = { if (event.isEnable) onDateClick(date) }
                    )
                }
            }
        }
    }
}

@Composable
fun CommonCalendarDayItem(
    dayOfMonth: Int,
    event: CalendarEvent,
    isSelected: Boolean,
    isCurrentMonth: Boolean = true,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = event.containerColor
    val eventColor = event.eventColor
    val isEnabled = event.isEnable

    val backgroundColor = when {
        isSelected -> colorScheme.primary
        containerColor != null -> containerColor
        else -> Color.Transparent
    }

    val textColor = when {
        isSelected -> colorScheme.onPrimary
        !isCurrentMonth -> colorScheme.onSurfaceVariant
        else -> eventColor ?: colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .testTag(CommonCalendarTestTags.calendarDayItemTag(event.localDate))
            .aspectRatio(1f)
            .background(
                color = backgroundColor,
                shape = MaterialTheme.shapes.medium
            )
            .alpha(if (isEnabled) 1f else 0.3f)
            .clickable(enabled = isEnabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayOfMonth.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = textColor
            )
            if (eventColor != null && !isSelected) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(eventColor, CircleShape)
                )
            }
        }
    }
}

@Composable
fun CommonCalendarSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CommonCalendarTestTags.CALENDAR_LOADING_INDICATOR)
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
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
    }
}

private fun previewMonthStart(): LocalDate = LocalDate.now().withDayOfMonth(1)

private fun previewEventsMap(): Map<LocalDate, CalendarEvent> {
    val monthStart = previewMonthStart()
    return mapOf(
        monthStart.plusDays(9) to CalendarEvent(
            localDate = monthStart.plusDays(9),
            containerColor = Color(0xFFE0F2FE),
            eventColor = Color(0xFF0284C7)
        ),
        monthStart.plusDays(16) to CalendarEvent(
            localDate = monthStart.plusDays(16),
            containerColor = Color(0xFFFEE2E2),
            eventColor = Color(0xFFDC2626)
        )
    )
}

@Composable
private fun CommonCalendarPreviewContent(
    eventsMap: Map<LocalDate, CalendarEvent> = emptyMap(),
    isLoading: Boolean = false,
    showPreviousAndNextDays: Boolean = false
) {
    val today = LocalDate.now()
    var selectedDate by remember { mutableStateOf(today) }

    CommonCalendarWidget(
        month = today,
        currentDate = selectedDate,
        eventsMap = eventsMap,
        isLoading = isLoading,
        showPreviousAndNextDays = showPreviousAndNextDays,
        onDateClick = { selectedDate = it }
    )
}

@OrganisationPreviews
@Composable
fun CommonCalendarWidgetPreview() {
    OrganisationTheme {
        CommonCalendarPreviewContent(eventsMap = previewEventsMap())
    }
}

@OrganisationPreviews
@Composable
fun CommonCalendarWidgetLoadingPreview() {
    OrganisationTheme {
        CommonCalendarPreviewContent(isLoading = true)
    }
}

@OrganisationPreviews
@Composable
fun CommonCalendarWidgetEmptyPreview() {
    OrganisationTheme {
        CommonCalendarPreviewContent()
    }
}

@OrganisationPreviews
@Composable
fun CommonCalendarWidgetDisabledEventPreview() {
    OrganisationTheme {
        val monthStart = previewMonthStart()
        CommonCalendarPreviewContent(
            eventsMap = mapOf(
                monthStart.plusDays(9) to CalendarEvent(
                    localDate = monthStart.plusDays(9),
                    containerColor = Color(0xFFE0F2FE),
                    eventColor = Color(0xFF0284C7)
                ),
                monthStart.plusDays(19) to CalendarEvent(
                    localDate = monthStart.plusDays(19),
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
fun CommonCalendarWidgetPreviousAndNextDaysPreview() {
    OrganisationTheme {
        val monthStart = previewMonthStart()
        CommonCalendarPreviewContent(
            eventsMap = mapOf(
                monthStart.minusDays(1) to CalendarEvent(
                    localDate = monthStart.minusDays(1),
                    containerColor = Color(0xFFE0F2FE),
                    eventColor = Color(0xFF0284C7)
                ),
                monthStart.plusDays(9) to CalendarEvent(
                    localDate = monthStart.plusDays(9),
                    containerColor = Color(0xFFFEE2E2),
                    eventColor = Color(0xFFDC2626)
                ),
                monthStart.plusMonths(1) to CalendarEvent(
                    localDate = monthStart.plusMonths(1),
                    containerColor = Color(0xFFE0F2FE),
                    eventColor = Color(0xFF0284C7)
                )
            ),
            showPreviousAndNextDays = true
        )
    }
}


