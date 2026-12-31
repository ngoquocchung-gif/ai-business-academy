package com.ngoquocchung.aibusinessacademy.ui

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
import com.ngoquocchung.aibusinessacademy.R

/** Bảng màu dãy phố: xanh lá đậm, hồng thanh long, vàng xoài. */
@Immutable
data class Hue(
    val bg: Color, val card: Color, val ink: Color, val muted: Color, val line: Color, val hero: Color, val accent: Color,
    val link: Color, val sunk: Color, val good: Color, val bad: Color, val tip: Color, val mark: Color, val shade: Color, val dark: Boolean,
)
val Pink = Color(0xFFC8175D)
val Mango = Color(0xFFFFC42E)
val Blush = Color(0xFFFFD9E6)
val Night = Color(0xFF10261F)
val Leaf = Color(0xFF0D4A3A)
val Mint = Color(0xFFBFE0D2)
val OnHero = Color(0xFFCFE3DA)

private val Light = Hue(
    Color(0xFFF1F5F3), Color.White, Night, Color(0xFF51665E), Color(0xFFD5DFDA), Leaf, Leaf, Pink, Color(0xFFDCE6E1),
    Color(0xFFDDF1E7), Color(0xFFFFE8F0), Color(0xFFFFF0C7), Color(0xFFFFE49B), Color(0xFFC3D1CA), false,
)
private val Dark = Hue(
    Color(0xFF0B1D17), Color(0xFF17322A), Color(0xFFEDF5F1), Color(0xFFA9C0B6), Color(0xFF2B4A3F), Color(0xFF123A2F), Color(0xFF7FD0B3),
    Color(0xFFFF8DB6), Color(0xFF20392F), Color(0xFF1C4A39), Color(0xFF4C2233), Color(0xFF453A17), Color(0xFF6B5510), Color(0xFF3D5C50), true,
)
val LocalHue = staticCompositionLocalOf { Light }
val hue: Hue @Composable get() = LocalHue.current

val Display = FontFamily(Font(R.font.bricolage_bold, FontWeight.Bold), Font(R.font.bricolage_extrabold, FontWeight.ExtraBold))
val Body = FontFamily(Font(R.font.be_vietnam_regular, FontWeight.Normal), Font(R.font.be_vietnam_medium, FontWeight.Medium), Font(R.font.be_vietnam_semibold, FontWeight.SemiBold))

private fun d(size: Int, line: Int, w: FontWeight = FontWeight.Bold) = TextStyle(fontFamily = Display, fontWeight = w, fontSize = size.sp, lineHeight = line.sp)
private fun b(size: Int, line: Int, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = Body, fontWeight = w, fontSize = size.sp, lineHeight = line.sp)
val Type = Typography(
    displaySmall = d(32, 37, FontWeight.ExtraBold), headlineMedium = d(27, 33), titleLarge = d(20, 26), titleMedium = d(18, 24),
    bodyLarge = b(16, 24), bodyMedium = b(15, 22), bodySmall = b(13, 18), labelLarge = b(16, 22, FontWeight.SemiBold), labelMedium = b(14, 20, FontWeight.SemiBold), labelSmall = b(12, 16, FontWeight.Medium),
)

@Composable
fun AcademyTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    val h = if (dark) Dark else Light
    val scheme = if (dark) darkColorScheme(primary = Pink, onPrimary = Color.White, secondary = h.accent, background = h.bg, onBackground = h.ink, surface = h.card, onSurface = h.ink, onSurfaceVariant = h.muted, outline = h.muted, secondaryContainer = h.sunk, surfaceContainerHighest = h.sunk)
    else lightColorScheme(primary = Pink, onPrimary = Color.White, secondary = h.accent, background = h.bg, onBackground = h.ink, surface = h.card, onSurface = h.ink, onSurfaceVariant = h.muted, outline = h.muted, secondaryContainer = h.sunk, surfaceContainerHighest = h.sunk)
    CompositionLocalProvider(LocalHue provides h) { MaterialTheme(colorScheme = scheme, typography = Type, content = content) }
}
