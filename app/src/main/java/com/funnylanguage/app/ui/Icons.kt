package com.funnylanguage.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Vài biểu tượng Material (Apache 2.0) khai báo tại chỗ để không phải thêm thư viện.
 * Màu thật do `Icon(tint = ...)` quyết định.
 */
object AppIcons {
    val Back by icon("M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z")
    val Close by icon(
        "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z"
    )
    val Check by icon("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z")
    val ChevronRight by icon("M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z")
    val ChevronLeft by icon("M15.41,7.41L14,6l-6,6 6,6 1.41,-1.41L10.83,12z")
    val Copy by icon(
        "M16,1H4c-1.1,0 -2,0.9 -2,2v14h2V3h12V1zM19,5H8c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 " +
            "2,-2V7c0,-1.1 -0.9,-2 -2,-2zM19,21H8V7h11v14z"
    )
    val Flag by icon("M14.4,6L14,4H5v17h2v-7h5.6l0.4,2h7V6z")
    val Clock by icon(
        "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 " +
            "-8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z"
    )
    val More by icon(
        "M12,8c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 " +
            "2,-2 -0.9,-2 -2,-2zM12,16c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z"
    )
    val Edit by icon(
        "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34" +
            "c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z"
    )
    /** Ngôi sao bo tròn các góc: [Star] tô đặc, [StarOutline] chỉ có viền. */
    val Star by lazy { star(filled = true) }
    val StarOutline by lazy { star(filled = false) }
    val Play by icon("M8,5v14l11,-7z")
    val Pause by icon("M6,19h4V5H6v14zM14,5v14h4V5h-4z")
    /** Loa bo tròn, hai làn sóng nét tròn đầu, hợp với các hình vẽ mềm của app. */
    val VolumeUp by lazy {
        speaker("M15.7,9.3C17,10.8 17,13.2 15.7,14.7", "M18.4,6.6C21.3,9.6 21.3,14.4 18.4,17.4")
    }

    /** Loa tắt tiếng: cùng thân loa, thay sóng bằng dấu chéo. */
    val VolumeOff by lazy { speaker("M16.3,9.8L20.5,14", "M20.5,9.8L16.3,14") }

    /** Cuốn sách mở (menu_book). */
    val Book by icon(
        "M21,5c-1.11,-0.35 -2.33,-0.5 -3.5,-0.5c-1.95,0 -4.05,0.4 -5.5,1.5c-1.45,-1.1 -3.55,-1.5 -5.5,-1.5" +
            "S2.45,4.9 1,6v14.65c0,0.25 0.25,0.5 0.5,0.5c0.1,0 0.15,-0.05 0.25,-0.05C3.1,20.45 5.05,20 6.5,20" +
            "c1.95,0 4.05,0.4 5.5,1.5c1.35,-0.85 3.8,-1.5 5.5,-1.5c1.65,0 3.35,0.3 4.75,1.05c0.1,0.05 0.15,0.05 " +
            "0.25,0.05c0.25,0 0.5,-0.25 0.5,-0.5V6C22.4,5.55 21.75,5.25 21,5zM21,18.5c-1.1,-0.35 -2.3,-0.5 " +
            "-3.5,-0.5c-1.7,0 -4.15,0.65 -5.5,1.5V8c1.35,-0.85 3.8,-1.5 5.5,-1.5c1.2,0 2.4,0.15 3.5,0.5V18.5z"
    )

    private fun speaker(vararg strokes: String): ImageVector {
        val builder = ImageVector.Builder(
            defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).addPath(
            // Thân loa: hộp nhỏ bo góc nối với phễu, viền tròn khớp làm mềm các góc.
            pathData = PathParser().parsePathString(
                "M4.6,9.2H7.3L10.9,6.2C11.7,5.5 12.7,6.1 12.7,7.1V16.9C12.7,17.9 11.7,18.5 10.9,17.8" +
                    "L7.3,14.8H4.6C3.8,14.8 3.2,14.2 3.2,13.4V10.6C3.2,9.8 3.8,9.2 4.6,9.2Z"
            ).toNodes(),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.4f,
            strokeLineJoin = StrokeJoin.Round,
        )
        strokes.forEach {
            builder.addPath(
                pathData = PathParser().parsePathString(it).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    private fun star(filled: Boolean): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString(roundedStar()).toNodes(),
                fill = if (filled) SolidColor(Color.Black) else null,
                // Viền bản tô đặc giữ cho hai trạng thái to bằng nhau.
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()

    /** Đường viền sao năm cánh trên lưới 24×24, mỗi đỉnh và mỗi khe lượn qua một đường cong. */
    private fun roundedStar(): String {
        val corners = List(10) { index ->
            val angle = Math.toRadians(index * 36.0)
            val radius = if (index % 2 == 0) 10.4 else 5.5
            12 + radius * sin(angle) to 12.8 - radius * cos(angle)
        }

        /** Điểm trên cạnh từ [from] tới [to], cách [from] một đoạn [distance]. */
        fun toward(from: Pair<Double, Double>, to: Pair<Double, Double>, distance: Double): String {
            val share = distance / hypot(to.first - from.first, to.second - from.second)
            val x = from.first + (to.first - from.first) * share
            val y = from.second + (to.second - from.second) * share
            return "$x,$y"
        }
        return corners.indices.joinToString("", postfix = "Z") { index ->
            val corner = corners[index]
            // Đỉnh nhọn bo rộng hơn khe giữa hai cánh.
            val round = if (index % 2 == 0) 2.4 else 1.3
            val start = toward(corner, corners[(index + 9) % 10], round)
            val end = toward(corner, corners[(index + 1) % 10], round)
            "${if (index == 0) "M" else "L"}$start Q${corner.first},${corner.second} $end "
        }
    }

    private fun icon(path: String) = lazy {
        ImageVector.Builder(
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()
    }
}
