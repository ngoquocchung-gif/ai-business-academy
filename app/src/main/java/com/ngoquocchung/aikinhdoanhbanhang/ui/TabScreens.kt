package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.foundation.Canvas
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import com.ngoquocchung.aikinhdoanhbanhang.core.Need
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
import androidx.compose.material3.CircularProgressIndicator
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
import com.ngoquocchung.aikinhdoanhbanhang.core.AiTools
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.Blanks
import com.ngoquocchung.aikinhdoanhbanhang.core.Kind
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptLibrary
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import com.ngoquocchung.aikinhdoanhbanhang.data.ScheduleRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

typealias Go = (String) -> Unit

@Composable
fun ProPill(go: Go) = Row(Modifier.padding(start = 10.dp).heightIn(min = 48.dp).clip(Pill).clickable(role = Role.Button) { go("pro") }.padding(vertical = 6.dp).clip(Pill).background(Mango).padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    Ico("star", Night, box = 16.dp, filled = true); T("Mua PRO", style = type.labelMedium, color = Night)
}

/** Kho công cụ. Mở ra chỉ thấy các nhóm việc; chọn nhóm rồi mới thấy từng việc, việc nào cũng ghi rõ nhận được gì. */
@Composable
fun ToolsScreen(u: Ui, vm: MainViewModel, go: Go) {
    LaunchedEffect(u.grant) { vm.loadProPrompts() }
    val all = u.tools
    var open by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableStateOf("") }
    var find by rememberSaveable { mutableStateOf("") }
    val need = Need.entries.firstOrNull { it.id == open }
    val tabs = remember(all.size, open, u.industry.id) { need?.let { PromptLibrary.tabs(all, it, u.industry.id) }.orEmpty() }
    val t = tab.takeIf { it in tabs } ?: tabs.firstOrNull().orEmpty()
    val shown = remember(all.size, u.industry.id, u.favorites, open, t, find) {
        when { find.isNotBlank() -> PromptLibrary.pick(all, PromptLibrary.ALL, u.industry.id, u.favorites, find); need != null -> PromptLibrary.ofNeed(all, need, t, u.industry.id); else -> PromptLibrary.pick(all, PromptLibrary.FAVORITE, u.industry.id, u.favorites, "") }
    }
    val list = rememberLazyListState()
    LaunchedEffect(open, t) { list.scrollToItem(0) }
    BackHandler(need != null || find.isNotEmpty()) { if (find.isNotEmpty()) find = "" else open = "" }
    LazyColumn(Modifier.fillMaxSize(), list) {
        item {
            if (need == null || find.isNotBlank()) Head(if (find.isBlank()) "Bạn đang cần gì?" else "Kết quả tìm", if (find.isBlank()) "Chọn một việc, app làm phần còn lại" else "${shown.size} việc khớp") { if (u.grant == null) ProPill(go) }
            else Row(Modifier.statusBarsPadding().padding(8.dp, 16.dp, 20.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) { IconBtn("back", "Về các nhóm việc") { open = "" }; Column(Modifier.weight(1f)) { H1(need.label); T(need.hint, color = hue.muted) } }
        }
        item { Box(Modifier.padding(20.dp, 0.dp, 20.dp, 12.dp)) { Field("Tìm việc cần làm", find, "ví dụ: khách chê đắt, đổi nền", icon = "search") { find = it } } }
        if (need == null && find.isBlank()) {
            items(Need.entries.chunked(2), key = { it.first().id }) { pair ->
                Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
                    pair.forEach { n ->
                        Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 124.dp).clip(R20).background(hue.tones[n.ordinal % hue.tones.size].first).clickable(role = Role.Button) { tab = ""; open = n.id }.padding(16.dp), Arrangement.spacedBy(6.dp)) {
                            Ico(n.icon, hue.tones[n.ordinal % hue.tones.size].second, box = 34.dp); T(n.label, Modifier.padding(top = 4.dp), type.titleMedium); T(n.hint, style = type.bodySmall)
                        }
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
            if (shown.isNotEmpty()) item { H2("Việc bạn đã ghim", Modifier.padding(20.dp, 18.dp, 20.dp, 6.dp)) }
        } else if (find.isBlank() && tabs.size > 1) item { Box(Modifier.padding(20.dp, 0.dp, 20.dp, 8.dp)) { Chips(tabs, tabs.indexOf(t)) { tab = tabs[it] } } }
        if (shown.isEmpty() && (need != null || find.isNotBlank())) item { T("Chưa có việc nào khớp. Thử từ ngắn hơn.", Modifier.padding(20.dp), color = hue.muted) }
        items(shown, key = { it.id }) { p ->
            val on = p.id in u.favorites
            Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp).fillMaxWidth().clip(R20).background(hue.card).border(1.dp, hue.line, R20).clickable(role = Role.Button) { go("tool/${p.id}") }.padding(16.dp, 14.dp, 6.dp, 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Ico(Need.entries.firstOrNull { it.id == p.need }?.icon ?: "pen", hue.accent, box = 22.dp)
                Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                    T(p.title, style = type.titleMedium); T(u.fill(p.gives), style = type.bodySmall, color = hue.muted)
                    if (p.industry.isNotEmpty() && p.industry != u.industry.id) T("Ngành ${u.industries.firstOrNull { it.id == p.industry }?.name?.lowercase() ?: "khác"}", style = type.labelSmall, color = hue.accent)
                }
                IconBtn("heart", if (on) "Bỏ ghim" else "Ghim việc này", if (on) Pink else hue.muted, on) { vm.toggleFavorite(p.id) }
            }
        }
        if (u.grant == null) item { Box(Modifier.padding(20.dp)) { Second("Mở PRO để có hơn 2.000 công cụ") { go("pro") } } }
        item { Box(Modifier.height(20.dp)) }
    }
}

