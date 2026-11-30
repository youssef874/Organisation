package com.example.orgcore.commun

import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.commun.sync.SequentialSynchronizer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SequentialSynchronizerTest {

    @Test
    fun `synchronize executes sequentially in order`() = runTest {
        val executionOrder = mutableListOf<String>()
        val sync1 = FakeSynchronizer(isSynchronized = true, result = SyncResult.Success, onSynchronize = { executionOrder.add("sync1") })
        val sync2 = FakeSynchronizer(isSynchronized = true, result = SyncResult.Success, onSynchronize = { executionOrder.add("sync2") })

        val sequential = SequentialSynchronizer(listOf(sync1, sync2))
        sequential.synchronize()

        assertEquals(listOf("sync1", "sync2"), executionOrder)
    }

    @Test
    fun `synchronize halts execution on error (fail-fast)`() = runTest {
        val executionOrder = mutableListOf<String>()
        val sync1 = FakeSynchronizer(isSynchronized = false, result = SyncResult.Error.NetworkError(), onSynchronize = { executionOrder.add("sync1") })
        val sync2 = FakeSynchronizer(isSynchronized = true, result = SyncResult.Success, onSynchronize = { executionOrder.add("sync2") })

        val sequential = SequentialSynchronizer(listOf(sync1, sync2))
        val result = sequential.synchronize()

        assertTrue(result is SyncResult.Error.NetworkError)
        assertEquals(listOf("sync1"), executionOrder)
    }

    @Test
    fun `synchronize halts execution on partial success`() = runTest {
        val executionOrder = mutableListOf<String>()
        val sync1 = FakeSynchronizer(isSynchronized = false, result = SyncResult.PartialSuccess("Partial"), onSynchronize = { executionOrder.add("sync1") })
        val sync2 = FakeSynchronizer(isSynchronized = true, result = SyncResult.Success, onSynchronize = { executionOrder.add("sync2") })

        val sequential = SequentialSynchronizer(listOf(sync1, sync2))
        val result = sequential.synchronize()

        assertTrue(result is SyncResult.PartialSuccess)
        assertEquals(listOf("sync1"), executionOrder)
    }

    @Test
    fun `returns Success when all succeed`() = runTest {
        val sequential = SequentialSynchronizer(
            listOf(
                FakeSynchronizer(isSynchronized = true, result = SyncResult.Success),
                FakeSynchronizer(isSynchronized = true, result = SyncResult.Success)
            )
        )

        assertEquals(SyncResult.Success, sequential.synchronize())
    }

    @Test
    fun `isSynchronized returns true when all children are synchronized`() = runTest {
        val sequential = SequentialSynchronizer(
            listOf(
                FakeSynchronizer(isSynchronized = true, result = SyncResult.Success),
                FakeSynchronizer(isSynchronized = true, result = SyncResult.Success)
            )
        )

        assertTrue(sequential.isSynchronized())
    }

    @Test
    fun `isSynchronized returns false when any child is not synchronized`() = runTest {
        val sequential = SequentialSynchronizer(
            listOf(
                FakeSynchronizer(isSynchronized = true, result = SyncResult.Success),
                FakeSynchronizer(isSynchronized = false, result = SyncResult.Success)
            )
        )

        assertTrue(!sequential.isSynchronized())
    }
}
