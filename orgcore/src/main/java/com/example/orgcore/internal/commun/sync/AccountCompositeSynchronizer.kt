package com.example.orgcore.internal.commun.sync

import com.example.orgcore.api.model.SyncResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * [Synchronizer] implementation that aggregates multiple synchronizes.
 *
 * It executes all provided [Synchronizer] in parallel using Coroutines and
 * returns a combined [SyncResult].
 *
 * @property synchronizes The list of synchronizes to be executed.
 */
internal class AccountCompositeSynchronizer(
    private val synchronizes: List<Synchronizer>
) : Synchronizer {

    override suspend fun synchronize(): SyncResult = coroutineScope {
        val results = synchronizes.map { async { it.synchronize() } }.awaitAll()

        val hasError = results.any { it is SyncResult.Error }
        val hasSuccess = results.any { it is SyncResult.Success || it is SyncResult.PartialSuccess }

        when {
            results.all { it is SyncResult.Success } -> SyncResult.Success
            hasError && hasSuccess -> SyncResult.PartialSuccess("Some synchronizes failed")
            hasError -> results.first { it is SyncResult.Error }
            else -> SyncResult.Success
        }
    }

    override suspend fun isSynchronized(): Boolean {
        return synchronizes.all { it.isSynchronized() }
    }
}
