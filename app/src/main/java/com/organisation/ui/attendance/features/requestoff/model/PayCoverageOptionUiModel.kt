package com.organisation.ui.attendance.features.requestoff.model

import androidx.compose.runtime.Immutable
import com.organisation.R

@Immutable
sealed class PayCoverageOptionUiModel {
    abstract val coverage: PayCoverage
    abstract val titleRes: Int
    abstract val badgeValue: Int
    abstract val enable: Boolean

    data class Paid(
        val remainingValue: Int
    ) : PayCoverageOptionUiModel() {
        override val coverage: PayCoverage = PayCoverage.PAID
        override val titleRes: Int = R.string.paid_label
        override val badgeValue: Int = remainingValue
        override val enable: Boolean = remainingValue > 0
    }

    data class Unpaid(
        val remainingValue: Int
    ) : PayCoverageOptionUiModel() {
        override val coverage: PayCoverage = PayCoverage.UNPAID
        override val titleRes: Int = R.string.unpaid_label
        override val badgeValue: Int = remainingValue
        override val enable: Boolean = true
    }
}
