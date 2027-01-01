package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.AiTools
import com.ngoquocchung.aikinhdoanhbanhang.core.Lesson
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptEngine
import com.ngoquocchung.aikinhdoanhbanhang.core.Step
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import kotlinx.coroutines.delay

@Composable
fun LessonScreen(u: Ui, vm: MainViewModel, id: String, load: LessonLoad, go: Go, close: () -> Unit, onDone: (Lesson) -> Unit) {
    // Bước đang xem, nhớ riêng cho lần mở bài này. Xoay máy hay app bị tắt nền thì quay lại đúng bước, kể cả khi ôn bài đã xong.
    var opened by rememberSaveable(id) { mutableStateOf(false) }
    var at by rememberSaveable(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, u.grant != null) { vm.openLesson(id, if (opened) at else -1); opened = true }
    val owner = LocalLifecycleOwner.current
    // Chỉ tính giờ khi bài đã mở. Rời app ở bước prompt để làm với AI cũng là học, tính tối đa 5 phút mỗi lần.
    val lesson = (load as? LessonLoad.Ready)?.takeIf { it.lesson.id == id }
    LaunchedEffect(opened, lesson?.step) { if (opened && lesson != null) at = lesson.step }
    val atPrompt by rememberUpdatedState(lesson?.let { it.lesson.steps[it.step].type == "prompt" } == true)
    val left = remember(id) { longArrayOf(0L) }
    if (lesson != null) LaunchedEffect(owner, id) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var at = SystemClock.elapsedRealtime()
            if (left[0] > 0) vm.study(minOf(at - left[0], 5 * 60_000L))
            left[0] = 0
            try { while (true) { delay(10_000); val now = SystemClock.elapsedRealtime(); vm.study(now - at); at = now } }
            finally { val now = SystemClock.elapsedRealtime(); vm.study(now - at); if (atPrompt) left[0] = now }
        }
    }
    when (load) {
        LessonLoad.Loading -> Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        LessonLoad.Locked -> LockedScreen(u, id, go, close)
        LessonLoad.Failed -> Notice("wifi", "Chưa mở được bài này", "Bấm mở lại. Nếu vẫn vậy, hãy cập nhật app trong Google Play.", "Tiến độ và nhật ký của bạn vẫn còn nguyên.", "Mở lại bài", { vm.openLesson(id) }, "Về trang trước", close)
        is LessonLoad.Ready -> if (load.lesson.id == id) Running(u, vm, load.lesson, load.step, close, onDone)
    }
}

