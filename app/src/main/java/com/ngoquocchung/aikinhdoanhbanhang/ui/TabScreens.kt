package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import com.ngoquocchung.aikinhdoanhbanhang.BuildConfig
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.AiTools
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.Habit
import com.ngoquocchung.aikinhdoanhbanhang.core.LessonMeta
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptEngine
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptLibrary
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import com.ngoquocchung.aikinhdoanhbanhang.data.ScheduleRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

typealias Go = (String) -> Unit

private val weekday = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật")

@Composable
fun HomeScreen(u: Ui, vm: MainViewModel, monthPrice: String, go: Go) = LazyColumn(Modifier.fillMaxSize()) {
    item {
        val d = LocalDate.ofEpochDay(u.today)
        Head("Hôm nay của shop", "${weekday[d.dayOfWeek.value - 1]} ${dayText(u.today)}, ngành ${u.industry.name.lowercase()}") {
            if (u.grant == null) ProPill(go) else if (u.streak > 0) Row(Modifier.padding(start = 10.dp).clip(Pill).background(hue.tip).padding(horizontal = 12.dp, vertical = 7.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                Ico("flame", hue.tones[2].second, box = 18.dp); T("${u.streak} ngày", style = type.labelMedium)
            }
        }
    }
    item {
        Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(28.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NextCard(u, go)
                if (u.grant == null) Banner("Nâng cấp PRO", "410 bài, 2.000 mẫu, không quảng cáo. Từ $monthPrice mỗi tháng", "star") { go("pro") }
                Goal(u)
            }
            Path(u, go)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                H2("Việc hôm nay cho shop")
                val tasks = Habit.tasks(u.today)
                Group { tasks.forEach { t -> Check(u.taskDone(t.id), t.text, "+${t.xp} XP", t == tasks.last()) { vm.toggleTask(t) } } }
            }
            Box(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ProPill(go: Go) = Row(Modifier.padding(start = 10.dp).heightIn(min = 48.dp).clip(Pill).clickable(role = Role.Button) { go("pro") }.padding(vertical = 6.dp).clip(Pill).background(Mango).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    Ico("star", Night, box = 16.dp, filled = true); T("Mua PRO", style = type.labelMedium, color = Night)
}

/** Gian hàng của hôm nay: điểm nhấn duy nhất của trang chủ. */
@Composable
private fun NextCard(u: Ui, go: Go) {
    val next = u.next
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp)).background(hue.hero)) {
        Awning(height = 24.dp)
        Column(Modifier.padding(20.dp, 16.dp, 20.dp, 20.dp), Arrangement.spacedBy(16.dp)) {
            if (next == null) {
                T("Bạn đã học hết các bài đang mở", style = type.headlineMedium, color = Color.White)
                T("Kết quả vẫn nằm trong Nhật ký thực hành.", color = OnHero)
                Main(if (u.grant == null) "Xem các khóa PRO" else "Vào học viện", gold = true) { go(if (u.grant == null) "pro" else "academy") }
            } else {
                val at = u.progress[next.id]?.step ?: 0
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                        T(if (at > 0) "Bài ${next.order}, đang ở bước ${at + 1}" else "Bài ${next.order}, khoảng ${next.minutes} phút", color = OnHero)
                        T(next.title, style = type.headlineMedium.copy(fontSize = 23.sp, lineHeight = 30.sp), color = Color.White)
                    }
                    ProductArt(u.industry.id, u.fill("{san_pham}"), Modifier.size(92.dp).clip(R20))
                }
                Main(if (at > 0) "Học tiếp" else "Vào bài ${next.order}", gold = true) { go("lesson/${next.id}") }
            }
        }
    }
}

