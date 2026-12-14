package com.organisation.ui.attendance.features.requestoff.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.common.components.OrgOutlineTextField
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun LeaveReasonInput(
    modifier: Modifier = Modifier,
    reason: String,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onReasonChange: (String) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.reason_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .shimmerEffect()
                    .testTag(RequestOffTestTags.LEAVE_REASON_LOADING_INDICATOR)
            )
        } else {
            OrgOutlineTextField(
                text = reason,
                onValueChanged = onReasonChange,
                isEnabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(RequestOffTestTags.LEAVE_REASON_FIELD),
                minLines = 3,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.reason_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContainerColor = MaterialTheme.colorScheme.background,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledTextColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun LeaveReasonEmptyPreview() {
    OrganisationTheme {
        LeaveReasonInput(
            reason = "",
            onReasonChange = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveReasonFilledPreview() {
    OrganisationTheme {
        LeaveReasonInput(
            reason = "Doctor's appointment came up, need to leave for the rest of the day.",
            onReasonChange = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveReasonLoadingPreview() {
    OrganisationTheme {
        LeaveReasonInput(
            reason = "",
            isLoading = true,
            onReasonChange = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}

@OrganisationPreviews
@Composable
private fun LeaveReasonDisabledPreview() {
    OrganisationTheme {
        LeaveReasonInput(
            reason = "Family event out of town.",
            enabled = false,
            onReasonChange = {},
            modifier = Modifier
                .padding(16.dp)
                .background(color = MaterialTheme.colorScheme.background)
        )
    }
}
