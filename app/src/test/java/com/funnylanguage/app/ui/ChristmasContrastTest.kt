package com.funnylanguage.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ChristmasContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }

    /** Chữ thường cần tương phản ít nhất 4.5 (WCAG AA). */
    @Test
    fun textStaysReadableOnChristmasSurfaces() {
        val colors = ChristmasColors
        val extra = ChristmasExtra
        val pairs = mutableMapOf(
            "nền" to (colors.onBackground to colors.background),
            "thẻ" to (colors.onSurface to colors.surfaceContainerLow),
            "chữ phụ trên thẻ" to (colors.onSurfaceVariant to colors.surfaceContainerLow),
            "số liệu" to (colors.primary to colors.surfaceContainer),
            "chữ vàng trên thẻ" to (colors.primary to colors.surfaceContainerLow),
            "nút chính" to (colors.onPrimary to colors.primary),
            "khối nhấn" to (colors.onPrimaryContainer to colors.primaryContainer),
            "biển gỗ" to (extra.scenery.onWood to extra.scenery.wood),
            "chữ trên trời" to (extra.scenery.text to extra.scenery.skyBottom),
            "chữ trên đồi xa" to (extra.scenery.text to extra.scenery.farHill),
        )
        listOf("Nhật" to extra.japanese, "Anh" to extra.english, "xong" to extra.success).forEach { (name, accent) ->
            pairs["đầu thẻ $name"] = accent.onSoft to accent.soft
            pairs["nút $name"] = accent.onStrong to accent.strong
        }
        pairs.forEach { (name, pair) ->
            val ratio = contrast(pair.first, pair.second)
            assertTrue("$name: tương phản $ratio", ratio >= 4.5f)
        }
    }
}