@Composable
fun ToolScreen(u: Ui, vm: MainViewModel, id: String, go: Go, back: () -> Unit) {
    LaunchedEffect(u.grant) { vm.loadProPrompts() }
    val m by vm.making.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    val p = u.tools.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine(p?.title ?: "Công cụ", back)
        if (p == null) { T(if (u.grant == null) "Công cụ này cần gói PRO." else "Đang mở công cụ...", Modifier.padding(20.dp)); return@Column }
        val text = u.fill(p.template); val kind = AiTools.kindOf(p.template); val slots = remember(text) { Blanks.slots(text) }
        var values by rememberSaveable(id, slots.size) { mutableStateOf(ArrayList(List(slots.size) { "" })) }
        var peek by rememberSaveable(id) { mutableStateOf(false) }
        val wantsPhoto = kind != Kind.TEXT || AiTools.readsPhoto(p.template)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            if (p.gives.isNotEmpty()) Card(color = hue.good) {
                T("Bạn sẽ nhận được", style = type.titleMedium); T(p.gives)
                if (kind == Kind.IMAGE || kind == Kind.VIDEO) T("App soạn sẵn lời yêu cầu, rồi bạn gửi sang ${if (kind == Kind.VIDEO) "Google Flow để ra video" else "ChatGPT hoặc Gemini để ra ảnh"}.", style = type.bodySmall, color = hue.muted)
            }
            if (p.sample.isNotEmpty()) Card { T("Ví dụ kết quả của một shop áo", style = type.titleMedium); T(p.sample); T("Số liệu chỉ để minh họa.", style = type.bodySmall, color = hue.muted) }
            if (wantsPhoto) PhotoBox(vm, m.photo, u.fill("{san_pham}"), u.industry.id)
            if ("{san_pham}" in p.template) Row(Modifier.fillMaxWidth().clip(R14).background(hue.good).clickable(role = Role.Button) { go("setup") }.padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Ico("shop", hue.accent, box = 20.dp); Column(Modifier.weight(1f)) { T(u.fill("{san_pham}"), style = type.labelMedium); T("Bấm để đổi món, giá, ưu điểm", style = type.bodySmall, color = hue.muted) }; Ico("pen", hue.muted, box = 18.dp)
            }
            if (slots.isNotEmpty()) T("Điền vài ô cho đúng việc của bạn. Ô nào chưa có thì bỏ trống.", color = hue.muted)
            slots.forEach { b -> Field(b.label, values[b.at], b.hint, lines = if (b.hint.startsWith("Dán")) 3 else 1) { v -> values = ArrayList(values).also { it[b.at] = v } } }
            Quiet(if (peek) "Ẩn câu lệnh" else "Xem câu lệnh") { peek = !peek }
            if (peek) Card { T(Blanks.fill(text, values), style = type.bodySmall) }
        }
        Foot { Main(if (kind == Kind.TEXT && key == null) "Tạo câu lệnh" else "Ra kết quả") { go(vm.run(p, Blanks.fill(text, values))) } }
    }
}

private val dm = DateTimeFormatter.ofPattern("d/M")
fun dayText(day: Long): String = LocalDate.ofEpochDay(day).format(dm)
private val week = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

