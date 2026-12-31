package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import kotlinx.coroutines.delay

private val blank = Regex("\\[[^\\]\\n]{1,80}\\]")

/** Người dùng tự dán API key Gemini của mình. Chưa có key thì mọi phần khác của app vẫn dùng bình thường. */
@Composable
fun KeyScreen(vm: MainViewModel, back: () -> Unit) {
    val c = LocalContext.current
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    val state by vm.keyState.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.clearKeyState() }
    LaunchedEffect(key) { if (key != null) text = "" }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Nối Gemini", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
            if (key != null) Card(color = hue.good) { T("Gemini đã nối", style = type.titleMedium); T("Key ${Gemini.mask(key.orEmpty())} đang lưu trên máy này, đã mã hóa.") }
            else T("Nối một lần, sau đó chạy câu lệnh ngay trong app, không phải chép qua lại.", color = hue.muted)
            Step("1", "Mở trang lấy key của Google", "Đăng nhập Gmail cá nhân. Google yêu cầu từ 18 tuổi.") { Second("Mở Google AI Studio") { c.openUrl("https://aistudio.google.com/apikey") } }
            Step("2", "Bấm Create API key rồi sao chép", "Đã có sẵn key thì dùng luôn. Key bắt đầu bằng AIza hoặc AQ.") { }
            Step("3", "Quay lại đây và dán", "App kiểm tra với Google rồi mới lưu.") {
                Second("Dán key vừa sao chép") {
                    val clip = c.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString().orEmpty()
                    if (clip.isBlank()) Toast.makeText(c, "Chưa có gì để dán", Toast.LENGTH_SHORT).show() else vm.saveKey(clip)
                }
                Field("Hoặc nhập key vào đây", text, "AIza...") { text = it }
                if (text.isNotBlank()) Main("Kiểm tra và lưu", enabled = !state.busy) { vm.saveKey(text) }
            }
            if (state.busy) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); T("Đang kiểm tra key với Google...") }
            if (state.message.isNotEmpty()) Card(color = if (state.ok) hue.good else hue.bad) { T(state.message) }
            Card {
                T("Cần biết", style = type.titleMedium)
                T("Câu lệnh bạn gửi đi thẳng tới Google bằng key của bạn, không qua máy chủ của app. Với key miễn phí, Google có thể dùng nội dung đó để cải thiện sản phẩm và có người xem lại, nên đừng gửi tên, số điện thoại, địa chỉ của khách.", style = type.bodySmall, color = hue.muted)
                T("App luôn dùng bản Gemini mới nhất còn lượt miễn phí, hết lượt thì tự lùi xuống bản cũ hơn. Nếu bạn bật thanh toán cho key, Google tính tiền trực tiếp với bạn, không nằm trong gói PRO.", style = type.bodySmall, color = hue.muted)
            }
            if (key != null) Quiet("Xóa key khỏi máy") { vm.clearKey() }
        }
        Foot { if (key != null) Main("Xong", onClick = back) else Quiet("Để sau", onClick = back) }
    }
}

@Composable
private fun Step(n: String, title: String, body: String, more: @Composable () -> Unit) = Card {
    T("$n. $title", style = type.titleMedium); T(body, style = type.bodySmall, color = hue.muted); more()
}

