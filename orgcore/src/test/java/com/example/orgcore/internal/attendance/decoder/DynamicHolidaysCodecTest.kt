package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.attendance.model.HolidayDetail
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DynamicHolidaysCodecTest {

    private val codec = DynamicHolidaysCodec()
    private val operation = AttendanceConfigOperation(AttendanceActionType.DYNAMIC_HOLIDAYS)
    private val eid2026 = testDateToMillis(2026, 3, 20)
    private val yearEnd2026 = testDateToMillis(2026, 12, 16)
    private val newYear2027 = testDateToMillis(2027, 1, 10)

    @Test
    fun `round trips dynamic holidays by year and month`() = runTest {
        val data = mapOf(
            2026 to mapOf(
                3 to listOf(HolidayDetail(eid2026, "Eid al-Fitr")),
                12 to listOf(HolidayDetail(yearEnd2026, "Year-end holiday"))
            ),
            2027 to mapOf(
                1 to listOf(HolidayDetail(newYear2027, "New year holiday"))
            )
        )

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(data, decoded)
        assertEquals(
            listOf(HolidayDetail(eid2026, "Eid al-Fitr")),
            decoded[2026]?.get(3)
        )
    }

    @Test
    fun `round trips empty map`() = runTest {
        val decoded = codec.decode(operation, codec.encode(operation, emptyMap()))

        assertTrue(decoded.isEmpty())
    }

    @Test
    fun `decode skips invalid year and month keys`() = runTest {
        val validMonth = JSONArray().apply {
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, eid2026)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, "Valid"))
        }
        val year2026 = JSONObject().apply {
            put("3", validMonth)
            put("13", JSONArray())
            put("abc", JSONArray())
        }
        val root = JSONObject().apply {
            put("2026", year2026)
            put("invalid", JSONObject())
            put("0", JSONObject())
            put("2027", JSONArray())
        }

        val decoded = codec.decode(operation, root)

        assertEquals(mapOf(2026 to mapOf(3 to listOf(HolidayDetail(eid2026, "Valid")))), decoded)
    }

    @Test
    fun `decode skips entries whose date does not match outer keys`() = runTest {
        val month = JSONArray().apply {
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, eid2026)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, "Valid"))
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, newYear2027)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, "Wrong year"))
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, yearEnd2026)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, "Wrong month"))
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, eid2026)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, " "))
            put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, 0L)
                .put(HolidayDetail.HOLIDAY_NAME_KEY, "Zero day"))
            put(42)
        }
        val root = JSONObject().put("2026", JSONObject().put("3", month))

        val decoded = codec.decode(operation, root)

        assertEquals(mapOf(2026 to mapOf(3 to listOf(HolidayDetail(eid2026, "Valid")))), decoded)
    }

    @Test
    fun `encode skips entries that do not match their map year and month`() = runTest {
        val data = mapOf(
            2026 to mapOf(
                3 to listOf(
                    HolidayDetail(eid2026, "Valid"),
                    HolidayDetail(yearEnd2026, "Wrong month"),
                    HolidayDetail(eid2026, "")
                )
            )
        )

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(mapOf(2026 to mapOf(3 to listOf(HolidayDetail(eid2026, "Valid")))), decoded)
    }
}
