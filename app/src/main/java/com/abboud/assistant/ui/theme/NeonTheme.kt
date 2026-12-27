package com.abboud.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.abboud.assistant.data.NeonPalette

data class NeonColors(
    val background: Color = Color(0xFF060812),
    val surface: Color = Color(0xFF0D1326),
    val surfaceElevated: Color = Color(0xFF141D38),
    val primary: Color = Color(0xFF00F0FF),
    val secondary: Color = Color(0xFF9D4EDD),
    val accent: Color = Color(0xFF00FF9D),
    val danger: Color = Color(0xFFFF3366),
    val warning: Color = Color(0xFFFFBE0B),
    val textPrimary: Color = Color(0xFFF4F7FF),
    val textSecondary: Color = Color(0xFF9FB0D4)
)

val LocalNeonColors = staticCompositionLocalOf { NeonColors() }

private val AbboudTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.2.sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun AbboudNeonTheme(
    palette: NeonPalette = NeonPalette.CYAN_PULSE,
    content: @Composable () -> Unit
) {
    val neonColors = NeonColors(
        primary = Color(palette.primaryHex),
        secondary = Color(palette.secondaryHex),
        accent = Color(palette.accentHex)
    )

    val colorScheme = darkColorScheme(
        primary = neonColors.primary,
        secondary = neonColors.secondary,
        tertiary = neonColors.accent,
        background = neonColors.background,
        surface = neonColors.surface,
        surfaceVariant = neonColors.surfaceElevated,
        onBackground = neonColors.textPrimary,
        onSurface = neonColors.textPrimary,
        onPrimary = Color(0xFF040710),
        error = neonColors.danger
    )

    CompositionLocalProvider(
        LocalNeonColors provides neonColors,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AbboudTypography,
            content = content
        )
    }
}
