package com.example.orgcore.internal.attendance

/**
 * Bounds automatic reload cycles caused by failing attendance observers.
 *
 * Paging recreates the [androidx.paging.PagingSource] after every invalidation, so the
 * failure count is shared across source instances. After [maxFailures] failures within
 * [windowMillis], the next failure stores a pending error that the following `load`
 * returns as `LoadResult.Error`, stopping the invalidate/recreate loop and surfacing a
 * retry state to the UI instead.
 */
internal class CollectorFailureBudget(
    private val maxFailures: Int = MAX_COLLECTOR_FAILURES,
    private val windowMillis: Long = COLLECTOR_FAILURE_WINDOW_MILLIS,
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    private var failures = 0
    private var windowStartMillis: Long? = null
    private var pendingError: Throwable? = null

    @Synchronized
    fun recordFailure(throwable: Throwable) {
        val now = clockMillis()
        val windowStart = windowStartMillis
        if (windowStart == null || now - windowStart > windowMillis) {
            failures = 0
            windowStartMillis = now
        }
        failures++
        if (failures > maxFailures) {
            pendingError = throwable
        }
    }

    @Synchronized
    fun consumePendingError(): Throwable? {
        val error = pendingError
        pendingError = null
        return error
    }

    @Synchronized
    fun reset() {
        failures = 0
        windowStartMillis = null
        pendingError = null
    }

    companion object {
        const val MAX_COLLECTOR_FAILURES = 3
        const val COLLECTOR_FAILURE_WINDOW_MILLIS = 60_000L
    }
}
