package com.ngoquocchung.aibusinessacademy.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.ngoquocchung.aibusinessacademy.billing.BillingManager
import com.ngoquocchung.aibusinessacademy.billing.BuyState
import com.ngoquocchung.aibusinessacademy.billing.PlanOffer
import com.ngoquocchung.aibusinessacademy.core.AccessPolicy
import com.ngoquocchung.aibusinessacademy.core.Lesson

private val platforms = listOf("Facebook", "TikTok Shop", "Shopee", "Zalo", "Tiếp thị liên kết", "Cửa hàng tại chỗ")
private val levels = listOf("Chưa dùng bao giờ", "Có thử vài lần", "Dùng hằng tuần", "Dùng hằng ngày")
private val goals = listOf("Viết bài nhanh hơn", "Có đơn đều hơn", "Ảnh, video đẹp hơn", "Trả lời khách nhanh", "Bớt việc lặp lại", "Bắt đầu kinh doanh")

@Composable
fun SetupScreen(u: Ui, first: Boolean, save: (com.ngoquocchung.aibusinessacademy.core.Profile, Boolean) -> Unit, close: () -> Unit) {
    var n by rememberSaveable { mutableIntStateOf(0) }
    var p by remember { mutableStateOf(u.profile) }
    var stats by rememberSaveable { mutableStateOf(u.settings.analytics) }
    val ind = u.industries.firstOrNull { it.id == p.industry } ?: u.industries.last()
    Column(Modifier.fillMaxSize().background(hue.bg).imePadding()) {
        Box(Modifier.background(if (first) Pink else hue.bg).statusBarsPadding().fillMaxWidth()); if (first) Awning(height = 40.dp)
        Row(Modifier.fillMaxWidth().padding(12.dp, 10.dp, 20.dp, 0.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            IconBtn("back", "Quay lại") { if (n > 0) n-- else if (!first) close() }
            Bar((n + 1) / 6f, Modifier.weight(1f)); T("${n + 1}/6", style = type.bodySmall, color = hue.muted)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
            when (n) {
                0 -> { H1("Bạn kinh doanh ngành nào?"); T("Chọn một ngành chính.", color = hue.muted); Grid(u.industries.map { it.name }, setOf(ind.name)) { s -> val id = u.industries.first { it.name == s }.id; if (id != p.industry) p = p.copy(industry = id, product = "", price = "", customer = "", advantage = "") } }
                1 -> { H1("Bạn đang bán món gì nhiều nhất?"); T("Ví dụ trong bài sẽ dùng món này.", color = hue.muted); Grid(ind.products, setOf(p.product)) { p = p.copy(product = it) }; Field("Hoặc tự ghi tên món của bạn", p.product, ind.products.first()) { p = p.copy(product = it) } }
                2 -> { H1("Bạn bán ở đâu?"); T("Chọn được nhiều nơi.", color = hue.muted); Grid(platforms, p.channels) { p = p.copy(channels = if (it in p.channels) p.channels - it else p.channels + it) } }
                3 -> { H1("Bạn dùng AI đến đâu rồi?"); T("Không cần biết trước điều gì.", color = hue.muted); Grid(levels, setOf(p.level)) { p = p.copy(level = it) } }
                4 -> { H1("Bạn muốn đạt điều gì trước?"); T("Chọn một mục tiêu cho tháng này.", color = hue.muted); Grid(goals, setOf(p.goal)) { p = p.copy(goal = it) } }
                else -> {
                    H1("Lộ trình của bạn đã sẵn sàng"); T("Ví dụ và mẫu prompt sẽ theo lựa chọn dưới đây. Đổi lại lúc nào cũng được trong mục Cá nhân.", color = hue.muted)
                    Card { listOf("Ngành" to ind.name, "Sản phẩm" to p.product.ifBlank { ind.products.first() }, "Kênh bán" to p.channels.joinToString(", ").ifEmpty { "Chưa chọn" }, "Trình độ AI" to p.level, "Mục tiêu" to p.goal).forEach { (a, b) -> Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(12.dp)) { T(a, Modifier.width(100.dp), color = hue.muted); T(b, Modifier.weight(1f), type.labelMedium) } } }
                    if (first) {
                        T(advice[p.goal].orEmpty())
                        Check(stats, "Gửi số liệu sử dụng ẩn danh để cải thiện bài học. Không gồm nội dung kinh doanh của tôi.") { stats = it }
                        T("Không cần đăng nhập. 5 bài đầu luôn miễn phí.", style = type.bodySmall, color = hue.muted)
                    }
                }
            }
        }
        Foot { Main(if (n < 5) "Tiếp tục" else if (first) "Vào học" else "Lưu thay đổi") { if (n < 5) n++ else save(p, stats) } }
    }
}
private val advice = mapOf(
    "Viết bài nhanh hơn" to "Bài 1 giúp bạn đúng việc này trước tiên.", "Có đơn đều hơn" to "Chú ý bài 4 về trả lời khách và bài 5 về kế hoạch tuần.",
    "Ảnh, video đẹp hơn" to "Bài 2 và bài 3 dành cho mục tiêu này.", "Trả lời khách nhanh" to "Bài 4 có 5 tình huống khách hay nhắn.",
    "Bớt việc lặp lại" to "Bài 5 giúp bạn gom việc cả tuần vào một lịch.", "Bắt đầu kinh doanh" to "Học lần lượt từ bài 1, mỗi bài ra một thứ dùng được.",
)

