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
import com.funnylanguage.app.domain.JlptLevel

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
    background = Color(0xFFEDF4E4),
    onBackground = Color(0xFF1A1D18),
    surface = Color(0xFFEDF4E4),
    onSurface = Color(0xFF1A1D18),
    surfaceVariant = Color(0xFFCDDBC0),
    onSurfaceVariant = Color(0xFF384033),
    surfaceContainerLowest = Color(0xFFE8F2DC),
    surfaceContainerLow = Color(0xFFDBEACB),
    surfaceContainer = Color(0xFFCBDFB8),
    surfaceContainerHigh = Color(0xFFD3E4C1),
    surfaceContainerHighest = Color(0xFFBDD3AA),
    outline = Color(0xFF73796E),
    outlineVariant = Color(0xFFA9BF98),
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
    surfaceContainerLow = Color(0xFF1C2C20),
    surfaceContainer = Color(0xFF253828),
    surfaceContainerHigh = Color(0xFF2C4130),
    surfaceContainerHighest = Color(0xFF385040),
    outline = Color(0xFF8B9386),
    outlineVariant = Color(0xFF4A604D),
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
    /** Khu tiếng Nhật thương mại: xanh chàm kiểu văn phòng. */
    val business: Accent = BusinessLight,
    /** Khu Logistics: cam container. */
    val logistics: Accent = LogisticsLight,
    val success: Accent,
    val scenery: Scenery,
)

private val BusinessLight = Accent(Color(0xFF34558F), Color.White, Color(0xFFD8E2FF), Color(0xFF001A43))
private val BusinessDark = Accent(Color(0xFFADC6FF), Color(0xFF002E69), Color(0xFF1B4377), Color(0xFFD8E2FF))
private val LogisticsLight = Accent(Color(0xFF8A4B00), Color.White, Color(0xFFFFDCC2), Color(0xFF2E1500))
private val LogisticsDark = Accent(Color(0xFFFFB77C), Color(0xFF4C2700), Color(0xFF6C3A00), Color(0xFFFFDCC2))

private val LightExtra = ExtraColors(
    japanese = Accent(Color(0xFFB4335F), Color.White, Color(0xFFFFD9E2), Color(0xFF3F001A)),
    english = Accent(Color(0xFF00696F), Color.White, Color(0xFFBDF0F3), Color(0xFF002022)),
    success = Accent(Color(0xFF1E6E36), Color.White, Color(0xFFA9E3B0), Color(0xFF00210B)),
    scenery = DayScenery,
)

private val DarkExtra = ExtraColors(
    japanese = Accent(Color(0xFFFFB1C5), Color(0xFF65002E), Color(0xFF7E2246), Color(0xFFFFD9E2)),
    english = Accent(Color(0xFF7FD4DA), Color(0xFF00363A), Color(0xFF004F54), Color(0xFFBDF0F3)),
    business = BusinessDark,
    logistics = LogisticsDark,
    success = Accent(Color(0xFF93D89C), Color(0xFF003916), Color(0xFF0B5224), Color(0xFFC7F0CC)),
    scenery = NightScenery,
)

val LocalExtraColors = staticCompositionLocalOf { LightExtra }

val Area.accent: Accent
    @Composable get() {
        val colors = LocalExtraColors.current
        return when {
            this == Area.BJT -> colors.business
            this == Area.LOGI -> colors.logistics
            this == Area.ZH -> if (colors.scenery.festive) colors.english else if (colors.scenery.night) ChinaDarkAccent else ChinaLightAccent
            this != Area.JA -> colors.english
            colors.scenery.festive || LocalJlptLevel.current != JlptLevel.N1 -> colors.japanese
            colors.scenery.night -> MomijiDarkAccent
            else -> MomijiLightAccent
        }
    }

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
fun AppTheme(
    dark: Boolean = isSystemInDarkTheme(),
    christmas: Boolean = false,
    content: @Composable () -> Unit,
) {
    val extra = when {
        christmas -> ChristmasExtra
        dark -> DarkExtra
        else -> LightExtra
    }
    CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialTheme(
            colorScheme = when {
                christmas -> ChristmasColors
                dark -> DarkColors
                else -> LightColors
            },
            shapes = AppShapes,
            typography = AppTypography,
            content = { MotionBeat(content) },
        )
    }
}
