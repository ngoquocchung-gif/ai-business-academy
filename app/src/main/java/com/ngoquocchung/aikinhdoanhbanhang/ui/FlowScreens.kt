package com.ngoquocchung.aikinhdoanhbanhang.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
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
import androidx.compose.foundation.layout.navigationBarsPadding
import com.ngoquocchung.aikinhdoanhbanhang.billing.BillingManager
import com.ngoquocchung.aikinhdoanhbanhang.billing.BuyState
import com.ngoquocchung.aikinhdoanhbanhang.billing.PlanOffer
import com.ngoquocchung.aikinhdoanhbanhang.core.Functions
import com.ngoquocchung.aikinhdoanhbanhang.core.Kind
import com.ngoquocchung.aikinhdoanhbanhang.core.Plans
import com.ngoquocchung.aikinhdoanhbanhang.core.Profile

private val platforms = listOf("Facebook", "TikTok Shop", "Shopee", "Zalo", "Tiếp thị liên kết", "Cửa hàng tại chỗ")
/** Giữ lựa chọn đang khai báo khi xoay máy. */
private val profileSaver = listSaver<Profile, Any>(
    save = { listOf(it.onboarded, it.industry, it.product, it.price, it.customer, it.advantage, ArrayList(it.channels)) },
    restore = { v -> Profile(v[0] as Boolean, v[1] as String, v[2] as String, v[3] as String, v[4] as String, v[5] as String, (v[6] as List<*>).filterIsInstance<String>().toSet()) },
)

