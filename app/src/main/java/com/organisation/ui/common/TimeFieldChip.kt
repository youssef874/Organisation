package com.organisation.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun TimeFieldChip(
    label: String,
    timeText: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, if (enabled) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun TimeFieldChipEnabledPreview() {
    OrganisationTheme {
        TimeFieldChip(
            label = "Start Time",
            timeText = "09:00 AM",
            enabled = true,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@OrganisationPreviews
@Composable
private fun TimeFieldChipDisabledPreview() {
    OrganisationTheme {
        TimeFieldChip(
            label = "End Time",
            timeText = "05:00 PM",
            enabled = false,
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
