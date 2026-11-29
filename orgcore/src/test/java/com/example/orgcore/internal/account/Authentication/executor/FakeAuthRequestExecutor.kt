package com.example.orgcore.internal.account.Authentication.executor

import com.example.orgcore.internal.account.Authentication.model.AuthenticationRequestConstraint
import com.example.orgcore.internal.commun.executor.RequestExecutor
import com.example.orgcore.internal.commun.model.RequestResult

internal class FakeAuthRequestExecutor(
    var result: RequestResult<Any> = RequestResult.Success("auth_success")
) : RequestExecutor<Any, AuthenticationRequestConstraint> {
    var executed = false
    var lastConstraint: AuthenticationRequestConstraint? = null

    override suspend fun execute(constraint: AuthenticationRequestConstraint): RequestResult<Any> {
        executed = true
        lastConstraint = constraint
        return result
    }
}
