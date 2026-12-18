package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.WeekendDay
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.JsonOperation
import com.example.orgcore.internal.commun.processor.JsonCodec
import org.json.JSONArray
import org.json.JSONObject

/**
 * [JsonCodec] for the weekend-days collection.
 *
 * JSON shape: `{"weekendDays": [1005, 1006]}` (values are [WeekendDay] constants).
 */
internal class WeekendDaysCodec : JsonCodec<Set<@WeekendDay Int>> {

    companion object {
        private const val CLASS_NAME = "WeekendDaysCodec"
        private const val TAG = "ATTENDANCE"
        private const val INVALID_DAY = Int.MIN_VALUE
        const val KEY_WEEKEND_DAYS = "weekendDays"

        private val VALID_WEEKEND_DAYS = setOf(
            WeekendDay.MONDAY,
            WeekendDay.TUESDAY,
            WeekendDay.WEDNESDAY,
            WeekendDay.THURSDAY,
            WeekendDay.FRIDAY,
            WeekendDay.SATURDAY,
            WeekendDay.SUNDAY
        )
    }

    override suspend fun encode(operation: DecoderOperation, data: Set<@WeekendDay Int>): JSONObject {
        val array = JSONArray()
        data.forEach { day ->
            if (day in VALID_WEEKEND_DAYS) {
                array.put(day)
            } else {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|encode|Skipping invalid weekend day: $day"
                )
            }
        }
        LoggerHelper.logger.d(TAG, "$CLASS_NAME|encode|weekendDays count: ${array.length()}")
        return JSONObject().put(KEY_WEEKEND_DAYS, array)
    }

    override suspend fun decode(operation: JsonOperation, json: JSONObject): Set<@WeekendDay Int> {
        val array = json.optJSONArray(KEY_WEEKEND_DAYS)
            ?: throw IllegalArgumentException("Missing or invalid $KEY_WEEKEND_DAYS array")

        val result = linkedSetOf<Int>()
        (0 until array.length()).forEach { index ->
            val value = array.optInt(index, INVALID_DAY)
            if (value in VALID_WEEKEND_DAYS) {
                result.add(value)
            } else {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|decode|Skipping invalid weekend day at index $index: $value"
                )
            }
        }
        LoggerHelper.logger.i(TAG, "$CLASS_NAME|decode|decoded weekend days count: ${result.size}")
        return result
    }
}
