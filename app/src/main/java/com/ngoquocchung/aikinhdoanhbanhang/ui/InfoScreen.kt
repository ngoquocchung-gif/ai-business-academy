package com.ngoquocchung.aikinhdoanhbanhang.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ngoquocchung.aikinhdoanhbanhang.core.Hint
import com.ngoquocchung.aikinhdoanhbanhang.core.Hints
import com.ngoquocchung.aikinhdoanhbanhang.core.Profile

/** Ô điền có lời giải thích và gợi ý bấm một cái là điền. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ask(h: Hint, value: String, lines: Int = 1, onChange: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    T(h.label, style = type.titleMedium); T(h.help, style = type.bodySmall, color = hue.muted)
    if (h.picks.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        h.picks.forEach { p ->
            val on = Hints.has(value, p)
            Row(Modifier.heightIn(min = 44.dp).clip(Pill).background(if (on) hue.good else hue.card).border(if (on) 2.dp else 1.dp, if (on) hue.accent else hue.line, Pill).toggleable(on, role = Role.Checkbox) { onChange(Hints.toggle(value, p)) }.padding(14.dp, 10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Ico(if (on) "tick" else "plus", hue.accent, box = 14.dp); T(p, style = type.labelMedium)
            }
        }
    }
    Field(if (h.picks.isEmpty()) "Ghi vào đây" else "Hoặc tự ghi", value, h.example, lines = lines, onChange = onChange)
}

/** Ba điều app cần biết về món hàng. */
@Composable
fun InfoFields(industry: String, price: String, customer: String, advantage: String, only: Set<String> = Hints.info.toSet(), set: (String, String, String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
    if (Hints.PRICE in only) Ask(Hints.price(industry), price) { set(it, customer, advantage) }
    if (Hints.CUSTOMER in only) Ask(Hints.customer(industry), customer) { set(price, it, advantage) }
    if (Hints.ADVANTAGE in only) Ask(Hints.advantage(industry), advantage) { set(price, customer, it) }
}

@Composable
fun InfoScreen(u: Ui, save: (Profile) -> Unit, back: () -> Unit) {
    var product by rememberSaveable { mutableStateOf(u.profile.product) }; var price by rememberSaveable { mutableStateOf(u.profile.price) }
    var customer by rememberSaveable { mutableStateOf(u.profile.customer) }; var advantage by rememberSaveable { mutableStateOf(u.profile.advantage) }
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        TopLine("Thông tin món hàng", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(20.dp)) {
            T("Ghi một lần, app dùng cho mọi bài viết và câu lệnh. Chưa biết ô nào thì bỏ trống.", color = hue.muted)
            Ask(Hint("Bạn bán món gì?", "Tên món như khi bạn nói với khách.", u.industry.products.first()), product) { product = it }
            InfoFields(u.industry.id, price, customer, advantage) { a, b, c -> price = a; customer = b; advantage = c }
        }
        Foot { Main("Lưu") { save(u.profile.copy(product = product.trim(), price = price.trim(), customer = customer.trim(), advantage = advantage.trim())) } }
    }
}

/** Dòng nhắc món đang bán, bấm vào để ghi thêm cho đủ. */
@Composable
fun InfoRow(u: Ui, go: Go) = Row(Modifier.fillMaxWidth().clip(R14).background(hue.good).clickable(role = Role.Button) { go("info") }.padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Ico("shop", hue.accent, box = 20.dp)
    Column(Modifier.weight(1f)) { T(u.fill("{san_pham}"), style = type.labelMedium); T(if (u.missing) "Bấm để ghi giá, bán cho ai, có gì hay" else "Bấm để đổi món, giá, ưu điểm", style = type.bodySmall, color = hue.muted) }
    Ico("pen", hue.muted, box = 18.dp)
}

/** Câu lệnh còn chỗ trống thì cho điền ngay tại màn hình kết quả. */
@Composable
fun FillCard(industry: String, prompt: String, fill: (String, String, String) -> Unit) {
    val need = Hints.info.filter { "[$it]" in prompt }.toSet()
    if (need.isEmpty()) return
    var price by rememberSaveable { mutableStateOf("") }; var customer by rememberSaveable { mutableStateOf("") }; var advantage by rememberSaveable { mutableStateOf("") }
    Card {
        T("Điền nốt để ra kết quả đúng hơn", style = type.titleLarge); T("App nhớ cho lần sau, không phải ghi lại.", Modifier.padding(bottom = 8.dp), type.bodySmall, hue.muted)
        InfoFields(industry, price, customer, advantage, need) { a, b, c -> price = a; customer = b; advantage = c }
        Box(Modifier.padding(top = 10.dp)) { Main("Điền vào câu lệnh", enabled = (price + customer + advantage).isNotBlank()) { fill(price.trim(), customer.trim(), advantage.trim()) } }
    }
}
