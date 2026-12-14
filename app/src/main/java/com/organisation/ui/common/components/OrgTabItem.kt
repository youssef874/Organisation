package com.organisation.ui.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun OrgTabItem(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    if (badgeText != null) {
        val borderColor = when {
            !enabled -> MaterialTheme.colorScheme.outline
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        }

        val backgroundColor = when {
            !enabled -> MaterialTheme.colorScheme.background
            selected -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surface
        }

        val titleColor = when {
            !enabled -> MaterialTheme.colorScheme.outline
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        }

        val badgeBgColor = when {
            !enabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            else -> MaterialTheme.colorScheme.background
        }

        val badgeTextColor = when {
            !enabled -> MaterialTheme.colorScheme.outline
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.secondary
        }

        Surface(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled, onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = backgroundColor,
            border = BorderStroke(
                width = if (selected && enabled) 1.5.dp else 1.dp,
                color = borderColor
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )

                Box(
                    modifier = Modifier
                        .background(badgeBgColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeTextColor
                    )
                }
            }
        }
    } else {
        val containerColor = when {
            !enabled && selected -> MaterialTheme.colorScheme.outline
            selected -> MaterialTheme.colorScheme.surface
            else -> androidx.compose.ui.graphics.Color.Transparent
        }

        val textColor = when {
            !enabled -> MaterialTheme.colorScheme.outline
            selected -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.secondary
        }

        Surface(
            modifier = modifier
                .clip(RoundedCornerShape(9.dp))
                .clickable(enabled = enabled, onClick = onClick),
            shape = RoundedCornerShape(9.dp),
            color = containerColor,
            shadowElevation = if (selected && enabled) 1.dp else 0.dp
        ) {
            Box(
                modifier = Modifier.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor
                )
            }
        }
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemSelectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Selected Tab",
            selected = true,
            enabled = true,
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemUnselectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Unselected Tab",
            selected = false,
            enabled = true,
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemDisabledSelectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Disabled Selected",
            selected = true,
            enabled = false,
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemDisabledUnselectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Disabled Unselected",
            selected = false,
            enabled = false,
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemWithBadgeSelectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Paid",
            selected = true,
            enabled = true,
            badgeText = "4d left",
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemWithBadgeUnselectedPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Unpaid",
            selected = false,
            enabled = true,
            badgeText = "No limit",
            onClick = {}
        )
    }
}

@OrganisationPreviews
@Composable
private fun OrgTabItemWithBadgeDisabledPreview() {
    OrganisationTheme {
        OrgTabItem(
            label = "Unpaid",
            selected = false,
            enabled = false,
            badgeText = "Only option",
            onClick = {}
        )
    }
}