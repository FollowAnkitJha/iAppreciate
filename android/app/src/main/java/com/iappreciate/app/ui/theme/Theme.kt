package com.iappreciate.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AppColors = lightColorScheme(
    primary = Ember,
    secondary = Teal,
    tertiary = Gold,
    background = Mist,
    surface = Paper,
    onPrimary = Paper,
    onSecondary = Paper,
    onBackground = Ink,
    onSurface = Ink
)

@Composable
fun IAppreciateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = androidx.compose.material3.Typography(),
        content = content
    )
}

