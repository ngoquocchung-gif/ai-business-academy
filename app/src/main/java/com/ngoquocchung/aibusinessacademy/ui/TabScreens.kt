package com.ngoquocchung.aibusinessacademy.ui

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
import androidx.compose.material3.AlertDialog
import com.ngoquocchung.aibusinessacademy.core.AccessPolicy
import com.ngoquocchung.aibusinessacademy.core.Habit
import com.ngoquocchung.aibusinessacademy.core.LessonMeta
import com.ngoquocchung.aibusinessacademy.core.PromptEngine
import com.ngoquocchung.aibusinessacademy.core.PromptLibrary
import com.ngoquocchung.aibusinessacademy.data.JournalRow
import com.ngoquocchung.aibusinessacademy.data.ScheduleRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

typealias Go = (String) -> Unit

@Composable
fun HomeScreen(u: Ui, vm: MainViewModel, go: Go) = LazyColumn(Modifier.fillMaxSize()) {
    item {
        Hero {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("Ngành ${u.industry.name.lowercase()}", Modifier.weight(1f), color = OnHero)
                Row(Modifier.clip(RoundedCornerShape(50)).background(Mango).padding(horizontal = 12.dp, vertical = 6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                    Ico("flame", Night, box = 16.dp); T("${u.streak} ngày", style = type.labelMedium, color = Night)
                }
            }
            T(if (u.next == null) "Hôm nay ôn lại một gian nhé?" else "Hôm nay mở thêm một gian nhé?", style = type.displaySmall, color = Color.White)
            Row { T("Mục tiêu 10 phút hôm nay", Modifier.weight(1f), color = Color.White); T("${u.minutesToday}/10 phút", style = type.labelMedium, color = Color.White) }
            Bar(u.minutesToday / 10f, track = Color(0xFF2B6554), fill = Mango)
        }
    }
    item { Column(Modifier.padding(20.dp), Arrangement.spacedBy(24.dp)) { NextCard(u, go); FreeRow(u, go); TaskList(u, vm); News(u, go) } }
}

@Composable
private fun NextCard(u: Ui, go: Go) {
    val next = u.next
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp, 5.dp, 16.dp, 16.dp)).background(hue.card)) {
        Awning()
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
            if (next == null) {
                T("Bạn đã học hết các bài đang mở", style = type.titleLarge)
                T("Kết quả vẫn nằm trong Nhật ký thực hành.", color = hue.muted)
                Main(if (u.grant == null) "Xem các khóa nâng cao" else "Vào học viện") { go(if (u.grant == null) "pro" else "academy") }
            } else {
                val row = u.progress[next.id]
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        T(if (row != null && row.step > 0) "Đang học dở, bước ${row.step + 1}" else "Bài tiếp theo, khoảng ${next.minutes} phút", style = type.bodySmall, color = hue.muted)
                        T(next.title, style = type.titleLarge)
                    }
                    ProductArt(u.industry.id, u.fill("{san_pham}"), Modifier.size(80.dp).clip(R12))
                }
                Main(if (row != null && row.step > 0) "Học tiếp" else "Vào bài ${next.order}") { go("lesson/${next.id}") }
            }
        }
    }
}

@Composable
private fun FreeRow(u: Ui, go: Go) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    H2("5 bài miễn phí")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        u.lessons.filter { it.id in AccessPolicy.freeIds }.forEach { l ->
            val done = l.id in u.done; val now = l.id == u.next?.id
            Column(Modifier.weight(1f).clip(R12).clickable(role = Role.Button) { go("lesson/${l.id}") }, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(5.dp, 5.dp, 10.dp, 10.dp)).background(if (done) Leaf else if (now) hue.card else hue.sunk)) {
                    Box(Modifier.fillMaxWidth().height(12.dp).background(if (done) Mango else if (now) Pink else hue.shade))
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("${l.order}", style = type.titleLarge, color = if (done) Color.White else if (now) hue.link else hue.muted) }
                }
                T(short[l.id] ?: l.title, style = type.labelSmall.copy(textAlign = TextAlign.Center))
            }
        }
    }
}
private val short = mapOf("nm01" to "Bài đăng", "nm02" to "Ảnh quảng cáo", "nm03" to "Kịch bản TikTok", "nm04" to "Chốt đơn", "nm05" to "Kế hoạch 7 ngày")