@Composable
fun SetupScreen(u: Ui, first: Boolean, save: (Profile) -> Unit, close: () -> Unit) {
    var n by rememberSaveable { mutableIntStateOf(0) }
    var p by rememberSaveable(stateSaver = profileSaver) { mutableStateOf(u.profile) }
    BackHandler(n > 0) { n-- }
    val ind = u.industries.firstOrNull { it.id == p.industry } ?: u.industries.last()
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        if (n == 0 && first) Row(Modifier.fillMaxWidth().statusBarsPadding().padding(20.dp, 16.dp, 20.dp, 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.size(44.dp).clip(R12).background(Leaf)) { Awning(height = 14.dp); Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Ico("spark", Mango, box = 20.dp) } }
            Column(Modifier.weight(1f)) { T("AI Kinh Doanh Bán Hàng", style = type.titleMedium); T("Dùng được với ChatGPT, Claude, Gemini và các AI khác", style = type.bodySmall, color = hue.muted) }
        }
        else Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp, 8.dp, 20.dp, 0.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            IconBtn("back", "Quay lại") { if (n > 0) n-- else close() }
            Steps(n, 3, Modifier.weight(1f))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            when (n) {
                0 -> { H1("Bạn kinh doanh ngành nào?"); T("Chọn một ngành chính.", color = hue.muted); Grid(u.industries.map { it.name }, setOf(ind.name), { s -> u.industries.first { it.name == s }.id }) { s -> val id = u.industries.first { it.name == s }.id; if (id != p.industry) p = p.copy(industry = id, product = "", price = "", customer = "", advantage = "") } }
                1 -> { H1("Bạn đang bán món gì nhiều nhất?"); T("Ghi thêm ba ô bên dưới thì kết quả đúng với món của bạn hơn. Chưa biết thì bỏ trống, điền sau cũng được.", color = hue.muted); Grid(ind.products, setOf(p.product)) { if (it != p.product) p = p.copy(product = it, price = "", customer = "", advantage = "") }; Field("Hoặc tự ghi tên món của bạn", p.product, ind.products.first()) { p = p.copy(product = it) }; Box(Modifier.padding(top = 10.dp)) { InfoFields(ind.id, p.price, p.customer, p.advantage) { a, b, c -> p = p.copy(price = a, customer = b, advantage = c) } } }
                else -> { H1("Bạn bán ở đâu?"); T("Chọn được nhiều nơi.", color = hue.muted); Grid(platforms, p.channels) { p = p.copy(channels = if (it in p.channels) p.channels - it else p.channels + it) }; if (first) T("Không cần đăng nhập. Thông tin bạn ghi lưu trên máy này, chỉ gửi đi khi bạn tự chạy với Gemini.", style = type.bodySmall, color = hue.muted) }
            }
        }
        Foot { Main(if (n < 2) "Tiếp tục" else if (first) "Bắt đầu" else "Lưu thay đổi") { if (n < 2) n++ else save(p) } }
    }
}
@Composable
private fun Grid(items: List<String>, on: Set<String>, art: ((String) -> String)? = null, pick: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    items.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { s ->
                if (art == null) Pick(s, s in on, Modifier.weight(1f), back = if (s in on) hue.good else hue.card) { pick(s) }
                else Row(Modifier.weight(1f).heightIn(min = 76.dp).clip(R14).background(if (s in on) hue.good else hue.card).border(if (s in on) 2.dp else 1.dp, if (s in on) hue.accent else hue.line, R14).selectable(s in on, role = Role.RadioButton) { pick(s) }.padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    ProductArt(art(s), "", Modifier.size(46.dp).clip(R12)); T(s, Modifier.weight(1f), type.labelMedium)
                }
            }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
fun ProScreen(u: Ui, offers: List<PlanOffer>, state: BuyState, buy: (PlanOffer) -> Unit, ask: () -> Unit, go: Go, close: () -> Unit, clear: () -> Unit) {
    if (state == BuyState.PENDING) { Notice("wait", "Đang chờ Google Play xác nhận", "PRO sẽ tự mở khi thanh toán xong. Bạn vẫn dùng được phần miễn phí.", "Nếu bạn trả tiền tại cửa hàng hoặc qua ngân hàng, việc xác nhận có thể mất thêm thời gian. Đừng đăng ký lần hai.", "Dùng tiếp trong lúc chờ", { clear(); close() }, "Kiểm tra lại", { go("restore") }); return }
    LaunchedEffect(Unit) { ask() }
    // Vừa mua xong thì báo đã mở. Lần sau vào lại, người đang thuê theo kỳ thấy lựa chọn đổi gói.
    val now by rememberUpdatedState(state)
    DisposableEffect(Unit) { onDispose { if (now == BuyState.ACTIVE) clear() } }
    val ups = if (u.grant == null || u.grant.forever || state == BuyState.ACTIVE) emptyList() else offers.filter { it.planId != BillingManager.MONTHLY }
    if (ups.isNotEmpty()) { UpgradeScreen(ups, state, buy) { clear(); close() }; return }
    if (u.grant != null) { Notice("open", "PRO đã mở trên máy này", "Bạn dùng được mọi kiểu ảnh, video, bài viết, hơn 2.000 công cụ và không thấy quảng cáo.", if (u.grant.forever) foreverNote(u.grant.renews) else "Quản lý hoặc hủy thuê bao trong Google Play lúc nào cũng được.", "Bắt đầu tạo", { clear(); go("home") }, "Đóng", { clear(); close() }); return }
    var pick by rememberSaveable { mutableStateOf(BillingManager.YEARLY) }
    val chosen = offers.firstOrNull { it.planId == pick } ?: offers.firstOrNull()
    // Chưa hỏi được Google Play thì vẫn cho xem bảng giá, chỉ chưa bấm mua được.
    val plans = if (offers.isEmpty()) Plans.list.map { Row3(it.planId, Plans.vnd(it.vnd), it.vnd * 1_000_000, "VND") } else offers.map { Row3(it.planId, it.price, it.micros, it.currency) }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.background(hue.hero).statusBarsPadding()) {
                Awning(height = 32.dp, a = Mango, b = Color(0xFFFFF0C7))
                Row(Modifier.padding(20.dp, 12.dp, 8.dp, 28.dp)) {
                    Column(Modifier.weight(1f).padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
                        T("Mở hết công cụ cho shop của bạn", style = type.displaySmall, color = Color.White)
                        T("Chụp ảnh, bấm một kiểu, ra ảnh, video, bài bán ${u.fill("{san_pham}").lowercase()}.", color = OnHero)
                    }
                    IconBtn("close", "Đóng", Color.White, onClick = close)
                }
            }
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(24.dp)) {
                val monthly = plans.firstOrNull { it.id == BillingManager.MONTHLY }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    H2("Bảng giá PRO")
                    plans.forEach { o ->
                        val on = o.id == (chosen?.planId ?: pick); val year = o.id == BillingManager.YEARLY
                        val less = if (year && monthly != null && monthly.currency == o.currency) (monthly.micros * 12 - o.micros) / 1_000_000 else 0
                        Row(Modifier.fillMaxWidth().clip(R20).background(if (on) hue.good else hue.card).border(if (on) 2.dp else 1.dp, if (on) hue.accent else hue.line, R20).selectable(on, role = Role.RadioButton) { pick = o.id }.padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).clip(Pill).background(if (on) hue.accent else Color.Transparent).border(1.5.dp, if (on) hue.accent else hue.muted, Pill), contentAlignment = Alignment.Center) { if (on) Ico("tick", hue.onAccent, box = 13.dp) }
                            Column(Modifier.weight(1f)) {
                                T(Plans.name(o.id), style = type.titleMedium)
                                T(if (o.id == BillingManager.FOREVER) "Trả một lần, dùng mãi" else if (less > 0) "Ít hơn ${"%,d".format(java.util.Locale.GERMANY, less)} ${if (o.currency == "VND") "đ" else o.currency} so với trả 12 tháng" else if (year) "Trả một lần mỗi năm" else "Trả từng tháng, hủy lúc nào cũng được", style = type.bodySmall, color = hue.muted)
                            }
                            T(o.price, style = type.titleLarge)
                        }
                    }
                    if (offers.isEmpty()) T("Giá niêm yết. Hiện chưa mua được: Google Play chưa trả về gói nào. Kiểm tra mạng và tài khoản Google Play rồi mở lại màn hình này.", style = type.bodySmall, color = hue.muted)
                }
                when (state) {
                    BuyState.FAILED -> Card(color = hue.bad) { T("Giao dịch chưa xong. Bạn chưa được mở PRO; thử lại hoặc xem trạng thái đơn trong Google Play.") }
                    else -> Unit
                }
                Card { T("Dùng được với AI bạn đang quen", style = type.titleMedium); T("ChatGPT, Claude, Gemini, Canva, CapCut và các AI khác nhận câu lệnh bằng chữ.", color = hue.muted) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    H2("Miễn phí và PRO khác gì nhau")
                    Group {
                        Compare("", "Miễn phí", "PRO", true)
                        listOf(Kind.IMAGE to "Kiểu ảnh", Kind.VIDEO to "Kiểu video", Kind.TEXT to "Kiểu bài viết").forEach { (k, t) -> val a = Functions.all.filter { it.kind == k }; Compare(t, "${a.count { it.free }}", "${a.size}") }
                        Compare("Công cụ có sẵn", "${u.free.prompts.size}", "Hơn 2.000"); Compare("Lịch đăng, lưu bài", "Có", "Có"); Compare("Quảng cáo", "Có thể có", "Không", last = true)
                    }
                    T("Mọi kiểu đều hiện tên ở màn hình Tạo. Xem trước rồi hãy quyết định.", style = type.bodySmall, color = hue.muted)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (chosen?.planId == BillingManager.FOREVER) T("Trả một lần ${chosen.price}, không tự gia hạn. Dùng được trên các máy đăng nhập cùng tài khoản Google Play.", style = type.bodySmall, color = hue.muted)
                    else if (chosen != null) {
                        T("Google Play tự động gia hạn ${chosen.price} mỗi ${if (chosen.planId == BillingManager.YEARLY) "năm" else "tháng"} cho đến khi bạn hủy.", style = type.bodySmall, color = hue.muted)
                        T("Hủy lúc nào cũng được trong Google Play, mục Thanh toán và gói thuê bao. Hủy rồi vẫn dùng PRO đến hết kỳ đã trả.", style = type.bodySmall, color = hue.muted)
                    }
                    T("ChatGPT, Canva và các công cụ khác có thể thu phí riêng, không nằm trong gói này. App không cam kết doanh thu.", style = type.bodySmall, color = hue.muted)
                }
            }
        }
        Foot {
            if (chosen != null) Main(if (state == BuyState.WORKING) "Đang xử lý..." else "${if (chosen.planId == BillingManager.FOREVER) "Mua" else "Đăng ký"} ${Plans.name(chosen.planId).lowercase()} ${chosen.price}", enabled = state != BuyState.WORKING) { buy(chosen) }
            else Main("Chưa mở bán", enabled = false) { }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Quiet("Khôi phục gói đã mua") { go("restore") }; Quiet("Để sau", onClick = close) }
        }
    }
}

