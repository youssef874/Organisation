package com.organisation.ui.attendance.features.requestoff.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun RequestLeaveTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBackEnabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            enabled = isBackEnabled
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_label),
                tint = if (isBackEnabled) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
        }
        Text(
            text = stringResource(R.string.request_time_off_label),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestLeaveTopBarEnabledPreview() {
    OrganisationTheme {
        RequestLeaveTopBar(
            onBackClick = {},
            isBackEnabled = true
        )
    }
}

@OrganisationPreviews
@Composable
private fun RequestLeaveTopBarDisabledPreview() {
    OrganisationTheme {
        RequestLeaveTopBar(
            onBackClick = {},
            isBackEnabled = false
        )
    }
}