@Composable
private fun TaskList(u: Ui, vm: MainViewModel) = Column {
    H2("Việc hôm nay cho shop")
    Habit.tasks(u.today).forEach { t -> Check(u.taskDone(t.id), t.text, "+${t.xp} XP") { vm.toggleTask(t) } }
}

@Composable
private fun News(u: Ui, go: Go) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Banner("Lộ trình ngành ${u.industry.name.lowercase()}", "Ví dụ và prompt đang theo ngành bạn chọn") { go("academy") }
    Column {
        H2("Sắp tới trong khóa Nhập môn")
        u.lessons.filter { it.id !in AccessPolicy.freeIds && it.id !in u.done }.take(3).forEach { l ->
            Line("Bài ${l.order}: ${l.title}", icon = if (AccessPolicy.canOpen(l.id, u.grant)) "next" else "lock") { go("lesson/${l.id}") }
        }
    }
}

@Composable
fun AcademyScreen(u: Ui, go: Go) {
    var find by rememberSaveable { mutableStateOf("") }
    val cat = u.catalog ?: return
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Hero {
                H1("Học viện", color = Color.White)
                T("${cat.courses.size} khóa, ${cat.totalLessons} bài. Bạn đã xong ${u.done.size} bài.", color = OnHero)
            }
        }
        item { Box(Modifier.padding(20.dp, 16.dp, 20.dp, 4.dp)) { Field("Tìm bài học", find, "ví dụ: khách, ảnh, prompt") { find = it } } }
        if (find.isNotBlank()) {
            val hits = u.lessons.filter { it.title.contains(find.trim(), true) }
            if (hits.isEmpty()) item { T("Chưa có bài nào khớp “${find.trim()}”. Thử một từ ngắn hơn.", Modifier.padding(20.dp), color = hue.muted) }
            items(hits, key = { it.id }) { l -> Box(Modifier.padding(horizontal = 20.dp)) { LessonLine(l, u, go) } }
        } else {
            items(cat.courses.chunked(2)) { pair ->
                Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp)) {
                    pair.forEach { c ->
                        val open = u.grant != null || c.id == "nhap_mon"
                        Column(Modifier.weight(1f).heightIn(min = 136.dp).clip(RoundedCornerShape(5.dp, 5.dp, 12.dp, 12.dp)).background(hue.card).clickable(role = Role.Button) { go("course/${c.id}") }) {
                            if (open) Awning(height = 26.dp) else Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) { Shutter(Modifier.fillMaxSize()); Ico("lock", hue.ink, box = 20.dp) }
                            Column(Modifier.padding(12.dp)) {
                                T(c.name, style = type.labelMedium)
                                T(if (c.id == "nhap_mon" && u.grant == null) "${c.count} bài, miễn phí 5 bài" else "${c.count} bài", style = type.bodySmall, color = hue.muted)
                            }
                        }
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
        item { Box(Modifier.height(24.dp)) }
    }
}

@Composable
private fun LessonLine(l: LessonMeta, u: Ui, go: Go) =
    Line("Bài ${l.order}: ${l.title}", if (l.id in u.done) "Đã xong" else "", if (AccessPolicy.canOpen(l.id, u.grant)) "next" else "lock") { go("lesson/${l.id}") }

