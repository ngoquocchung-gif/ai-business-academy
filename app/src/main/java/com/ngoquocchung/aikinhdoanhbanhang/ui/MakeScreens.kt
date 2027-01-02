package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.Cast
import com.ngoquocchung.aikinhdoanhbanhang.core.Fn
import com.ngoquocchung.aikinhdoanhbanhang.core.Functions
import com.ngoquocchung.aikinhdoanhbanhang.core.Kind
import com.ngoquocchung.aikinhdoanhbanhang.data.Photo
import java.io.File

/** Vài kiểu hay cần, bấm là ra luôn khỏi phải chọn. */
private val quick = listOf("anh_nen_trang", "bai_facebook", "anh_nang_som", "video_xoay", "bai_tiktok")

/** Màn hình đầu: chụp món hàng, rồi chọn một trong bốn việc. */
@Composable
fun HomeScreen(u: Ui, vm: MainViewModel, go: Go) {
    val m by vm.making.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.fillMaxWidth().clip(HeadShape).background(hue.hero).statusBarsPadding()) {
                Awning(height = 26.dp)
                Row(Modifier.fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 0.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(R14).clickable(role = Role.Button) { go("info") }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Ico("shop", Mango, box = 20.dp); T("Đang bán: ${u.fill("{san_pham}")}", Modifier.weight(1f, false), type.labelMedium, Color.White); Ico("pen", OnHero, box = 15.dp)
                    }
                    if (u.grant == null) ProPill(go)
                }
                PhotoBox(vm, m.photo, u.fill("{san_pham}"), u.industry.id, bare = true)
            }
        }
        if (key == null) item { Box(Modifier.padding(20.dp, 14.dp, 20.dp, 0.dp)) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Banner("Lấy khóa để dùng AI", "Miễn phí. Sao chép khóa xong quay lại là dùng được", "spark", light = true) { go("lay-khoa") }
            T("Nội dung bạn gửi sẽ tới Google. Đừng gửi thông tin riêng của khách.", style = type.bodySmall, color = hue.muted)
        } } }
        item { H2("Bạn muốn làm gì?", Modifier.padding(20.dp, 20.dp, 20.dp, 6.dp)) }
        items(Job.entries.chunked(2), key = { it.first().name }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 7.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(14.dp)) {
                pair.forEach { j ->
                    Column(Modifier.weight(1f).fillMaxHeight().clip(R20).background(j.back).clickable(role = Role.Button) { go(j.route) }) {
                        Scene(u.scene(j.scene), u.industry.id, Modifier.fillMaxWidth().aspectRatio(1.45f))
                        Column(Modifier.padding(14.dp, 11.dp, 10.dp, 14.dp)) { T(j.label, style = type.titleLarge, color = j.ink); T(j.sub, style = type.bodySmall, color = j.ink) }
                    }
                }
            }
        }
        item { Column(Modifier.padding(20.dp, 20.dp, 20.dp, 8.dp)) { H2("Làm nhanh"); T("Bấm một cái là ra, khỏi phải chọn.", style = type.bodySmall, color = hue.muted) } }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                quick.mapNotNull { id -> Functions.all.firstOrNull { it.id == id } }.forEach { f -> FnCard(f, u.scene(f.id), u.industry.id, AccessPolicy.canRun(f, u.grant), Modifier.width(156.dp).fillMaxHeight()) { go(vm.run(f)) } }
            }
        }
        item { Box(Modifier.padding(20.dp, 20.dp, 20.dp, 24.dp)) { Banner("Trả lời khách, tính giá, lo kho", "Hơn 2.000 công cụ khác cho shop", "bolt") { go("tools") } } }
    }
}

