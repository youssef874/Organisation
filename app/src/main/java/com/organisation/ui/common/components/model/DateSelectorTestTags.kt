package com.organisation.ui.common.components.model

/**
 * Test tag owned by `DateSelectorField` and applied directly inside it
 * (on the clickable surface), so callers do not pass tag strings through
 * the common widget API. This is the single source for the date selector
 * field tag — tests must use this constant, not a duplicate literal.
 */
object DateSelectorTestTags {
    const val FIELD_BUTTON = "dateSelectorFieldButton"
    const val LOADING_INDICATOR = "dateSelectorFieldLoadingIndicator"
}