@Composable
fun CourseScreen(u: Ui, id: String, go: Go, back: () -> Unit) {
    val course = u.catalog?.courses?.firstOrNull { it.id == id } ?: return
    val list = u.lessons.filter { it.courseId == id }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(course.name, back)
        LazyColumn(Modifier.padding(horizontal = 20.dp)) {
            item { T("${course.count} bài trong khóa", color = hue.muted) }
            items(list, key = { it.id }) { LessonLine(it, u, go) }
            if (list.size < course.count) item {
                Card(Modifier.padding(vertical = 16.dp)) {
                    T("Đang biên soạn ${course.count - list.size} bài", style = type.titleMedium)
                    T("Bài xong sẽ tự hiện ở đây, không cần cập nhật app.", color = hue.muted)
                }
            }
        }
    }
}

@Composable
fun PromptScreen(u: Ui, vm: MainViewModel, go: Go) {
    LaunchedEffect(u.grant) { vm.loadProPrompts() }
    val all = u.free.prompts + u.pro?.prompts.orEmpty()
    val groups = remember(all.size, u.industry.id) { PromptLibrary.groups(all, u.industry.id) }
    var pick by rememberSaveable { mutableIntStateOf(0) }
    var find by rememberSaveable { mutableStateOf("") }
    val g = groups.getOrElse(pick) { groups[0] }
    val shown = remember(all.size, u.industry.id, u.favorites, g, find) { PromptLibrary.pick(all, g, u.industry.id, u.favorites, find) }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Hero { H1("Kho Prompt", color = Color.White); Banner("Tạo prompt từ sản phẩm của bạn", "Điền vài ô, có ngay prompt. Dùng được khi mất mạng.") { go("builder") } } }
        item { Column(Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp), Arrangement.spacedBy(12.dp)) { Field("Tìm mẫu prompt", find, "ví dụ: Facebook, khách") { find = it }; Chips(groups, pick) { pick = it } } }
        if (shown.isEmpty()) item { T(if (g == "Yêu thích") "Chạm hình trái tim ở một mẫu để lưu vào đây." else "Chưa có mẫu nào khớp.", Modifier.padding(20.dp), color = hue.muted) }
        items(shown, key = { it.id }) { p ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().clip(R12).background(hue.card).clickable(role = Role.Button) { go("prompt/${p.id}") }.padding(16.dp, 8.dp, 4.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { T(p.title, style = type.labelMedium); T(if (p.industry.isEmpty()) "${p.channel}, ${p.group.lowercase()}" else "${u.industries.firstOrNull { it.id == p.industry }?.name ?: "Ngành khác"}, ${p.group.lowercase()}", style = type.bodySmall, color = hue.muted) }
                val on = p.id in u.favorites
                IconBtn("heart", if (on) "Bỏ khỏi yêu thích" else "Lưu vào yêu thích", hue.link, on) { vm.toggleFavorite(p.id) }
            }
        }
        if (u.grant == null) item { Box(Modifier.padding(20.dp)) { Second("Xem kho mẫu PRO") { go("pro") } } }
    }
}

@Composable
fun PromptDetail(u: Ui, id: String, back: () -> Unit) {
    val p = (u.free.prompts + u.pro?.prompts.orEmpty()).firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(p?.title ?: "Mẫu prompt", back)
        if (p == null) { T("Mẫu này cần gói PRO hoặc chưa tải về máy.", Modifier.padding(20.dp)); return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) { PromptPaper(PromptEngine.pieces(p.template, u.vars)) }
        Foot { PromptButtons(u.fill(p.template), p.tool) }
    }
}

@Composable
fun PromptButtons(text: String, tool: String) {
    val c = LocalContext.current
    var copied by remember(text) { mutableStateOf(false) }
    Main(if (copied) "Đã sao chép" else "Sao chép prompt") { c.copy(text); copied = true }
    Second("Mở ${toolOf(tool).name}") { c.openUrl(toolOf(tool).url) }
}