@Composable
private fun Running(u: Ui, vm: MainViewModel, l: Lesson, n: Int, close: () -> Unit, onDone: (Lesson) -> Unit) {
    val s = l.steps[n]
    val last = n == l.steps.lastIndex
    val next = { vm.goStep(n + 1) }
    BackHandler(n > 0) { vm.goStep(n - 1) }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp, 8.dp, 20.dp, 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            IconBtn("close", "Thoát bài, tiến độ được lưu", onClick = close); Steps(n, l.steps.size, Modifier.weight(1f)); T("Bài ${l.order}", style = type.labelMedium, color = hue.muted)
        }
        // key theo bước để cuộn lên đầu và làm mới lựa chọn khi sang bước khác
        androidx.compose.runtime.key(l.id, n) {
            var picked by rememberSaveable { mutableIntStateOf(-1) }
            var text by rememberSaveable { mutableStateOf("") }
            var ticks by rememberSaveable { mutableStateOf("") }
            var minutes by rememberSaveable { mutableIntStateOf(30) }
            var saved by rememberSaveable { mutableStateOf(false) }
            val vars = u.vars + mapOf("so_phut" to "$minutes") + chatVar(l, s, maxOf(picked, 0), u)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp, 12.dp, 20.dp, 24.dp), Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { H1(u.demo(s.title)); if (s.body.isNotEmpty()) T(u.demo(s.body), style = type.bodyLarge, color = hue.muted) }
                when (s.type) {
                    "intro" -> Intro(u, l, s)
                    "guide" -> Column { s.bullets.forEachIndexed { i, b ->
                        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(34.dp).clip(Pill).background(hue.good), contentAlignment = Alignment.Center) { T("${i + 1}", style = type.labelMedium, color = hue.accent) }
                                if (i < s.bullets.lastIndex) Box(Modifier.width(2.dp).weight(1f).background(hue.line))
                            }
                            T(u.demo(b), Modifier.weight(1f).padding(top = 5.dp, bottom = 22.dp), type.bodyLarge)
                        }
                    } }
                    "sample" -> {
                        Group {
                            Row(Modifier.fillMaxWidth().background(hue.good).padding(18.dp, 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico("spark", hue.accent, box = 18.dp); T("AI trả lời, ví dụ", style = type.labelSmall) }
                            T(u.demo(s.example), Modifier.padding(18.dp), type.bodyLarge)
                        }
                        if (s.bullets.isNotEmpty()) Card(color = hue.tip) {
                            T(s.tip, style = type.titleMedium)
                            s.bullets.forEachIndexed { i, b -> if (i > 0) Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(hue.ink.copy(alpha = .12f))); T(u.demo(b)) }
                        }
                    }
                    "form" -> { ProductFields(u, vm); if (s.tip.isNotEmpty()) Card(color = hue.tip) { T("Mẹo: " + u.demo(s.tip)) } }
                    "prompt" -> {
                        if (s.bullets.isNotEmpty()) Chips(s.bullets, maxOf(picked, 0)) { picked = it }
                        if ("{so_phut}" in s.template) { T("Mỗi ngày bạn có $minutes phút", style = type.labelMedium); Slider(minutes.toFloat(), { minutes = it.toInt() / 15 * 15 }, valueRange = 15f..90f, steps = 4) }
                        PromptPaper(PromptEngine.pieces(s.template, vars))
                    }
                    "choice" -> Choice(u, s, picked) { picked = it }
                    "compare" -> Compare(u)
                    "timeline" -> Timeline(u, s, maxOf(picked, 0)) { picked = it }
                    "chat" -> ChatStep(u, s)
                    "plan" -> Plan(u, s, maxOf(picked, 0)) { picked = it }
                    "result" -> { Field("Kết quả của bạn", text, "Dán hoặc gõ vào đây", lines = 7) { text = it; saved = false }; T("Chỉ lưu trên máy này.", style = type.bodySmall, color = hue.muted) }
                    "checklist" -> {
                        val on = ticks.split(",").filter { it.isNotEmpty() }.toSet()
                        Group { s.bullets.forEachIndexed { i, b -> Check("$i" in on, u.demo(b), last = i == s.bullets.lastIndex) { ticks = (if (it) on + "$i" else on - "$i").joinToString(",") } } }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) { T("${on.size}/${s.bullets.size} điểm", style = type.titleLarge); Bar(on.size / s.bullets.size.toFloat(), Modifier.weight(1f)) }
                    }
                }
            }
            Foot {
                when {
                    s.type == "prompt" -> PromptButtons(PromptEngine.fill(s.template, vars), AiTools.suggest(s.template, s.tool))
                    s.type == "result" -> Main("Lưu và tiếp tục", enabled = text.isNotBlank()) { if (!saved) vm.saveJournal(JournalRow(lessonId = l.id, title = u.fill(s.saveTitle), content = text.trim(), createdAt = System.currentTimeMillis())); saved = true; next() }
                    s.type == "plan" -> { Main(if (saved) "Đã đưa vào Lịch đăng" else "Đưa cả tuần vào Lịch đăng", enabled = !saved) { vm.planWeek(s.days); saved = true }; Second("Tiếp tục", onClick = next) }
                    last -> Main("Hoàn thành bài ${l.order}") { onDone(l) }
                    s.type == "choice" -> Main("Tiếp tục", enabled = picked >= 0, onClick = next)
                    else -> Main(if (n == 0) "Bắt đầu" else "Tiếp tục", onClick = next)
                }
                Row {
                    if (n > 0) Quiet("Quay lại") { vm.goStep(n - 1) }
                    if (s.type == "prompt") Quiet("Tôi đã có kết quả", onClick = next)
                    if (s.type == "result") Quiet("Để sau", onClick = next)
                }
            }
        }
    }
}

