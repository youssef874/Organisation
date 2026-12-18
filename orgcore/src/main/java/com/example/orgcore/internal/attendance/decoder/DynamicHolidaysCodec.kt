package com.example.orgcore.internal.attendance.decoder

import com.example.orgcore.internal.attendance.model.HolidayDetail
import com.example.orgcore.internal.commun.LoggerHelper
import com.example.orgcore.internal.commun.model.DecoderOperation
import com.example.orgcore.internal.commun.model.JsonOperation
import com.example.orgcore.internal.commun.processor.JsonCodec
import org.json.JSONArray
import org.json.JSONObject

/**
 * [JsonCodec] for holidays whose date changes every year.
 *
 * JSON shape:
 * ```
 * {
 *   "2026": {
 *     "3": [{ "holidayDay": <epochMillis>, "holidayName": "..." }]
 *   }
 * }
 * ```
 * The year -> month nesting allows direct extraction (e.g. `dynamicHolidays[2026]?.get(3)`).
 * Each entry's timestamp must match the outer year and month.
 */
internal class DynamicHolidaysCodec :
    JsonCodec<Map<Int, Map<Int, List<HolidayDetail>>>> {

    companion object {
        private const val CLASS_NAME = "DynamicHolidaysCodec"
        private const val TAG = "ATTENDANCE"
    }

    override suspend fun encode(
        operation: DecoderOperation,
        data: Map<Int, Map<Int, List<HolidayDetail>>>
    ): JSONObject {
        val root = JSONObject()
        data.forEach yearLoop@{ (year, months) ->
            if (year <= 0) {
                LoggerHelper.logger.w(TAG, "$CLASS_NAME|encode|Skipping invalid year: $year")
                return@yearLoop
            }
            val monthsObject = JSONObject()
            months.forEach monthLoop@{ (month, holidays) ->
                if (month !in 1..12) {
                    LoggerHelper.logger.w(
                        TAG,
                        "$CLASS_NAME|encode|Skipping invalid month: $year/$month"
                    )
                    return@monthLoop
                }
                val holidaysArray = JSONArray()
                holidays.forEach holidayLoop@{ holiday ->
                    val parts = extractHolidayDateParts(holiday.day)
                    if (parts == null ||
                        parts.year != year ||
                        parts.month != month ||
                        holiday.name.isBlank()
                    ) {
                        LoggerHelper.logger.w(
                            TAG,
                            "$CLASS_NAME|encode|Skipping invalid dynamic holiday for $year/$month: $holiday"
                        )
                        return@holidayLoop
                    }
                    val obj = JSONObject()
                    obj.put(HolidayDetail.HOLIDAY_DAY_KEY, holiday.day)
                    obj.put(HolidayDetail.HOLIDAY_NAME_KEY, holiday.name)
                    holidaysArray.put(obj)
                }
                monthsObject.put(month.toString(), holidaysArray)
            }
            root.put(year.toString(), monthsObject)
        }
        LoggerHelper.logger.d(TAG, "$CLASS_NAME|encode|dynamic holidays years: ${root.length()}")
        return root
    }

    override suspend fun decode(
        operation: JsonOperation,
        json: JSONObject
    ): Map<Int, Map<Int, List<HolidayDetail>>> {
        val root = json
        val result = linkedMapOf<Int, MutableMap<Int, MutableList<HolidayDetail>>>()

        root.keys().forEach yearLoop@{ yearKey ->
            val year = yearKey.toIntOrNull()
            val monthsObject = root.optJSONObject(yearKey)
            if (year == null || year <= 0 || monthsObject == null) {
                LoggerHelper.logger.w(
                    TAG,
                    "$CLASS_NAME|decode|Skipping invalid year key: $yearKey"
                )
                return@yearLoop
            }

            val months = result.getOrPut(year) { linkedMapOf() }
            monthsObject.keys().forEach monthLoop@{ monthKey ->
                val month = monthKey.toIntOrNull()
                val holidaysArray = monthsObject.optJSONArray(monthKey)
                if (month == null || month !in 1..12 || holidaysArray == null) {
                    LoggerHelper.logger.w(
                        TAG,
                        "$CLASS_NAME|decode|Skipping invalid month key: $yearKey/$monthKey"
                    )
                    return@monthLoop
                }

                val holidays = months.getOrPut(month) { mutableListOf() }
                (0 until holidaysArray.length()).forEach holidayLoop@{ index ->
                    val obj = holidaysArray.optJSONObject(index)
                    if (obj == null) {
                        LoggerHelper.logger.w(
                            TAG,
                            "$CLASS_NAME|decode|Skipping non-object dynamic holiday at $yearKey/$monthKey[$index]"
                        )
                        return@holidayLoop
                    }
                    val day = obj.optLong(HolidayDetail.HOLIDAY_DAY_KEY, 0L)
                    val name = obj.optString(HolidayDetail.HOLIDAY_NAME_KEY, "")
                    val parts = extractHolidayDateParts(day)
                    if (day <= 0L ||
                        parts == null ||
                        parts.year != year ||
                        parts.month != month ||
                        name.isBlank()
                    ) {
                        LoggerHelper.logger.w(
                            TAG,
                            "$CLASS_NAME|decode|Skipping invalid dynamic holiday at $yearKey/$monthKey[$index]"
                        )
                        return@holidayLoop
                    }
                    holidays.add(HolidayDetail(day = day, name = name))
                }
            }
        }

        val immutableResult = result.mapValues { (_, months) ->
            months.mapValues { (_, holidays) -> holidays.toList() }
        }
        LoggerHelper.logger.i(
            TAG,
            "$CLASS_NAME|decode|decoded dynamic holiday years: ${immutableResult.keys}"
        )
        return immutableResult
    }
}
