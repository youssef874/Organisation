package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.commun.model.JsonOperation
import org.json.JSONObject

/**
 * Single decode contract for every JSON processor.
 *
 * @param T The type of data produced by the processor.
 */
internal interface JsonProcessor<out T> {

    /**
     * Processes a pre-parsed [JSONObject] payload, routed by [operation] metadata.
     */
    suspend fun decode(operation: JsonOperation, json: JSONObject): T

}
