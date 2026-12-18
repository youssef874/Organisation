package com.example.orgcore.internal.account.Authentication.model

import androidx.annotation.StringDef

@StringDef(
    AuthenticationActionType.LOGIN
)
@Target(AnnotationTarget.TYPE, AnnotationTarget.VALUE_PARAMETER)
annotation class AuthenticationActionType {
    companion object {
        const val LOGIN = "login"
    }
}
