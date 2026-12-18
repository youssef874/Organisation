package com.example.orgcore.api.configuration

import com.example.orgcore.SDKComponent
import com.example.orgcore.internal.ServicesProvider
import kotlinx.coroutines.flow.Flow

/**
 * Public API for accessing attendance configuration settings in the SDK.
 * Values are read from the attendance settings cache synchronized from the server.
 */
object ConfigurationApi {

    private const val DEFAULT_MILLIS = 0L

    private fun settings() = ServicesProvider.getAttendanceSettings(
        SDKComponent.SDKContext.getContext()
    )

    /**
     * Retrieves the minimum duration allowed for a partial-day request.
     *
     * @return The minimum partial-day duration in milliseconds, or `0L` if not configured.
     */
    suspend fun getMinPartialDayDurationMillis(): Long =
        settings().minPartialDayDurationMillis.getData(DEFAULT_MILLIS)

    /**
     * Observes the minimum duration allowed for a partial-day request.
     *
     * @return A [Flow] emitting the minimum partial-day duration in milliseconds whenever it changes.
     */
    fun observeMinPartialDayDurationMillis(): Flow<Long> =
        settings().minPartialDayDurationMillis.listenToDataChanges(DEFAULT_MILLIS)

    /**
     * Retrieves the maximum duration allowed for a partial-day request.
     *
     * @return The maximum partial-day duration in milliseconds, or `0L` if not configured.
     */
    suspend fun getMaxPartialDayDurationMillis(): Long =
        settings().maxPartialDayDurationMillis.getData(DEFAULT_MILLIS)

    /**
     * Observes the maximum duration allowed for a partial-day request.
     *
     * @return A [Flow] emitting the maximum partial-day duration in milliseconds whenever it changes.
     */
    fun observeMaxPartialDayDurationMillis(): Flow<Long> =
        settings().maxPartialDayDurationMillis.listenToDataChanges(DEFAULT_MILLIS)

    /**
     * Retrieves the work start time as milliseconds since midnight.
     *
     * @return The work start time in milliseconds since midnight, or `0L` if not configured.
     */
    suspend fun getWorkStartMillisOfDay(): Long =
        settings().workStartMillisOfDay.getData(DEFAULT_MILLIS)

    /**
     * Observes the work start time as milliseconds since midnight.
     *
     * @return A [Flow] emitting the work start time in milliseconds since midnight whenever it changes.
     */
    fun observeWorkStartMillisOfDay(): Flow<Long> =
        settings().workStartMillisOfDay.listenToDataChanges(DEFAULT_MILLIS)

    /**
     * Retrieves the work end time as milliseconds since midnight.
     *
     * @return The work end time in milliseconds since midnight, or `0L` if not configured.
     */
    suspend fun getWorkEndMillisOfDay(): Long =
        settings().workEndMillisOfDay.getData(DEFAULT_MILLIS)

    /**
     * Observes the work end time as milliseconds since midnight.
     *
     * @return A [Flow] emitting the work end time in milliseconds since midnight whenever it changes.
     */
    fun observeWorkEndMillisOfDay(): Flow<Long> =
        settings().workEndMillisOfDay.listenToDataChanges(DEFAULT_MILLIS)
}