@Composable
private fun Grid(items: List<String>, on: Set<String>, pick: (String) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    items.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { s -> Pick(s, s in on, Modifier.weight(1f), back = if (s in on) hue.good else hue.card) { pick(s) } }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
fun DoneScreen(u: Ui, id: String, go: Go, home: () -> Unit) {
    if (id == "nm05") { SummaryScreen(u, go, home); return }
    val l = u.lessons.firstOrNull { it.id == id } ?: return
    val next = u.lessons.getOrNull(u.lessons.indexOf(l) + 1)
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        Box(Modifier.background(Pink).statusBarsPadding().fillMaxWidth()); Awning(height = 40.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp, 40.dp), Arrangement.spacedBy(14.dp)) {
            ProductArt(u.industry.id, "Gian hàng vừa mở", Modifier.size(130.dp).clip(R14)); H1("Xong bài ${l.order}!")
            T("Kết quả bạn lưu nằm trong Nhật ký thực hành.", style = type.bodyLarge)
            Card { T("Chuỗi học: ${u.streak} ngày", style = type.titleMedium); T("Tổng điểm: ${u.xp} XP") }
        }
        Foot { if (next != null) Main("Sang bài ${next.order}: ${next.title}") { go("lesson/${next.id}") }; Quiet("Về trang chủ", onClick = home) }
    }
}

@Composable
private fun SummaryScreen(u: Ui, go: Go, home: () -> Unit) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    val all = AccessPolicy.freeIds.all { it in u.done }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Column(Modifier.background(hue.hero).statusBarsPadding()) { Awning(height = 40.dp); Column(Modifier.padding(20.dp), Arrangement.spacedBy(8.dp)) { T(if (all) "Chúc mừng, 5 gian đã sáng đèn!" else "Xong bài 5!", style = type.displaySmall, color = Color.White); T(if (all) "Bạn đã học xong 5 kỹ năng dùng được ngay cho shop." else "Bạn còn vài bài miễn phí chưa học.", color = OnHero) } }
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(14.dp)) {
            Card {
                listOf("nm01" to ("Bài đăng Facebook" to "Ra đề bài rõ ràng cho AI"), "nm02" to ("Ảnh quảng cáo" to "Đổi phông nền mà không sai sản phẩm"), "nm03" to ("Kịch bản TikTok 30 giây" to "Chia cảnh, viết lời thoại, caption"), "nm04" to ("Mẫu trả lời khách" to "Chốt đơn lịch sự, không gây áp lực"), "nm05" to ("Kế hoạch 7 ngày" to "Ghép tất cả thành lịch làm việc")).forEach { (id, t) ->
                    val saved = u.journal.count { it.lessonId == id }
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { go("lesson/$id") }.padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Ico(if (id in u.done) "tick" else "next", hue.accent, box = 20.dp); Column(Modifier.weight(1f)) { T(t.first, style = type.labelMedium); T(if (saved > 0) "${t.second}. Đã lưu $saved kết quả" else t.second, style = type.bodySmall, color = hue.muted) }
                    }
                }
            }
            T("5 bài này và mọi kết quả đã lưu luôn mở, kể cả khi bạn không mua PRO.")
        }
    }
    Foot { Main("Xem các khóa nâng cao") { go("pro") }; Quiet("Về trang chủ", onClick = home) }
}

