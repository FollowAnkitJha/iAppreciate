package com.iappreciate.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Ember,
    secondary = Teal,
    tertiary = Gold,
    primaryContainer = SoftRose,
    secondaryContainer = ColorTokens.tealContainer,
    tertiaryContainer = ColorTokens.goldContainer,
    background = Mist,
    surface = Paper,
    surfaceVariant = ColorTokens.surfaceVariant,
    outline = ColorTokens.outline,
    onPrimary = Paper,
    onPrimaryContainer = DeepPlum,
    onSecondary = Paper,
    onSecondaryContainer = Forest,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = WarmGray
)

private val DarkColors = darkColorScheme(
    primary = SoftRose,
    secondary = ColorTokens.tealDark,
    tertiary = ColorTokens.goldDark,
    primaryContainer = DeepPlum,
    secondaryContainer = ColorTokens.tealDarkContainer,
    tertiaryContainer = ColorTokens.goldDarkContainer,
    background = ColorTokens.darkBackground,
    surface = ColorTokens.darkSurface,
    surfaceVariant = ColorTokens.darkSurfaceVariant,
    outline = ColorTokens.darkOutline,
    onPrimary = DeepPlum,
    onPrimaryContainer = SoftRose,
    onSecondary = ColorTokens.darkBackground,
    onSecondaryContainer = ColorTokens.tealDark,
    onBackground = ColorTokens.darkOnSurface,
    onSurface = ColorTokens.darkOnSurface,
    onSurfaceVariant = ColorTokens.darkOnSurfaceVariant
)

private object ColorTokens {
    val tealContainer = androidx.compose.ui.graphics.Color(0xFFD0F1EC)
    val goldContainer = androidx.compose.ui.graphics.Color(0xFFFFE0A3)
    val surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF1E4DE)
    val outline = androidx.compose.ui.graphics.Color(0xFF85736D)
    val tealDark = androidx.compose.ui.graphics.Color(0xFF8FD8D0)
    val tealDarkContainer = androidx.compose.ui.graphics.Color(0xFF174C47)
    val goldDark = androidx.compose.ui.graphics.Color(0xFFF4C66B)
    val goldDarkContainer = androidx.compose.ui.graphics.Color(0xFF604500)
    val darkBackground = androidx.compose.ui.graphics.Color(0xFF161214)
    val darkSurface = androidx.compose.ui.graphics.Color(0xFF211A1D)
    val darkSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF514347)
    val darkOutline = androidx.compose.ui.graphics.Color(0xFF9E8C88)
    val darkOnSurface = androidx.compose.ui.graphics.Color(0xFFF4DEE4)
    val darkOnSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFD8C2C7)
}

private val AppTypography = Typography(
    displaySmall = Typography().displaySmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp
    ),
    headlineMedium = Typography().headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Typography().labelLarge.copy(fontWeight = FontWeight.SemiBold)
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

@Composable
fun IAppreciateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
