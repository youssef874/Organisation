package com.example.orgcore.internal.commun.executor

import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestResult

internal interface RequestExecutor<T, G : RequestOperation> {
    suspend fun execute(constraint: G): RequestResult<T>
}
