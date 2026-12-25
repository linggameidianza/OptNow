package com.optnow.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BrandBlue = Color(0xFF3D5AFE)
val BrandTeal = Color(0xFF00BFA5)
val BrandIndigo = Color(0xFF5B3DF5)
val DangerRed = Color(0xFFFF4D67)

val BrandGradient: Brush
    get() = Brush.linearGradient(listOf(BrandBlue, BrandIndigo, BrandTeal))

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE3FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = BrandTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC6F4EA),
    onSecondaryContainer = Color(0xFF00201A),
    error = DangerRed,
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF151A2D),
    surface = Color(0xFFF4F6FB),
    onSurface = Color(0xFF151A2D),
    surfaceVariant = Color(0xFFE4E8F2),
    onSurfaceVariant = Color(0xFF5B6377),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF1F8),
    outlineVariant = Color(0xFFDDE1EC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8C9EFF),
    onPrimary = Color(0xFF00105C),
    primaryContainer = Color(0xFF2A3A9E),
    onPrimaryContainer = Color(0xFFDFE3FF),
    secondary = Color(0xFF4FE3C6),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF0B5245),
    onSecondaryContainer = Color(0xFFC6F4EA),
    error = Color(0xFFFF7A8C),
    background = Color(0xFF0E1220),
    onBackground = Color(0xFFE6E8F2),
    surface = Color(0xFF0E1220),
    onSurface = Color(0xFFE6E8F2),
    surfaceVariant = Color(0xFF262C40),
    onSurfaceVariant = Color(0xFFA9B0C5),
    surfaceContainerLowest = Color(0xFF0A0D18),
    surfaceContainerLow = Color(0xFF161B2C),
    surfaceContainer = Color(0xFF181E31),
    surfaceContainerHigh = Color(0xFF20273C),
    outlineVariant = Color(0xFF2C3349),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.2.sp),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun OptNowTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