private fun chatVar(l: Lesson, s: Step, i: Int, u: Ui): Map<String, String> {
    if (s.type != "prompt" || s.bullets.isEmpty()) return emptyMap()
    val chat = l.steps.firstOrNull { it.type == "chat" }?.chats?.getOrNull(i) ?: return emptyMap()
    return mapOf("tinh_huong" to u.fill(chat.message))
}

@Composable
private fun Intro(u: Ui, l: Lesson, s: Step) {
    ProductArt(u.industry.id, u.demo("{san_pham}"), Modifier.fillMaxWidth().height(150.dp).clip(R20))
    if (s.example.isNotEmpty()) Group {
        Row(Modifier.fillMaxWidth().background(hue.good).padding(18.dp, 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico("spark", hue.accent, box = 18.dp); T("Kết quả mẫu", style = type.labelSmall) }
        T(u.demo(s.example), Modifier.padding(18.dp), type.bodyLarge)
    }
    Group {
        Fact("star", "Mục tiêu", l.goal); Fact("doc", "Bạn nhận được", l.outcome); Fact("calendar", "Thời gian và công cụ", "Khoảng ${l.minutes} phút, dùng ${toolNames(l)}", true)
    }
}

private fun toolNames(l: Lesson): String {
    val names = AiTools.suggest(l.steps.firstOrNull { it.type == "prompt" }?.template.orEmpty(), l.tool).map { toolOf(it).name }
    return names.dropLast(1).joinToString(", ") + (if (l.tool == "canva" || l.tool == "capcut") " và " else " hoặc ") + names.last()
}

@Composable
private fun Fact(icon: String, name: String, text: String, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(18.dp, 14.dp), Arrangement.spacedBy(14.dp)) { Ico(icon, hue.accent, Modifier.padding(top = 2.dp), 20.dp); Column(Modifier.weight(1f)) { T(name, style = type.bodySmall, color = hue.muted); T(text) } }
    if (!last) Rule(Modifier.padding(start = 52.dp))
}

@Composable
private fun Choice(u: Ui, s: Step, picked: Int, pick: (Int) -> Unit) {
    s.options.forEachIndexed { i, o -> val on = i == picked; Pick(u.demo(o.text), on, tone = if (o.ok) hue.accent else hue.err, sign = if (o.ok) "tick" else "close", back = if (!on) hue.card else if (o.ok) hue.good else hue.bad) { pick(i) } }
    s.options.getOrNull(picked)?.let { Card(color = if (it.ok) hue.good else hue.bad) { T(if (it.ok) "Nên chọn" else "Chưa ổn", style = type.titleMedium); T(u.demo(it.why)) } }
}

@Composable
private fun Compare(u: Ui) {
    var x by rememberSaveable { mutableFloatStateOf(.5f) }
    val id = u.industry.id
    Box(Modifier.fillMaxWidth().height(310.dp).clip(R20)) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Bên trái là ảnh gốc nền tối lộn xộn, bên phải là cùng sản phẩm trên nền sáng sạch" }) {
            beforeScene(id); clipRect(left = size.width * x) { afterScene(id) }
            drawRect(Color.White, androidx.compose.ui.geometry.Offset(size.width * x - 2f, 0f), androidx.compose.ui.geometry.Size(4f, size.height))
        }
        Row(Modifier.fillMaxWidth().padding(10.dp), Arrangement.SpaceBetween) {
            T("Ảnh gốc", Modifier.clip(RoundedCornerShape(6.dp)).background(Night).padding(10.dp, 4.dp), type.labelSmall, Color.White)
            T("Sau khi dùng AI", Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White).padding(10.dp, 4.dp), type.labelSmall, Night)
        }
    }
    Slider(x, { x = it }, Modifier.semantics { contentDescription = "Kéo để so sánh trước và sau" })
    T("Hình vẽ minh họa. Kết quả thật tùy ảnh gốc của bạn. Phải giống hệt: ${u.demo("{giu_nguyen}")}.", style = type.bodySmall, color = hue.muted)
}

