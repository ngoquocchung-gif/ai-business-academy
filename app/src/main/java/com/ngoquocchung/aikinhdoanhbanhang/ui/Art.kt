package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val cache = HashMap<String, Path>()
private fun path(d: String): Path = cache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/** Mái hiên sọc: dấu hiệu nhận ra gian hàng đang mở. */
@Composable
fun Awning(modifier: Modifier = Modifier, height: Dp = 28.dp, a: Color = Pink, b: Color = Blush) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val n = maxOf(6, (size.width / (size.height * 0.9f)).toInt() / 2 * 2)
        val w = size.width / n
        for (i in 0 until n) {
            val c = if (i % 2 == 0) a else b
            drawRect(c, Offset(i * w, 0f), Size(w + 0.5f, size.height - w / 2))
            drawArc(c, 0f, 180f, true, Offset(i * w, size.height - w), Size(w, w))
        }
    }
}

/** Cửa cuốn đang đóng: bài hoặc khóa PRO. */
private val Cream = Color(0xFFF7F1DC)
private val shapes: Map<String, List<Pair<String, Color?>>> = mapOf(
    "thoi_trang" to listOf("M22 28L41 17C46 25 54 25 59 17L78 28L92 56L76 63L71 53V88H29V53L24 63L8 56Z" to Cream, "M50 24V88M43 18L50 32L57 18" to null, "M54 44h1M54 57h1M54 70h1" to null),
    "my_pham" to listOf("M34 34H66V84Q66 90 60 90H40Q34 90 34 84Z" to Cream, "M40 34V24H60V34Z" to Mango, "M44 24V12H56V24Z" to Pink, "M40 52H60M40 60H60M40 68H52" to null),
    "nha_hang" to listOf("M12 50H88Q86 82 62 86H38Q14 82 12 50Z" to Cream, "M18 50Q26 34 38 42Q48 28 60 40Q74 34 82 50Z" to Mango, "M38 26Q34 20 40 14M54 24Q50 18 56 12" to null, "M30 64H70" to null),
    "ca_phe" to listOf("M30 26H70L64 90H36Z" to Cream, "M32 46H68L64 88H36Z" to Color(0xFFB87A4B), "M26 26V20H74V26Z" to Pink, "M52 20L60 6" to null, "M40 54h8v8h-8zM52 64h8v8h-8z" to Color(0xFFF1F5F3)),
    "bat_dong_san" to listOf("M20 46V88H80V46Z" to Cream, "M10 48L50 14L90 48Z" to Pink, "M42 88V62H58V88Z" to Mango, "M27 56H37V66H27ZM63 56H73V66H63Z" to Mint),
    "noi_that" to listOf("M10 44H90V52H10Z" to Mango, "M56 52H84V76H56Z" to Cream, "M56 64H84" to null, "M16 52V88M84 76V88M60 76V88" to null, "M22 44V26H46V44Z" to Mint, "M34 26V18" to null),
    "nong_san" to listOf("M14 52H86L78 88H22Z" to Color(0xFFD9A25C), "M22 52a14 14 0 0 1 28 0Z" to Mango, "M48 52a15 15 0 0 1 30 0Z" to Color(0xFFF08A24), "M36 38Q38 26 48 26M63 37Q66 28 74 28" to null, "M18 66H82M20 77H80" to null),
    "khac" to listOf("M16 36L50 20L84 36V74L50 90L16 74Z" to Cream, "M16 36L50 52L84 36L50 20Z" to Mango, "M50 52V90M33 28L67 44V56" to null),
)

