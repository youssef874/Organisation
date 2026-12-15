package com.organisation.ui.attendance.features.requestoff.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RequestOffDestinationTest {

    @Test
    fun `metadata contains day under CURRENT_DAY_KEY when day is set`() {
        val day = LocalDate.of(2026, 9, 2)

        val destination = RequestOffDestination(day = day)

        assertEquals(day, destination.metadata[RequestOffDestination.CURRENT_DAY_KEY])
    }

    @Test
    fun `metadata is empty when day is null`() {
        assertTrue(RequestOffDestination(day = null).metadata.isEmpty())
    }

    @Test
    fun `metadata is empty when day is omitted`() {
        assertTrue(RequestOffDestination().metadata.isEmpty())
    }

    @Test
    fun `key is RequestOffDestination`() {
        assertEquals("RequestOffDestination", RequestOffDestination().key)
    }
}
