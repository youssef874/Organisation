package com.organisation.ui.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.common.components.model.DateSelectorTestTags
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DateSelectorField(
    modifier: Modifier = Modifier,
    selectedDate: LocalDate?,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("EEE, MMMM d, yyyy", Locale.ENGLISH)
    val displayText = selectedDate?.format(formatter) ?: stringResource(
        R.string.select_a_date_label
    )

    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        selectedDate != null -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.secondary
    }

    val iconColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.date_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .shimmerEffect()
                    .testTag(DateSelectorTestTags.LOADING_INDICATOR)
            )
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(DateSelectorTestTags.FIELD_BUTTON)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled, onClick = onClick),
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.outline,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        !enabled -> MaterialTheme.colorScheme.outline
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selectedDate != null) FontWeight.Medium else FontWeight.Normal,
                            color = textColor
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.open_calendar_label),
                        tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OrganisationPreviews
@Composable
private fun DateSelectorEmptyPreview() {
    OrganisationTheme {
        DateSelectorField(
            selectedDate = null,
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun DateSelectorSelectedPreview() {
    OrganisationTheme {
        DateSelectorField(
            selectedDate = LocalDate.of(2025, 6, 5),
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun DateSelectorDisabledPreview() {
    OrganisationTheme {
        DateSelectorField(
            selectedDate = LocalDate.of(2025, 6, 5),
            enabled = false,
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun DateSelectorLoadingPreview() {
    OrganisationTheme {
        DateSelectorField(
            selectedDate = null,
            isLoading = true,
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}