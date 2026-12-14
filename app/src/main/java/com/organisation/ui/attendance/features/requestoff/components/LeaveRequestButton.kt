package com.organisation.ui.attendance.features.requestoff.components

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.organisation.ui.attendance.features.requestoff.model.RequestOffTestTags
import com.organisation.ui.common.components.OrgPrimaryButton
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun LeaveRequestButton(
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isSubmitting: Boolean = false,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .shimmerEffect()
                    .testTag(RequestOffTestTags.LEAVE_REQUEST_BUTTON_LOADING_INDICATOR)
            )
        } else {
            OrgPrimaryButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag(RequestOffTestTags.SUBMIT_ACTION_BUTTON),
                isButtonEnabled = isEnabled,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    disabledContentColor = MaterialTheme.colorScheme.outline
                ),
                content = {
                    if (isSubmitting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag(RequestOffTestTags.SUBMIT_PROGRESS_INDICATOR),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = stringResource(R.string.submitting_request_label),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.submit_request_label),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                onClick = onClick
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun LeaveRequestButtonNormalPreview() {
    OrganisationTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            LeaveRequestButton(
                isEnabled = true,
                isSubmitting = false,
                onClick = {}
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun LeaveRequestButtonSubmittingPreview() {
    OrganisationTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            LeaveRequestButton(
                isEnabled = true,
                isSubmitting = true,
                onClick = {}
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun LeaveRequestButtonLoadingPreview() {
    OrganisationTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            LeaveRequestButton(
                isEnabled = true,
                isSubmitting = true,
                isLoading = true,
                onClick = {}
            )
        }
    }
}

@OrganisationPreviews
@Composable
private fun LeaveRequestButtonDisabledPreview() {
    OrganisationTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            LeaveRequestButton(
                isEnabled = false,
                isSubmitting = false,
                onClick = {}
            )
        }
    }
}
