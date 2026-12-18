package com.example.orgcore.internal.account.Authentication.model

import com.example.orgcore.internal.commun.model.FeatureType
import com.example.orgcore.internal.commun.model.RequestOperation
import com.example.orgcore.internal.commun.model.RequestPriority

internal abstract class AuthenticationRequestOperation(
    override val featureType: @FeatureType String = FeatureType.AUTHENTICATION,
    priority: Int = RequestPriority.PRIORITY_HIGH,
) : RequestOperation


internal data class LoginRequestOperation(
    override val actionType: String = AuthenticationActionType.LOGIN,
    val username: String,
    val password: String
) : AuthenticationRequestOperation()
