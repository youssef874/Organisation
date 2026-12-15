package com.organisation.ui.attendance.features.requestoff.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.organisation.ui.attendance.features.requestoff.RequestOffScreen
import com.organisation.ui.navigation.Destination
import com.organisation.ui.navigation.NavAction
import java.time.LocalDate

data class RequestOffDestination(
    private val day: LocalDate? = null
) : Destination {

    override val key: String
        get() = "RequestOffDestination"

    override val metadata: Map<String, Any>
        get() = day?.let { mapOf(CURRENT_DAY_KEY to it) } ?: emptyMap()

    override val content: @Composable ((modifier: Modifier, metadata: Map<String, Any>, navAction: NavAction) -> Unit) =
        { modifier, metadata, navAction ->
            val currentDay = metadata[CURRENT_DAY_KEY] as? LocalDate
            RequestOffScreen(
                modifier = modifier,
                defaultDay = currentDay,
                onBackClick = { navAction.popBackStack() }
            )
        }

    companion object {
        const val CURRENT_DAY_KEY = "currentDay"
    }
}
