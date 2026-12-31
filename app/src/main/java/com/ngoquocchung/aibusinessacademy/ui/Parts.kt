package com.ngoquocchung.aibusinessacademy.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.ngoquocchung.aibusinessacademy.core.PromptEngine

val type: Typography @Composable get() = MaterialTheme.typography
val R12 = RoundedCornerShape(12.dp)
val R14 = RoundedCornerShape(14.dp)

@Composable
fun T(text: String, modifier: Modifier = Modifier, style: TextStyle = type.bodyMedium, color: Color = hue.ink) = Text(text, modifier, color = color, style = style)

@Composable
fun H1(text: String, modifier: Modifier = Modifier, color: Color = hue.ink) = T(text, modifier.semantics { heading() }, type.headlineMedium, color)

@Composable
fun H2(text: String, modifier: Modifier = Modifier) = T(text, modifier.semantics { heading() }, type.titleLarge)

@Composable
fun Main(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = enabled, shape = R12, colors = ButtonDefaults.buttonColors(containerColor = Pink, contentColor = Color.White)) { Text(text, textAlign = TextAlign.Center, style = type.labelLarge) }

@Composable
fun Second(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    OutlinedButton(onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), shape = R12, border = BorderStroke(2.dp, hue.accent), colors = ButtonDefaults.outlinedButtonColors(containerColor = hue.card, contentColor = hue.accent)) { Text(text, style = type.labelLarge) }

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    TextButton(onClick, modifier.heightIn(min = 48.dp)) { Text(text, color = hue.muted, style = type.labelMedium) }

@Composable
fun IconBtn(name: String, label: String, tint: Color = hue.ink, filled: Boolean = false, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(R12).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Ico(name, tint, filled = filled) }

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = hue.card, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(R14).background(color).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)

@Composable
fun Bar(part: Float, modifier: Modifier = Modifier, track: Color = hue.sunk, fill: Color = hue.accent) =
    Box(modifier.fillMaxWidth().height(8.dp).clip(R12).background(track)) { Box(Modifier.fillMaxWidth(part.coerceIn(0f, 1f)).height(8.dp).clip(R12).background(fill)) }

@Composable
fun Hero(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().background(hue.hero).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)

@Composable
fun Foot(content: @Composable ColumnScope.() -> Unit) = Column {
    Box(Modifier.fillMaxWidth().height(1.dp).background(hue.line))
    Column(Modifier.fillMaxWidth().background(hue.card).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, content)
}

@Composable
fun TopLine(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    IconBtn("back", "Quay lại", onClick = onBack); T(title, style = type.titleLarge)
}

@Composable
fun Banner(title: String, body: String, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(R14).background(Mango).clickable(role = Role.Button, onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) { T(title, style = type.titleMedium, color = Night); T(body, color = Night) }
    Ico("next", Night)
}

@Composable
fun Line(title: String, value: String = "", icon: String = "next", onClick: () -> Unit) = Column(Modifier.clickable(role = Role.Button, onClick = onClick)) {
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        T(title, Modifier.weight(1f)); if (value.isNotEmpty()) T(value, Modifier.padding(end = 6.dp), type.bodySmall, hue.muted); Ico(icon, hue.ink, box = 20.dp)
    }
    Rule()
}

@Composable
fun Rule() = Box(Modifier.fillMaxWidth().height(1.dp).background(hue.line))

@Composable
fun Check(on: Boolean, text: String, side: String = "", onChange: (Boolean) -> Unit) = Column(Modifier.toggleable(on, role = Role.Checkbox, onValueChange = onChange)) {
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        val box = RoundedCornerShape(7.dp)
        Box(Modifier.size(26.dp).clip(box).background(if (on) Leaf else Color.Transparent).border(2.dp, hue.accent, box), contentAlignment = Alignment.Center) { if (on) Ico("tick", Color.White, box = 16.dp) }
        T(text, Modifier.weight(1f)); if (side.isNotEmpty()) T(side, style = type.labelSmall, color = hue.muted)
    }
    Rule()
}

@Composable
fun Chips(items: List<String>, picked: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) = Row(modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
    items.forEachIndexed { i, s ->
        val on = i == picked; val shape = RoundedCornerShape(50)
        Box(Modifier.heightIn(min = 46.dp).clip(shape).background(if (on) Leaf else hue.card).border(1.dp, if (on) Leaf else hue.shade, shape).selectable(on, role = Role.Tab) { onPick(i) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            T(s, style = type.labelMedium, color = if (on) Color.White else hue.ink)
        }
    }
}

@Composable
fun Pick(text: String, on: Boolean, modifier: Modifier = Modifier, tone: Color = hue.accent, back: Color = hue.card, onClick: () -> Unit) = Box(
    modifier.fillMaxWidth().heightIn(min = 62.dp).clip(R12).background(back).border(2.dp, if (on) tone else hue.line, R12).selectable(on, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.CenterStart,
) { T(text, style = type.bodyLarge) }

@Composable
fun Field(label: String, value: String, hint: String, modifier: Modifier = Modifier, lines: Int = 1, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, placeholder = { Text(hint, color = hue.muted) }, singleLine = lines == 1, minLines = lines, shape = R12)

/** Tờ phiếu prompt: phần tô vàng là thông tin của người dùng. */
@Composable
fun PromptPaper(pieces: List<PromptEngine.Piece>) {
    val h = hue
    val text = buildAnnotatedString {
        pieces.forEach { p -> if (p.filled) withStyle(SpanStyle(background = h.mark, fontWeight = FontWeight.SemiBold)) { append(p.text) } else append(p.text) }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(h.card)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(Mango))
        Text(text, Modifier.padding(16.dp), color = h.ink, style = type.bodyMedium.copy(lineHeight = type.bodyLarge.lineHeight))
    }
}

@Composable
fun Gap(w: Int) = Spacer(Modifier.width(w.dp))

data class Tool(val id: String, val name: String, val cost: String, val url: String)
val tools = listOf(
    Tool("chatgpt", "ChatGPT", "Có gói miễn phí, tạo ảnh có giới hạn lượt", "https://chatgpt.com/"),
    Tool("claude", "Claude", "Có gói miễn phí, giới hạn lượt dùng", "https://claude.ai/new"),
    Tool("gemini", "Gemini", "Có gói miễn phí, giới hạn lượt dùng", "https://gemini.google.com/app"),
    Tool("canva", "Canva", "Có gói miễn phí, một số mẫu cần trả phí", "https://www.canva.com/"),
    Tool("capcut", "CapCut", "Có bản miễn phí, một số hiệu ứng cần trả phí", "https://www.capcut.com/"),
)
fun toolOf(id: String) = tools.firstOrNull { it.id == id } ?: tools.first()

fun Context.openUrl(url: String) {
    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (e: ActivityNotFoundException) { Toast.makeText(this, "Máy chưa có trình duyệt để mở trang này", Toast.LENGTH_LONG).show() }
}
fun Context.copy(text: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("prompt", text))
    // Android 13 trở lên tự báo đã sao chép.
    if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(this, "Đã sao chép", Toast.LENGTH_SHORT).show()
}