@Composable
fun ProductFields(u: Ui, vm: MainViewModel) {
    // Giữ chữ đang gõ tại chỗ, lưu xuống máy sau mỗi thay đổi.
    var p by remember(u.profile.industry) { mutableStateOf(u.profile) }
    fun set(n: com.ngoquocchung.aibusinessacademy.core.Profile) { p = n; vm.saveProfile(n) }
    val i = u.industry
    Field("Sản phẩm", p.product, i.products.first()) { set(p.copy(product = it)) }
    Field("Giá bán", p.price, i.price) { set(p.copy(price = it)) }
    Field("Khách hàng", p.customer, i.customer) { set(p.copy(customer = it)) }
    Field("Ưu điểm có thật", p.advantage, i.advantage) { set(p.copy(advantage = it)) }
    T("Ô nào để trống sẽ dùng ví dụ của ngành ${i.name.lowercase()}.", style = type.bodySmall, color = hue.muted)
}

@Composable
fun BuilderScreen(u: Ui, vm: MainViewModel, back: () -> Unit) {
    var goal by rememberSaveable { mutableIntStateOf(0) }
    val g = u.free.goals.getOrNull(goal) ?: return
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Tạo prompt", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            ProductFields(u, vm)
            T("Mục tiêu", style = type.labelMedium); Chips(u.free.goals.map { it.name }, goal) { goal = it }
            H2("Prompt của bạn"); PromptPaper(PromptEngine.pieces(g.template, u.vars))
            T("Prompt được ghép ngay trên máy, không gửi thông tin đi đâu.", style = type.bodySmall, color = hue.muted)
        }
        Foot { PromptButtons(u.fill(g.template), "chatgpt") }
    }
}

private val dm = DateTimeFormatter.ofPattern("d/M")
fun dayText(day: Long): String = LocalDate.ofEpochDay(day).format(dm)
private val week = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

@Composable
fun PracticeScreen(u: Ui, vm: MainViewModel, go: Go) {
    val c = LocalContext.current
    val mon = Habit.monday(u.today)
    var day by rememberSaveable(u.today) { mutableStateOf(u.today) }
    var edit by remember { mutableStateOf<ScheduleRow?>(null) }
    val weekStart = LocalDate.ofEpochDay(mon).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    val saved = u.journal.count { it.createdAt >= weekStart }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Hero {
                H1("Thực hành", color = Color.White)
                Card {
                    val left = 6 - (u.today - mon)
                    T(if (left == 0L) "Nhiệm vụ tuần này, hôm nay là ngày cuối" else "Nhiệm vụ tuần này, còn $left ngày", style = type.bodySmall, color = hue.muted)
                    T("Lưu 3 kết quả cho một sản phẩm, mỗi lần một góc nhìn", style = type.titleLarge)
                    Bar(saved / 3f, fill = Mango)
                    T(if (saved >= 3) "Xong nhiệm vụ tuần: $saved kết quả" else "Đã lưu $saved/3 kết quả")
                    Main("Ghi một kết quả") { go("journal/0") }
                }
            }
        }
        item {
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
                H2("Lịch đăng nội dung")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEachIndexed { i, name ->
                        val d = mon + i; val on = d == day
                        Column(Modifier.weight(1f).heightIn(min = 62.dp).clip(R12).background(if (on) Leaf else hue.card).clickable(role = Role.Button) { day = d }.padding(vertical = 8.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                            T(name, style = type.labelSmall, color = if (on) Color.White else hue.ink); T(dayText(d), style = type.labelSmall, color = if (on) OnHero else hue.muted)
                            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(if (u.schedule.any { it.day == d && !it.done }) (if (on) Mango else Pink) else Color.Transparent))
                        }
                    }
                }
                val list = u.schedule.filter { it.day == day }
                if (list.isEmpty()) T("Ngày ${dayText(day)} chưa có nội dung.", color = hue.muted)
                list.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Check(s.done, s.title, "${s.time} ${s.channel}") { vm.saveSchedule(s.copy(done = it)) } }
                        IconBtn("pen", "Sửa ${s.title}", hue.muted) { edit = s }
                    }
                }
                Second("Thêm nội dung ngày ${dayText(day)}") { edit = ScheduleRow(day = day, time = "20:00", channel = "Facebook", title = "") }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                H2("Mở công cụ AI")
                tools.forEach { t ->
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { c.openUrl(t.url) }.heightIn(min = 60.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { T(t.name, style = type.labelMedium); T(t.cost, style = type.bodySmall, color = hue.muted) }; Ico("open", hue.ink, box = 20.dp)
                    }
                    Rule()
                }
                T("Bạn đăng nhập trên trang của từng công cụ. App không hỏi và không lưu mật khẩu của bạn. Phí của công cụ, nếu có, không nằm trong gói PRO.", Modifier.padding(top = 10.dp), type.bodySmall, hue.muted)
            }
        }
        item { Column(Modifier.padding(20.dp, 24.dp, 20.dp, 6.dp)) { H2("Nhật ký thực hành"); if (u.journal.isEmpty()) T("Kết quả bạn lưu trong bài học sẽ nằm ở đây.", color = hue.muted) } }
        items(u.journal, key = { it.id }) { j -> Card(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).clip(R14).clickable(role = Role.Button) { go("journal/${j.id}") }) { T(j.title, style = type.labelMedium); T(j.content.take(110), style = type.bodySmall, color = hue.muted) } }
        item { Box(Modifier.height(24.dp)) }
    }
    edit?.let { row -> ScheduleDialog(row, { edit = null }, { vm.saveSchedule(it); edit = null }, { vm.deleteSchedule(row.id); edit = null }) }
}

