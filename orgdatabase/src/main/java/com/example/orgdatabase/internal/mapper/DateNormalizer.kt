package com.example.orgdatabase.internal.mapper

import java.util.Calendar

/**
 * Normalizes an epoch-millis timestamp to the local start of its calendar day.
 */
internal fun normalizeToLocalDayStart(dateMillis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
