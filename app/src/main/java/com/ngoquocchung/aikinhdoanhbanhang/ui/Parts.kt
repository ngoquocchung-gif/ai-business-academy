package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptEngine

val type: Typography @Composable get() = MaterialTheme.typography
val R12 = RoundedCornerShape(12.dp)
val R14 = RoundedCornerShape(14.dp)
val R20 = RoundedCornerShape(20.dp)
val Pill = RoundedCornerShape(50)

@Composable
fun T(text: String, modifier: Modifier = Modifier, style: TextStyle = type.bodyMedium, color: Color = hue.ink) = Text(text, modifier, color = color, style = style)

@Composable
fun H1(text: String, modifier: Modifier = Modifier, color: Color = hue.ink) = T(text, modifier.semantics { heading() }, type.headlineMedium, color)

@Composable
fun H2(text: String, modifier: Modifier = Modifier) = T(text, modifier.semantics { heading() }, type.titleLarge)

@Composable
fun Main(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, gold: Boolean = false, onClick: () -> Unit) =
    Button(
        onClick, modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = enabled, shape = R14, contentPadding = PaddingValues(12.dp, 8.dp),
        colors = ButtonDefaults.buttonColors(if (gold) Mango else hue.accent, if (gold) Night else hue.onAccent, hue.sunk, hue.muted),
    ) { Text(text, textAlign = TextAlign.Center, style = type.labelLarge) }

@Composable
fun Second(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    OutlinedButton(
        onClick, modifier.fillMaxWidth().heightIn(min = 54.dp), shape = R14, border = BorderStroke(1.5.dp, hue.shade), contentPadding = PaddingValues(12.dp, 8.dp),
        colors = ButtonDefaults.outlinedButtonColors(hue.card, hue.accent),
    ) { Text(text, textAlign = TextAlign.Center, style = type.labelLarge) }

@Composable
fun Quiet(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    TextButton(onClick, modifier.heightIn(min = 48.dp)) { Text(text, color = hue.muted, style = type.labelMedium) }

@Composable
fun IconBtn(name: String, label: String, tint: Color = hue.ink, filled: Boolean = false, onClick: () -> Unit) =
    Box(Modifier.size(48.dp).clip(R12).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Ico(name, tint, filled = filled) }

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = hue.card, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(R20).background(color).border(1.dp, if (color == hue.card) hue.line else Color.Transparent, R20).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)

/** Khung chứa các dòng liền nhau. */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(R20).background(hue.card).border(1.dp, hue.line, R20), content = content)

@Composable
fun Tile(icon: String, tone: Pair<Color, Color> = hue.tones[0], size: Dp = 44.dp) =
    Box(Modifier.size(size).clip(R12).background(tone.first), contentAlignment = Alignment.Center) { Ico(icon, tone.second, box = size / 2) }

@Composable
fun Tag(text: String, back: Color = hue.tip, ink: Color = hue.ink) = T(text, Modifier.clip(Pill).background(back).padding(horizontal = 10.dp, vertical = 3.dp), type.labelSmall, ink)

@Composable
fun Bar(part: Float, modifier: Modifier = Modifier, track: Color = hue.sunk, fill: Color = hue.accent) {
    val now by animateFloatAsState(part.coerceIn(0f, 1f), tween(350), label = "tien do")
    Box(modifier.fillMaxWidth().height(6.dp).clip(Pill).background(track)) { Box(Modifier.fillMaxWidth(now).height(6.dp).clip(Pill).background(fill)) }
}

/** Mỗi bước của bài là một đoạn. */
@Composable
fun Steps(now: Int, all: Int, modifier: Modifier = Modifier) = Row(modifier.semantics { contentDescription = "Bước ${now + 1} trên $all" }, Arrangement.spacedBy(4.dp)) {
    repeat(all) { Box(Modifier.weight(1f).height(6.dp).clip(Pill).background(if (it <= now) Mango else HeroLine)) }
}

