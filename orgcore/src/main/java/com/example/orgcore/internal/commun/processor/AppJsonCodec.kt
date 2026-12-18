package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.JsonOperation
import org.json.JSONObject

/**
 * Flat map-based JSON router.
 *
 * The map stores factories only. Each decode/encode invokes the selected
 * factory, uses the created processor for that call, and releases it afterward.
 */
internal class AppJsonCodec(
    private val routes: Map<RouteKey, () -> JsonProcessor<*>>
) : JsonCodec<Any> {

    @Suppress("UNCHECKED_CAST")
    override suspend fun decode(operation: JsonOperation, json: JSONObject): Any {
        val processor = resolve(operation) as JsonProcessor<Any>
        return processor.decode(operation, json)
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun encode(operation: DecoderOperation, data: Any): JSONObject {
        val processor = resolve(operation)
        require(processor is JsonCodec<*>) {
            "Registered processor is not a JsonCodec for feature=${operation.featureType}, action=${operation.actionType}"
        }
        return (processor as JsonCodec<Any>).encode(operation, data)
    }

    private fun resolve(operation: JsonOperation): JsonProcessor<*> {
        val key = RouteKey.from(operation)
        val factory = routes[key] ?: throw IllegalArgumentException(
            "No JSON processor registered for feature=${key.featureType}, action=${key.actionType}"
        )
        return factory()
    }
}