@Composable
private fun Timeline(u: Ui, s: Step, at: Int, pick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        s.scenes.forEachIndexed { i, c -> val on = i == at
            Box(Modifier.weight(maxOf(5, c.end - c.start).toFloat()).height(56.dp).clip(RoundedCornerShape(8.dp)).background(if (on) hue.accent else hue.card).clickable(role = Role.Button) { pick(i) }.semantics { contentDescription = "Giây ${c.start} đến ${c.end}: ${c.name}" }, contentAlignment = Alignment.Center) { T("${c.start}-${c.end}", style = type.labelSmall, color = if (on) hue.onAccent else hue.ink) }
        }
    }
    val c = s.scenes[at.coerceIn(s.scenes.indices)]
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val tones = listOf(Mango to Blush, Mint to Mango, Blush to Mint, Mint to Blush, Mango to Mint); val (b, d) = tones[at % tones.size]
        Column(Modifier.width(132.dp).clip(R14)) { ProductArt(u.industry.id, "Khung hình cảnh ${at + 1}", Modifier.fillMaxWidth().height(200.dp), b, d, listOf(.8f, .6f, 1.25f, .7f, .55f)[at % 5]); Box(Modifier.fillMaxWidth().height(26.dp).background(Leaf).padding(10.dp)) { Bar(c.end / 30f, track = HeroLine, fill = Mango) } }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            T(c.name, style = type.titleLarge); T("Quay", style = type.bodySmall, color = hue.muted); T(u.demo(c.shoot)); T("Nói", style = type.bodySmall, color = hue.muted); T("“${u.demo(c.say)}”", style = type.labelLarge)
        }
    }
}

@Composable
private fun ChatStep(u: Ui, s: Step) {
    var i by rememberSaveable { mutableIntStateOf(0) }
    var log by rememberSaveable { mutableStateOf("-----") }
    val c = s.chats[i]; val now = log[i]
    Chips(s.chats.map { it.name }, i) { i = it }
    T(u.demo(c.message), Modifier.padding(end = 60.dp).clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)).background(hue.card).padding(16.dp, 12.dp), type.bodyLarge)
    T("Chọn câu bạn sẽ gửi", style = type.bodySmall, color = hue.muted)
    // Đổi thứ tự theo tình huống để đáp án tốt không luôn nằm trên.
    (if (i % 2 == 0) listOf('g', 'b') else listOf('b', 'g')).forEach { k ->
        val on = now == k; val shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
        Box(Modifier.padding(start = 40.dp).fillMaxWidth().clip(shape).background(if (!on) hue.card else if (k == 'g') hue.good else hue.bad).border(2.dp, if (!on) hue.shade else if (k == 'g') hue.accent else hue.err, shape).clickable(role = Role.Button) { log = log.replaceRange(i, i + 1, "$k") }.padding(16.dp, 12.dp)) { T(u.demo(if (k == 'g') c.good else c.bad)) }
    }
    if (now != '-') Card(color = if (now == 'g') hue.good else hue.bad) { T(if (now == 'g') "Khách muốn nói tiếp" else "Khách dễ bỏ đi", style = type.titleMedium); T(u.demo(if (now == 'g') c.whyGood else c.whyBad)) }
    T("Đã thử ${log.count { it != '-' }}/${s.chats.size} tình huống", style = type.bodySmall, color = hue.muted)
}

@Composable
private fun Plan(u: Ui, s: Step, at: Int, pick: (Int) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    s.days.forEachIndexed { i, d ->
        val on = i == at
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(R14).background(if (on) hue.hero else hue.card).border(1.dp, if (on) hue.hero else hue.line, R14).clickable(role = Role.Button) { pick(i) }.padding(16.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
            T("Ngày ${i + 1}", Modifier.width(64.dp), type.titleMedium, if (on) Color.White else hue.ink)
            Column(Modifier.weight(1f)) { T(u.demo(d.title), style = type.labelMedium, color = if (on) Color.White else hue.ink); if (on) { T(u.demo(d.detail), color = Color.White); T(d.uses, style = type.bodySmall, color = Mango) } }
        }
    }
}
