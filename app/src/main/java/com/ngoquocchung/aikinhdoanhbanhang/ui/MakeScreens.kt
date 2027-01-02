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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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

/** Màn hình chính: đưa ảnh lên, bấm một kiểu, ra kết quả. */
@Composable
fun MakeScreen(u: Ui, vm: MainViewModel, go: Go) {
    val m by vm.making.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    val o = m.options
    var more by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().imePadding()) {
        item { Head("Tạo nội dung bán hàng", "Đưa ảnh lên, bấm một kiểu là ra kết quả") { if (u.grant == null) ProPill(go) } }
        item { Box(Modifier.padding(horizontal = 20.dp)) { PhotoBox(vm, m.photo, u.fill("{san_pham}"), u.industry.id) } }
        if (key == null) item { Box(Modifier.padding(20.dp, 12.dp, 20.dp, 0.dp)) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Banner("Lấy khóa để dùng AI", "Miễn phí, làm một lần. Sao chép khóa xong quay lại là dùng được", "spark") { go("lay-khoa") }
            T("Ảnh và chữ bạn bấm gửi sẽ tới Google để AI xử lý. Đừng gửi thông tin riêng của khách.", style = type.bodySmall, color = hue.muted)
        } } }
        item {
            Column(Modifier.padding(20.dp, 18.dp, 20.dp, 6.dp), Arrangement.spacedBy(12.dp)) {
                H2("Bạn muốn làm gì?")
                Chips(Kind.entries.map { it.label }, m.kind.ordinal) { vm.choose { copy(kind = Kind.entries[it]) } }
                if (m.kind != Kind.TEXT) Choice("Trong hình có") { Chips(Cast.entries.map { it.label }, m.cast.ordinal) { vm.choose { copy(cast = Cast.entries[it]) } } }
                Row(Modifier.fillMaxWidth().clip(R14).background(hue.card).border(1.dp, hue.line, R14).clickable(role = Role.Button) { more = !more }.padding(16.dp, 13.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { T("Tùy chọn thêm", style = type.labelMedium); T(when (m.kind) { Kind.IMAGE -> "Khung ${o.ratio}, bối cảnh ${o.backdrop.ifEmpty { "tự chọn" }.lowercase()}"; Kind.VIDEO -> "${o.seconds} giây, khung ${o.videoRatio}"; Kind.TEXT -> "Giọng ${o.tone.lowercase()}" }, style = type.bodySmall, color = hue.muted) }
                    T(if (more) "Thu gọn" else "Đổi", style = type.labelMedium, color = hue.accent)
                }
                if (more) {
                    when (m.kind) {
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
                H2("Bấm một kiểu để ra kết quả")
            }
        }
        items(Functions.of(m.kind, m.cast).chunked(2), key = { it.first().id }) { pair ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp), Arrangement.spacedBy(10.dp)) {
                pair.forEach { f -> FnCard(f, AccessPolicy.canRun(f, u.grant), Modifier.weight(1f)) { go(vm.run(f)) } }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.padding(20.dp, 14.dp, 20.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
                Banner("Xem thêm công cụ", "Trả lời khách, sàn, livestream, chi phí, kho hàng", "bolt") { go("tools") }
            }
        }
    }
}

@Composable
private fun Choice(label: String, content: @Composable () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { T(label, style = type.bodySmall, color = hue.muted); content() }

@Composable
private fun FnCard(f: Fn, open: Boolean, modifier: Modifier, onClick: () -> Unit) = Row(
    modifier.heightIn(min = 76.dp).clip(R14).background(hue.card).border(1.dp, hue.line, R14).clickable(role = Role.Button, onClick = onClick).padding(12.dp),
    Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
) {
    Ico(when { !open -> "lock"; f.kind == Kind.VIDEO -> "video"; f.kind == Kind.IMAGE -> "camera"; else -> "pen" }, if (open) hue.accent else hue.muted, box = 20.dp)
    T(f.name, Modifier.weight(1f), type.labelMedium)
}

/** Khung ảnh dùng chung cho màn hình Tạo và các công cụ cần ảnh. */
@Composable
fun PhotoBox(vm: MainViewModel, photo: Photo?, product: String, industry: String) {
    val c = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) vm.setPhoto(it) }
    // Mỗi lần chụp ghi vào một tệp mới, tránh lấy nhầm ảnh cũ. Tên tệp phải còn khi máy xoay hoặc app bị tắt nền lúc đang chụp.
    var shot by rememberSaveable { mutableLongStateOf(0L) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) vm.setPhoto(c.shareable("chup-$shot.jpg")) }
    fun snap() {
        File(c.cacheDir, "anh").listFiles()?.filter { it.name.startsWith("chup-") }?.forEach { it.delete() }
        shot = System.currentTimeMillis()
        try { camera.launch(c.shareable("chup-$shot.jpg")) } catch (e: ActivityNotFoundException) { Toast.makeText(c, "Máy không có ứng dụng chụp ảnh", Toast.LENGTH_LONG).show() }
    }
    fun choose() = pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp)).background(hue.hero)) {
        Awning(height = 24.dp)
        Column(Modifier.padding(18.dp), Arrangement.spacedBy(14.dp)) {
            if (photo != null) Image(photo.bitmap.asImageBitmap(), "Ảnh món hàng đã chọn", Modifier.fillMaxWidth().height(230.dp).clip(R14).background(Color.White), contentScale = ContentScale.Fit)
            else Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) { T("Chụp món hàng của bạn", style = type.headlineMedium, color = Color.White); T("Một món, đủ sáng, thấy rõ. Đừng chụp mặt khách.", color = OnHero) }
                ProductArt(industry, product, Modifier.size(84.dp).clip(R20))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Main(if (photo == null) "Chụp ảnh" else "Chụp lại", Modifier.weight(1f), gold = true) { snap() }
                Second(if (photo == null) "Chọn từ máy" else "Đổi ảnh", Modifier.weight(1f)) { choose() }
            }
        }
    }
}

