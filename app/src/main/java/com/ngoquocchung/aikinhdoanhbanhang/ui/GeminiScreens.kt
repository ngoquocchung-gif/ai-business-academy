package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import kotlinx.coroutines.delay

/** Người dùng tự dán API key Gemini của mình. Chưa có key thì mọi phần khác của app vẫn dùng bình thường. */
@Composable
fun KeyScreen(vm: MainViewModel, back: () -> Unit) {
    val c = LocalContext.current
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    val state by vm.keyState.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    val scroll = rememberScrollState(); val focus = LocalFocusManager.current
    LaunchedEffect(Unit) { vm.clearKeyState() }
    // Kết quả kiểm tra nằm trên cùng: cất bàn phím và cuộn lên để người dùng thấy ngay.
    LaunchedEffect(state) { if (state.busy || state.message.isNotEmpty()) { focus.clearFocus(); scroll.animateScrollTo(0) } }
    LaunchedEffect(key) { if (key != null) text = "" }
    // Nối xong thì tự quay lại chỗ đang làm.
    LaunchedEffect(state.ok) { if (state.ok) { delay(1_200); back() } }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Nối Gemini", back)
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(20.dp), Arrangement.spacedBy(14.dp)) {
            if (state.busy) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); T("Đang kiểm tra key với Google...") }
            if (state.message.isNotEmpty()) Card(color = if (state.ok) hue.good else hue.bad) { T(state.message); if (!state.ok) Trace(vm) }
            if (key != null) Card(color = hue.good) { T("Gemini đã nối", style = type.titleMedium); T("Key ${Gemini.mask(key.orEmpty())} đang lưu trên máy này, đã mã hóa.") }
            else T("Nối một lần, miễn phí. Sau đó AI nhìn được ảnh món hàng và viết ngay trong app.", color = hue.muted)
            Step("1", "Mở trang lấy key của Google", "Đăng nhập Gmail cá nhân. Google yêu cầu từ 18 tuổi.") { Main("Mở Google AI Studio") { focus.clearFocus(); vm.box.vault.waiting = true; c.openUrl("https://aistudio.google.com/apikey") } }
            Step("2", "Bấm Create API key rồi bấm sao chép", "Đã có sẵn key thì sao chép luôn key đó.") { }
            Step("3", "Quay lại app là xong", "App tự nhận key vừa sao chép, kiểm tra, lưu và chạy luôn. Chưa thấy thì bấm nút dưới.") {
                Second("Dán key vừa sao chép") {
                    val clip = c.clipText()
                    if (clip.isBlank()) Toast.makeText(c, "Chưa có gì để dán", Toast.LENGTH_SHORT).show() else vm.saveKey(clip)
                }
                Field("Hoặc nhập key vào đây", text, "AIza...") { text = it }
                if (text.isNotBlank()) Main("Kiểm tra và lưu", enabled = !state.busy) { vm.saveKey(text) }
            }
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

/** Mã lỗi của Google cho từng bản, để người dùng chụp lại khi cần hỗ trợ. */
@Composable
fun Trace(vm: MainViewModel) { val t = vm.box.gemini.trace; if (t.isNotEmpty()) SelectionContainer { T("Google trả về:\n$t", style = type.bodySmall, color = hue.muted) } }

@Composable
private fun Step(n: String, title: String, body: String, more: @Composable () -> Unit) = Card {
    T("$n. $title", style = type.titleMedium); T(body, style = type.bodySmall, color = hue.muted); more()
}

