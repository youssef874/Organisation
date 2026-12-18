package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.attendance.model.WeekendDay
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WeekendDaysCodecTest {

    private val codec = WeekendDaysCodec()
    private val operation = AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)

    @Test
    fun `round trips valid weekend days`() = runTest {
        val data = linkedSetOf(WeekendDay.MONDAY, WeekendDay.FRIDAY, WeekendDay.SUNDAY)

        val decoded = codec.decode(operation, codec.encode(operation, data))

        assertEquals(data, decoded)
    }

    @Test
    fun `round trips empty set`() = runTest {
        val decoded = codec.decode(operation, codec.encode(operation, emptySet()))

        assertTrue(decoded.isEmpty())
    }

    @Test
    fun `decode skips invalid and duplicate values`() = runTest {
        val json = JSONObject().put(
            WeekendDaysCodec.KEY_WEEKEND_DAYS,
            JSONArray().apply {
                put(1001)
                put(1)
                put(9999)
                put(1007)
                put(1001)
                put(JSONObject.NULL)
                put("x")
            }
        )

        val decoded = codec.decode(operation, json)

        assertEquals(setOf(WeekendDay.MONDAY, WeekendDay.SUNDAY), decoded)
    }

    @Test
    fun `encode filters invalid values`() = runTest {
        val encoded = codec.encode(operation, setOf(WeekendDay.MONDAY, 5, WeekendDay.SATURDAY))

        assertEquals(setOf(WeekendDay.MONDAY, WeekendDay.SATURDAY), codec.decode(operation, encoded))
    }

    @Test
    fun `encode returns object rooted json`() = runTest {
        val encoded = codec.encode(operation, setOf(WeekendDay.FRIDAY, WeekendDay.SATURDAY))

        assertEquals(2, encoded.getJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS).length())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode throws on missing root key`() = runTest {
        codec.decode(operation, JSONObject())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decode throws on wrong root shape`() = runTest {
        codec.decode(operation, JSONObject().put(WeekendDaysCodec.KEY_WEEKEND_DAYS, "not-an-array"))
    }
}