@Composable
fun PracticeScreen(u: Ui, vm: MainViewModel, go: Go) {
    val mon = LocalDate.ofEpochDay(u.today).let { it.minusDays((it.dayOfWeek.value - 1).toLong()).toEpochDay() }
    var day by rememberSaveable(u.today) { mutableStateOf(u.today) }
    // Tuần đang xem trong lịch: 0 là tuần này, 1 là tuần sau.
    var shift by rememberSaveable(u.today) { mutableIntStateOf(0) }
    val shown = mon + shift * 7L
    fun turn(by: Int) { shift += by; day = if (shift == 0) u.today else mon + shift * 7L }
    var edit by remember { mutableStateOf<ScheduleRow?>(null) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Head("Lịch đăng và bài đã lưu", "Xếp ngày đăng, lấy lại bài đã làm")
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
        item { Column(Modifier.padding(20.dp, 24.dp, 20.dp, 6.dp)) { H2("Bài đã lưu"); if (u.journal.isEmpty()) T("Bấm Lưu lại ở một kết quả thì bài nằm ở đây.", color = hue.muted); Second("Ghi tay một bài") { go("journal/0") } } }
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
    // Android vừa dựng lại app thì nhật ký đọc xong sau màn hình này một chút. Chưa đọc xong mà mở thì sẽ thấy ô trống.
    if (id != 0L && !u.journalReady) { Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    val old = remember(id) { u.journal.firstOrNull { it.id == id } }
    var title by rememberSaveable(old?.id) { mutableStateOf(old?.title.orEmpty()) }
    var sure by remember { mutableStateOf(false) }
    var text by rememberSaveable(old?.id) { mutableStateOf(old?.content.orEmpty()) }
    val c = LocalContext.current
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        if (sure && old != null) AlertDialog(
            onDismissRequest = { sure = false }, containerColor = hue.card,
            title = { T("Xóa bài này?", style = type.titleLarge) }, text = { T("Xóa rồi không lấy lại được.") },
            confirmButton = { Quiet("Xóa") { sure = false; vm.deleteJournal(old.id); back() } }, dismissButton = { Quiet("Giữ lại") { sure = false } },
        )
        TopLine(if (old == null) "Ghi một bài" else "Bài đã lưu", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Field("Tên", title, "ví dụ: Bài Facebook số 2") { title = it }
            Field("Nội dung và ghi chú", text, "Dán hoặc gõ nội dung", lines = 8) { text = it }
            if (old != null) { Second("Sao chép nội dung") { c.copy(text) }; Quiet("Xóa bài này") { sure = true } }
        }
        Foot { Main("Lưu", enabled = text.isNotBlank()) { vm.saveJournal(JournalRow(old?.id ?: 0, "", title.trim().ifEmpty { "Bài ngày ${dayText(u.today)}" }, text.trim(), old?.createdAt ?: System.currentTimeMillis())); back() } }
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
                Column(Modifier.weight(1f)) { H1(u.fill("{san_pham}")); T(u.industry.name, color = hue.muted) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(28.dp)) {
                if (u.grant == null) Banner("Nâng cấp PRO", "Bạn đang dùng gói miễn phí. Xem bảng giá", "star") { go("pro") }
                else Card(color = hue.good) { T("PRO đang mở", style = type.titleMedium); T(if (u.grant.forever && u.grant.renews) "Gói trọn đời đã mở, nhưng thuê bao cũ vẫn tự gia hạn. Hãy hủy ở mục Quản lý hoặc hủy thuê bao bên dưới." else if (u.grant.forever) "Gói trọn đời, không cần gia hạn." else if (u.grant.renews) "Google Play tự gia hạn cho đến khi bạn hủy." else "Bạn đã hủy gia hạn. PRO vẫn mở đến hết kỳ đã trả."); if (!u.grant.forever) Second("Đổi sang gói dài hơn") { go("pro") } }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    H2("Cài đặt")
                    Group {
                        Toggle("Nhắc lịch đăng lúc 8:00", "Chỉ nhắc ngày có nội dung cần đăng", s.reminder) { on -> if (on) askNotify { vm.saveSettings(s.copy(reminder = true)) } else vm.saveSettings(s.copy(reminder = false)) }
                        Line("Khóa dùng AI", if (hasKey) "Đã có" else "Chưa có", lead = "spark") { go("key") }
                        Line("Ngành, sản phẩm, giá, ưu điểm", lead = "shop") { go("setup") }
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
                    T("Phiên bản ${BuildConfig.VERSION_NAME}${if (BuildConfig.OPEN_PRO) ", bản dùng thử mở sẵn PRO" else ""}", Modifier.clickable(null, null) { taps++ }.padding(top = 8.dp, bottom = 24.dp), type.bodySmall, hue.muted)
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
