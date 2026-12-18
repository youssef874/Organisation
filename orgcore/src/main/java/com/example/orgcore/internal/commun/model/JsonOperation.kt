package com.example.orgcore.internal.commun.model

/**
 * Routing metadata shared by every JSON operation consumed by a [com.example.orgcore.internal.commun.processor.JsonProcessor].
 *
 * The subtype of a [JsonOperation] selects which processor branch handles it:
 * [RequestOperation] routes through the request payload tree, while [DecoderOperation]
 * routes through the configuration codec tree.
 */
internal interface JsonOperation {
    val featureType: @FeatureType String
    val actionType: String
}
