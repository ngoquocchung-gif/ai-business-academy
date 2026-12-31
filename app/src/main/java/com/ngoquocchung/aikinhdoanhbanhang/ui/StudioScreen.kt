package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.Cast
import com.ngoquocchung.aikinhdoanhbanhang.core.VideoStudio

/** PRO: đưa ảnh hàng lên, chọn kiểu, Gemini viết một loạt prompt video. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(u: Ui, vm: MainViewModel, go: Go, back: () -> Unit) {
    if (u.grant == null) { Notice("shut", "Xưởng video thuộc gói PRO", "Đưa ảnh món hàng lên, chọn kiểu video và thời lượng, AI viết sẵn một loạt câu lệnh cho Google Flow.", "Có kiểu người mẫu, chỉ sản phẩm và chỉ bàn tay.", "Xem gói PRO", { go("pro") }, "Đóng", back); return }
    val c = LocalContext.current
    val s by vm.studio.collectAsStateWithLifecycle()
    val key by vm.box.vault.key.collectAsStateWithLifecycle()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) vm.setPhoto(it) }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Xưởng video", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp)) {
            H2("1. Ảnh sản phẩm")
            s.photo?.let { Image(it.bitmap.asImageBitmap(), "Ảnh sản phẩm đã chọn", Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(R20), contentScale = ContentScale.Fit) }
            Second(if (s.photo == null) "Chọn ảnh sản phẩm" else "Đổi ảnh khác") { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            T("Áo, quần, mũ hay món nào cũng được. Ảnh rõ, đủ sáng, một món. Đừng dùng ảnh có mặt khách hoặc trẻ em.", style = type.bodySmall, color = hue.muted)
            H2("2. Ai xuất hiện trong video?")
            Chips(Cast.entries.map { it.label }, s.cast.ordinal) { vm.editStudio { copy(cast = Cast.entries[it], styles = emptySet()) } }
            H2("3. Kiểu video"); T("Chọn tới ${VideoStudio.MAX_STYLES} kiểu. Bỏ trống thì app lấy ${VideoStudio.MAX_STYLES} kiểu đầu.", style = type.bodySmall, color = hue.muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoStudio.of(s.cast).forEach { v ->
                    val on = v.name in s.styles
                    T(v.name, Modifier.clip(Pill).background(if (on) hue.accent else hue.card).border(1.dp, if (on) hue.accent else hue.line, Pill)
                        .toggleable(on, role = Role.Checkbox) { if (!it) vm.editStudio { copy(styles = styles - v.name) } else if (s.styles.size < VideoStudio.MAX_STYLES) vm.editStudio { copy(styles = styles + v.name) } }
                        .padding(16.dp, 13.dp), type.labelMedium, if (on) hue.onAccent else hue.ink)
                }
            }
            H2("4. Thời lượng và khung hình")
            Chips(VideoStudio.seconds.map { "$it giây" }, VideoStudio.seconds.indexOf(s.seconds)) { vm.editStudio { copy(seconds = VideoStudio.seconds[it]) } }
            Chips(listOf("Dọc 9:16", "Ngang 16:9"), VideoStudio.ratios.indexOf(s.ratio)) { vm.editStudio { copy(ratio = VideoStudio.ratios[it]) } }
            if (s.seconds == 10) T("Trong Flow, 10 giây cần chọn Omni Flash. Bản Veo Lite làm tối đa 8 giây.", style = type.bodySmall, color = hue.muted)
            Field("Ý muốn thêm (không bắt buộc)", s.note, "ví dụ: nền biển, không khí Tết") { vm.editStudio { copy(note = it) } }
            T("Ảnh và lựa chọn được gửi tới Google bằng key của bạn.", style = type.bodySmall, color = hue.muted)
            if (s.busy) Wait("Gemini đang xem ảnh và viết prompt...")
            s.error?.let { e -> Card(color = hue.bad) { T(e.text) }; if (e == AiError.KEY) Second("Mở phần API key") { go("key") } }
            if (s.results.isNotEmpty()) H2("Prompt video của bạn")
            s.results.forEachIndexed { i, p ->
                Card {
                    T("${i + 1}. ${p.name}", style = type.titleMedium); T(p.meaning)
                    Column(Modifier.fillMaxWidth().clip(R14).background(hue.sunk).padding(14.dp)) { T(p.prompt, style = type.bodySmall) }
                    if (p.tip.isNotBlank()) T("Mẹo: ${p.tip}", style = type.bodySmall, color = hue.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Second("Sao chép", Modifier.weight(1f)) { c.copy(p.prompt) }
                        Main("Chép và mở Flow", Modifier.weight(1.4f)) { c.copy(p.prompt); c.openUrl(toolOf("flow").url) }
                    }
                }
            }
            if (s.results.isNotEmpty()) Card(color = hue.tip) {
                T("Dán vào Google Flow để ra video", style = type.titleMedium)
                T("1. Bấm Chép và mở Flow ở prompt bạn thích, đăng nhập Gmail của bạn.\n2. Tạo dự án mới, chọn Video, thêm đúng ảnh sản phẩm này.\n3. Chọn ${s.madeSeconds} giây, khung ${s.madeRatio}, số bản là 1.\n4. Dán prompt vào ô nhập rồi bấm tạo.\n5. Video xong, bấm tải xuống trong Flow để lưu về máy.")
                T("Flow tặng 50 credit miễn phí mỗi ngày. Bản Veo Lite tốn 10 credit một video, tức khoảng 5 video mỗi ngày. Google có thể đổi, nên xem số credit trong Flow trước khi bấm tạo.", style = type.bodySmall, color = hue.muted)
                T("Khi đăng, nhớ bật nhãn nội dung do AI tạo.", style = type.bodySmall, color = hue.muted)
                Quiet("Báo nội dung không phù hợp") { c.reportAi(s.results.joinToString("\n\n") { it.prompt }) }
            }
        }
        Foot { Main(if (key == null) "Nối Gemini để dùng" else if (s.results.isEmpty()) "Viết prompt video" else "Viết loạt khác", enabled = key == null || (s.photo != null && !s.busy)) { if (key == null) go("key") else vm.writeVideoPrompts(u.fill("{san_pham}")) } }
    }
}

@Composable
private fun Wait(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp)); T(text, Modifier.weight(1f)) }
