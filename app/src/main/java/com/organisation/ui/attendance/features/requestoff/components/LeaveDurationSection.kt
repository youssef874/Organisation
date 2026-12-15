package com.organisation.ui.attendance.features.requestoff.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.attendance.features.requestoff.model.LeaveDuration
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.common.TimeFieldChip
import com.organisation.ui.common.components.OrgTabItem
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LeaveDurationSection(
    modifier: Modifier = Modifier,
    selectedDuration: LeaveDuration,
    startTime: LocalTime,
    endTime: LocalTime,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onSelectDuration: (LeaveDuration) -> Unit,
    onClickStartTime: () -> Unit,
    onClickEndTime: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.duration_string),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )

        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(RequestOffTestTags.LEAVE_DURATION_LOADING_INDICATOR)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .shimmerEffect()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrgTabItem(
                    label = stringResource(R.string.full_day_label),
                    selected = selectedDuration == LeaveDuration.FULL_DAY,
                    enabled = enabled,
                    onClick = { onSelectDuration(LeaveDuration.FULL_DAY) },
                    modifier = Modifier.weight(1f).testTag(RequestOffTestTags.FULL_DAY_TAB)
                )
                OrgTabItem(
                    label = stringResource(R.string.partial_day_label),
                    selected = selectedDuration == LeaveDuration.PARTIAL_DAY,
                    enabled = enabled,
                    onClick = { onSelectDuration(LeaveDuration.PARTIAL_DAY) },
                    modifier = Modifier.weight(1f).testTag(RequestOffTestTags.PARTIAL_DAY_TAB)
                )
            }

            AnimatedVisibility(
                visible = selectedDuration == LeaveDuration.PARTIAL_DAY,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                PartialTimeWindowCard(
                    startTime = startTime,
                    endTime = endTime,
                    enabled = enabled,
                    onClickStartTime = onClickStartTime,
                    onClickEndTime = onClickEndTime
                )
            }
        }
    }
}

@Composable
private fun PartialTimeWindowCard(
    startTime: LocalTime,
    endTime: LocalTime,
    enabled: Boolean,
    onClickStartTime: () -> Unit,
    onClickEndTime: () -> Unit
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val formatter = remember(is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "hh:mm a", Locale.getDefault())
    }
    val timeRange = "${startTime.format(formatter)} – ${endTime.format(formatter)}"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimeFieldChip(
                    label = stringResource(R.string.from_label),
                    timeText = startTime.format(formatter),
                    enabled = enabled,
                    onClick = onClickStartTime,
                    modifier = Modifier.weight(1f).testTag(RequestOffTestTags.START_TIME_FIELD)
                )
                TimeFieldChip(
                    label = stringResource(R.string.to_label),
                    timeText = endTime.format(formatter),
                    enabled = enabled,
                    onClick = onClickEndTime,
                    modifier = Modifier.weight(1f).testTag(RequestOffTestTags.END_TIME_FIELD)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.requested_window_format, timeRange),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}


@OrganisationPreviews
@Composable
private fun LeaveDurationFullDayPreview() {
    OrganisationTheme {
        LeaveDurationSection(
            selectedDuration = LeaveDuration.FULL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            onSelectDuration = {},
            onClickStartTime = {},
            onClickEndTime = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveDurationPartialDayPreview() {
    OrganisationTheme {
        LeaveDurationSection(
            selectedDuration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            onSelectDuration = {},
            onClickStartTime = {},
            onClickEndTime = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveDurationLoadingPreview() {
    OrganisationTheme {
        LeaveDurationSection(
            selectedDuration = LeaveDuration.PARTIAL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            isLoading = true,
            onSelectDuration = {},
            onClickStartTime = {},
            onClickEndTime = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveDurationDisabledPreview() {
    OrganisationTheme {
        LeaveDurationSection(
            selectedDuration = LeaveDuration.FULL_DAY,
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(17, 0),
            enabled = false,
            onSelectDuration = {},
            onClickStartTime = {},
            onClickEndTime = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}