private fun foreverNote(stillRenews: Boolean) =
    if (stillRenews) "Gói trọn đời đã mở, nhưng thuê bao cũ vẫn đang tự gia hạn. Vào Cá nhân, mục Quản lý hoặc hủy thuê bao, để hủy và không bị trừ tiền nữa." else "Gói trọn đời: bạn đã trả một lần, không gia hạn."

/** Đổi từ thuê bao đang dùng lên gói năm hoặc gói trọn đời. */
@Composable
private fun UpgradeScreen(plans: List<PlanOffer>, state: BuyState, buy: (PlanOffer) -> Unit, close: () -> Unit) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    TopLine("Đổi gói PRO", close)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
        H1("PRO đang mở trên máy này"); T("Bạn có thể đổi sang gói dài hơn.", color = hue.muted)
        if (state == BuyState.FAILED) Card(color = hue.bad) { T("Chưa đổi được gói. Gói hiện tại của bạn vẫn giữ nguyên.") }
        plans.forEach { o ->
            val forever = o.planId == BillingManager.FOREVER
            Card {
                T("${Plans.name(o.planId)}, ${o.price}", style = type.titleMedium)
                T(if (forever) "Trả một lần, dùng mãi. Mua xong, bạn cần tự hủy thuê bao cũ trong Google Play, nếu không thuê bao vẫn bị trừ tiền." else "Dành cho người đang dùng gói tháng. Google Play thu đủ tiền gói năm ngay, phần chưa dùng của gói tháng được cộng thêm vào thời hạn. Sau đó tự gia hạn mỗi năm cho đến khi bạn hủy.", style = type.bodySmall, color = hue.muted)
                Main(if (state == BuyState.WORKING) "Đang xử lý..." else if (forever) "Mua gói trọn đời" else "Đổi sang gói năm", enabled = state != BuyState.WORKING) { buy(o) }
            }
        }
    }
    Foot { Quiet("Đóng", onClick = close) }
}