/** Chạy câu lệnh trong app và hỏi tiếp cho tới khi ưng. */
@Composable
fun GeminiScreen(vm: MainViewModel, go: Go, back: () -> Unit) {
    val c = LocalContext.current
    val chat by vm.chat.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    var draft by rememberSaveable(chat.id) { mutableStateOf(chat.draft) }
    var saved by rememberSaveable(chat.id) { mutableStateOf(-1) }
    var report by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var at = SystemClock.elapsedRealtime()
            try { while (true) { delay(10_000); val now = SystemClock.elapsedRealtime(); vm.study(now - at); at = now } } finally { vm.study(SystemClock.elapsedRealtime() - at) }
        }
    }
    LaunchedEffect(chat.turns.size, chat.busy) { if (chat.turns.isNotEmpty()) list.animateScrollToItem(chat.turns.size) }
    val first = chat.turns.isEmpty()
    val holes = if (first) blank.findAll(draft).count() else 0
    fun send(text: String) { if (key == null) go("key") else if (text.isNotBlank() && !chat.busy) { vm.send(text.trim()); draft = "" } }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine(chat.title.ifEmpty { "Gemini" }, back)
        if (first) Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            T("Xem lại câu lệnh rồi gửi. Bạn sửa thẳng trong khung này được.", color = hue.muted)
            if (holes > 0) Card(color = hue.tip) { T("Còn $holes chỗ trong ngoặc vuông chưa điền. Điền càng đủ, bài càng đúng món của bạn.") }
            Field("Câu lệnh", draft, "Bạn muốn Gemini làm gì?", lines = 10) { draft = it }
            T("Gửi tới Google bằng key của bạn. Đừng ghi tên, số điện thoại, địa chỉ của khách.", style = type.bodySmall, color = hue.muted)
        }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(chat.turns) { i, t ->
                if (t.mine) Card(Modifier.padding(start = 40.dp, top = if (i == 0) 8.dp else 0.dp), hue.good) { T(t.text.let { if (i == 0 && it.length > 220) it.take(220) + "…" else it }, style = type.bodySmall) }
                else Card {
                    SelectionContainer { T(t.text, style = type.bodyLarge) }
                    if (i == chat.turns.lastIndex && chat.cut) T("Câu trả lời bị cắt vì quá dài. Nhắn “viết tiếp” để nhận phần còn lại.", style = type.bodySmall, color = hue.muted)
                    Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(10.dp)) {
                        Second("Sao chép", Modifier.weight(1f)) { c.copy(t.text) }
                        Second(if (saved == i) "Đã lưu" else "Lưu nhật ký", Modifier.weight(1f)) {
                            if (saved != i) { saved = i; vm.saveJournal(JournalRow(lessonId = chat.lessonId, title = chat.title.ifEmpty { "Bài viết từ Gemini" }, content = t.text, createdAt = System.currentTimeMillis())) }
                        }
                    }
                    Quiet("Báo nội dung không phù hợp") { report = t.text }
                }
            }
            item {
                Column(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                    if (chat.busy) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); T("Gemini đang viết, có thể mất tới một phút...", color = hue.muted) }
                    chat.error?.let { e ->
                        Card(color = hue.bad) { T(e.text) }
                        if (e == AiError.KEY) Second("Mở phần API key") { go("key") }
                        Second("Gửi lại") { if (key == null) go("key") else vm.retry() }
                    }
                    if (!chat.busy && chat.error == null) T("${if (chat.model.isEmpty()) "" else "Bản ${chat.model}. "}AI có thể sai. Kiểm tra giá, thông tin sản phẩm trước khi đăng.", style = type.bodySmall, color = hue.muted)
                }
            }
        }
        Foot {
            if (first) Main(if (key == null) "Nối Gemini để gửi" else "Gửi cho Gemini", enabled = key == null || draft.isNotBlank()) { send(draft) }
            else {
                Field("Nhắn tiếp", draft, "ví dụ: ngắn hơn, giọng vui hơn") { draft = it }
                Main("Gửi", enabled = draft.isNotBlank() && !chat.busy && chat.error == null) { send(draft) }
            }
        }
    }
    report?.let { bad ->
        AlertDialog(
            onDismissRequest = { report = null }, containerColor = hue.card, title = { T("Báo nội dung không phù hợp", style = type.titleLarge) },
            text = { T("App sẽ soạn sẵn email kèm câu trả lời này để bạn gửi cho nhà phát triển. Nội dung bị ẩn khỏi cuộc trò chuyện.") },
            confirmButton = { Quiet("Soạn email và ẩn") { vm.hide(bad); c.reportAi(bad); report = null } }, dismissButton = { Quiet("Đóng") { report = null } },
        )
    }
}

fun Context.reportAi(text: String) {
    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf("tradescope.support@gmail.com"))
        .putExtra(Intent.EXTRA_SUBJECT, "Báo nội dung AI không phù hợp - AI Kinh Doanh Bán Hàng").putExtra(Intent.EXTRA_TEXT, "Lý do: \n\nCâu trả lời của Gemini:\n${text.take(4000)}")
    runCatching { startActivity(mail) }.onFailure { copy(text); Toast.makeText(this, "Đã chép nội dung. Gửi giúp tới tradescope.support@gmail.com", Toast.LENGTH_LONG).show() }
}
