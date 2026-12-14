package com.organisation.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AppButtonColorDark,
    onPrimary = AppBackgroundDark,
    background = AppBackgroundDark,
    onBackground = AppPrimaryTextColorDark,
    surface = AppCardSurfaceColorDark,
    onSurface = AppPrimaryTextColorDark,
    secondary = AppSecondaryTextColorDark,
    outline = AppDisabledColorDark,
    outlineVariant = AppComponentsBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = AppButtonColor,
    onPrimary = AppBackground,
    background = AppBackground,
    onBackground = AppPrimaryTextColor,
    surface = AppCardBackgroundColor,
    onSurface = AppPrimaryTextColor,
    secondary = AppSecondaryTextColor,
    outline = AppDisabledColor,
    outlineVariant = AppComponentsBorder
)

@Composable
fun OrganisationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) DarkColorScheme else LightColorScheme
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