private data class Row3(val id: String, val price: String, val micros: Long, val currency: String)

@Composable
private fun Compare(what: String, free: String, pro: String, head: Boolean = false, last: Boolean = false) = Column {
    Row(Modifier.fillMaxWidth().background(if (head) hue.sunk else Color.Transparent).padding(18.dp, 13.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        T(what, Modifier.weight(1.5f)); T(free, Modifier.weight(1f), if (head) type.labelMedium else type.bodyMedium, hue.muted); T(pro, Modifier.weight(.8f), type.labelMedium, if (head) hue.ink else hue.accent)
    }
    if (!last && !head) Rule(Modifier.padding(start = 18.dp))
}

@Composable
fun RestoreScreen(u: Ui, state: BuyState, retry: () -> Unit, go: Go, close: () -> Unit) {
    LaunchedEffect(Unit) { if (u.grant == null) retry() }
    when {
        u.grant == null && (state == BuyState.WORKING || state == BuyState.IDLE) -> Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        u.grant != null -> Notice("open", "PRO đã mở trên máy này", "Bài đã lưu và lịch đăng trên máy vẫn giữ nguyên.", if (u.grant.forever) foreverNote(u.grant.renews) else "Quản lý hoặc hủy thuê bao trong Google Play.", "Bắt đầu tạo", { go("home") }, "Đóng", close)
        state == BuyState.PENDING -> Notice("wait", "Google Play vẫn đang chờ thanh toán", "PRO sẽ tự mở khi thanh toán xong.", "Đừng đăng ký lần hai.", "Đóng", close, "Kiểm tra lại", retry)
        state == BuyState.FAILED -> Notice("wifi", "Chưa kiểm tra được gói đã mua", "Kiểm tra mạng và tài khoản Google Play trên máy.", "Gói của bạn không mất. App chỉ cần hỏi lại Google Play.", "Thử lại", retry, "Đóng", close)
        else -> Notice("shut", "Không thấy gói PRO đang hoạt động", "Kiểm tra Google Play có đang dùng đúng tài khoản đã mua không.", "Nếu gói đã hết hạn, bài đã lưu và lịch đăng của bạn vẫn còn nguyên.", "Xem gói PRO", { go("pro") }, "Đóng", close)
    }
}

@Composable
fun Notice(art: String, title: String, body: String, box: String, main: String, onMain: () -> Unit, second: String = "", onSecond: () -> Unit = {}) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).statusBarsPadding().padding(24.dp, 72.dp), Arrangement.spacedBy(14.dp)) {
        Tile(when (art) { "open" -> "shop"; "wait" -> "calendar"; "wifi" -> "refresh"; else -> "lock" }, if (art == "open") Mango to Night else hue.sunk to hue.ink, 80.dp)
        H1(title); T(body, style = type.bodyLarge); Card { T(box) }
    }
    Foot { Main(main, onClick = onMain); if (second.isNotEmpty()) Quiet(second, onClick = onSecond) }
}

