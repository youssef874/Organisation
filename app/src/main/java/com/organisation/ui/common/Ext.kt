package com.organisation.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.common.components.model.CalendarEvent
import java.time.LocalDate

fun Modifier.shimmerEffect(): Modifier = composed {
    var size by remember {
        mutableStateOf(IntSize.Zero)
    }
    val transition = rememberInfiniteTransition(label = "")
    val startOffSetX by transition.animateFloat(
        initialValue = -2 * size.width.toFloat(),
        targetValue = 2 * size.width.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1000)
        ), label = ""
    )
    background(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xC6E6DFDF),
                Color(0xFFA09D9D),
                Color(0xDCE6DFDF)
            ),
            start = Offset(startOffSetX, 0f),
            end = Offset(startOffSetX + size.width.toFloat(), size.height.toFloat())
        )
    ).onGloballyPositioned {
        size = it.size
    }
}

fun Modifier.blinkEffect(
    enabled: Boolean = true,
    initialAlpha: Float = 0.6f,
    targetAlpha: Float = 1.0f,
    durationMillis: Int = 800
): Modifier = composed {
    if (!enabled) {
        this
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "blink")
        val alpha by infiniteTransition.animateFloat(
            initialValue = initialAlpha,
            targetValue = targetAlpha,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis),
                repeatMode = RepeatMode.Reverse
            ),
            label = "blinkAlpha"
        )
        this.alpha(alpha)
    }
}

/**
 * Maps an attendance day record to the generic [CalendarEvent] used by the
 * common calendar components ([com.organisation.ui.common.components.CommonCalendarWidget]
 * and [com.organisation.ui.common.components.CommonWeeklyCalendarWidget]).
 *
 * All rendering decisions are defined by `AttendanceUiState` itself: event
 * statuses inherit a translucent container tint and the status colour as
 * the event (text/dot) colour; container-only statuses (Holiday,
 * PersonalHoliday, Weekend, None) override both to a full-strength
 * container with `eventColor = null`, so the common day item shows no
 * indicator dot (it only draws a dot when the event colour is set) and
 * the text falls back to the theme's on-surface colour.
 */
fun AttendanceDayRecordUiState.toCalendarEvent(): CalendarEvent = CalendarEvent(
    localDate = date,
    containerColor = status.containerColor,
    eventColor = status.eventColor,
    isEnable = enable
)

fun Map<LocalDate, AttendanceDayRecordUiState>.toCalendarEvents(): Map<LocalDate, CalendarEvent> =
    mapValues { (_, record) -> record.toCalendarEvent() }