@Composable
private fun Goal(u: Ui) = Card {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        val track = hue.sunk; val fill = hue.accent; val part = (u.minutesToday / 10f).coerceIn(0f, 1f)
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                val s = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(track, 0f, 360f, false, style = s); if (part > 0f) drawArc(fill, -90f, 360f * part, false, style = s)
            }
            if (part >= 1f) Ico("tick", fill, box = 20.dp) else T("${u.minutesToday}", style = type.titleMedium)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            T(if (part >= 1f) "Đã đủ 10 phút hôm nay" else "Đã học ${u.minutesToday}/10 phút hôm nay" + if (u.streak > 1) ", ${u.streak} ngày liền" else "", style = type.labelMedium)
            val mon = Habit.monday(u.today); val learned = u.learned.toSet()
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                week.forEachIndexed { i, name ->
                    val d = mon + i; val on = d in learned
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(20.dp).clip(Pill).background(if (on) hue.accent else hue.sunk).border(if (d == u.today) 1.5.dp else 0.dp, if (d == u.today) hue.accent else Color.Transparent, Pill), contentAlignment = Alignment.Center) { if (on) Ico("tick", hue.onAccent, box = 11.dp) }
                        T(name, style = type.labelSmall, color = if (d == u.today) hue.ink else hue.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Path(u: Ui, go: Go) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val freeLeft = u.lessons.filter { it.id in AccessPolicy.freeIds }.any { it.id !in u.done }
    if (freeLeft || u.grant == null) {
        H2("5 bài miễn phí")
        LessonGroup(u.lessons.filter { it.id in AccessPolicy.freeIds }, u, go)
    } else u.next?.let { n ->
        H2(u.catalog?.courses?.firstOrNull { it.id == n.courseId }?.name.orEmpty())
        LessonGroup(u.lessons.filter { it.courseId == n.courseId && it.order >= n.order }.take(5), u, go)
    }
}

@Composable
private fun LessonGroup(list: List<LessonMeta>, u: Ui, go: Go) = Group { list.forEach { LessonRow(it, u, it == list.last(), go) } }

@Composable
fun LessonRow(l: LessonMeta, u: Ui, last: Boolean, go: Go) = Column(Modifier.clickable(role = Role.Button) { go("lesson/${l.id}") }) {
    val done = l.id in u.done; val open = AccessPolicy.canOpen(l.id, u.grant); val now = l.id == u.next?.id
    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 18.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(Pill).background(if (done) hue.accent else if (now) Mango else hue.sunk), contentAlignment = Alignment.Center) {
            if (done) Ico("tick", hue.onAccent, box = 16.dp) else T("${l.order}", style = type.labelMedium, color = if (now) Night else hue.muted)
        }
        Column(Modifier.weight(1f)) {
            T(l.title, style = type.labelMedium.copy(fontSize = 15.sp, lineHeight = 21.sp))
            T(if (done) "Đã xong" else "${l.minutes} phút", style = type.bodySmall, color = hue.muted)
        }
        Ico(if (open) "next" else "lock", hue.muted, box = 18.dp)
    }
    if (!last) Rule(Modifier.padding(start = 66.dp))
}

/** Hình và nhóm của từng khóa. Màu theo nhóm. */
private val sections = listOf(
    "Nền tảng" to listOf("nhap_mon" to "spark", "viet_prompt" to "receipt"),
    "Thị trường và sản phẩm" to listOf("thi_truong" to "chart", "san_pham" to "crate"),
    "Nội dung, ảnh, video" to listOf("noi_dung" to "pen", "hinh_anh" to "camera", "video" to "video", "google_flow" to "video"),
    "Kênh bán" to listOf("facebook_zalo" to "chat", "tiktok" to "phone", "shopee" to "bag"),
    "Khách hàng và vận hành" to listOf("chot_don" to "heart", "tu_dong_hoa" to "bolt"),
)
private fun iconOf(course: String) = sections.firstNotNullOfOrNull { s -> s.second.firstOrNull { it.first == course }?.second } ?: "book"
@Composable
private fun toneOf(course: String) = hue.tones[sections.indexOfFirst { s -> s.second.any { it.first == course } }.coerceAtLeast(0)]

