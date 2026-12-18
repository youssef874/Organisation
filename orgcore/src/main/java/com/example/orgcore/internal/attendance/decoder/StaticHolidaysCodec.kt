package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.JsonOperation
import com.example.orgcore.internal.commun.processor.JsonCodec
import org.json.JSONArray
import org.json.JSONObject

/**
 * [JsonCodec] for holidays that recur every year.
 *
 * JSON shape: `{"staticHolidays": [{"holidayDay": <epochMillis>, "holidayName": "..."}]}`.
 * Matching semantics use only the month + day of the timestamp; the year is ignored.
 */
internal class StaticHolidaysCodec : JsonCodec<List<HolidayDetail>> {

    companion object {
        private const val CLASS_NAME = "StaticHolidaysCodec"
        private const val TAG = "ATTENDANCE"
        const val KEY_STATIC_HOLIDAYS = "staticHolidays"
    }

    override suspend fun encode(operation: DecoderOperation, data: List<HolidayDetail>): JSONObject {
        val array = JSONArray()
        data.forEach { holiday ->
            val dateParts = extractHolidayDateParts(holiday.day)
            if (dateParts == null || holiday.name.isBlank()) {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|encode|Skipping invalid static holiday: $holiday"
                )
                return@forEach
            }
            val obj = JSONObject()
            obj.put(HolidayDetail.HOLIDAY_DAY_KEY, holiday.day)
            obj.put(HolidayDetail.HOLIDAY_NAME_KEY, holiday.name)
            array.put(obj)
        }
        LoggerHelper.logger.d(TAG, "$CLASS_NAME|encode|staticHolidays count: ${array.length()}")
        return JSONObject().put(KEY_STATIC_HOLIDAYS, array)
    }

    override suspend fun decode(operation: JsonOperation, json: JSONObject): List<HolidayDetail> {
        val array = json.optJSONArray(KEY_STATIC_HOLIDAYS)
            ?: throw IllegalArgumentException("Missing or invalid $KEY_STATIC_HOLIDAYS array")

        val result = mutableListOf<HolidayDetail>()
        (0 until array.length()).forEach { index ->
            val obj = array.optJSONObject(index)
            if (obj == null) {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|decode|Skipping non-object static holiday at index $index"
                )
                return@forEach
            }
            val day = obj.optLong(HolidayDetail.HOLIDAY_DAY_KEY, 0L)
            val name = obj.optString(HolidayDetail.HOLIDAY_NAME_KEY, "")
            if (day <= 0L || extractHolidayDateParts(day) == null || name.isBlank()) {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|decode|Skipping invalid static holiday at index $index"
                )
                return@forEach
            }
            result.add(HolidayDetail(day = day, name = name))
        }
        LoggerHelper.logger.i(TAG, "$CLASS_NAME|decode|decoded static holidays count: ${result.size}")
        return result
    }
}
