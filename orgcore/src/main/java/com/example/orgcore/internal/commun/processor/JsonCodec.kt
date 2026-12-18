package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.commun.model.DecoderOperation
import org.json.JSONObject

/**
 * Typed JSON codec used by leaf processors that both decode and encode a value.
 *
 * @param T the type serialized to / deserialized from JSON.
 */
internal interface JsonCodec<T> : JsonProcessor<T> {

    /**
     * Serializes [data] to its [JSONObject] representation.
     */
    suspend fun encode(operation: DecoderOperation, data: T): JSONObject
}
