package com.organisation.ui.attendance.features.requestoff.model

/**
 * Which partial-day time field the time picker is currently editing.
 * A null target in the ViewModel's state flow means the picker is hidden.
 */
enum class TimePickerTarget {
    START,
    END,
}
