package com.organisation.ui.attendance.features.requestoff.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.PayCoverage
import com.organisation.ui.attendance.features.requestoff.model.PayCoverageOptionUiModel
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.common.components.OrgTabItem
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun PayCoverageSection(
    modifier: Modifier = Modifier,
    duration: LeaveDuration,
    options: List<PayCoverageOptionUiModel>,
    selectedCoverage: StateFlow<PayCoverageOptionUiModel>,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onSelectCoverage: (PayCoverageOptionUiModel) -> Unit,
) {
    if (isLoading) {
        PayCoverageLoadingContent(
            modifier = modifier,
            enabled = enabled
        )
        return
    }

    val currentSelected by selectedCoverage.collectAsStateWithLifecycle()
    var paidOption: PayCoverageOptionUiModel.Paid? = null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.pay_coverage_section_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.forEach { option ->
                val badgeText = when (option) {
                    is PayCoverageOptionUiModel.Paid -> {
                        paidOption = option
                        when (duration) {
                            LeaveDuration.FULL_DAY -> stringResource(R.string.remaining_days_format, option.badgeValue)
                            LeaveDuration.PARTIAL_DAY -> stringResource(R.string.remaining_hours_format, option.badgeValue)
                        }
                    }
                    is PayCoverageOptionUiModel.Unpaid -> {
                        when {
                            option.badgeValue >= 0 -> {
                                when (duration) {
                                    LeaveDuration.FULL_DAY -> stringResource(R.string.remaining_days_format, option.badgeValue)
                                    LeaveDuration.PARTIAL_DAY -> stringResource(R.string.remaining_hours_format, option.badgeValue)
                                }
                            }
                            option.badgeValue == -1 -> stringResource(R.string.no_limit_label)
                            else -> stringResource(R.string.only_option_label)
                        }
                    }
                }

                val tabTag = if (option.coverage == PayCoverage.PAID) {
                    RequestOffTestTags.PAID_COVERAGE_TAB
                } else {
                    RequestOffTestTags.UNPAID_COVERAGE_TAB
                }

                OrgTabItem(
                    label = stringResource(option.titleRes),
                    badgeText = badgeText,
                    selected = currentSelected == option,
                    enabled = enabled && option.enable,
                    onClick = { onSelectCoverage(option) },
                    modifier = Modifier.weight(1f).testTag(tabTag)
                )
            }
        }

        if (enabled) {
            when {
                paidOption == null -> UnpaidOnlyPolicyBanner(duration = duration)
                else -> {
                    if (paidOption.badgeValue == 0)
                        QuotaWarningBanner(duration = duration)
                    else
                        QuotaAvailableBanner(
                            duration = duration,
                            remainingValue = paidOption.badgeValue
                        )
                }
            }
        }
    }
}

@Composable
private fun PayCoverageLoadingContent(
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(RequestOffTestTags.PAY_COVERAGE_LOADING_INDICATOR),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.pay_coverage_section_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(2) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .shimmerEffect()
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(10.dp))
                .shimmerEffect()
        )
    }
}

@Composable
private fun QuotaAvailableBanner(
    duration: LeaveDuration,
    remainingValue: Int
) {
    val message = when (duration) {
        LeaveDuration.FULL_DAY ->
            stringResource(R.string.quota_available_full_day_message, remainingValue)
        LeaveDuration.PARTIAL_DAY ->
            stringResource(R.string.quota_available_partial_day_message, remainingValue)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(RequestOffTestTags.QUOTA_AVAILABLE_BANNER),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuotaWarningBanner(duration: LeaveDuration) {
    val title = when (duration) {
        LeaveDuration.FULL_DAY -> stringResource(R.string.paid_day_off_limit_reached_title)
        LeaveDuration.PARTIAL_DAY -> stringResource(R.string.paid_partial_day_off_limit_reached_title)
    }

    val description = when (duration) {
        LeaveDuration.FULL_DAY ->
            stringResource(R.string.paid_days_exhausted_full_day_description)
        LeaveDuration.PARTIAL_DAY ->
            stringResource(R.string.paid_hours_exhausted_partial_day_description)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(RequestOffTestTags.QUOTA_WARNING_BANNER),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun UnpaidOnlyPolicyBanner(duration: LeaveDuration) {
    val label = when (duration) {
        LeaveDuration.FULL_DAY -> stringResource(R.string.unpaid_day_off_label)
        LeaveDuration.PARTIAL_DAY -> stringResource(R.string.unpaid_partial_day_off_label)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(RequestOffTestTags.UNPAID_ONLY_BANNER),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.unpaid_leave_only_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.unpaid_leave_only_description, label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OrganisationPreviews
@Composable
private fun PayCoveragePaidAvailablePreview() {
    OrganisationTheme {
        PayCoverageSection(
            duration = LeaveDuration.FULL_DAY,
            options = listOf(
                PayCoverageOptionUiModel.Paid(4),
                PayCoverageOptionUiModel.Unpaid(-1)
            ),
            selectedCoverage = remember { MutableStateFlow(PayCoverageOptionUiModel.Paid(4)) },
            onSelectCoverage = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun PayCoveragePaidExhaustedPreview() {
    OrganisationTheme {
        PayCoverageSection(
            duration = LeaveDuration.FULL_DAY,
            options = listOf(
                PayCoverageOptionUiModel.Paid(0),
                PayCoverageOptionUiModel.Unpaid(-2)
            ),
            selectedCoverage = remember { MutableStateFlow(PayCoverageOptionUiModel.Unpaid(-2)) },
            onSelectCoverage = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun PayCoverageUnpaidOnlyPolicyPreview() {
    OrganisationTheme {
        PayCoverageSection(
            duration = LeaveDuration.PARTIAL_DAY,
            options = listOf(
                PayCoverageOptionUiModel.Unpaid(-2)
            ),
            selectedCoverage = remember { MutableStateFlow(PayCoverageOptionUiModel.Unpaid(-2)) },
            onSelectCoverage = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun PayCoverageLoadingPreview() {
    OrganisationTheme {
        PayCoverageSection(
            duration = LeaveDuration.FULL_DAY,
            options = listOf(
                PayCoverageOptionUiModel.Paid(4),
                PayCoverageOptionUiModel.Unpaid(-1)
            ),
            selectedCoverage = remember { MutableStateFlow(PayCoverageOptionUiModel.Paid(4)) },
            isLoading = true,
            onSelectCoverage = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun PayCoverageDisabledPreview() {
    OrganisationTheme {
        PayCoverageSection(
            duration = LeaveDuration.FULL_DAY,
            options = listOf(
                PayCoverageOptionUiModel.Paid(4),
                PayCoverageOptionUiModel.Unpaid(-1)
            ),
            selectedCoverage = remember { MutableStateFlow(PayCoverageOptionUiModel.Paid(4)) },
            enabled = false,
            onSelectCoverage = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}
