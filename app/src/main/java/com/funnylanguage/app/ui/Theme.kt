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
    primary = Color(0xFF4453C4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE0FF),
    onPrimaryContainer = Color(0xFF0B1669),
    secondary = Color(0xFF5B5D78),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1E1F9),
    onSecondaryContainer = Color(0xFF181A31),
    tertiary = Color(0xFF2D6A91),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCBE6FF),
    onTertiaryContainer = Color(0xFF001E30),
    background = Color(0xFFF7F7FC),
    onBackground = Color(0xFF1A1B22),
    surface = Color(0xFFF7F7FC),
    onSurface = Color(0xFF1A1B22),
    surfaceVariant = Color(0xFFE4E3EE),
    onSurfaceVariant = Color(0xFF50515E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F0F8),
    surfaceContainerHigh = Color(0xFFEAEAF3),
    surfaceContainerHighest = Color(0xFFE4E4EE),
    outline = Color(0xFF7A7B8A),
    outlineVariant = Color(0xFFD5D5E2),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBCC2FF),
    onPrimary = Color(0xFF16238A),
    primaryContainer = Color(0xFF2E3BA3),
    onPrimaryContainer = Color(0xFFDFE0FF),
    secondary = Color(0xFFC4C4DD),
    onSecondary = Color(0xFF2D2F47),
    secondaryContainer = Color(0xFF43455E),
    onSecondaryContainer = Color(0xFFE1E1F9),
    tertiary = Color(0xFF9ACDF9),
    onTertiary = Color(0xFF00344F),
    tertiaryContainer = Color(0xFF0C4C70),
    onTertiaryContainer = Color(0xFFCBE6FF),
    background = Color(0xFF111218),
    onBackground = Color(0xFFE4E2EC),
    surface = Color(0xFF111218),
    onSurface = Color(0xFFE4E2EC),
    surfaceVariant = Color(0xFF454652),
    onSurfaceVariant = Color(0xFFC5C5D6),
    surfaceContainerLowest = Color(0xFF0C0D12),
    surfaceContainerLow = Color(0xFF1A1B23),
    surfaceContainer = Color(0xFF1E1F27),
    surfaceContainerHigh = Color(0xFF282932),
    surfaceContainerHighest = Color(0xFF33343D),
    outline = Color(0xFF8F909F),
    outlineVariant = Color(0xFF3A3B47),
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
)

private val LightExtra = ExtraColors(
    japanese = Accent(Color(0xFFB4335F), Color.White, Color(0xFFFFD9E2), Color(0xFF3F001A)),
    english = Accent(Color(0xFF00696F), Color.White, Color(0xFFBDF0F3), Color(0xFF002022)),
    success = Accent(Color(0xFF1E6E36), Color.White, Color(0xFFC7F0CC), Color(0xFF00210B)),
    flame = Color(0xFFD9600A),
)

private val DarkExtra = ExtraColors(
    japanese = Accent(Color(0xFFFFB1C5), Color(0xFF65002E), Color(0xFF7E2246), Color(0xFFFFD9E2)),
    english = Accent(Color(0xFF7FD4DA), Color(0xFF00363A), Color(0xFF004F54), Color(0xFFBDF0F3)),
    success = Accent(Color(0xFF93D89C), Color(0xFF003916), Color(0xFF0B5224), Color(0xFFC7F0CC)),
    flame = Color(0xFFFFB68A),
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