@Composable
fun AcademyScreen(u: Ui, go: Go) {
    var find by rememberSaveable { mutableStateOf("") }
    val cat = u.catalog ?: return
    LazyColumn(Modifier.fillMaxSize()) {
        item { Head("Học viện", "${cat.courses.size} khóa, ${cat.totalLessons} bài. Bạn đã xong ${u.done.size} bài.") { if (u.grant == null) ProPill(go) } }
        item { Box(Modifier.padding(20.dp, 0.dp, 20.dp, 8.dp)) { Field("Tìm bài học", find, "ví dụ: khách, ảnh, prompt", icon = "search") { find = it } } }
        if (find.isNotBlank()) {
            val hits = u.lessons.filter { it.title.contains(find.trim(), true) }.take(60)
            item { Box(Modifier.padding(20.dp, 12.dp)) { if (hits.isEmpty()) T("Chưa có bài nào khớp “${find.trim()}”. Thử một từ ngắn hơn.", color = hue.muted) else LessonGroup(hits, u, go) } }
        } else items(sections, key = { it.first }) { (name, ids) ->
            Column(Modifier.padding(20.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
                H2(name)
                val list = ids.mapNotNull { (id, _) -> cat.courses.firstOrNull { it.id == id } }
                Group {
                    list.forEach { c ->
                        val open = u.grant != null || c.id == "nhap_mon"; val n = u.lessons.count { it.courseId == c.id && it.id in u.done }
                        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { go("course/${c.id}") }.padding(18.dp, 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            Tile(iconOf(c.id), toneOf(c.id), 48.dp)
                            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                                T(c.name, style = type.titleMedium)
                                T(if (n > 0) "Đã xong $n/${c.count} bài" else if (c.id == "nhap_mon" && u.grant == null) "${c.count} bài, 5 bài miễn phí" else "${c.count} bài", style = type.bodySmall, color = hue.muted)
                                if (n > 0) Bar(n / c.count.toFloat(), Modifier.padding(top = 4.dp))
                            }
                            if (open) Ico("next", hue.muted, box = 18.dp) else Tag("PRO")
                        }
                        if (c != list.last()) Rule(Modifier.padding(start = 80.dp))
                    }
                }
            }
        }
        item { Box(Modifier.height(16.dp)) }
    }
}

@Composable
fun CourseScreen(u: Ui, id: String, go: Go, back: () -> Unit) {
    val course = u.catalog?.courses?.firstOrNull { it.id == id } ?: return
    val list = u.lessons.filter { it.courseId == id }; val n = list.count { it.id in u.done }
    val next = list.firstOrNull { it.id !in u.done && AccessPolicy.canOpen(it.id, u.grant) }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine("", back)
        LazyColumn(Modifier.weight(1f)) {
            item {
                Column(Modifier.padding(20.dp, 0.dp, 20.dp, 20.dp), Arrangement.spacedBy(12.dp)) {
                    Tile(iconOf(id), toneOf(id), 60.dp); H1(course.name)
                    T("${course.count} bài, khoảng ${"%.0f".format(list.sumOf { it.minutes } / 60.0)} giờ học. Đã xong $n bài.", color = hue.muted)
                    Bar(n / course.count.toFloat())
                }
            }
            items(list, key = { it.id }) { l ->
                val i = list.indexOf(l); val top = if (i == 0) 20.dp else 0.dp; val end = if (i == list.lastIndex) 20.dp else 0.dp
                Box(Modifier.padding(horizontal = 20.dp).clip(RoundedCornerShape(top, top, end, end)).background(hue.card)) { LessonRow(l, u, i == list.lastIndex, go) }
            }
            item { Box(Modifier.height(24.dp)) }
        }
        Foot { if (next != null) Main(if ((u.progress[next.id]?.step ?: 0) > 0) "Học tiếp bài ${next.order}" else "Vào bài ${next.order}") { go("lesson/${next.id}") } else if (u.grant == null) Main("Xem gói PRO") { go("pro") } else Main("Ôn lại từ bài 1") { go("lesson/${list.first().id}") } }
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
        item { Head("Kho Prompt", if (u.grant == null) "Dùng được với ChatGPT, Claude, Gemini và các AI khác" else "${"%,d".format(java.util.Locale.GERMANY, all.size)} mẫu, tự điền sản phẩm của bạn") }
        item { Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp)) {
            Banner("Tạo prompt từ sản phẩm", "Viết bài, ảnh người mẫu, video sản phẩm", "pen") { go("builder") }
            Banner(if (u.grant == null) "Xưởng video PRO" else "Xưởng video", "Đưa ảnh món hàng, AI viết loạt prompt video", "video") { go("studio") }
        } }
        item { Column(Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp), Arrangement.spacedBy(12.dp)) { Field("Tìm mẫu prompt", find, "ví dụ: Facebook, khách", icon = "search") { find = it }; Chips(groups, pick) { pick = it } } }
        if (shown.isEmpty()) item { T(if (g == "Yêu thích") "Chạm hình trái tim ở một mẫu để lưu vào đây." else "Chưa có mẫu nào khớp.", Modifier.padding(20.dp), color = hue.muted) }
        items(shown, key = { it.id }) { p ->
            val on = p.id in u.favorites
            Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().clip(R20).background(hue.card).border(1.dp, hue.line, R20).clickable(role = Role.Button) { go("prompt/${p.id}") }.padding(18.dp, 14.dp, 6.dp, 14.dp)) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    T(p.title, style = type.titleMedium)
                    Text(u.fill(p.template), color = hue.muted, style = type.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    T(if (p.industry.isEmpty()) "${p.channel}, ${p.group.lowercase()}" else "${u.industries.firstOrNull { it.id == p.industry }?.name ?: "Ngành khác"}, ${p.group.lowercase()}", style = type.labelSmall, color = hue.accent)
                }
                IconBtn("heart", if (on) "Bỏ khỏi yêu thích" else "Lưu vào yêu thích", if (on) Pink else hue.muted, on) { vm.toggleFavorite(p.id) }
            }
        }
        if (u.grant == null) item { Box(Modifier.padding(20.dp)) { Second("Mua PRO để mở 2.000 mẫu") { go("pro") } } }
    }
}

