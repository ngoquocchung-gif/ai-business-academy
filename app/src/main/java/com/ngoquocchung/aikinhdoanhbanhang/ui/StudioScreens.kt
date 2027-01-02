package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.Studio

/** Quay video và live: đi từng bước theo thứ tự ngoài đời, mỗi bước vài việc. */
@Composable
fun StudioScreen(u: Ui, vm: MainViewModel, go: Go, back: () -> Unit) {
    LaunchedEffect(u.grant) { vm.loadProPrompts() }
    var live by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableIntStateOf(1) }
    val steps = if (live) Studio.live else Studio.video
    LazyColumn(Modifier.fillMaxSize().background(hue.bg)) {
        item {
            ColorHead("Quay và live", "App viết sẵn lời, bạn chỉ việc quay và đọc theo", Job.LIVE, back) {
                Row(Modifier.fillMaxWidth().padding(top = 14.dp).clip(R20).background(Color(0x33000000)).padding(5.dp), Arrangement.spacedBy(5.dp)) {
                    listOf("Quay video ngắn" to "video", "Live bán hàng" to "mic").forEachIndexed { i, (name, icon) ->
                        val on = live == (i == 1)
                        Row(Modifier.weight(1f).heightIn(min = 52.dp).clip(R14).background(if (on) Color.White else Color.Transparent).selectable(on, role = Role.Tab) { live = i == 1; open = 1 }.padding(8.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                            Ico(icon, if (on) Job.LIVE.back else Color.White, box = 20.dp); T(name, style = type.labelMedium, color = if (on) Night else Color.White)
                        }
                    }
                }
            }
        }
        Studio.first(u.tools, live)?.let { p -> item {
            Row(Modifier.padding(20.dp, 18.dp, 20.dp, 6.dp).fillMaxWidth().clip(R20).background(Mango).clickable(role = Role.Button) { go("tool/${p.id}") }, verticalAlignment = Alignment.CenterVertically) {
                Scene(u.scene(if (live) "bai_livestream" else "bai_tiktok"), u.industry.id, Modifier.size(112.dp, 104.dp))
                Column(Modifier.weight(1f).padding(14.dp, 12.dp), Arrangement.spacedBy(3.dp)) { T("Làm nhanh", style = type.labelSmall, color = Night); T(p.title, style = type.titleMedium, color = Night); T("Bấm để app viết ngay", style = type.bodySmall, color = Night) }
                Box(Modifier.padding(end = 14.dp)) { Ico("next", Night, box = 20.dp) }
            }
        } }
        itemsIndexed(steps, key = { i, s -> "$live$i${s.name}" }) { i, s ->
            val on = open == i; val list = Studio.tools(s, u.tools, u.industry.id, live)
            Column(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().clip(R20).background(hue.card).border(1.dp, if (on) Job.LIVE.back else hue.line, R20).animateContentSize()) {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = if (on) -1 else i }.padding(16.dp, 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(Pill).background(if (on) Job.LIVE.back else hue.sunk), contentAlignment = Alignment.Center) { T("${i + 1}", style = type.titleMedium, color = if (on) Color.White else hue.ink) }
                    Column(Modifier.weight(1f)) { T(s.name, style = type.titleMedium); T(s.hint, style = type.bodySmall, color = hue.muted) }
                    if (!on) Ico("plus", hue.muted, box = 18.dp)
                }
                if (on) {
                    list.forEach { p ->
                        Rule(Modifier.padding(start = 66.dp))
                        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button) { go("tool/${p.id}") }.padding(66.dp, 10.dp, 16.dp, 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { T(p.title, style = type.labelMedium); T(u.fill(p.gives), style = type.bodySmall, color = hue.muted) }
                            Ico("next", hue.muted, box = 16.dp)
                        }
                    }
                    if (u.grant == null) Box(Modifier.padding(16.dp, 4.dp, 16.dp, 14.dp)) { Second("Mở PRO để có đủ việc ở bước này") { go("pro") } }
                }
            }
        }
        item { Column(Modifier.padding(20.dp, 14.dp, 20.dp, 28.dp), Arrangement.spacedBy(10.dp)) {
            T("Viết xong, bấm Đọc khi quay: chữ to chạy trên màn hình để bạn nhìn mà nói.", style = type.bodySmall, color = hue.muted)
            Second("Xem tất cả việc quay và live") { go("group/video") }
        } }
    }
}

/** Máy nhắc chữ: chữ to tự chạy để người bán nhìn mà nói. */
@Composable
fun ReadScreen(vm: MainViewModel, back: () -> Unit) {
    val text by vm.reading.collectAsStateWithLifecycle()
    var run by rememberSaveable { mutableStateOf(false) }
    var speed by rememberSaveable { mutableIntStateOf(1) }
    var size by rememberSaveable { mutableIntStateOf(34) }
    val scroll = rememberScrollState(); val dens = LocalDensity.current.density; val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(run, speed) {
        if (!run) return@LaunchedEffect
        var last = withFrameNanos { it }; var left = 0f
        while (true) {
            val now = withFrameNanos { it }
            left += (now - last) / 1_000_000_000f * listOf(26f, 42f, 64f)[speed] * dens; last = now
            val px = left.toInt(); if (px > 0) { left -= px; scroll.scrollTo(scroll.value + px) }
            if (scroll.maxValue in 1..scroll.value) { run = false; break }
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn("back", "Quay lại", Color.White, onClick = back); T("Đọc khi quay", Modifier.weight(1f), type.titleMedium, Color.White)
            listOf("Chữ nhỏ" to -4, "Chữ to" to 4).forEach { (name, by) -> Box(Modifier.heightIn(min = 48.dp).clip(Pill).clickable(role = Role.Button) { size = (size + by).coerceIn(22, 54) }.padding(12.dp, 12.dp), contentAlignment = Alignment.Center) { T(name, style = type.labelMedium, color = Mango) } }
        }
        Column(Modifier.weight(1f).fillMaxWidth().clickable(null, null, onClickLabel = "Chạy hoặc dừng") { run = !run }.verticalScroll(scroll, enabled = !run).padding(horizontal = 22.dp)) {
            Box(Modifier.height(40.dp))
            T(text.ifEmpty { "Chưa có lời để đọc. Quay lại, mở một bài rồi bấm Đọc khi quay." }, style = type.headlineMedium.copy(fontSize = size.sp, lineHeight = (size * 1.45f).sp), color = Color.White)
            Box(Modifier.height(420.dp))
        }
        Column(Modifier.fillMaxWidth().background(Color(0xFF161616)).navigationBarsPadding().padding(20.dp, 12.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                listOf("Chậm", "Vừa", "Nhanh").forEachIndexed { i, s ->
                    Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(Pill).background(if (i == speed) Color.White else Color(0xFF2B2B2B)).selectable(i == speed, role = Role.Tab) { speed = i }, contentAlignment = Alignment.Center) { T(s, style = type.labelMedium, color = if (i == speed) Night else Color.White) }
                }
            }
            Main(if (run) "Dừng" else if (scroll.value > 0 && scroll.value >= scroll.maxValue) "Chạy lại từ đầu" else "Chạy chữ", gold = true) { if (!run && scroll.value >= scroll.maxValue) scroll.dispatchRawDelta(-scroll.value.toFloat()); run = !run }
        }
    }
}
