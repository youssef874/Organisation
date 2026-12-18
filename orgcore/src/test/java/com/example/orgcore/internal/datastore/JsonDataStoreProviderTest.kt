package com.example.orgcore.internal.datastore

import com.example.orgcore.internal.FakeDataStoreProvider
import com.example.orgcore.internal.attendance.decoder.WeekendDaysCodec
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.JsonOperation
import com.example.orgcore.internal.commun.processor.JsonCodec
import com.example.orgcore.internal.internal.datastore.DataStoreProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JsonDataStoreProviderTest {

    private val operation = AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)

    private val weekendCodec = object : JsonCodec<Set<Int>> {
        override suspend fun decode(operation: JsonOperation, json: JSONObject): Set<Int> {
            val array = json.optJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS)
                ?: throw IllegalArgumentException("Missing weekend days")
            return (0 until array.length()).map { array.getInt(it) }.toSet()
        }

        override suspend fun encode(operation: DecoderOperation, data: Set<Int>): JSONObject {
            val array = JSONArray()
            data.forEach { array.put(it) }
            return JSONObject().put(WeekendDaysCodec.KEY_WEEKEND_DAYS, array)
        }
    }

    private lateinit var stringProvider: FakeDataStoreProvider<String>

    @Before
    fun setUp() {
        stringProvider = FakeDataStoreProvider()
    }

    @Test
    fun `put encodes value to a JSON string`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)

        provider.put("weekend", setOf(1005, 1006))

        val raw = stringProvider.get("weekend")
        val array = JSONObject(raw!!).getJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS)
        val values = (0 until array.length()).map { array.getInt(it) }.toSet()
        assertEquals(setOf(1005, 1006), values)
    }

    @Test
    fun `observe decodes stored value`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)
        provider.put("weekend", setOf(1005, 1006))

        assertEquals(setOf(1005, 1006), provider.observe("weekend", emptySet()).first())
    }

    @Test
    fun `observe missing key returns default`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)

        assertEquals(emptySet<Int>(), provider.observe("missing", emptySet()).first())
    }

    @Test
    fun `observe corrupt JSON returns default without throwing`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)
        stringProvider.put("weekend", "not-json")

        assertEquals(emptySet<Int>(), provider.observe("weekend", emptySet()).first())
    }

    @Test
    fun `observe decode failure returns default without throwing`() = runTest {
        val failingCodec = object : JsonCodec<Set<Int>> {
            override suspend fun decode(operation: JsonOperation, json: JSONObject): Set<Int> {
                throw IllegalArgumentException("bad payload")
            }

            override suspend fun encode(operation: DecoderOperation, data: Set<Int>): JSONObject {
                return JSONObject()
            }
        }
        val provider = JsonDataStoreProvider(stringProvider, failingCodec, operation)
        stringProvider.put("weekend", "{}")

        assertEquals(emptySet<Int>(), provider.observe("weekend", emptySet()).first())
    }

    @Test
    fun `remove returns decoded previous value and clears key`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)
        provider.put("weekend", setOf(1005))

        assertEquals(setOf(1005), provider.remove("weekend"))
        assertFalse(stringProvider.contains("weekend"))
        assertNull(provider.remove("missing"))
    }

    @Test
    fun `contains getAll and clear delegate to the string provider`() = runTest {
        val provider = JsonDataStoreProvider<Set<Int>>(stringProvider, weekendCodec, operation)
        provider.put("weekend", setOf(1005))

        assertTrue(provider.contains("weekend"))
        assertEquals(1, provider.getAll().first().size)

        provider.clear()
        assertTrue(provider.getAll().first().isEmpty())
        assertFalse(provider.contains("weekend"))
    }

    @Test
    fun `observe does not re-decode unchanged raw value`() = runTest {
        val firstRaw = """{"weekendDays":[1005]}"""
        val secondRaw = """{"weekendDays":[1006]}"""
        var decodeCount = 0
        val countingCodec = object : JsonCodec<Set<Int>> {
            override suspend fun decode(operation: JsonOperation, json: JSONObject): Set<Int> {
                decodeCount++
                val array = json.getJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS)
                return (0 until array.length()).map { array.getInt(it) }.toSet()
            }

            override suspend fun encode(operation: DecoderOperation, data: Set<Int>): JSONObject {
                return JSONObject()
            }
        }
        val provider = JsonDataStoreProvider<Set<Int>>(
            FlowStringProvider(flowOf(firstRaw, firstRaw, secondRaw)),
            countingCodec,
            operation
        )

        val values = provider.observe("weekend", emptySet()).toList()

        assertEquals(listOf(setOf(1005), setOf(1006)), values)
        assertEquals(2, decodeCount)
    }

    private class FlowStringProvider(
        private val flow: Flow<String>
    ) : DataStoreProvider<String> {
        override suspend fun put(key: String, data: String) = error("Not used")

        override fun observe(key: String, defaultValue: String): Flow<String> = flow

        override suspend fun remove(key: String): String? = error("Not used")

        override suspend fun contains(key: String): Boolean = error("Not used")

        override fun getAll(): Flow<Map<String, Any>> = error("Not used")

        override suspend fun clear() = error("Not used")
    }
}