/** Chọn một kiểu trong tờ mẫu của việc đang làm. */
@Composable
fun MakeScreen(u: Ui, vm: MainViewModel, kind: Kind, go: Go, back: () -> Unit) {
    val m by vm.making.collectAsStateWithLifecycle()
    val o = m.options; val job = Job.valueOf(kind.name)
    LaunchedEffect(kind) { vm.choose { copy(kind = kind) } }
    var more by rememberSaveable { mutableStateOf(false) }
    val photo = rememberPhotoPick(vm)
    LazyColumn(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        item {
            ColorHead(kind.label, "", job, back) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(R20).background(hue.card).padding(10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    val p = m.photo
                    if (p != null) Image(p.bitmap.asImageBitmap(), "Ảnh đang dùng", Modifier.size(64.dp).clip(R12).background(Color.White), contentScale = ContentScale.Crop)
                    else ProductArt(u.industry.id, u.fill("{san_pham}"), Modifier.size(64.dp).clip(R12))
                    Column(Modifier.weight(1f)) { T(u.fill("{san_pham}"), style = type.titleMedium); T(if (p != null) "Dùng ảnh này" else "Chưa có ảnh, nên chụp trước", style = type.bodySmall, color = hue.muted) }
                    Box(Modifier.heightIn(min = 48.dp).clip(Pill).background(hue.good).clickable(role = Role.Button) { photo.snap() }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { T(if (p != null) "Chụp lại" else "Chụp ngay", style = type.labelMedium, color = hue.accent) }
                }
            }
        }
        item {
            Column(Modifier.padding(20.dp, 16.dp, 20.dp, 6.dp), Arrangement.spacedBy(10.dp)) {
                if (kind != Kind.TEXT) Chips(Cast.entries.map { it.label }, m.cast.ordinal) { vm.choose { copy(cast = Cast.entries[it]) } }
                if (kind == Kind.TEXT) InfoRow(u, go)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R14).clickable(role = Role.Button) { more = !more }.padding(horizontal = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    T("Tùy chọn thêm", style = type.labelMedium); T(when (kind) { Kind.IMAGE -> "Khung ${o.ratio}, bối cảnh ${o.backdrop.ifEmpty { "tự chọn" }.lowercase()}"; Kind.VIDEO -> "${o.seconds} giây, khung ${o.videoRatio}"; Kind.TEXT -> "Giọng ${o.tone.lowercase()}" }, Modifier.weight(1f), type.bodySmall, hue.muted)
                    T(if (more) "Thu gọn" else "Đổi", style = type.labelMedium, color = hue.accent)
                }
                if (more) {
                    when (kind) {
                        Kind.IMAGE -> {
                            Choice("Khung ảnh") { Chips(Functions.ratios, Functions.ratios.indexOf(o.ratio)) { vm.choose { copy(options = o.copy(ratio = Functions.ratios[it])) } } }
                            Choice("Bối cảnh") { Chips(Functions.backdrops, Functions.backdrops.indexOf(o.backdrop).coerceAtLeast(0)) { vm.choose { copy(options = o.copy(backdrop = if (it == 0) "" else Functions.backdrops[it])) } } }
                        }
                        Kind.VIDEO -> {
                            Choice("Thời lượng") { Chips(Functions.seconds.map { "$it giây" }, Functions.seconds.indexOf(o.seconds)) { vm.choose { copy(options = o.copy(seconds = Functions.seconds[it])) } } }
                            Choice("Khung video") { Chips(listOf("Dọc 9:16", "Ngang 16:9"), Functions.videoRatios.indexOf(o.videoRatio)) { vm.choose { copy(options = o.copy(videoRatio = Functions.videoRatios[it])) } } }
                        }
                        Kind.TEXT -> Choice("Giọng viết") { Chips(Functions.tones, Functions.tones.indexOf(o.tone)) { vm.choose { copy(options = o.copy(tone = Functions.tones[it])) } } }
                    }
                    Field("Ý muốn thêm (không bắt buộc)", o.note, "ví dụ: tông màu pastel, đang giảm 10%") { vm.choose { copy(options = o.copy(note = it)) } }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { H2("Bấm một kiểu để ra kết quả"); if (kind != Kind.TEXT) T("Tranh chỉ minh họa. Kết quả dùng đúng món của bạn.", style = type.bodySmall, color = hue.muted) }
            }
        }
        items(Functions.of(kind, m.cast).chunked(2), key = { it.first().id }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 7.dp).height(IntrinsicSize.Min), Arrangement.spacedBy(14.dp)) {
                pair.forEach { f -> FnCard(f, u.scene(f.id), u.industry.id, AccessPolicy.canRun(f, u.grant), Modifier.weight(1f).fillMaxHeight()) { go(vm.run(f)) } }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
        item { Box(Modifier.height(28.dp)) }
    }
}