/** Bài Gemini viết, và chỗ nhắn tiếp để sửa cho tới khi ưng. */
@Composable
fun GeminiScreen(vm: MainViewModel, go: Go, back: () -> Unit) {
    val c = LocalContext.current
    val chat by vm.chat.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    var draft by rememberSaveable(chat.id) { mutableStateOf("") }
    var saved by rememberSaveable(chat.id) { mutableStateOf(-1) }
    var report by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    LaunchedEffect(chat.turns.size) { if (chat.turns.size > 2) list.animateScrollToItem(chat.turns.size - 1) }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine(chat.title.ifEmpty { "Kết quả" }, back)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), list, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(chat.turns) { i, t ->
                when {
                    i == 0 -> chat.photo?.let { Image(it.bitmap.asImageBitmap(), "Ảnh món hàng", Modifier.fillMaxWidth().height(170.dp).clip(R20).background(Color.White), contentScale = ContentScale.Fit) }
                    t.mine -> Card(Modifier.padding(start = 40.dp), hue.good) { T(t.text) }
                    else -> Card {
                        SelectionContainer { T(t.text, style = type.bodyLarge) }
                        if (i == chat.turns.lastIndex && chat.cut) T("Câu trả lời bị cắt vì quá dài. Nhắn “viết tiếp” để nhận phần còn lại.", style = type.bodySmall, color = hue.muted)
                        Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp)) {
                            Main("Sao chép", Modifier.weight(1f)) { c.copy(t.text) }
                            Second(if (saved == i) "Đã lưu" else "Lưu lại", Modifier.weight(1f)) { if (saved != i) { saved = i; vm.saveResult(chat.title.ifEmpty { "Bài viết" }, t.text) } }
                        }
                        Row { Quiet("Chia sẻ") { c.shareText(t.text) }; Quiet("Báo nội dung xấu") { report = t.text } }
                    }
                }
            }
            item {
                Column(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
                    if (chat.turns.isEmpty()) T("Kết quả này đã đóng. Quay lại và bấm một kiểu để làm mới.", color = hue.muted)
                    if (chat.busy) Card { Wait(if (chat.photo != null) "Đang nhìn ảnh và viết..." else "Đang viết...") }
                    chat.error?.let { e ->
                        Card(color = hue.bad) { T(e.text); Trace(vm) }
                        if (e.needsKey) Second("Mở phần API key") { go("key") }
                        Second("Thử lại") { if (key == null) go("key") else vm.retry() }
                    }
                    if (!chat.busy && chat.error == null && chat.turns.isNotEmpty()) T("${if (chat.model.isEmpty()) "" else "Bản ${chat.model}. "}AI có thể sai. Kiểm tra giá, thông tin sản phẩm trước khi đăng.", style = type.bodySmall, color = hue.muted)
                }
            }
        }
        if (chat.turns.size > 1) Foot {
            Chips(listOf("Ngắn hơn", "Vui hơn", "Viết bản khác", "Thêm lời mời mua"), -1) { if (!chat.busy && key != null) vm.send(listOf("Viết ngắn hơn.", "Viết giọng vui hơn.", "Viết một bản khác hẳn.", "Thêm lời mời mua rõ hơn ở cuối.")[it]) }
            Field("Muốn sửa gì?", draft, "ví dụ: thêm giá, bỏ hashtag") { draft = it }
            Main("Gửi", enabled = draft.isNotBlank() && !chat.busy && chat.error == null) { if (key == null) go("key") else { vm.send(draft.trim()); draft = "" } }
        }
    }
    report?.let { bad ->
        AlertDialog(
            onDismissRequest = { report = null }, containerColor = hue.card, title = { T("Báo nội dung không phù hợp", style = type.titleLarge) },
            text = { T("App sẽ soạn sẵn email kèm câu trả lời này để bạn gửi cho nhà phát triển. Nội dung bị ẩn khỏi màn hình.") },
            confirmButton = { Quiet("Soạn email và ẩn") { vm.hide(bad); c.reportAi(bad); report = null } }, dismissButton = { Quiet("Đóng") { report = null } },
        )
    }
}

private fun Context.shareText(text: String) = startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Chia sẻ bài"))

/** Chữ đang nằm trong bộ nhớ tạm. Android chỉ cho đọc khi app đang hiện trên màn hình. */
fun Context.clipText(): String = runCatching { getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull().orEmpty()

fun Context.reportAi(text: String) {
    val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf("tradescope.support@gmail.com"))
        .putExtra(Intent.EXTRA_SUBJECT, "Báo nội dung AI không phù hợp - AI Kinh Doanh Bán Hàng").putExtra(Intent.EXTRA_TEXT, "Lý do: \n\nCâu trả lời của Gemini:\n${text.take(4000)}")
    runCatching { startActivity(mail) }.onFailure { copy(text); Toast.makeText(this, "Đã chép nội dung. Gửi giúp tới tradescope.support@gmail.com", Toast.LENGTH_LONG).show() }
}
