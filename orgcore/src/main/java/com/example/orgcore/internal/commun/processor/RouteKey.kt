package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.commun.model.FeatureType
import com.example.orgcore.internal.commun.model.JsonOperation

/**
 * Hash key used by [AppJsonCodec] to resolve a processor from a [JsonOperation].
 */
internal data class RouteKey(
    val featureType: @FeatureType String,
    val actionType: String
) {
    companion object {
        fun from(operation: JsonOperation): RouteKey =
            RouteKey(
                featureType = operation.featureType,
                actionType = operation.actionType
            )
    }
}
