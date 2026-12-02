package com.fadili.autocare.ui.theme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AutoCarePrimary,
    onPrimary = AutoCareBackground,
    background = AutoCareBackground,
    onBackground = AutoCareText,
    surface = AutoCareSurface,
    onSurface = AutoCareText,
    surfaceVariant = AutoCareSurface,
    onSurfaceVariant = AutoCareSecondaryText
)

@Composable
fun AutoCareTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography(),
        content = content
    )
}
