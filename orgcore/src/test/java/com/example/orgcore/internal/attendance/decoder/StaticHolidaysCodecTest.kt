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
class StaticHolidaysCodecTest {

    private val codec = StaticHolidaysCodec()
    private val operation = AttendanceConfigOperation(AttendanceActionType.STATIC_HOLIDAYS)
    private val independenceDay = testDateToMillis(2026, 12, 16)

    @Test
    fun `round trips static holidays`() = runTest {
        val data = listOf(
            HolidayDetail(day = independenceDay, name = "Independence Day"),
            HolidayDetail(day = testDateToMillis(2026, 5, 1), name = "Labour Day")
        )

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(data, decoded)
    }

    @Test
    fun `round trips empty list`() = runTest {
        val decoded = codec.decode(operation, codec.encode(operation, emptyList()))

        assertTrue(decoded.isEmpty())
    }

    @Test
    fun `decode skips invalid entries and non objects`() = runTest {
        val json = JSONObject().put(
            StaticHolidaysCodec.KEY_STATIC_HOLIDAYS,
            JSONArray().apply {
                put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, independenceDay)
                    .put(HolidayDetail.HOLIDAY_NAME_KEY, "Valid"))
                put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, independenceDay)
                    .put(HolidayDetail.HOLIDAY_NAME_KEY, "   "))
                put(JSONObject().put(HolidayDetail.HOLIDAY_DAY_KEY, 0L)
                    .put(HolidayDetail.HOLIDAY_NAME_KEY, "Zero day"))
                put(42)
                put("not-an-object")
            }
        )

        val decoded = codec.decode(operation, json)

        assertEquals(listOf(HolidayDetail(independenceDay, "Valid")), decoded)
    }

    @Test
    fun `encode skips invalid entries`() = runTest {
        val data = listOf(
            HolidayDetail(day = independenceDay, name = "Valid"),
            HolidayDetail(day = independenceDay, name = ""),
            HolidayDetail(day = 0L, name = "Invalid day")
        )

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(listOf(HolidayDetail(independenceDay, "Valid")), decoded)
    }

    @Test
    fun `accepts the same month and day across different years`() = runTest {
        val data = listOf(
            HolidayDetail(day = testDateToMillis(2026, 12, 16), name = "2026"),
            HolidayDetail(day = testDateToMillis(2027, 12, 16), name = "2027")
        )

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(data, decoded)
    }

    @Test
    fun `encode returns object rooted json`() = runTest {
        val encoded = codec.encode(
            operation,
            listOf(HolidayDetail(day = independenceDay, name = "Independence Day"))
        )

        assertEquals(1, encoded.getJSONArray(StaticHolidaysCodec.KEY_STATIC_HOLIDAYS).length())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode throws on missing root key`() = runTest {
        codec.decode(operation, JSONObject())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode throws on wrong root shape`() = runTest {
        codec.decode(operation, JSONObject().put(StaticHolidaysCodec.KEY_STATIC_HOLIDAYS, "not-an-array"))
    }
}