@Composable
private fun Choice(label: String, content: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { T(label, style = type.bodySmall, color = hue.muted); content() }

/** Một kiểu trong tờ mẫu: nhìn tranh là biết kết quả sẽ ra sao. */
@Composable
private fun FnCard(f: Fn, scene: List<String>, industry: String, open: Boolean, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.clip(R20).background(hue.card).border(1.dp, hue.line, R20).clickable(role = Role.Button, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(hue.sunk)) {
            if (scene.isNotEmpty()) Scene(scene, industry, Modifier.fillMaxSize())
            if (f.kind == Kind.VIDEO) Box(Modifier.align(Alignment.BottomStart).padding(8.dp).size(28.dp).clip(Pill).background(Night), contentAlignment = Alignment.Center) { Ico("play", Color.White, box = 14.dp, filled = true) }
            if (!open) Row(Modifier.align(Alignment.TopEnd).padding(8.dp).clip(Pill).background(Mango).padding(8.dp, 4.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ico("lock", Night, box = 12.dp); T("PRO", style = type.labelSmall, color = Night) }
        }
        T(f.name, Modifier.padding(12.dp, 10.dp, 12.dp, 12.dp), type.labelMedium)
    }

/** Ảnh người bán đưa vào và kiểu sắp làm ra, đặt cạnh nhau. */
@Composable
private fun Showing(photo: Photo?, scene: List<String>, industry: String) {
    if (photo == null && scene.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(if (photo != null && scene.isNotEmpty()) 150.dp else 190.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (photo != null) Image(photo.bitmap.asImageBitmap(), "Ảnh món hàng", Modifier.weight(1f).fillMaxHeight().clip(R20).background(Color.White), contentScale = ContentScale.Fit)
        if (photo != null && scene.isNotEmpty()) Ico("next", hue.accent, box = 22.dp)
        if (scene.isNotEmpty()) Scene(scene, industry, Modifier.weight(1f).fillMaxHeight().clip(R20))
    }
}

class PhotoPick(val snap: () -> Unit, val choose: () -> Unit)

/** Chụp hoặc chọn ảnh món hàng, dùng chung cho mọi màn hình cần ảnh. */
@Composable
fun rememberPhotoPick(vm: MainViewModel): PhotoPick {
    val c = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) vm.setPhoto(it) }
    // Mỗi lần chụp ghi vào một tệp mới, tránh lấy nhầm ảnh cũ. Tên tệp phải còn khi máy xoay hoặc app bị tắt nền lúc đang chụp.
    var shot by rememberSaveable { mutableLongStateOf(0L) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) vm.setPhoto(c.shareable("chup-$shot.jpg")) }
    return PhotoPick({
        File(c.cacheDir, "anh").listFiles()?.filter { it.name.startsWith("chup-") }?.forEach { it.delete() }
        shot = System.currentTimeMillis()
        try { camera.launch(c.shareable("chup-$shot.jpg")) } catch (e: ActivityNotFoundException) { Toast.makeText(c, "Máy không có ứng dụng chụp ảnh", Toast.LENGTH_LONG).show() }
    }, { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
}

/** Khung ảnh. [bare] là khi đã nằm sẵn trong đầu trang có mái hiên. */
@Composable
fun PhotoBox(vm: MainViewModel, photo: Photo?, product: String, industry: String, bare: Boolean = false) {
    val take = rememberPhotoPick(vm); val snap = take.snap; val choose = take.choose
    Column(if (bare) Modifier.fillMaxWidth().padding(6.dp, 0.dp, 6.dp, 8.dp) else Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp)).background(hue.hero)) {
        if (!bare) Awning(height = 24.dp)
        if (photo != null) Row(Modifier.padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Image(photo.bitmap.asImageBitmap(), "Ảnh món hàng đã chọn", Modifier.weight(1f).height(128.dp).clip(R14).background(Color.White), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) { Main("Chụp lại", gold = true) { snap() }; Second("Đổi ảnh") { choose() } }
        }
        else Column(Modifier.padding(16.dp, 14.dp), Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { T("Chụp món hàng của bạn", style = if (bare) type.headlineMedium else type.titleLarge, color = Color.White); T("Một món, đủ sáng, thấy rõ. Đừng chụp mặt khách.", color = OnHero) }
                ProductArt(industry, product, Modifier.size(if (bare) 88.dp else 68.dp).clip(R20))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Main("Chụp ảnh", Modifier.weight(1f), gold = true) { snap() }
                Second("Chọn từ máy", Modifier.weight(1f)) { choose() }
            }
        }
    }
}