@Composable
private fun ScheduleDialog(row: ScheduleRow, close: () -> Unit, save: (ScheduleRow) -> Unit, delete: () -> Unit) {
    var title by remember { mutableStateOf(row.title) }; var time by remember { mutableStateOf(row.time) }
    val channels = listOf("Facebook", "TikTok", "Shopee", "Zalo", "Tin nhắn", "Chuẩn bị", "Tổng kết"); var ch by remember { mutableIntStateOf(channels.indexOf(row.channel).coerceAtLeast(0)) }
    val okTime = Regex("([01]?[0-9]|2[0-3]):[0-5][0-9]").matches(time.trim())
    AlertDialog(
        onDismissRequest = close, containerColor = hue.card,
        title = { T(if (row.id == 0L) "Thêm nội dung" else "Sửa nội dung", style = type.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field("Nội dung", title, "ví dụ: Bài giới thiệu hàng mới") { title = it }
                Field("Giờ đăng", time, "20:00") { time = it }
                if (!okTime) T("Giờ viết theo dạng 20:00.", style = type.bodySmall, color = hue.link)
                Chips(channels, ch) { ch = it }
            }
        },
        confirmButton = { Quiet("Lưu") { if (title.isNotBlank() && okTime) save(row.copy(title = title.trim(), time = time.trim().padStart(5, '0'), channel = channels[ch])) } },
        dismissButton = { Quiet(if (row.id == 0L) "Đóng" else "Xóa") { if (row.id == 0L) close() else delete() } },
    )
}