@Composable
fun ResultScreen(vm: MainViewModel, go: Go, back: () -> Unit) {
    val c = LocalContext.current
    val w by vm.work.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    var saved by rememberSaveable(w.id) { mutableLongStateOf(0L) }
    val made = w.made
    LaunchedEffect(key != null, w.id) { if (key != null) vm.carryOn().let { if (it.isNotEmpty()) go(it) } }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(w.name.ifEmpty { "Kết quả" }, back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
            w.photo?.let { Image(it.bitmap.asImageBitmap(), "Ảnh món hàng", Modifier.fillMaxWidth().height(190.dp).clip(R20).background(Color.White), contentScale = ContentScale.Fit) }
            if (w.id == 0L) T("Kết quả này đã đóng. Quay lại và bấm một kiểu để làm mới.", color = hue.muted)
            if (w.busy) Card { Wait("Đang phân tích ảnh và viết prompt...") }
            w.error?.let { e ->
                Card(color = hue.bad) { T(e.text); Trace(vm) }
                if (e.needsKey) Second("Mở phần khóa dùng AI") { go("key") }
                Second("Thử lại") { vm.again() }; Second("Dùng prompt dựng sẵn") { vm.useReady() }
            }
            if (made != null && !w.busy && w.error == null) {
                if (made.meaning.isNotBlank()) Card(color = hue.good) { T("Kết quả sẽ là", style = type.titleMedium); T(made.meaning) }
                Card {
                    T("Prompt của bạn", style = type.titleMedium)
                    SelectionContainer { T(made.prompt, style = type.bodyMedium) }
                    if (made.tip.isNotBlank()) T("Mẹo: ${made.tip}", style = type.bodySmall, color = hue.muted)
                }
                if (w.request.isEmpty() && w.kind != Kind.TEXT) Card(color = hue.tip) {
                    T(if (key == null) "Đây là prompt dựng sẵn, AI chưa nhìn ảnh. Lấy khóa để dùng AI, miễn phí, thì prompt sẽ tả đúng màu, chất liệu, chi tiết món của bạn." else if (w.photo == null) "Đây là prompt dựng sẵn vì chưa có ảnh. Chụp món hàng trước thì AI tả đúng món của bạn." else "Đây là prompt dựng sẵn, chưa dựa vào ảnh.")
                    if (key == null) Second("Lấy khóa để dùng AI") { go("lay-khoa") }
                }
                Card(color = hue.tip) {
                    T(if (w.kind == Kind.VIDEO) "Làm ra video" else if (w.kind == Kind.IMAGE) "Làm ra ảnh" else "Lấy kết quả", style = type.titleMedium)
                    T(when (w.kind) {
                        Kind.VIDEO -> "1. Bấm Chép và mở Google Flow, đăng nhập Gmail.\n2. Tạo dự án, chọn Video, thêm đúng ảnh món hàng.\n3. Chọn ${w.seconds} giây, khung ${w.ratio}, số bản là 1.\n4. Dán prompt, bấm tạo. Xong thì tải xuống trong Flow."
                        Kind.IMAGE -> "1. Bấm gửi, ${if (w.photo != null) "ảnh và prompt đi" else "prompt được chép"} sang ứng dụng bạn chọn.\n2. Chưa thấy chữ thì chạm giữ ô nhắn rồi bấm Dán, prompt đã chép sẵn.${if (w.photo == null) " Nhớ đính kèm ảnh món hàng." else ""}\n3. Gửi đi, chờ ảnh hiện ra rồi lưu về máy."
                        Kind.TEXT -> "1. Bấm gửi sang ứng dụng bạn chọn.\n2. Chưa thấy chữ thì chạm giữ ô nhắn rồi bấm Dán.\n3. Có khóa dùng AI thì lần sau ra kết quả ngay tại đây."
                    })
                    if (w.kind == Kind.VIDEO) T("Flow tặng 50 credit miễn phí mỗi ngày, bản Veo Lite tốn 10 credit một video, tối đa 8 giây. Video 10 giây cần chọn Omni Flash. Google có thể đổi, nên xem số credit trước khi bấm tạo.", style = type.bodySmall, color = hue.muted)
                    if (w.kind != Kind.TEXT) T("Khi đăng, nhớ bật nhãn nội dung do AI tạo.", style = type.bodySmall, color = hue.muted)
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