@Composable
fun ResultScreen(u: Ui, vm: MainViewModel, go: Go, back: () -> Unit) {
    val c = LocalContext.current
    val w by vm.work.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    var saved by rememberSaveable(w.id) { mutableLongStateOf(0L) }
    var all by rememberSaveable(w.id) { mutableStateOf(false) }
    val made = w.made
    LaunchedEffect(key != null, w.id) { if (key != null) vm.carryOn().let { if (it.isNotEmpty()) go(it) } }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(w.name.ifEmpty { "Kết quả" }, back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
            Showing(w.photo, u.scene(w.scene), u.industry.id)
            if (w.id == 0L) T("Kết quả này đã đóng. Quay lại và bấm một kiểu để làm mới.", color = hue.muted)
            if (w.busy) Card { Wait("Đang phân tích ảnh và viết prompt...") }
            w.error?.let { e ->
                Card(color = hue.bad) { T(e.text); Trace(vm) }
                if (e.needsKey) Second("Mở phần khóa dùng AI") { go("key") }
                Second("Thử lại") { vm.again() }; Second("Dùng prompt dựng sẵn") { vm.useReady() }
            }
            if (made != null && !w.busy && w.error == null) {
                if (made.meaning.isNotBlank()) Card(color = hue.good) { T("Kết quả sẽ là", style = type.titleMedium); T(made.meaning) }
                FillCard(u.industry.id, made.prompt) { a, b, c2 -> vm.fillInfo(a, b, c2) }
                if (w.request.isEmpty() && w.kind != Kind.TEXT) Card(color = hue.tip) {
                    T(if (key == null) "Đây là prompt dựng sẵn, AI chưa nhìn ảnh. Lấy khóa để dùng AI, miễn phí, thì prompt sẽ tả đúng màu, chất liệu, chi tiết món của bạn." else if (w.photo == null) "Đây là prompt dựng sẵn vì chưa có ảnh. Chụp món hàng trước thì AI tả đúng món của bạn." else "Đây là prompt dựng sẵn, chưa dựa vào ảnh.")
                    if (key == null) Second("Lấy khóa để dùng AI") { go("lay-khoa") }
                }
                Card {
                    T(if (w.kind == Kind.VIDEO) "Làm ra video" else if (w.kind == Kind.IMAGE) "Làm ra ảnh" else "Lấy kết quả", Modifier.padding(bottom = 6.dp), type.titleLarge)
                    Todo(when (w.kind) {
                        Kind.VIDEO -> listOf("Bấm Chép và mở Google Flow, đăng nhập Gmail.", "Tạo dự án, chọn Video, thêm đúng ảnh món hàng.", "Chọn ${w.seconds} giây, khung ${w.ratio}, số bản là 1.", "Dán prompt, bấm tạo. Xong thì tải xuống trong Flow.")
                        Kind.IMAGE -> listOf("Bấm gửi, ${if (w.photo != null) "ảnh và prompt đi" else "prompt được chép"} sang ứng dụng bạn chọn.", "Chưa thấy chữ thì chạm giữ ô nhắn rồi bấm Dán, prompt đã chép sẵn.${if (w.photo == null) " Nhớ đính kèm ảnh món hàng." else ""}", "Gửi đi, chờ ảnh hiện ra rồi lưu về máy.")
                        Kind.TEXT -> listOf("Bấm gửi sang ứng dụng bạn chọn.", "Chưa thấy chữ thì chạm giữ ô nhắn rồi bấm Dán.", "Có khóa dùng AI thì lần sau ra kết quả ngay tại đây.")
                    })
                    if (w.kind == Kind.VIDEO) T("Flow tặng 50 credit miễn phí mỗi ngày, bản Veo Lite tốn 10 credit một video, tối đa 8 giây. Video 10 giây cần chọn Omni Flash. Google có thể đổi, nên xem số credit trước khi bấm tạo.", style = type.bodySmall, color = hue.muted)
                    if (w.kind != Kind.TEXT) T("Khi đăng, nhớ bật nhãn nội dung do AI tạo.", style = type.bodySmall, color = hue.muted)
                }
                Card(Modifier.clickable(role = Role.Button) { all = !all }) {
                    T("Prompt của bạn", style = type.titleMedium)
                    if (all) SelectionContainer { T(made.prompt) } else Text(made.prompt, color = hue.ink, style = type.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    T(if (all) "Thu gọn" else "Xem hết", style = type.labelMedium, color = hue.accent)
                    if (made.tip.isNotBlank()) T("Mẹo: ${made.tip}", style = type.bodySmall, color = hue.muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (w.request.isNotEmpty()) Second("Viết bản khác", Modifier.weight(1f)) { vm.again() }
                    Second(if (saved == w.id && w.id != 0L) "Đã lưu" else "Lưu lại", Modifier.weight(1f)) { if (saved != w.id) { saved = w.id; vm.saveResult(w.name, made.prompt) } }
                }
                if (w.request.isNotEmpty()) Quiet("Báo nội dung không phù hợp") { c.reportAi(made.prompt) }
            }
        }
        if (made != null && !w.busy && w.error == null) Foot {
            if (w.kind == Kind.VIDEO) {
                Main("Chép và mở Google Flow") { c.copy(made.prompt); c.openUrl(toolOf("flow").url) }
                Second("Sao chép prompt") { c.copy(made.prompt) }
            } else {
                Main("Gửi sang ChatGPT") { c.sendTo("com.openai.chatgpt", toolOf("chatgpt").url, w.photo, made.prompt) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Second("Gửi sang Gemini", Modifier.weight(1f)) { c.sendTo("com.google.android.apps.bard", toolOf("gemini").url, w.photo, made.prompt) }
                    Second("Sao chép", Modifier.weight(1f)) { c.copy(made.prompt) }
                }
            }
        }
    }
}

@Composable
fun Wait(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); T(text, Modifier.weight(1f)) }

