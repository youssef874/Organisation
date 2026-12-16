package com.organisation.ui.attendance.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.organisation.OrganisationPreviews
import com.organisation.R
import com.organisation.domaine.attendance.model.AttendanceStatus
import com.organisation.ui.attendance.model.AttendanceDayRecordUiState
import com.organisation.ui.attendance.model.AttendanceTestTags
import com.organisation.ui.attendance.model.AttendanceUiState
import com.organisation.ui.common.blinkEffect
import com.organisation.ui.common.components.OrgPrimaryButton
import com.organisation.ui.common.shimmerEffect
import com.organisation.ui.theme.OrganisationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

@Composable
fun AttendanceActionButtons(
    modifier: Modifier = Modifier,
    record: StateFlow<AttendanceDayRecordUiState>,
    isProcessing: StateFlow<Boolean>,
    isLoading: StateFlow<Boolean>,
    isVisible: StateFlow<Boolean>,
    onRequestOff: () -> Unit,
    cancelRequest: () -> Unit
) {
    val visible by isVisible.collectAsStateWithLifecycle()

    if (visible){
        Column(
            modifier = modifier.testTag(AttendanceTestTags.ACTION_BUTTONS),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val loading by isLoading.collectAsStateWithLifecycle()
            if (loading) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .shimmerEffect()
                        .testTag(AttendanceTestTags.ACTION_BUTTONS_LOADING_INDICATOR)
                )
            } else {
                val currentRecord by record.collectAsStateWithLifecycle()
                val processing by isProcessing.collectAsStateWithLifecycle()
                val isRequestInProgress = currentRecord.requestedStatus != null
                when (currentRecord.status.actions) {
                    AttendanceUiState.AttendanceActions.REQUEST_LEAVE -> {
                        OrgPrimaryButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(AttendanceTestTags.REQUEST_OFF_BUTTON)
                                .blinkEffect(enabled = isRequestInProgress, initialAlpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(16.dp),
                            isButtonEnabled = !processing,
                            onClick = {
                                onRequestOff()
                            }
                        ) {
                            Icon(Icons.Default.Payments, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.request_day_or_partial_off_label))
                        }
                    }
                    AttendanceUiState.AttendanceActions.CANCEL_LEAVE_LEAVE -> {
                        OrgPrimaryButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(AttendanceTestTags.CANCEL_REQUEST_BUTTON)
                                .blinkEffect(enabled = isRequestInProgress, initialAlpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            isButtonEnabled = !processing,
                            onClick = {
                                cancelRequest()
                            }
                        ) {
                            Text(stringResource(R.string.cancel_request_label))
                        }
                    }
                    AttendanceUiState.AttendanceActions.NONE -> {
                        // Do not show any action button
                    }
                }
            }
        }
    }
}

@OrganisationPreviews
@Composable
fun AttendanceActionButtonsAbsentOrPresentPreview() {
    OrganisationTheme {
        Scaffold { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            ) {
                AttendanceActionButtons(
                    record = MutableStateFlow(
                        AttendanceDayRecordUiState(
                            id = 1L,
                            date = LocalDate.now(),
                            status = AttendanceUiState.Absent
                        )
                    ),
                    isProcessing = MutableStateFlow(false),
                    isLoading = MutableStateFlow(false),
                    isVisible = MutableStateFlow(true),
                    onRequestOff = {},
                    cancelRequest = {}
                )
            }
        }

    }
}

@OrganisationPreviews
@Composable
fun AttendanceActionButtonsPendingPreview() {
    OrganisationTheme {
        Scaffold { innerPadding ->
            AttendanceActionButtons(
                record = MutableStateFlow(
                    AttendanceDayRecordUiState(
                        id = 1L,
                        date = LocalDate.now(),
                        status = AttendanceUiState.PaidLeave
                    )
                ),
                modifier = Modifier.padding(innerPadding),
                isProcessing = MutableStateFlow(false),
                isLoading = MutableStateFlow(false),
                isVisible = MutableStateFlow(true),
                onRequestOff = {},
                cancelRequest = {}
            )
        }

    }
}

@OrganisationPreviews
@Composable
fun AttendanceActionButtonsRequestInProgressPreview() {
    OrganisationTheme {
        Scaffold { innerPadding ->
            AttendanceActionButtons(
                record = MutableStateFlow(
                    AttendanceDayRecordUiState(
                        id = 1L,
                        date = LocalDate.now(),
                        status = AttendanceUiState.None,
                        requestedStatus = AttendanceStatus.PaidLeave
                    )
                ),
                modifier = Modifier.padding(innerPadding),
                isProcessing = MutableStateFlow(false),
                isLoading = MutableStateFlow(false),
                isVisible = MutableStateFlow(true),
                onRequestOff = {},
                cancelRequest = {}
            )
        }
    }
}

@OrganisationPreviews
@Composable
fun AttendanceActionButtonsLoadingPreview() {
    OrganisationTheme {
        Scaffold { innerPadding ->
            AttendanceActionButtons(
                record = MutableStateFlow(
                    AttendanceDayRecordUiState(
                        id = 1L,
                        date = LocalDate.now(),
                        status = AttendanceUiState.Absent
                    )
                ),
                isLoading = MutableStateFlow(true),
                isProcessing = MutableStateFlow(false),
                isVisible = MutableStateFlow(true),
                modifier = Modifier.padding(innerPadding),
                onRequestOff = {},
                cancelRequest = {}
            )
        }

    }
}