/** Bốn việc chính, mỗi việc một màu đi theo người dùng từ màn hình đầu tới lúc ra kết quả. */
enum class Job(val label: String, val sub: String, val back: Color, val ink: Color, val scene: String, val route: String) {
    IMAGE("Làm ảnh", "Ảnh đẹp để đăng bán", Mango, Night, "anh_dao_pho", "make/IMAGE"),
    VIDEO("Làm video", "Video từ ảnh món hàng", Pink, Color.White, "video_xoay", "make/VIDEO"),
    TEXT("Viết bài", "Bài đăng, tin nhắn", Color(0xFF2560A8), Color.White, "bai_facebook", "make/TEXT"),
    LIVE("Quay và live", "Lời nói sẵn để quay", Color(0xFF5A3E9B), Color.White, "bai_livestream", "live"),
}

/** Đầu trang của bốn mục chính: mái hiên cửa hàng chạy hết bề ngang. */
@Composable
fun Head(title: String, sub: String = "", back: (() -> Unit)? = null, side: @Composable () -> Unit = {}) = Column {
    Column(Modifier.fillMaxWidth().clip(HeadShape).background(hue.hero).statusBarsPadding()) {
        Awning(height = 20.dp)
        Row(Modifier.fillMaxWidth().padding(if (back == null) 20.dp else 8.dp, 14.dp, 20.dp, 20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (back != null) IconBtn("back", "Về các nhóm việc", Color.White, onClick = back)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { T(title, Modifier.semantics { heading() }, type.headlineMedium, Color.White); if (sub.isNotEmpty()) T(sub, color = OnHero) }
            side()
        }
    }
    Box(Modifier.height(16.dp))
}
val HeadShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/** Đầu trang mang màu của việc đang làm. */
@Composable
fun ColorHead(title: String, sub: String, job: Job, back: () -> Unit, below: @Composable () -> Unit = {}) = Column(Modifier.fillMaxWidth().clip(HeadShape).background(job.back).statusBarsPadding().padding(bottom = 18.dp)) {
    Row(Modifier.fillMaxWidth().padding(8.dp, 6.dp, 20.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBtn("back", "Quay lại", job.ink, onClick = back); T(title, Modifier.semantics { heading() }, type.headlineMedium, job.ink)
    }
    Column(Modifier.padding(horizontal = 20.dp)) { if (sub.isNotEmpty()) T(sub, color = job.ink); below() }
}

/** Các bước phải làm theo thứ tự. */
@Composable
fun Todo(steps: List<String>) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    steps.forEachIndexed { i, s -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(28.dp).clip(Pill).background(Mango), contentAlignment = Alignment.Center) { T("${i + 1}", style = type.labelMedium, color = Night) }
        T(s, Modifier.weight(1f).padding(top = 3.dp))
    } }
}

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
fun Banner(title: String, body: String, icon: String, light: Boolean = false, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(R20).background(if (light) hue.mark else hue.hero).clickable(role = Role.Button, onClick = onClick).padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Tile(icon, Mango to Night)
    Column(Modifier.weight(1f)) { T(title, style = type.titleMedium, color = if (light) hue.ink else Color.White); T(body, style = type.bodySmall, color = if (light) hue.ink else OnHero) }
    Ico("next", if (light) hue.ink else Color.White, box = 20.dp)
}

@Composable
fun Line(title: String, value: String = "", icon: String = "next", lead: String = "", last: Boolean = false, onClick: () -> Unit) = Column(Modifier.clickable(role = Role.Button, onClick = onClick)) {
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 18.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (lead.isNotEmpty()) Ico(lead, hue.muted, box = 22.dp)
        T(title, Modifier.weight(1f)); if (value.isNotEmpty()) T(value, style = type.bodySmall, color = hue.muted); Ico(icon, hue.muted, box = 18.dp)
    }
    if (!last) Rule(Modifier.padding(start = if (lead.isEmpty()) 18.dp else 54.dp))
}

@Composable
fun Rule(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(1.dp).background(hue.line))

