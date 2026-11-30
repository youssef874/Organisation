package com.example.orgcore.commun

import com.example.orgcore.api.model.SyncResult
import com.example.orgcore.internal.commun.sync.Synchronizer
import kotlinx.coroutines.delay

class FakeSynchronizer(
    private val delayMs: Long = 0,
    private val isSynchronized: Boolean = false,
    private val result: SyncResult,
    private val onSynchronize: (() -> Unit)? = null
) : Synchronizer {
    override suspend fun synchronize(): SyncResult {
        if (delayMs > 0) delay(delayMs)
        onSynchronize?.invoke()
        return result
    }

    override suspend fun isSynchronized(): Boolean = isSynchronized
}