@Composable
fun JournalScreen(u: Ui, id: Long, vm: MainViewModel, back: () -> Unit) {
    val old = remember(id, u.ready) { u.journal.firstOrNull { it.id == id } }
    var title by rememberSaveable(old?.id) { mutableStateOf(old?.title.orEmpty()) }
    var text by rememberSaveable(old?.id) { mutableStateOf(old?.content.orEmpty()) }
    val c = LocalContext.current
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine(if (old == null) "Ghi kết quả" else "Kết quả đã lưu", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Field("Tên", title, "ví dụ: Bài Facebook số 2") { title = it }
            Field("Nội dung và ghi chú", text, "Dán kết quả AI đã sửa, hoặc ghi điều bạn rút ra", lines = 8) { text = it }
            if (old != null) { Second("Sao chép nội dung") { c.copy(text) }; Quiet("Xóa kết quả này") { vm.deleteJournal(old.id); back() } }
        }
        Foot { Main("Lưu", enabled = text.isNotBlank()) { vm.saveJournal(JournalRow(old?.id ?: 0, old?.lessonId.orEmpty(), title.trim().ifEmpty { "Kết quả ngày ${dayText(u.today)}" }, text.trim(), old?.createdAt ?: System.currentTimeMillis())); back() } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(u: Ui, vm: MainViewModel, go: Go, askNotify: (() -> Unit) -> Unit, privacyAds: (() -> Unit)?) {
    val c = LocalContext.current; val s = u.settings
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Hero {
                H1(u.fill("{san_pham}"), color = Color.White); T("${u.industry.name}, ${u.profile.level.lowercase()}", color = OnHero)
                Row { listOf("${u.xp}" to "điểm kinh nghiệm", "${u.streak} ngày" to "học liên tục", "${u.done.size}" to "bài đã xong").forEach { (a, b) -> Column(Modifier.weight(1f)) { T(a, style = type.headlineMedium, color = Mango); T(b, style = type.bodySmall, color = Color.White) } } }
            }
        }
        item {
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(22.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    H2("Biển hiệu")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp), maxItemsInEachRow = 3) {
                        Habit.badges(u.done, u.days.map { it.day }, u.journal.size).forEach { b ->
                            Column(Modifier.width(100.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                                Box(Modifier.size(86.dp, 58.dp).clip(RoundedCornerShape(8.dp)).background(if (b.earned) Leaf else hue.sunk), contentAlignment = Alignment.Center) { Ico(b.icon, if (b.earned) Mango else hue.muted, box = 28.dp) }
                                T(b.name, style = type.labelSmall); T(if (b.earned) "Đã treo" else b.how, style = type.labelSmall.copy(textAlign = TextAlign.Center), color = hue.muted)
                            }
                        }
                    }
                }
                if (u.grant == null) Banner("Bạn đang dùng gói miễn phí", "Xem PRO có gì cho ngành ${u.industry.name.lowercase()}") { go("pro") }
                else Card { T("PRO đang mở", style = type.titleMedium); if (u.grant.until > 0) T("${if (u.grant.renews) "Gia hạn" else "Dùng được đến"} ngày ${LocalDate.ofEpochDay(u.grant.until / 86400).format(DateTimeFormatter.ofPattern("d/M/yyyy"))}") }
                Column {
                    H2("Cài đặt")
                    Toggle("Nhắc học lúc 20:30", "Tối đa một lần mỗi ngày, bỏ qua nếu bạn đã học", s.reminder) { on -> if (on) askNotify { vm.saveSettings(s.copy(reminder = true)) } else vm.saveSettings(s.copy(reminder = false)) }
                    Toggle("Gửi số liệu sử dụng ẩn danh", "Giúp cải thiện bài học. Không gồm nội dung kinh doanh của bạn", s.analytics) { vm.saveSettings(s.copy(analytics = it)) }
                    Line("Ngành, sản phẩm, mục tiêu") { go("setup") }
                    Line("Giao diện", when (s.theme) { "light" -> "Sáng"; "dark" -> "Tối"; else -> "Theo máy" }) { vm.saveSettings(s.copy(theme = when (s.theme) { "system" -> "light"; "light" -> "dark"; else -> "system" })) }
                    Line("Khôi phục gói đã mua") { go("restore") }
                    Line("Quản lý hoặc hủy thuê bao", icon = "open") { c.openUrl("https://play.google.com/store/account/subscriptions?sku=pro&package=${c.packageName}") }
                    if (privacyAds != null) Line("Lựa chọn quảng cáo") { privacyAds() }
                    Line("Quyền riêng tư") { go("legal/privacy") }; Line("Điều khoản sử dụng") { go("legal/terms") }
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) = Column {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(title); T(sub, style = type.bodySmall, color = hue.muted) }; Switch(on, set)
    }
    Rule()
}
