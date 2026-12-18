package com.example.orgcore.internal.commun.model

import org.json.JSONObject

/**
 * Runtime route for a request payload whose metadata is carried in the payload itself
 * (for example an offline request read from the database).
 */
//TODO
internal data class RequestRoute(
    override val featureType: @FeatureType String,
    override val actionType: String,
    override val priority: Int = RequestPriority.PRIORITY_NORMAL
) : RequestOperation {
    companion object {
        fun fromJson(
            json: JSONObject,
            priority: Int = RequestPriority.PRIORITY_NORMAL
        ): RequestRoute = RequestRoute(
            featureType = json.optString(JsonPayloadKeys.REQUEST_TYPE),
            actionType = json.optString(JsonPayloadKeys.BUSINESS_TYPE),
            priority = priority
        )
    }
}
