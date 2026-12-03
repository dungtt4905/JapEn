package com.funnylanguage.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Bảng màu của giao diện Giáng sinh: ngày tuyết sáng, thẻ trắng kem, đầu thẻ đỏ và xanh thông.
// Phần vẽ cảnh ở ChristmasScene.kt, đèn và chuyển động ở ChristmasEffects.kt.

/** Các màu gốc; các sắc đậm nhạt khác trong file này đều pha từ chúng. */
internal object Xmas {
    val Berry = Color(0xFFB93642)
    val Pine = Color(0xFF1F6B50)
    val Gold = Color(0xFFE8B23A)
    val Cream = Color(0xFFFFF8EE)
    /** Trắng tuyết của thẻ. */
    val Snow = Color(0xFFFFFCF7)
    /** Xanh băng, dùng tô bóng cho tuyết để còn thấy trên nền sáng. */
    val Ice = Color(0xFF8DB0CF)
    /** Mũ, mắt người tuyết. */
    val Coal = Color(0xFF26313D)
    val Ink = Color(0xFF1B2733)
}

internal val ChristmasScenery = DayScenery.copy(
    festive = true,
    skyTop = Color(0xFFC6DDF0),
    skyBottom = Color(0xFFF1F6FB),
    orb = Color(0xFFFFE6A0),
    farHill = Color(0xFFDCE8F3),
    farTree = Color(0xFF8FB5A6),
    nearTree = Color(0xFF2E6A54),
    // Tuyết dưới chân: trắng ngả xanh băng để còn tách khỏi nền thẻ.
    ground = Color(0xFFE6EFF7),
    branch = Color(0xFF7A5232),
    leaf = Color(0xFF2E7D55),
    text = Xmas.Ink,
    // Màu "sakura" thành màu đỏ quả holly.
    sakura = Xmas.Berry,
    mountain = Color(0xFF9DB4CF),
    snow = Color(0xFFFFFFFF),
    water = Color(0xFF9CCBE3),
    wood = Xmas.Berry,
    onWood = Xmas.Cream,
    grain = Color(0xFFC94F5A),
)

internal val ChristmasColors = lightColorScheme(
    primary = Color(0xFFA62F3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFADADC),
    onPrimaryContainer = Color(0xFF410008),
    secondary = Xmas.Pine,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEBDD),
    onSecondaryContainer = Color(0xFF002117),
    tertiary = Color(0xFF2F6690),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD3E6F5),
    onTertiaryContainer = Color(0xFF001E31),
    background = Color(0xFFEDF3F9),
    onBackground = Xmas.Ink,
    surface = Color(0xFFEDF3F9),
    onSurface = Xmas.Ink,
    surfaceVariant = Color(0xFFDCE5EE),
    onSurfaceVariant = Color(0xFF46525E),
    surfaceContainerLowest = Color(0xFFF7FAFD),
    surfaceContainerLow = Xmas.Snow,
    // Ô số liệu hơi ngả kem so với mặt thẻ.
    surfaceContainer = Color(0xFFF4ECDF),
    surfaceContainerHigh = Color(0xFFF0E6D6),
    // Rãnh thanh tiến độ.
    surfaceContainerHighest = Color(0xFFE5D9C6),
    outline = Color(0xFF7D8793),
    outlineVariant = Color(0xFFD8BD7E),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

internal val ChristmasExtra = ExtraColors(
    // Hai khu khác nhau ở màu đầu thẻ (đỏ quả mọng, xanh thông), nút và tiến độ cùng màu đó.
    japanese = Accent(Color(0xFFA62F3A), Color.White, Xmas.Berry, Xmas.Cream),
    english = Accent(Xmas.Pine, Color.White, Color(0xFF23735A), Xmas.Cream),
    success = Accent(Color(0xFF1E6E36), Color.White, Color(0xFFA9E3B0), Color(0xFF00210B)),
    scenery = ChristmasScenery,
)
