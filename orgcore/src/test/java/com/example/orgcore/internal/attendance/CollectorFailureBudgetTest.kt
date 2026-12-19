package com.example.orgcore.internal.attendance

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class CollectorFailureBudgetTest {

    @Test
    fun `records up to max failures without pending error then escalates`() {
        var now = 1_000L
        val budget = CollectorFailureBudget(
            maxFailures = 3,
            windowMillis = 60_000L,
            clockMillis = { now }
        )
        val errors = (1..4).map { IllegalStateException("failure $it") }

        budget.recordFailure(errors[0])
        budget.recordFailure(errors[1])
        budget.recordFailure(errors[2])
        assertNull(budget.consumePendingError())

        budget.recordFailure(errors[3])
        assertSame(errors[3], budget.consumePendingError())
        assertNull(budget.consumePendingError())
    }

    @Test
    fun `reset clears failure count and pending error`() {
        val budget = CollectorFailureBudget(
            maxFailures = 3,
            windowMillis = 60_000L,
            clockMillis = { 1_000L }
        )
        repeat(4) { budget.recordFailure(IllegalStateException("failure $it")) }
        assertNotNull(budget.consumePendingError())

        repeat(4) { budget.recordFailure(IllegalStateException("second $it")) }
        budget.reset()

        assertNull(budget.consumePendingError())
        repeat(3) { budget.recordFailure(IllegalStateException("after reset $it")) }
        assertNull(budget.consumePendingError())
    }

    @Test
    fun `window expiry resets the failure count`() {
        var now = 1_000L
        val budget = CollectorFailureBudget(
            maxFailures = 3,
            windowMillis = 60_000L,
            clockMillis = { now }
        )

        repeat(3) { budget.recordFailure(IllegalStateException("early $it")) }
        assertNull(budget.consumePendingError())

        now += 60_001L
        repeat(3) { budget.recordFailure(IllegalStateException("late $it")) }
        assertNull(budget.consumePendingError())

        budget.recordFailure(IllegalStateException("late 4"))
        assertNotNull(budget.consumePendingError())
    }
}
