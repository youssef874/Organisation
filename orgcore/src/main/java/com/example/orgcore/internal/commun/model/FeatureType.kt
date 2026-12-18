package com.example.orgcore.internal.commun.model

import androidx.annotation.StringDef

@StringDef(
    FeatureType.ATTENDANCE,
    FeatureType.AUTHENTICATION
)
@Target(AnnotationTarget.TYPE, AnnotationTarget.VALUE_PARAMETER)
annotation class FeatureType {
    companion object {
        const val ATTENDANCE = "attendance"
        const val AUTHENTICATION = "authentication"
    }
}
