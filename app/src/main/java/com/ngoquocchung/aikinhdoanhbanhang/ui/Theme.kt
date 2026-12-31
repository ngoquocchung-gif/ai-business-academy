package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ngoquocchung.aikinhdoanhbanhang.R

/** Xanh lá đậm là màu chính, vàng xoài cho tiến bộ và PRO, hồng chỉ dùng ở mái hiên và dấu nhắc. */
@Immutable
data class Hue(
    val bg: Color, val card: Color, val ink: Color, val muted: Color, val line: Color, val hero: Color, val accent: Color,
    val onAccent: Color, val err: Color, val sunk: Color, val good: Color, val bad: Color, val tip: Color, val mark: Color, val shade: Color,
    val tones: List<Pair<Color, Color>>, val dark: Boolean,
)
val Pink = Color(0xFFD42A6B)
val Mango = Color(0xFFFFC53D)
val Blush = Color(0xFFFFDDE8)
val Night = Color(0xFF14231D)
val Leaf = Color(0xFF0B4635)
val Mint = Color(0xFFCBE7DA)
val OnHero = Color(0xFFC6DDD3)
val HeroLine = Color(0xFF2C6552)

private val Light = Hue(
    Color(0xFFF4F6F4), Color.White, Night, Color(0xFF586A61), Color(0xFFE2E8E4), Leaf, Color(0xFF0B6B50), Color.White, Color(0xFFB3261E),
    Color(0xFFE8EDEA), Color(0xFFE1F3E9), Color(0xFFFBE8E6), Color(0xFFFFF4D6), Color(0xFFFFE9A6), Color(0xFFC7D2CC),
    listOf(
        Color(0xFFE1F3E9) to Color(0xFF0B6B50), Color(0xFFE3ECF8) to Color(0xFF28568F), Color(0xFFFFF0C9) to Color(0xFF7A5500),
        Color(0xFFFFE4ED) to Color(0xFFA81C54), Color(0xFFDCF0F2) to Color(0xFF0D5F6B),
    ), false,
)
private val Dark = Hue(
    Color(0xFF0C1512), Color(0xFF16221D), Color(0xFFE8F0EC), Color(0xFF9FB2A9), Color(0xFF26362F), Color(0xFF0F3D30), Color(0xFF7FD6B6), Color(0xFF05271C), Color(0xFFFFB4AB),
    Color(0xFF1F2E28), Color(0xFF17392C), Color(0xFF442321), Color(0xFF3A3116), Color(0xFF5E4C14), Color(0xFF3C4F46),
    listOf(
        Color(0xFF17392C) to Color(0xFF7FD6B6), Color(0xFF1B2D45) to Color(0xFFA9C8F2), Color(0xFF3A3116) to Color(0xFFFFD36B),
        Color(0xFF45202F) to Color(0xFFFFB0CB), Color(0xFF14363B) to Color(0xFF8FD6E0),
    ), true,
)
val LocalHue = staticCompositionLocalOf { Light }
val hue: Hue @Composable get() = LocalHue.current

val Display = FontFamily(Font(R.font.bricolage_bold, FontWeight.Bold), Font(R.font.bricolage_extrabold, FontWeight.ExtraBold))
val Body = FontFamily(Font(R.font.be_vietnam_regular, FontWeight.Normal), Font(R.font.be_vietnam_medium, FontWeight.Medium), Font(R.font.be_vietnam_semibold, FontWeight.SemiBold))

private fun d(size: Int, line: Int, w: FontWeight = FontWeight.Bold) = TextStyle(fontFamily = Display, fontWeight = w, fontSize = size.sp, lineHeight = line.sp)
private fun b(size: Int, line: Int, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = Body, fontWeight = w, fontSize = size.sp, lineHeight = line.sp)
val Type = Typography(
    displaySmall = d(32, 38, FontWeight.ExtraBold), headlineMedium = d(26, 33), titleLarge = d(20, 27), titleMedium = d(17, 24),
    bodyLarge = b(16, 24), bodyMedium = b(15, 22), bodySmall = b(13, 18), labelLarge = b(16, 22, FontWeight.SemiBold), labelMedium = b(14, 20, FontWeight.SemiBold), labelSmall = b(12, 16, FontWeight.Medium),
)

@Composable
fun AcademyTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val h = if (dark) Dark else Light
    val scheme = if (dark) darkColorScheme(primary = h.accent, onPrimary = h.onAccent, secondary = h.accent, background = h.bg, onBackground = h.ink, surface = h.card, onSurface = h.ink, onSurfaceVariant = h.muted, outline = h.shade, error = h.err, secondaryContainer = h.sunk, surfaceContainerHighest = h.sunk)
    else lightColorScheme(primary = h.accent, onPrimary = h.onAccent, secondary = h.accent, background = h.bg, onBackground = h.ink, surface = h.card, onSurface = h.ink, onSurfaceVariant = h.muted, outline = h.shade, error = h.err, secondaryContainer = h.sunk, surfaceContainerHighest = h.sunk)
    CompositionLocalProvider(LocalHue provides h) { MaterialTheme(colorScheme = scheme, typography = Type, content = content) }
}
