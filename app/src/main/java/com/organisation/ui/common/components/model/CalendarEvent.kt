package com.organisation.ui.common.components.model

import androidx.compose.ui.graphics.Color
import java.time.LocalDate

data class CalendarEvent(
    val localDate: LocalDate,
    val containerColor: Color? = null,
    val eventColor: Color? = null,
    val isEnable: Boolean = true
)
