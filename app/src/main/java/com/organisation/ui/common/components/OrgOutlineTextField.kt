package com.organisation.ui.common.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.VisualTransformation
import com.organisation.OrganisationPreviews
import com.organisation.ui.theme.OrganisationTheme

@Composable
fun OrgOutlineTextField(
    modifier: Modifier = Modifier,
    text: String,
    onValueChanged: (String) -> Unit,
    isEnabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = MaterialTheme.shapes.large,
    leadingIcon: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var value by remember { mutableStateOf(text)}
    OutlinedTextField(
        modifier = modifier,
        value = value,
        onValueChange = {
            value = it
            onValueChanged(it)
        },
        enabled = isEnabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = shape,
        leadingIcon = leadingIcon,
        label = label,
        placeholder = placeholder,
        colors = colors,
        visualTransformation = visualTransformation
    )
}

@OrganisationPreviews
@Composable
fun OrgOutlineTextFieldBasicPreview() {
    OrganisationTheme {
        OrgOutlineTextField(
            text = "Sample text",
            onValueChanged = {}
        )
    }
}

@OrganisationPreviews
@Composable
fun OrgOutlineTextFieldPlaceholderPreview() {
    OrganisationTheme {
        OrgOutlineTextField(
            text = "",
            onValueChanged = {},
            placeholder = { Text("Enter text here...") }
        )
    }
}

@OrganisationPreviews
@Composable
fun OrgOutlineTextFieldDisabledPreview() {
    OrganisationTheme {
        OrgOutlineTextField(
            text = "Disabled text",
            isEnabled = false,
            onValueChanged = {}
        )
    }
}

@OrganisationPreviews
@Composable
fun OrgOutlineTextFieldMultilinePreview() {
    OrganisationTheme {
        OrgOutlineTextField(
            text = "Line one\nLine two\nLine three",
            minLines = 3,
            maxLines = 5,
            onValueChanged = {}
        )
    }
}
