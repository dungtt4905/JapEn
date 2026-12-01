package com.funnylanguage.app.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Bảng màu của giao diện Giáng sinh. Phần vẽ cảnh ở ChristmasScene.kt, đèn và chuyển động ở ChristmasEffects.kt.

/** Năm màu gốc; các sắc đậm nhạt khác trong file này đều pha từ chúng. */
internal object Xmas {
    val Midnight = Color(0xFF142B45)
    val Pine = Color(0xFF174E43)
    val Berry = Color(0xFFB93642)
    val Gold = Color(0xFFE8B957)
    val Cream = Color(0xFFF3EBDD)
}

internal val ChristmasScenery = NightScenery.copy(
    festive = true,
    skyTop = Color(0xFF0E2139),
    skyBottom = Color(0xFF28507A),
    orb = Color(0xFFFBE8B4),
    // Đồi tuyết trong bóng đêm: đủ đậm để chữ màu kem đè lên vẫn đọc được.
    farHill = Color(0xFF3B6186),
    farTree = Color(0xFF28596A),
    nearTree = Color(0xFF0F3D36),
    ground = Color(0xFFD5E2EE),
    branch = Color(0xFF6E4A34),
    leaf = Color(0xFF2A7A5E),
    text = Xmas.Cream,
    // Màu "sakura" thành màu đỏ quả holly.
    sakura = Xmas.Berry,
    mountain = Color(0xFF4C7098),
    snow = Xmas.Cream,
    water = Color(0xFF3F6F90),
    wood = Color(0xFF8F2C37),
    onWood = Xmas.Cream,
    grain = Color(0xFFAB414A),
)

internal val ChristmasColors = darkColorScheme(
    primary = Xmas.Gold,
    onPrimary = Color(0xFF332300),
    primaryContainer = Color(0xFF8F2C37),
    onPrimaryContainer = Xmas.Cream,
    secondary = Color(0xFFF2B8B5),
    onSecondary = Color(0xFF561318),
    secondaryContainer = Color(0xFF7C2A33),
    onSecondaryContainer = Xmas.Cream,
    tertiary = Color(0xFFB4D0E8),
    onTertiary = Color(0xFF0C2F4A),
    tertiaryContainer = Color(0xFF2A4C6E),
    onTertiaryContainer = Xmas.Cream,
    background = Xmas.Midnight,
    onBackground = Xmas.Cream,
    surface = Xmas.Midnight,
    onSurface = Xmas.Cream,
    surfaceVariant = Color(0xFF29574D),
    onSurfaceVariant = Color(0xFFD3DBCF),
    surfaceContainerLowest = Color(0xFF0E2139),
    surfaceContainerLow = Xmas.Pine,
    // Ô số liệu lõm xuống so với mặt thẻ.
    surfaceContainer = Color(0xFF113F36),
    surfaceContainerHigh = Color(0xFF1D5A4D),
    // Rãnh thanh tiến độ, đậm để vạch vàng nổi rõ.
    surfaceContainerHighest = Color(0xFF0B2E27),
    outline = Color(0xFF9DB8AD),
    outlineVariant = Color(0xFF8A7440),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
)

internal val ChristmasExtra = ExtraColors(
    // Hai khu khác nhau ở màu đầu thẻ (đỏ quả mọng, xanh thông); tiến độ và nút đều màu vàng.
    japanese = Accent(Xmas.Gold, Color(0xFF332300), Xmas.Berry, Color(0xFFFFFAF0)),
    english = Accent(Xmas.Gold, Color(0xFF332300), Color(0xFF23735A), Color(0xFFFFFAF0)),
    success = Accent(Color(0xFF9FDBAE), Color(0xFF00391B), Color(0xFF1F6B45), Color(0xFFEFFBF0)),
    scenery = ChristmasScenery,
)