@Composable
fun LockedScreen(u: Ui, id: String, go: Go, close: () -> Unit) {
    val l = u.lessons.firstOrNull { it.id == id }
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        TopLine(u.catalog?.courses?.firstOrNull { it.id == l?.courseId }?.name ?: "Bài PRO", close)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(16.dp)) {
            Column(Modifier.clip(RoundedCornerShape(5.dp, 5.dp, 14.dp, 14.dp))) {
                Awning(height = 36.dp)
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Shutter(Modifier.fillMaxSize())
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(64.dp).clip(RoundedCornerShape(50)).background(Leaf), contentAlignment = Alignment.Center) { Ico("lock", Mango) }; T("Gian này mở với PRO", Modifier.clip(RoundedCornerShape(8.dp)).background(hue.card).padding(14.dp, 6.dp), type.labelMedium) }
                }
            }
            H1(if (l != null) "Bài ${l.order}: ${l.title}" else "Bài này thuộc gói PRO"); if (l != null) T("Khoảng ${l.minutes} phút, có bài tập với sản phẩm của bạn.", color = hue.muted)
        }
        Foot { Main("Xem gói PRO") { go("pro") }; Quiet("Về trang trước", onClick = close) }
    }
}

@Composable
fun ProScreen(u: Ui, ready: Boolean, offers: List<PlanOffer>, state: BuyState, buy: (PlanOffer) -> Unit, seen: () -> Unit, go: Go, close: () -> Unit, clear: () -> Unit) {
    LaunchedEffect(Unit) { seen() }
    if (state == BuyState.PENDING) { Notice("wait", "Đang chờ Google Play xác nhận", "PRO sẽ tự mở khi thanh toán xong. Bạn có thể học tiếp bài miễn phí.", "Nếu bạn trả tiền tại cửa hàng hoặc qua ngân hàng, việc xác nhận có thể mất thêm thời gian. Đừng đăng ký lần hai.", "Học tiếp trong lúc chờ", { clear(); close() }, "Kiểm tra lại", { go("restore") }); return }
    if (u.grant != null) { Notice("open", "PRO đã mở trên máy này", "Bạn học được các bài PRO, dùng kho mẫu và không thấy quảng cáo.", "Quản lý hoặc hủy thuê bao trong Google Play lúc nào cũng được.", "Vào học viện", { clear(); go("academy") }, "Đóng", { clear(); close() }); return }
    val have = (u.catalog?.lessons?.count { !it.free } ?: 0)
    var pick by rememberSaveable { mutableStateOf(BillingManager.YEARLY) }
    val chosen = offers.firstOrNull { it.planId == pick } ?: offers.firstOrNull()
    Column(Modifier.fillMaxSize().background(hue.bg)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(Modifier.background(hue.hero).statusBarsPadding()) {
                Awning(height = 40.dp, a = Mango, b = Color(0xFFFFF0C7))
                Column(Modifier.padding(20.dp, 4.dp, 20.dp, 22.dp), Arrangement.spacedBy(8.dp)) {
                    Row { Box(Modifier.weight(1f)); IconBtn("close", "Đóng", Color.White, onClick = close) }
                    T("Mở cửa cả dãy phố", style = type.displaySmall, color = Color.White)
                    T("Các khóa nâng cao và kho mẫu prompt cho người bán hàng.", color = OnHero)
                    if (AccessPolicy.freeIds.all { it in u.done }) T("Bạn đã xong khóa nhập môn: viết bài, làm ảnh, kịch bản, chốt đơn và kế hoạch 7 ngày.", color = Color.White)
                }
            }
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(16.dp)) {
                H2("Có gì cho ngành ${u.industry.name.lowercase()}")
                listOf(u.fill("Bài học dùng ví dụ ngành ${u.industry.name.lowercase()}, ngay với {san_pham}"), "Lộ trình ${u.catalog?.totalLessons ?: 400} bài trong 12 khóa, mở thêm mỗi khi có bài mới", "Kho mẫu prompt theo ngành, kênh bán và mục tiêu", "Quy trình và tài liệu cho việc bán hàng hằng ngày", "Không quảng cáo").forEach { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Ico("tick", hue.accent, box = 20.dp); T(it, Modifier.weight(1f)) } }
                if (have > 0) T("Danh sách bài đang có nằm trong Học viện. Xem trước tiêu đề rồi hãy quyết định.", style = type.bodySmall, color = hue.muted)
                if (offers.isEmpty()) Card(color = hue.tip) { T(if (ready) "Chưa lấy được giá từ Google Play" else "Gói PRO chưa mở bán", style = type.titleMedium); T(if (ready) "Kiểm tra mạng và tài khoản Google Play trên máy rồi mở lại màn hình này." else "5 bài miễn phí vẫn dùng bình thường.") }
                val monthly = offers.firstOrNull { it.planId == BillingManager.MONTHLY }
                offers.forEach { o ->
                    val on = o == chosen; val year = o.planId == BillingManager.YEARLY
                    val less = if (year && monthly != null && monthly.currency == o.currency) (monthly.micros * 12 - o.micros) / 1_000_000 else 0
                    Row(Modifier.fillMaxWidth().clip(R14).background(if (on) hue.tip else hue.card).border(2.dp, if (on) hue.accent else hue.shade, R14).clickable(role = Role.RadioButton) { pick = o.planId }.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { T(if (year) "Gói năm" else "Gói tháng", style = type.labelLarge); T(if (less > 0) "Ít hơn ${"%,d".format(java.util.Locale.GERMANY, less)} ${if (o.currency == "VND") "đ" else o.currency} so với trả 12 tháng" else if (year) "Trả một lần mỗi năm" else "Trả từng tháng", style = type.bodySmall) }
                        T(o.price, style = type.titleLarge)
                    }
                }
                if (chosen != null) {
                    T("Google Play tự động gia hạn ${chosen.price} mỗi ${if (chosen.planId == BillingManager.YEARLY) "năm" else "tháng"} cho đến khi bạn hủy.", style = type.bodySmall, color = hue.muted)
                    T("Hủy lúc nào cũng được trong Google Play, mục Thanh toán và gói thuê bao. Hủy rồi vẫn học PRO đến hết kỳ đã trả.", style = type.bodySmall, color = hue.muted)
                }
                T("ChatGPT, Canva và các công cụ khác có thể thu phí riêng, không nằm trong gói này. App dạy kỹ năng, không cam kết doanh thu.", style = type.bodySmall, color = hue.muted)
                when (state) {
                    BuyState.FAILED -> Card(color = hue.bad) { T("Giao dịch chưa xong. Bạn chưa được mở PRO; thử lại hoặc xem trạng thái đơn trong Google Play.") }
                    BuyState.UNVERIFIED -> Card(color = hue.tip) { T("Google Play đã nhận giao dịch nhưng app chưa xác minh được. Kiểm tra mạng rồi bấm Khôi phục gói đã mua.") }
                    else -> Unit
                }
            }
        }
        Foot {
            if (chosen != null) Main(if (state == BuyState.WORKING) "Đang xử lý..." else "Đăng ký ${if (chosen.planId == BillingManager.YEARLY) "gói năm" else "gói tháng"} ${chosen.price}", enabled = state != BuyState.WORKING) { buy(chosen) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Quiet("Khôi phục gói đã mua") { go("restore") }; Quiet("Để sau", onClick = close) }
        }
    }
}

