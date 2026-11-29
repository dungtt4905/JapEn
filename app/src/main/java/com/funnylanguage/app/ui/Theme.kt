package com.funnylanguage.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.funnylanguage.app.domain.Area

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B3F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC2EDC4),
    onPrimaryContainer = Color(0xFF04210C),
    secondary = Color(0xFF6C5C3F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E1BB),
    onSecondaryContainer = Color(0xFF251A04),
    tertiary = Color(0xFF276678),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCE9FB),
    onTertiaryContainer = Color(0xFF001F28),
    background = Color(0xFFF3F8EE),
    onBackground = Color(0xFF1A1D18),
    surface = Color(0xFFF3F8EE),
    onSurface = Color(0xFF1A1D18),
    surfaceVariant = Color(0xFFDDE5D7),
    onSurfaceVariant = Color(0xFF43493F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAF1E3),
    surfaceContainerHigh = Color(0xFFE3EBDC),
    surfaceContainerHighest = Color(0xFFDCE5D5),
    outline = Color(0xFF73796E),
    outlineVariant = Color(0xFFC5CDBE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF97D5A1),
    onPrimary = Color(0xFF003917),
    primaryContainer = Color(0xFF1B5230),
    onPrimaryContainer = Color(0xFFB2F2BB),
    secondary = Color(0xFFD8C49F),
    onSecondary = Color(0xFF3B2F15),
    secondaryContainer = Color(0xFF4C4128),
    onSecondaryContainer = Color(0xFFF3E1BB),
    tertiary = Color(0xFF94CEE2),
    onTertiary = Color(0xFF003542),
    tertiaryContainer = Color(0xFF074D5E),
    onTertiaryContainer = Color(0xFFBCE9FB),
    background = Color(0xFF0E1510),
    onBackground = Color(0xFFDFE4DA),
    surface = Color(0xFF0E1510),
    onSurface = Color(0xFFDFE4DA),
    surfaceVariant = Color(0xFF41493F),
    onSurfaceVariant = Color(0xFFC1C9BB),
    surfaceContainerLowest = Color(0xFF090F0B),
    surfaceContainerLow = Color(0xFF17201A),
    surfaceContainer = Color(0xFF1B251E),
    surfaceContainerHigh = Color(0xFF253028),
    surfaceContainerHighest = Color(0xFF303B32),
    outline = Color(0xFF8B9386),
    outlineVariant = Color(0xFF3A443B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Màu nhấn riêng của một khu học: [strong] đủ tương phản để đặt chữ [onStrong] lên trên. */
@Immutable
data class Accent(val strong: Color, val onStrong: Color, val soft: Color, val onSoft: Color)

/** Các màu Material không có sẵn. */
@Immutable
data class ExtraColors(
    val japanese: Accent,
    val english: Accent,
    val success: Accent,
    val flame: Color,
    val scenery: Scenery,
)

private val LightExtra = ExtraColors(
    japanese = Accent(Color(0xFFB4335F), Color.White, Color(0xFFFFD9E2), Color(0xFF3F001A)),
    english = Accent(Color(0xFF00696F), Color.White, Color(0xFFBDF0F3), Color(0xFF002022)),
    success = Accent(Color(0xFF1E6E36), Color.White, Color(0xFFC7F0CC), Color(0xFF00210B)),
    flame = Color(0xFFD9600A),
    scenery = DayScenery,
)

private val DarkExtra = ExtraColors(
    japanese = Accent(Color(0xFFFFB1C5), Color(0xFF65002E), Color(0xFF7E2246), Color(0xFFFFD9E2)),
    english = Accent(Color(0xFF7FD4DA), Color(0xFF00363A), Color(0xFF004F54), Color(0xFFBDF0F3)),
    success = Accent(Color(0xFF93D89C), Color(0xFF003916), Color(0xFF0B5224), Color(0xFFC7F0CC)),
    flame = Color(0xFFFFB68A),
    scenery = NightScenery,
)

val LocalExtraColors = staticCompositionLocalOf { LightExtra }

val Area.accent: Accent
    @Composable get() = if (this == Area.JA) LocalExtraColors.current.japanese else LocalExtraColors.current.english

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalExtraColors provides if (dark) DarkExtra else LightExtra) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