@Composable
fun Check(on: Boolean, text: String, side: String = "", last: Boolean = false, onChange: (Boolean) -> Unit) = Column(Modifier.toggleable(on, role = Role.Checkbox, onValueChange = onChange)) {
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        val box = RoundedCornerShape(8.dp)
        Box(Modifier.size(24.dp).clip(box).background(if (on) hue.accent else Color.Transparent).border(1.5.dp, if (on) hue.accent else hue.muted, box), contentAlignment = Alignment.Center) { if (on) Ico("tick", hue.onAccent, box = 14.dp) }
        T(text, Modifier.weight(1f)); if (side.isNotEmpty()) T(side, style = type.labelSmall, color = hue.muted)
    }
    if (!last) Rule(Modifier.padding(start = 56.dp))
}

@Composable
fun Chips(items: List<String>, picked: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) = Row(modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
    items.forEachIndexed { i, s ->
        val on = i == picked; val shape = Pill
        Box(Modifier.heightIn(min = 48.dp).clip(shape).background(if (on) hue.accent else hue.card).border(1.dp, if (on) hue.accent else hue.line, shape).selectable(on, role = Role.Tab) { onPick(i) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            T(s, style = type.labelMedium, color = if (on) hue.onAccent else hue.ink)
        }
    }
}

/** Vài lựa chọn ngắn nằm vừa một hàng, không phải kéo ngang. */
@Composable
fun Even(items: List<String>, picked: Int, onPick: (Int) -> Unit) = Row(Modifier.fillMaxWidth().clip(R14).background(hue.sunk).padding(4.dp), Arrangement.spacedBy(4.dp)) {
    items.forEachIndexed { i, s ->
        val on = i == picked
        Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(R12).background(if (on) hue.accent else Color.Transparent).selectable(on, role = Role.Tab) { onPick(i) }.padding(horizontal = 4.dp, vertical = 6.dp), contentAlignment = Alignment.Center) { Text(s, color = if (on) hue.onAccent else hue.ink, style = type.labelMedium, textAlign = TextAlign.Center) }
    }
}

@Composable
fun Pick(text: String, on: Boolean, modifier: Modifier = Modifier, tone: Color = hue.accent, back: Color = hue.card, sign: String = "", onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 62.dp).clip(R14).background(back).border(if (on) 2.dp else 1.dp, if (on) tone else hue.line, R14).selectable(on, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) { T(text, Modifier.weight(1f), type.bodyLarge); if (on && sign.isNotEmpty()) Ico(sign, tone, box = 20.dp) }

@Composable
fun Field(label: String, value: String, hint: String, modifier: Modifier = Modifier, lines: Int = 1, icon: String = "", onChange: (String) -> Unit) = OutlinedTextField(
    value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, placeholder = { Text(hint, color = hue.muted) }, singleLine = lines == 1, minLines = lines, shape = R14,
    leadingIcon = if (icon.isEmpty()) null else ({ Ico(icon, hue.muted, box = 20.dp) }),
    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = hue.card, unfocusedContainerColor = hue.card),
)

@Composable
fun Gap(w: Int) = Spacer(Modifier.width(w.dp))

data class Tool(val id: String, val name: String, val use: String, val cost: String, val url: String)
val tools = listOf(
    Tool("chatgpt", "ChatGPT", "Viết bài và tạo ảnh", "Có gói miễn phí, tạo ảnh có giới hạn lượt", "https://chatgpt.com/"),
    Tool("claude", "Claude", "Viết bài, kịch bản, lên kế hoạch", "Có gói miễn phí, giới hạn lượt dùng", "https://claude.ai/new"),
    Tool("gemini", "Gemini", "Viết bài và tạo ảnh", "Có gói miễn phí, giới hạn lượt dùng", "https://gemini.google.com/app"),
    Tool("flow", "Google Flow", "Tạo video từ ảnh", "Có tín dụng miễn phí mỗi ngày, hết thì chờ hoặc trả phí", "https://flow.google.com/"),
    Tool("canva", "Canva", "Ghép ảnh, thêm chữ, làm bảng giá", "Có gói miễn phí, một số mẫu cần trả phí", "https://www.canva.com/"),
    Tool("capcut", "CapCut", "Cắt ghép video, thêm phụ đề", "Có bản miễn phí, một số hiệu ứng cần trả phí", "https://www.capcut.com/"),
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