/** Tệp trong thư mục tạm mà ứng dụng khác được phép đọc khi ta gửi cho họ. */
private fun Context.shareable(name: String): Uri {
    val dir = File(cacheDir, "anh").apply { mkdirs() }
    return FileProvider.getUriForFile(this, "$packageName.tep", File(dir, name))
}

/** Gửi ảnh kèm prompt sang ứng dụng AI. Prompt luôn được chép sẵn, vì có ứng dụng chỉ nhận ảnh mà bỏ phần chữ. */
private fun Context.sendTo(app: String, url: String, photo: Photo?, prompt: String) {
    copy(prompt)
    val i = Intent(Intent.ACTION_SEND).setPackage(app).putExtra(Intent.EXTRA_TEXT, prompt)
    if (photo != null) {
        val uri = shareable("san-pham.jpg"); File(File(cacheDir, "anh"), "san-pham.jpg").writeBytes(photo.jpeg)
        i.setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).clipData = ClipData.newRawUri("", uri)
    } else i.setType("text/plain")
    // Máy chưa cài ứng dụng đó thì mở trang web, prompt đã nằm sẵn trong bộ nhớ tạm.
    try { startActivity(i) } catch (e: ActivityNotFoundException) { Toast.makeText(this, "Đã chép prompt. Mở trang web, dán prompt và thêm ảnh.", Toast.LENGTH_LONG).show(); openUrl(url) }
}