@Composable
fun RestoreScreen(u: Ui, ready: Boolean, state: BuyState, retry: () -> Unit, go: Go, close: () -> Unit) {
    LaunchedEffect(Unit) { if (ready) retry() }
    when {
        !ready -> Notice("shut", "Gói PRO chưa mở bán", "Bản app này chưa có gói nào để khôi phục.", "5 bài miễn phí vẫn dùng bình thường.", "Về trang trước", close)
        state == BuyState.WORKING -> Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        u.grant != null -> Notice("open", "PRO đã mở trên máy này", "Tiến độ và nhật ký trên máy vẫn giữ nguyên.", "Quản lý hoặc hủy thuê bao trong Google Play.", "Vào học viện", { go("academy") }, "Đóng", close)
        state == BuyState.PENDING -> Notice("wait", "Google Play vẫn đang chờ thanh toán", "PRO sẽ tự mở khi thanh toán xong.", "Đừng đăng ký lần hai.", "Đóng", close, "Kiểm tra lại", retry)
        state == BuyState.UNVERIFIED || state == BuyState.FAILED -> Notice("wifi", "Chưa kiểm tra được gói đã mua", "Kiểm tra mạng và tài khoản Google Play trên máy.", "Gói của bạn không mất. App chỉ cần xác minh lại.", "Thử lại", retry, "Đóng", close)
        else -> Notice("shut", "Không thấy gói PRO đang hoạt động", "Kiểm tra Google Play có đang dùng đúng tài khoản đã mua không.", "Nếu gói đã hết hạn, tiến độ và nhật ký của bạn vẫn còn nguyên.", "Xem gói PRO", { go("pro") }, "Đóng", close)
    }
}

