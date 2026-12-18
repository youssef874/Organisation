package com.example.orgcore.internal.datastore

import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.processor.JsonCodec
import com.example.orgcore.internal.internal.datastore.DataStoreProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Adapts a typed JSON [JsonCodec] to the string-backed [DataStoreProvider] contract.
 *
 * The raw JSON string is the persisted value; [T] is the decoded domain value.
 * Corrupt or undecodable values fall back to the caller's default without throwing.
 */
internal class JsonDataStoreProvider<T>(
    private val stringProvider: DataStoreProvider<String>,
    private val jsonCodec: JsonCodec<T>,
    private val operation: DecoderOperation
) : DataStoreProvider<T> {

    companion object {
        private const val CLASS_NAME = "JsonDataStoreProvider"
        private const val TAG = "DATA_STORE"
        private const val MISSING = "\u0000__json_missing__"
    }

    override suspend fun put(key: String, data: T) {
        val raw = withContext(Dispatchers.IO) {
            jsonCodec.encode(operation, data).toString()
        }
        stringProvider.put(key, raw)
    }

    override fun observe(key: String, defaultValue: T): Flow<T> {
        return stringProvider.observe(key, MISSING)
            .distinctUntilChanged()
            .map { raw ->
                if (raw == MISSING) {
                    return@map defaultValue
                }
                decodeOrNull(key, raw) ?: defaultValue
            }
    }

    override suspend fun remove(key: String): T? {
        val raw = stringProvider.remove(key) ?: return null
        if (raw == MISSING) return null
        return decodeOrNull(key, raw)
    }

    override suspend fun contains(key: String): Boolean {
        return stringProvider.contains(key)
    }

    override fun getAll(): Flow<Map<String, Any>> {
        return stringProvider.getAll()
    }

    override suspend fun clear() {
        stringProvider.clear()
    }

    private suspend fun decodeOrNull(key: String, raw: String): T? {
        return withContext(Dispatchers.IO) {
            try {
                jsonCodec.decode(operation, JSONObject(raw))
            } catch (e: Exception) {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|decode|failed for key: $key, error: ${e.message}"
                )
                null
            }
        }
    }
}