@Composable
fun LegalScreen(kind: String, back: () -> Unit) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    TopLine(if (kind == "privacy") "Quyền riêng tư" else "Điều khoản sử dụng", back)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp), Arrangement.spacedBy(12.dp)) {
        (if (kind == "privacy") privacy else terms).forEach { (h, t) -> H2(h); T(t) }
        val c = LocalContext.current
        Second("Xem bản đầy đủ trên trang web") { c.openUrl("https://ngoquocchung-gif.github.io/ai-kinh-doanh-ban-hang/${if (kind == "privacy") "privacy" else "terms"}/vi/") }
    }
}
val privacy = listOf(
    "Dữ liệu nằm trên máy bạn" to "Sản phẩm, giá, khách hàng, bài đã lưu và lịch đăng lưu trên điện thoại này. App chỉ gửi đi phần bạn tự bấm gửi cho Gemini. Gỡ app là xóa khỏi máy.",
    "Gemini trong app" to "Nếu bạn dán API key Gemini, key được mã hóa và chỉ nằm trên máy này. Khi bạn bấm gửi, câu lệnh và cuộc trò chuyện đó đi thẳng tới Google bằng key của bạn, không qua máy chủ nào của app. Ảnh món hàng bạn chụp hoặc chọn cũng được gửi theo cách đó, và chỉ khi bạn bấm một kiểu. Với key miễn phí, Google có thể dùng nội dung để cải thiện sản phẩm và có người xem lại. Đừng gửi thông tin riêng của khách. Xóa key ở mục Cá nhân, Khóa dùng AI.",
    "Trợ lý giọng nói" to "Chỉ khi bạn bấm Trợ lý, app mới bật micro. Tiếng bạn nói, tên món, giá, ngành hàng và màn hình đang mở đi thẳng tới Google Gemini bằng key của bạn để trợ lý nghe và trả lời. App không ghi âm, không lưu cuộc nói chuyện. Chuyển sang app khác thì micro ngừng, bấm X là tắt hẳn. Với key miễn phí, Google có thể dùng nội dung để cải thiện sản phẩm và có người nghe lại.",
    "Không thu số liệu" to "App không có máy chủ riêng, không yêu cầu đăng nhập và không ghi lại việc bạn làm gì để gửi đi nơi khác.",
    "Sao lưu của Android" to "Nếu bạn bật sao lưu của Google trên máy, bài đã lưu và lịch đăng có thể được lưu vào tài khoản Google của chính bạn để dùng khi đổi máy.",
    "Mua PRO" to "Google Play xử lý thanh toán. App không thấy số thẻ, chỉ hỏi Google Play trên máy xem gói còn hiệu lực không.",
    "Quảng cáo" to "Người dùng miễn phí có thể thấy quảng cáo Google AdMob sau khi xem kết quả. AdMob có thể dùng mã quảng cáo của máy theo lựa chọn của bạn. Người dùng PRO không thấy quảng cáo.",
    "Công cụ AI bên ngoài" to "Khi bạn gửi ảnh, prompt sang hoặc dán vào ChatGPT, Claude hay công cụ khác, chính sách của công cụ đó sẽ áp dụng. Đừng dán tên, số điện thoại hoặc địa chỉ của khách.",
)
val terms = listOf(
    "App hỗ trợ bán hàng" to "App giúp bạn viết bài và soạn câu lệnh làm ảnh, video bằng AI. Kết quả tùy ảnh, sản phẩm và công cụ bạn dùng. App không cam kết doanh thu.",
    "Bạn kiểm tra trước khi đăng" to "AI có thể viết sai. Bạn chịu trách nhiệm về giá, thông tin sản phẩm và quảng cáo của mình, nhất là mỹ phẩm, thực phẩm và bất động sản.",
    "Gói PRO" to "Gói tháng và gói năm tự gia hạn qua Google Play cho đến khi bạn hủy. Hủy rồi vẫn dùng đến hết kỳ đã trả. Gói trọn đời trả một lần, không gia hạn, dùng được chừng nào app còn hoạt động. Hoàn tiền theo chính sách của Google Play.",
    "Nội dung" to "Bạn dùng các mẫu prompt cho việc kinh doanh của mình. Không sao chép kho công cụ để bán lại hoặc phát tán.",
    "Công cụ bên ngoài" to "ChatGPT, Claude, Gemini, Canva và CapCut thuộc các công ty khác, có điều khoản và phí riêng. App không liên kết với họ.",
)
