package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ngoquocchung.aikinhdoanhbanhang.core.CallState
import com.ngoquocchung.aikinhdoanhbanhang.core.GuideUi

/** Thanh trợ lý nằm trên cùng, đi theo người dùng qua mọi màn hình cho tới khi tắt. */
@Composable
fun GuideBar(g: GuideUi, mute: (Boolean) -> Unit, stop: () -> Unit, key: () -> Unit) = Column(Modifier.fillMaxWidth().background(hue.card).statusBarsPadding()) {
    val c = LocalContext.current; val view = LocalView.current
    // Đang nghe chỉ dẫn thì màn hình không tự tắt.
    DisposableEffect(g.on) { view.keepScreenOn = g.on; onDispose { view.keepScreenOn = false } }
    Row(Modifier.fillMaxWidth().padding(16.dp, 6.dp, 6.dp, 0.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Tile(if (g.muted) "micoff" else "mic", if (g.state == CallState.SPEAKING) Mango to Night else hue.good to hue.accent, 38.dp)
        T(
            when { !g.on -> "Trợ lý đã tắt"; g.state == CallState.CALLING -> "Đang nối..."; g.state == CallState.SPEAKING -> "Trợ lý đang nói"; g.muted -> "Micro đang tắt"; else -> "Đang nghe bạn nói" },
            Modifier.weight(1f), type.titleMedium,
        )
        if (g.on) {
            if (g.said.isNotEmpty()) IconBtn("shield", "Báo câu trả lời xấu", hue.muted) { c.reportAi(g.said) }
            IconBtn(if (g.muted) "micoff" else "mic", if (g.muted) "Bật micro" else "Tắt micro", if (g.muted) hue.err else hue.ink) { mute(!g.muted) }
        }
        IconBtn("close", if (g.on) "Tắt trợ lý" else "Đóng", onClick = stop)
    }
    val line = when { !g.on -> g.notice; g.said.isNotBlank() -> g.said.trim(); g.heard.isNotBlank() -> "Bạn: ${g.heard.trim()}"; g.state == CallState.CALLING -> "Chờ một chút nhé."; else -> "Cứ nói bình thường, ví dụ: tôi muốn làm video." }
    Text(line, Modifier.padding(16.dp, 2.dp, 16.dp, 10.dp), color = hue.muted, style = type.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
    if (!g.on && g.needsKey) Quiet("Mở phần khóa dùng AI", Modifier.padding(start = 6.dp), key)
    Rule()
}

/** Nói rõ tiếng nói đi đâu trước khi Android hỏi quyền micro. */
@Composable
fun GuideAsk(close: () -> Unit, ok: () -> Unit) = AlertDialog(
    onDismissRequest = close, containerColor = hue.card,
    title = { T("Nói chuyện với trợ lý", style = type.titleLarge) },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T("Trợ lý nghe bạn nói, trả lời bằng giọng nói và chỉ từng bước dùng app.")
            T("Khi trợ lý bật, tiếng từ micro, tên món hàng và màn hình bạn đang mở được gửi thẳng tới Google Gemini bằng key của bạn. App không ghi âm lại. Với key miễn phí, Google có thể dùng nội dung để cải thiện sản phẩm và có người nghe lại.")
            T("Đừng nói tên, số điện thoại, địa chỉ của khách. Bấm dấu X trên thanh trợ lý để tắt.")
        }
    },
    confirmButton = { Quiet("Đồng ý, bật micro", onClick = ok) }, dismissButton = { Quiet("Để sau", onClick = close) },
)
