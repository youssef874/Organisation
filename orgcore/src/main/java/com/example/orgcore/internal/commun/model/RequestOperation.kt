package com.example.orgcore.internal.commun.model

/**
 * Routing metadata for an executable request, including its scheduling priority.
 */
internal interface RequestOperation : JsonOperation {
    val priority: Int
        get() = RequestPriority.PRIORITY_NORMAL
}
