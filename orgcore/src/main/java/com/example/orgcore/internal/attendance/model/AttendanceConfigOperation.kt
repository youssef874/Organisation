package com.example.orgcore.internal.attendance.model

import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.FeatureType

/**
 * Decoder route for an attendance configuration field.
 */
internal data class AttendanceConfigOperation(
    override val actionType: @AttendanceActionType String,
    override val featureType: @FeatureType String = FeatureType.ATTENDANCE
) : DecoderOperation