@Composable
fun PromptDetail(u: Ui, vm: MainViewModel, id: String, go: Go, back: () -> Unit) {
    val p = (u.free.prompts + u.pro?.prompts.orEmpty()).firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(p?.title ?: "Mẫu prompt", back)
        if (p == null) { T("Mẫu này cần gói PRO.", Modifier.padding(20.dp)); return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            PromptPaper(PromptEngine.pieces(p.template, u.vars))
            if ("[" in p.template) T("Phần trong ngoặc vuông, bạn điền trước khi gửi.", style = type.bodySmall, color = hue.muted)
            if ("{gia}" in p.template && u.profile.product.isNotBlank() && u.profile.price.isBlank() || "{uu_diem}" in p.template && u.profile.product.isNotBlank() && u.profile.advantage.isBlank()) Second("Điền giá và ưu điểm của bạn") { go("builder") }
        }
        Foot { PromptButtons(u.fill(p.template), AiTools.suggest(p.template, p.tool), if (AiTools.runsInApp(p.template)) ({ vm.openChat(p.title, u.fill(p.template)); go("gemini") }) else null) }
    }
}

/** [ids] là các công cụ chạy được prompt này. Chạm một công cụ thì prompt được chép sẵn rồi mới mở. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptButtons(text: String, ids: List<String>, run: (() -> Unit)? = null) {
    val c = LocalContext.current
    var copied by remember(text) { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    if (run != null) Main("Chạy với Gemini", gold = true, onClick = run)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Main(if (copied) "Đã sao chép" else "Sao chép prompt", Modifier.weight(1.1f)) { c.copy(text); copied = true }
        Second("Mở công cụ AI", Modifier.weight(1f)) { pick = true }
    }
    if (pick) ModalBottomSheet({ pick = false }, sheetState = rememberModalBottomSheetState(true), containerColor = hue.bg) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp, 0.dp, 20.dp, 28.dp), Arrangement.spacedBy(12.dp)) {
            H2("Dùng prompt này ở đâu?")
            T("Chọn công cụ bạn quen. Prompt được chép sẵn, mở ra là dán.", color = hue.muted)
            Group {
                ids.map { toolOf(it) }.forEachIndexed { i, t ->
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { c.copy(text); copied = true; pick = false; c.openUrl(t.url) }.heightIn(min = 68.dp).padding(18.dp, 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { T(t.name, style = type.titleMedium); T(if (t.id == "canva" || t.id == "capcut") "Dùng sau khi AI đã viết xong. ${t.use}" else t.use, style = type.bodySmall, color = hue.muted) }
                        Ico("open", hue.muted, box = 18.dp)
                    }
                    if (i < ids.lastIndex) Rule(Modifier.padding(start = 18.dp))
                }
            }
        }
    }
}

@Composable
fun ProductFields(u: Ui, vm: MainViewModel) {
    // Giữ chữ đang gõ tại chỗ, lưu xuống máy sau mỗi thay đổi.
    var p by remember(u.profile.industry) { mutableStateOf(u.profile) }
    fun set(n: com.ngoquocchung.aikinhdoanhbanhang.core.Profile) { p = n; vm.saveProfile(n) }
    val i = u.industry
    Field("Sản phẩm", p.product, i.products.first()) { set(p.copy(product = it)) }
    Field("Giá bán", p.price, i.price) { set(p.copy(price = it)) }
    Field("Khách hàng", p.customer, i.customer) { set(p.copy(customer = it)) }
    Field("Ưu điểm có thật", p.advantage, i.advantage) { set(p.copy(advantage = it)) }
    T(if (p.product.isBlank()) "Chưa ghi sản phẩm thì app dùng ví dụ của ngành ${i.name.lowercase()}." else "Ô nào để trống, câu lệnh sẽ chừa chỗ trong ngoặc vuông cho bạn điền.", style = type.bodySmall, color = hue.muted)
}

@Composable
fun BuilderScreen(u: Ui, vm: MainViewModel, go: Go, back: () -> Unit) {
    var goal by rememberSaveable { mutableIntStateOf(0) }
    val g = u.free.goals.getOrNull(goal) ?: return
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Tạo prompt", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            ProductFields(u, vm)
            T("Mục tiêu", style = type.labelMedium); Chips(u.free.goals.map { it.name }, goal) { goal = it }
            H2("Prompt của bạn"); PromptPaper(PromptEngine.pieces(g.template, u.vars))
            T("Prompt được ghép ngay trên máy. Chỉ gửi đi khi bạn bấm chạy với Gemini hoặc tự dán vào công cụ khác.", style = type.bodySmall, color = hue.muted)
        }
        Foot { PromptButtons(u.fill(g.template), AiTools.suggest(g.template, "chatgpt"), if (AiTools.runsInApp(g.template)) ({ vm.openChat(g.name, u.fill(g.template)); go("gemini") }) else null) }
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
    // Tuần đang xem trong lịch: 0 là tuần này, 1 là tuần sau.
    var shift by rememberSaveable(u.today) { mutableIntStateOf(0) }
    val shown = mon + shift * 7L
    fun turn(by: Int) { shift += by; day = if (shift == 0) u.today else mon + shift * 7L }
    var edit by remember { mutableStateOf<ScheduleRow?>(null) }
    val weekStart = LocalDate.ofEpochDay(mon).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    val saved = u.journal.count { it.createdAt >= weekStart }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Head("Thực hành", "Làm thật cho shop, lưu lại để dùng dần")
            Card(Modifier.padding(horizontal = 20.dp)) {
                val left = 6 - (u.today - mon)
                T(if (left == 0L) "Nhiệm vụ tuần này, hôm nay là ngày cuối" else "Nhiệm vụ tuần này, còn $left ngày", style = type.bodySmall, color = hue.muted)
                T("Lưu 3 kết quả cho một sản phẩm, mỗi lần một góc nhìn", style = type.titleLarge)
                Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Bar(saved / 3f, Modifier.weight(1f), fill = if (saved >= 3) hue.accent else Mango); T(if (saved >= 3) "Đã xong" else "$saved/3", style = type.labelMedium) }
                Main("Ghi một kết quả") { go("journal/0") }
            }
        }
        item {
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp)) {
                H2("Lịch đăng nội dung")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconBtn("back", "Tuần trước") { turn(-1) }
                    T(when (shift) { 0 -> "Tuần này"; 1 -> "Tuần sau"; -1 -> "Tuần trước"; else -> "${dayText(shown)} đến ${dayText(shown + 6)}" }, Modifier.weight(1f), type.labelMedium.copy(textAlign = TextAlign.Center))
                    IconBtn("next", "Tuần sau") { turn(1) }
                }
                if (shift == 0) u.schedule.count { it.day > mon + 6 && !it.done }.let { if (it > 0) T("Còn $it nội dung ở các tuần sau. Bấm mũi tên phải để xem.", style = type.bodySmall, color = hue.muted) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEachIndexed { i, name ->
                        val d = shown + i; val on = d == day
                        Column(Modifier.weight(1f).heightIn(min = 62.dp).clip(R14).background(if (on) hue.accent else hue.card).border(1.dp, if (on) hue.accent else hue.line, R14).clickable(role = Role.Button) { day = d }.padding(vertical = 8.dp), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                            T(name, style = type.labelMedium, color = if (on) hue.onAccent else hue.ink); T(dayText(d), style = type.labelSmall, color = if (on) hue.onAccent else hue.muted)
                            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(if (u.schedule.any { it.day == d && !it.done }) (if (on) Mango else Pink) else Color.Transparent))
                        }
                    }
                }
                val list = u.schedule.filter { it.day == day }
                if (list.isEmpty()) T("Ngày ${dayText(day)} chưa có nội dung.", color = hue.muted)
                if (list.isNotEmpty()) Group { list.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Check(s.done, s.title, "${s.time} ${s.channel}", s == list.last()) { vm.saveSchedule(s.copy(done = it)) } }
                        IconBtn("pen", "Sửa ${s.title}", hue.muted) { edit = s }
                    }
                } }
                Second("Thêm nội dung ngày ${dayText(day)}") { edit = ScheduleRow(day = day, time = "20:00", channel = "Facebook", title = "") }
            }
        }
        item {
            Column(Modifier.padding(20.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
                H2("Mở công cụ AI")
                Group {
                    tools.forEach { t ->
                        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { c.openUrl(t.url) }.heightIn(min = 66.dp).padding(18.dp, 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { T(t.name, style = type.titleMedium); T("${t.use}. ${t.cost}", style = type.bodySmall, color = hue.muted) }; Ico("open", hue.muted, box = 18.dp)
                        }
                        if (t != tools.last()) Rule(Modifier.padding(start = 18.dp))
                    }
                }
                T("Bạn đăng nhập trên trang của từng công cụ. App không hỏi và không lưu mật khẩu của bạn. Phí của công cụ, nếu có, không nằm trong gói PRO.", style = type.bodySmall, color = hue.muted)
            }
        }
        item { Column(Modifier.padding(20.dp, 24.dp, 20.dp, 6.dp)) { H2("Nhật ký thực hành"); if (u.journal.isEmpty()) T("Kết quả bạn lưu trong bài học sẽ nằm ở đây.", color = hue.muted) } }
        items(u.journal, key = { it.id }) { j -> Card(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).clip(R20).clickable(role = Role.Button) { go("journal/${j.id}") }) { T(j.title, style = type.labelMedium); T(j.content.take(110), style = type.bodySmall, color = hue.muted) } }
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
                if (!okTime) T("Giờ viết theo dạng 20:00.", style = type.bodySmall, color = hue.err)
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
    var sure by remember { mutableStateOf(false) }
    var text by rememberSaveable(old?.id) { mutableStateOf(old?.content.orEmpty()) }
    val c = LocalContext.current
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        if (sure && old != null) AlertDialog(
            onDismissRequest = { sure = false }, containerColor = hue.card,
            title = { T("Xóa kết quả này?", style = type.titleLarge) }, text = { T("Xóa rồi không lấy lại được.") },
            confirmButton = { Quiet("Xóa") { sure = false; vm.deleteJournal(old.id); back() } }, dismissButton = { Quiet("Giữ lại") { sure = false } },
        )
        TopLine(if (old == null) "Ghi kết quả" else "Kết quả đã lưu", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Field("Tên", title, "ví dụ: Bài Facebook số 2") { title = it }
            Field("Nội dung và ghi chú", text, "Dán kết quả AI đã sửa, hoặc ghi điều bạn rút ra", lines = 8) { text = it }
            if (old != null) { Second("Sao chép nội dung") { c.copy(text) }; Quiet("Xóa kết quả này") { sure = true } }
        }
        Foot { Main("Lưu", enabled = text.isNotBlank()) { vm.saveJournal(JournalRow(old?.id ?: 0, old?.lessonId.orEmpty(), title.trim().ifEmpty { "Kết quả ngày ${dayText(u.today)}" }, text.trim(), old?.createdAt ?: System.currentTimeMillis())); back() } }
    }
}

@Composable
fun ProfileScreen(u: Ui, vm: MainViewModel, go: Go, askNotify: (() -> Unit) -> Unit, privacyAds: (() -> Unit)?, review: (String) -> Boolean) {
    val c = LocalContext.current; val s = u.settings; val hasKey = vm.box.vault.key.collectAsStateWithLifecycle().value != null
    // Bấm dòng phiên bản 5 lần để mở ô nhập mã dành cho người xét duyệt của Google Play.
    var taps by remember { mutableIntStateOf(0) }; var code by remember { mutableStateOf("") }
    if (taps >= 5) AlertDialog(
        onDismissRequest = { taps = 0 }, containerColor = hue.card,
        title = { T("Mã xét duyệt", style = type.titleLarge) }, text = { Field("Review code", code, "") { code = it } },
        confirmButton = { Quiet("OK") { if (review(code)) { taps = 0; code = "" } } }, dismissButton = { Quiet("Đóng") { taps = 0 } },
    )
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.statusBarsPadding().padding(20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                ProductArt(u.industry.id, u.industry.name, Modifier.size(68.dp).clip(R20))
                Column(Modifier.weight(1f)) { H1(u.fill("{san_pham}")); T("${u.industry.name}, ${u.profile.level.lowercase()}", color = hue.muted) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(28.dp)) {
                Card { Row { listOf("${u.xp}" to "điểm", "${u.streak}" to "ngày học liền", "${u.done.size}" to "bài đã xong").forEach { (a, b) -> Column(Modifier.weight(1f)) { T(a, style = type.headlineMedium); T(b, style = type.bodySmall, color = hue.muted) } } } }
                if (u.grant == null) Banner("Nâng cấp PRO", "Bạn đang dùng gói miễn phí. Xem bảng giá", "star") { go("pro") }
                else Card(color = hue.good) { T("PRO đang mở", style = type.titleMedium); T(if (u.grant.forever && u.grant.renews) "Gói trọn đời đã mở, nhưng thuê bao cũ vẫn tự gia hạn. Hãy hủy ở mục Quản lý hoặc hủy thuê bao bên dưới." else if (u.grant.forever) "Gói trọn đời, không cần gia hạn." else if (u.grant.renews) "Google Play tự gia hạn cho đến khi bạn hủy." else "Bạn đã hủy gia hạn. PRO vẫn mở đến hết kỳ đã trả."); if (!u.grant.forever) Second("Đổi sang gói dài hơn") { go("pro") } }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val badges = Habit.badges(u.done, u.learned, u.journal.size)
                    H2("Biển hiệu"); T("Đã treo ${badges.count { it.earned }}/${badges.size}", color = hue.muted)
                    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                        badges.sortedByDescending { it.earned }.forEach { b ->
                            Column(Modifier.width(136.dp).heightIn(min = 138.dp).clip(R20).background(if (b.earned) hue.hero else hue.card).border(1.dp, if (b.earned) hue.hero else hue.line, R20).padding(14.dp), Arrangement.spacedBy(4.dp)) {
                                Ico(b.icon, if (b.earned) Mango else hue.shade, Modifier.padding(bottom = 10.dp), 30.dp)
                                T(b.name, style = type.titleMedium, color = if (b.earned) Color.White else hue.ink); T(if (b.earned) "Đã treo" else b.how, style = type.labelSmall, color = if (b.earned) OnHero else hue.muted)
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    H2("Học tập")
                    Group {
                        Toggle("Nhắc học lúc 20:30", "Tối đa một lần mỗi ngày, bỏ qua nếu bạn đã học", s.reminder) { on -> if (on) askNotify { vm.saveSettings(s.copy(reminder = true)) } else vm.saveSettings(s.copy(reminder = false)) }
                        Line("Gemini trong app", if (hasKey) "Đã nối" else "Chưa nối", lead = "spark") { go("key") }
                        Line("Ngành, sản phẩm, mục tiêu", lead = "shop") { go("setup") }
                        Line("Giao diện", when (s.theme) { "light" -> "Sáng"; "dark" -> "Tối"; else -> "Theo máy" }, lead = "moon", last = true) { vm.saveSettings(s.copy(theme = when (s.theme) { "system" -> "light"; "light" -> "dark"; else -> "system" })) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    H2("Gói và quyền riêng tư")
                    Group {
                        Line("Khôi phục gói đã mua", lead = "refresh") { go("restore") }
                        Line("Quản lý hoặc hủy thuê bao", icon = "open", lead = "card") { c.openUrl("https://play.google.com/store/account/subscriptions?sku=pro&package=${c.packageName}") }
                        if (privacyAds != null) Line("Lựa chọn quảng cáo", lead = "person") { privacyAds() }
                        Line("Quyền riêng tư", lead = "shield") { go("legal/privacy") }; Line("Điều khoản sử dụng", lead = "doc", last = true) { go("legal/terms") }
                    }
                    T("Phiên bản ${BuildConfig.VERSION_NAME}", Modifier.clickable(null, null) { taps++ }.padding(top = 8.dp, bottom = 24.dp), type.bodySmall, hue.muted)
                }
            }
        }
    }
}

@Composable
private fun Toggle(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) = Column {
    Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = set).heightIn(min = 64.dp).padding(18.dp, 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Ico("bell", hue.muted, box = 22.dp); Column(Modifier.weight(1f)) { T(title); T(sub, style = type.bodySmall, color = hue.muted) }; Switch(on, null)
    }
    Rule(Modifier.padding(start = 54.dp))
}