fun DrawScope.product(id: String, box: Float, at: Offset) = translate(at.x, at.y) {
    scale(box / 100f, box / 100f, Offset.Zero) {
        for ((d, fill) in shapes[id] ?: shapes.getValue("khac")) {
            val p = path(d)
            if (fill != null) drawPath(p, fill)
            drawPath(p, Night, style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun ProductArt(id: String, label: String, modifier: Modifier = Modifier, back: Color = Mint, spot: Color = Mango, zoom: Float = 0.62f) {
    Canvas(modifier.semantics { contentDescription = label }) {
        val m = minOf(size.width, size.height)
        drawRect(back)
        drawCircle(spot, m * 0.43f, center)
        val b = m * zoom
        product(id, b, Offset(center.x - b / 2, center.y - b / 2))
    }
}

/** Một nét của tranh. [at] khác null là chỗ đặt món hàng: x, y, cỡ, góc xoay. */
private class Stroke1(val path: Path?, val color: Color, val width: Float, val at: FloatArray?)
private fun tint(hex: String) = Color((if (hex.length == 6) "FF$hex" else hex).toLong(16))
private val scenes = HashMap<List<String>, List<Stroke1>>()
private fun strokes(layers: List<String>) = scenes.getOrPut(layers) { layers.map { l ->
    val p = l.split('|')
    when (p[0]) {
        "f" -> Stroke1(path(p[2]), tint(p[1]), 0f, null)
        "s" -> Stroke1(path(p[3]), tint(p[1]), p[2].toFloat(), null)
        else -> Stroke1(null, Color.Unspecified, 0f, FloatArray(4) { p[it + 1].toFloat() })
    }
} }

/** Tranh minh họa một kiểu, với món hàng của ngành đang chọn đứng trong cảnh. Nét vẽ nằm ở noi-dung/canh.py, khung 120x90, tự phóng cho kín ô. */
@Composable
fun Scene(layers: List<String>, industry: String, modifier: Modifier = Modifier) = Canvas(modifier.clipToBounds()) {
    val s = maxOf(size.width / 120f, size.height / 90f)
    translate((size.width - 120f * s) / 2, (size.height - 90f * s) / 2) {
        scale(s, s, Offset.Zero) {
            for (k in strokes(layers)) {
                val at = k.at
                if (at != null) rotate(at[3], Offset(at[0], at[1])) { product(industry, at[2], Offset(at[0] - at[2] / 2, at[1] - at[2] / 2)) }
                else if (k.width > 0) drawPath(k.path!!, k.color, style = Stroke(k.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                else drawPath(k.path!!, k.color)
            }
        }
    }
}

private val icons = mapOf(
    "mic" to "M9 6a3 3 0 0 1 6 0V12a3 3 0 0 1 -6 0ZM5 11a7 7 0 0 0 14 0M12 18V21M9 21H15", "micoff" to "M9 6a3 3 0 0 1 6 0V12a3 3 0 0 1 -6 0ZM5 11a7 7 0 0 0 14 0M12 18V21M9 21H15M4 4L20 20",
    "home" to "M4 11L12 4L20 11V20H15V14H9V20H4Z", "book" to "M12 6C10 4 7 4 4 4V18C7 18 10 18 12 20C14 18 17 18 20 18V4C17 4 14 4 12 6ZM12 6V20",
    "receipt" to "M5 3H19V21L15.5 19L12 21L8.500 19L5 21ZM9 8H15M9 12H15", "pen" to "M4 20L5 15L16 4L20 8L9 19ZM14 6L18 10", "person" to "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0M4 21C4 16.500 7.500 14 12 14S20 16.500 20 21",
    "play" to "M8 5L19 12L8 19Z", "lock" to "M5 11H19V20H5ZM8 11V8a4 4 0 0 1 8 0V11", "next" to "M9 5L16 12L9 19", "back" to "M15 5L8 12L15 19", "close" to "M6 6L18 18M18 6L6 18", "tick" to "M4 12L10 18L20 6",
    "heart" to "M12 20S4 15 4 9.500A4.300 4.300 0 0 1 12 7A4.300 4.300 0 0 1 20 9.500C20 15 12 20 12 20Z", "open" to "M13 4H20V11M20 4L11 13M18 14V20H4V6H10", "plus" to "M12 5V19M5 12H19", "search" to "M5 11a6 6 0 1 0 12 0a6 6 0 1 0 -12 0M16 16L21 21",
    "flame" to "M12 3C13 7 18 8.500 18 14a6 6 0 0 1 -12 0C6 11.500 7.500 10 8.500 9C9 10.500 10 11 10.500 11C11 8 11 6 12 3Z", "shop" to "M4 10L6 4H18L20 10M5 10V20H19V10M4 10H20M10 20V14H14V20", "camera" to "M3 8H7L9 5H15L17 8H21V19H3ZM8.500 13a3.500 3.500 0 1 0 7 0a3.500 3.500 0 1 0 -7 0",
    "video" to "M4 6H15V18H4ZM15 11L20 8V16L15 13", "chat" to "M4 5H20V16H11L7 20V16H4Z", "star" to "M12 4L14.500 9.500L20.500 10L16 14L17.500 20L12 17L6.500 20L8 14L3.500 10L9.500 9.500Z", "calendar" to "M4 6H20V20H4ZM4 10H20M8 3V7M16 3V7", "spark" to "M12 3L14 10L21 12L14 14L12 21L10 14L3 12L10 10Z", "chart" to "M4 20H20M7 16V11M12 16V6M17 16V9",
    "crate" to "M4 8L12 4L20 8V16L12 20L4 16ZM4 8L12 12L20 8M12 12V20", "phone" to "M7 3H17V21H7ZM11 18H13", "bag" to "M5 8H19L20 21H4ZM9 11V7a3 3 0 0 1 6 0V11",
    "bolt" to "M13 3L5 14H11L10 21L19 10H13Z", "bell" to "M6 17V11a6 6 0 0 1 12 0V17L20 18H4ZM10 21H14", "moon" to "M20 14A8 8 0 1 1 10 4A6.500 6.500 0 0 0 20 14Z",
    "shield" to "M12 3L20 6V12C20 16.500 16.500 19.500 12 21C7.500 19.500 4 16.500 4 12V6ZM9 12L11 14L15 10", "refresh" to "M20 5V10H15M4 19V14H9M19 10A7.500 7.500 0 0 0 5.500 8M5 14A7.500 7.500 0 0 0 18.500 16",
    "doc" to "M6 3H14L18 7V21H6ZM14 3V7H18M9 12H15M9 16H15", "card" to "M3 6H21V18H3ZM3 10H21M7 15H10", "copy" to "M9 9H20V20H9ZM15 9V4H4V15H9", "trash" to "M5 7H19M9 7V4H15V7M7 7L8 20H16L17 7",
)

@Composable
fun Ico(name: String, tint: Color, modifier: Modifier = Modifier, box: Dp = 24.dp, filled: Boolean = false) {
    Canvas(modifier.size(box)) {
        val p = path(icons.getValue(name))
        scale(size.width / 24f, size.width / 24f, Offset.Zero) {
            if (filled) drawPath(p, tint)
            drawPath(p, tint, style = Stroke(if (name == "tick") 3f else 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
