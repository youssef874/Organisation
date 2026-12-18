package com.example.orgcore.internal.commun.processor

import com.example.orgcore.internal.attendance.decoder.WeekendDaysCodec
import com.example.orgcore.internal.attendance.model.AttendanceActionType
import com.example.orgcore.internal.attendance.model.AttendanceConfigOperation
import com.example.orgcore.internal.attendance.model.CancelAttendanceRequestOperation
import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.attendance.processor.CancelAttendanceRequestJsonProcessor
import com.example.orgcore.internal.commun.model.FeatureType
import com.example.orgcore.internal.commun.model.RequestRoute
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JsonProcessorTest {

    private val cancelProcessor = CancelAttendanceRequestJsonProcessor()

    private val cancelOperation = RequestRoute(
        featureType = FeatureType.ATTENDANCE,
        actionType = AttendanceActionType.CANCEL_ATTENDANCE_REQUEST
    )

    private val cancelRouteKey = RouteKey(
        featureType = FeatureType.ATTENDANCE,
        actionType = AttendanceActionType.CANCEL_ATTENDANCE_REQUEST
    )

    @Test
    fun `CancelAttendanceRequestJsonProcessor decodes payload correctly`() = runTest {
        val json = JSONObject().apply {
            put("accountId", "acc-456")
            put("date", 1000L)
        }

        val constraint = cancelProcessor.decode(cancelOperation, json)
        assertNotNull(constraint)
        assertEquals(AttendanceActionType.CANCEL_ATTENDANCE_REQUEST, constraint.actionType)
        assertEquals(FeatureType.ATTENDANCE, constraint.featureType)
        assertEquals("acc-456", constraint.accountId)
        assertEquals(1000L, constraint.date)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `CancelAttendanceRequestJsonProcessor throws exception on missing accountId`() = runTest {
        val json = JSONObject().apply {
            put("accountId", "")
            put("date", 1000L)
        }
        cancelProcessor.decode(cancelOperation, json)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `CancelAttendanceRequestJsonProcessor throws exception on invalid date`() = runTest {
        val json = JSONObject().apply {
            put("accountId", "acc-456")
            put("date", 0L)
        }
        cancelProcessor.decode(cancelOperation, json)
    }

    @Test
    fun `AppJsonCodec routes cancel attendance request to its leaf processor`() = runTest {
        val codec = AppJsonCodec(
            mapOf(cancelRouteKey to { CancelAttendanceRequestJsonProcessor() })
        )
        val json = JSONObject().apply {
            put("accountId", "acc-456")
            put("date", 1000L)
        }

        val decoded = codec.decode(cancelOperation, json) as CancelAttendanceRequestOperation

        assertEquals(AttendanceActionType.CANCEL_ATTENDANCE_REQUEST, decoded.actionType)
        assertEquals("acc-456", decoded.accountId)
        assertEquals(1000L, decoded.date)
    }

    @Test
    fun `AppJsonCodec routes config decode and creates a fresh leaf per call`() = runTest {
        var created = 0
        val weekendKey = RouteKey(
            featureType = FeatureType.ATTENDANCE,
            actionType = AttendanceActionType.WEEKEND_DAYS
        )
        val codec = AppJsonCodec(
            mapOf(weekendKey to {
                created++
                WeekendDaysCodec()
            })
        )
        val operation = AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)
        val json = JSONObject().put(
            WeekendDaysCodec.KEY_WEEKEND_DAYS,
            JSONArray().put(WeekendDay.MONDAY).put(WeekendDay.FRIDAY)
        )

        val first = codec.decode(operation, json) as Set<*>
        val second = codec.decode(operation, json) as Set<*>

        assertEquals(setOf(WeekendDay.MONDAY, WeekendDay.FRIDAY), first)
        assertEquals(first, second)
        assertEquals(2, created)
    }

    @Test
    fun `AppJsonCodec routes config encode to its leaf codec`() = runTest {
        val weekendKey = RouteKey(
            featureType = FeatureType.ATTENDANCE,
            actionType = AttendanceActionType.WEEKEND_DAYS
        )
        val codec = AppJsonCodec(
            mapOf(weekendKey to { WeekendDaysCodec() })
        )
        val operation = AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS)

        val encoded = codec.encode(
            operation,
            setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY)
        )

        val array = encoded.getJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS)
        val values = (0 until array.length()).map { array.getInt(it) }.toSet()
        assertEquals(setOf(WeekendDay.SATURDAY, WeekendDay.SUNDAY), values)
    }

    @Test
    fun `AppJsonCodec throws on unknown feature and action route`() = runTest {
        val codec = AppJsonCodec(emptyMap())

        try {
            codec.decode(
                RequestRoute(featureType = "unknown_type", actionType = "unknown"),
                JSONObject()
            )
            throw AssertionError("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("No JSON processor registered"))
        }
    }

    @Test
    fun `AppJsonCodec throws on encode when route resolves a non-codec processor`() = runTest {
        val codec = AppJsonCodec(
            mapOf(cancelRouteKey to { CancelAttendanceRequestJsonProcessor() })
        )
        val operation = AttendanceConfigOperation(AttendanceActionType.CANCEL_ATTENDANCE_REQUEST)

        try {
            codec.encode(operation, Any())
            throw AssertionError("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("not a JsonCodec"))
        }
    }

    @Test
    fun `JsonProcessorProvider wires cancel and config routes`() = runTest {
        val codec = JsonProcessorProvider.appJsonCodec
        val cancelJson = JSONObject().apply {
            put("accountId", "acc-1")
            put("date", 500L)
        }

        val request = codec.decode(cancelOperation, cancelJson) as CancelAttendanceRequestOperation
        assertEquals("acc-1", request.accountId)

        val weekend = codec.decode(
            AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS),
            JSONObject().put(
                WeekendDaysCodec.KEY_WEEKEND_DAYS,
                JSONArray().put(WeekendDay.TUESDAY)
            )
        ) as Set<*>
        assertEquals(setOf(WeekendDay.TUESDAY), weekend)

        val encoded = codec.encode(
            AttendanceConfigOperation(AttendanceActionType.WEEKEND_DAYS),
            setOf(WeekendDay.SUNDAY)
        )
        assertEquals(WeekendDay.SUNDAY, encoded.getJSONArray(WeekendDaysCodec.KEY_WEEKEND_DAYS).getInt(0))
    }
}
