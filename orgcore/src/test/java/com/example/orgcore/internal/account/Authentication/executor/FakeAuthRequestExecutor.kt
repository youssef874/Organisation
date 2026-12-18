package com.example.orgcore.internal.account.Authentication.executor

import com.example.orgcore.internal.account.Authentication.model.AuthenticationRequestOperation
import com.example.orgcore.internal.commun.executor.RequestExecutor
import com.example.orgcore.internal.commun.model.RequestResult

internal class FakeAuthRequestExecutor(
    var result: RequestResult<Any> = RequestResult.Success("auth_success")
) : RequestExecutor<Any, AuthenticationRequestOperation> {
    var executed = false
    var lastConstraint: AuthenticationRequestOperation? = null

    override suspend fun execute(constraint: AuthenticationRequestOperation): RequestResult<Any> {
        executed = true
        lastConstraint = constraint
        return result
    }
}