@Composable
fun Notice(art: String, title: String, body: String, box: String, main: String, onMain: () -> Unit, second: String = "", onSecond: () -> Unit = {}) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    Box(Modifier.background(Pink).statusBarsPadding().fillMaxWidth()); Awning(height = 40.dp)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp, 56.dp), Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)).background(if (art == "shut") hue.sunk else Mango), contentAlignment = Alignment.Center) { Ico(when (art) { "open" -> "shop"; "wait" -> "calendar"; "wifi" -> "close"; else -> "lock" }, if (art == "shut") hue.ink else Night, box = 48.dp) }
        H1(title); T(body, style = type.bodyLarge); Card { T(box) }
    }
    Foot { Main(main, onClick = onMain); if (second.isNotEmpty()) Quiet(second, onClick = onSecond) }
}

@Composable
fun LegalScreen(kind: String, back: () -> Unit) = Column(Modifier.fillMaxSize().background(hue.bg)) {
    TopLine(if (kind == "privacy") "Quyền riêng tư" else "Điều khoản sử dụng", back)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp), Arrangement.spacedBy(12.dp)) {
        (if (kind == "privacy") privacy else terms).forEach { (h, t) -> H2(h); T(t) }
    }
}
val privacy = listOf(
    "Dữ liệu nằm trên máy bạn" to "Sản phẩm, giá, khách hàng, nhật ký, lịch đăng và prompt chỉ lưu trên điện thoại này. App không gửi chúng đi. Gỡ app là xóa hết.",
    "Số liệu sử dụng" to "Chỉ gửi khi bạn đồng ý: mở app, bắt đầu và xong bài nào, xem màn hình PRO. Số liệu gắn với một mã ngẫu nhiên của lần cài, không gắn với tên hay số điện thoại. Tắt lúc nào cũng được trong mục Cá nhân.",
    "Mua PRO" to "Google Play xử lý thanh toán. App không thấy số thẻ. Máy chủ chỉ nhận mã giao dịch và mã cài đặt để hỏi Google Play xem gói còn hiệu lực không.",
    "Quảng cáo" to "Người dùng miễn phí có thể thấy quảng cáo Google AdMob sau khi xong bài. AdMob có thể dùng mã quảng cáo của máy theo lựa chọn của bạn. Người dùng PRO không thấy quảng cáo.",
    "Công cụ AI bên ngoài" to "Khi bạn dán prompt vào ChatGPT, Claude hay công cụ khác, chính sách của công cụ đó sẽ áp dụng. Đừng dán tên, số điện thoại hoặc địa chỉ của khách.",
)
val terms = listOf(
    "App dùng để học" to "Nội dung giúp bạn học cách dùng AI trong bán hàng. Kết quả tùy sản phẩm và cách bạn áp dụng. App không cam kết doanh thu.",
    "Bạn kiểm tra trước khi đăng" to "AI có thể viết sai. Bạn chịu trách nhiệm về giá, thông tin sản phẩm và quảng cáo của mình, nhất là mỹ phẩm, thực phẩm và bất động sản.",
    "Gói PRO" to "Thuê bao tự gia hạn qua Google Play cho đến khi bạn hủy. Hủy rồi vẫn dùng đến hết kỳ đã trả. Hoàn tiền theo chính sách của Google Play.",
    "Nội dung" to "Bạn dùng các mẫu prompt cho việc kinh doanh của mình. Không sao chép bài học để bán lại hoặc phát tán.",
    "Công cụ bên ngoài" to "ChatGPT, Claude, Gemini, Canva và CapCut thuộc các công ty khác, có điều khoản và phí riêng. App không liên kết với họ.",
)
