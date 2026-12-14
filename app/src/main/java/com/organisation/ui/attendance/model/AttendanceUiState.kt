package com.organisation.ui.attendance.model

import androidx.compose.ui.graphics.Color
import com.organisation.R
import com.organisation.domaine.attendance.model.AttendanceStatus
import com.organisation.ui.theme.AppAbsentColor
import com.organisation.ui.theme.AppLeaveColor
import com.organisation.ui.theme.AppNoneColor
import com.organisation.ui.theme.AppPartialLeaveColor
import com.organisation.ui.theme.AppPendingColor
import com.organisation.ui.theme.AppPresentColor
import com.organisation.ui.theme.AppWeekendColor

sealed class AttendanceUiState {

    enum class AttendanceActions{
        CANCEL_LEAVE_LEAVE, REQUEST_LEAVE, NONE
    }

    abstract val stringRes: Int

    /** Identity/display colour (badge, stat card). Never null. */
    abstract val color: Color

    abstract val actions: AttendanceActions

    /**
     * Calendar day-cell background colour.
     *
     * Default (event statuses): translucent tint of [color].
     * Container-only statuses (Holiday, PersonalHoliday, Weekend, None)
     * override this to return the full [color].
     */
    open val containerColor: Color
        get() = color.copy(alpha = 0.2f)

    /**
     * Calendar dot/text colour — mapped 1:1 to `CalendarEvent.eventColor`.
     *
     * Default (event statuses): [color], so the indicator dot is shown.
     * Container-only statuses override this to `null`, so no dot is drawn
     * and the text falls back to the theme's on-surface colour.
     *
     * NOTE: container-only statuses must override BOTH [containerColor]
     * and [eventColor] together.
     */
    open val eventColor: Color?
        get() = color

    data object Present : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_present
        override val color: Color
            get() = AppPresentColor
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }

    //TODO CHANE IT TO BE ABLE MAKE REQUEST WHEN PRESENT
    data object Absent : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_absent
        override val color: Color
            get() = AppAbsentColor
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }

    data object PaidLeave : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_paid_leave
        override val color: Color
            get() = AppLeaveColor
        override val actions: AttendanceActions
            get() = AttendanceActions.CANCEL_LEAVE_LEAVE
    }

    data object PaidPartialLeave : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_paid_partial_leave
        override val color: Color
            get() = AppPartialLeaveColor
        override val actions: AttendanceActions
            get() = AttendanceActions.CANCEL_LEAVE_LEAVE
    }

    data object UnpaidLeave : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_unpaid_leave
        override val color: Color
            get() = AppLeaveColor
        override val actions: AttendanceActions
            get() = AttendanceActions.CANCEL_LEAVE_LEAVE
    }

    data object UnpaidPartialLeave : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_unpaid_partial_leave
        override val color: Color
            get() = AppPartialLeaveColor
        override val actions: AttendanceActions
            get() = AttendanceActions.CANCEL_LEAVE_LEAVE
    }

    data object Holiday : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_holiday
        override val color: Color
            get() = AppWeekendColor
        override val containerColor: Color
            get() = color
        override val eventColor: Color?
            get() = null
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }

    data object PersonalHoliday : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_personal_holiday
        override val color: Color
            get() = AppWeekendColor
        override val containerColor: Color
            get() = color
        override val eventColor: Color?
            get() = null
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }

    data object None : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_none
        override val color: Color
            get() = AppNoneColor
        override val containerColor: Color
            get() = color
        override val eventColor: Color?
            get() = null
        override val actions: AttendanceActions
            get() = AttendanceActions.REQUEST_LEAVE
    }

    data object InProgress : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_in_progress
        override val color: Color
            get() = AppPendingColor
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }

    data object Weekend : AttendanceUiState() {
        override val stringRes: Int
            get() = R.string.status_weekend
        override val color: Color
            get() = AppWeekendColor
        override val containerColor: Color
            get() = color
        override val eventColor: Color?
            get() = null
        override val actions: AttendanceActions
            get() = AttendanceActions.NONE
    }
}

fun AttendanceStatus.toUiState(): AttendanceUiState = when (this) {
    AttendanceStatus.Present -> AttendanceUiState.Present
    AttendanceStatus.Absent -> AttendanceUiState.Absent
    AttendanceStatus.PaidLeave -> AttendanceUiState.PaidLeave
    AttendanceStatus.PaidPartialLeave -> AttendanceUiState.PaidPartialLeave
    AttendanceStatus.UnpaidLeave -> AttendanceUiState.UnpaidLeave
    AttendanceStatus.UnpaidPartialLeave -> AttendanceUiState.UnpaidPartialLeave
    AttendanceStatus.Holiday -> AttendanceUiState.Holiday
    AttendanceStatus.PersonalHoliday -> AttendanceUiState.PersonalHoliday
    AttendanceStatus.None -> AttendanceUiState.None
    AttendanceStatus.InProgress -> AttendanceUiState.InProgress
    AttendanceStatus.Weekend -> AttendanceUiState.Weekend
}

fun AttendanceUiState.toAttendanceStatus(): AttendanceStatus = when (this) {
    is AttendanceUiState.Present -> AttendanceStatus.Present
    is AttendanceUiState.Absent -> AttendanceStatus.Absent
    is AttendanceUiState.PaidLeave -> AttendanceStatus.PaidLeave
    is AttendanceUiState.PaidPartialLeave -> AttendanceStatus.PaidPartialLeave
    is AttendanceUiState.UnpaidLeave -> AttendanceStatus.UnpaidLeave
    is AttendanceUiState.UnpaidPartialLeave -> AttendanceStatus.UnpaidPartialLeave
    is AttendanceUiState.Holiday -> AttendanceStatus.Holiday
    is AttendanceUiState.PersonalHoliday -> AttendanceStatus.PersonalHoliday
    is AttendanceUiState.None -> AttendanceStatus.None
    is AttendanceUiState.InProgress -> AttendanceStatus.InProgress
    is AttendanceUiState.Weekend -> AttendanceStatus.Weekend
}
