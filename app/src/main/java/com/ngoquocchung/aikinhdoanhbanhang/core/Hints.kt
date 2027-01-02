package com.ngoquocchung.aikinhdoanhbanhang.core

/** Lời giải thích cho một ô điền: ghi gì, ví dụ thế nào, và các gợi ý bấm một cái là điền. */
data class Hint(val label: String, val help: String, val example: String, val picks: List<String> = emptyList())

/** Người bán không quen với chữ như "khách hàng mục tiêu" hay "ưu điểm", nên ô nào cũng phải nói rõ bằng lời thường. */
object Hints {
    const val PRICE = "điền giá bán"; const val CUSTOMER = "điền khách hàng"; const val ADVANTAGE = "điền ưu điểm có thật"
    val info = listOf(PRICE, CUSTOMER, ADVANTAGE)

    private val prices = mapOf(
        "thoi_trang" to "289.000đ một chiếc, mua 2 giảm 10%", "my_pham" to "245.000đ một tuýp 50 ml", "nha_hang" to "55.000đ một suất", "ca_phe" to "35.000đ ly vừa, 45.000đ ly lớn",
        "bat_dong_san" to "2,4 tỷ đồng, còn thương lượng", "noi_that" to "1.850.000đ, đã gồm công lắp", "nong_san" to "45.000đ một ký, từ 5 ký giao tận nhà", "khac" to "199.000đ một cái",
    )
    private val customers = mapOf(
        "thoi_trang" to listOf("nữ văn phòng 25 đến 35 tuổi", "sinh viên thích đồ giá mềm", "mẹ sau sinh", "người ngoại cỡ", "nam giới đi làm"),
        "my_pham" to listOf("nữ 20 đến 35 tuổi", "người hay ra ngoài trời", "người có da dầu", "người có da khô", "nam giới mới chăm da"),
        "nha_hang" to listOf("dân văn phòng quanh quán", "gia đình ăn cuối tuần", "sinh viên gần trường", "nhóm bạn tụ tập", "người đặt giao tận nơi"),
        "ca_phe" to listOf("người làm việc quanh quán", "sinh viên ngồi học", "bạn bè hẹn nhau", "khách mua mang đi", "người thích cà phê đậm"),
        "bat_dong_san" to listOf("vợ chồng trẻ đang thuê nhà", "gia đình có con nhỏ", "người mua để cho thuê", "sinh viên tìm phòng trọ", "người cần mặt bằng mở quán"),
        "noi_that" to listOf("người thuê căn hộ nhỏ", "vợ chồng mới cưới", "người làm việc tại nhà", "gia đình vừa xây nhà", "chủ quán đang mở tiệm"),
        "nong_san" to listOf("gia đình có con nhỏ", "người mua biếu quê", "người ăn uống lành mạnh", "quán ăn mua số lượng nhiều", "dân văn phòng mua chung"),
        "khac" to listOf("người mua cho gia đình", "người mua làm quà", "người mới dùng lần đầu", "người mua số lượng nhiều", "khách quen của shop"),
    )
    private val advantages = mapOf(
        "thoi_trang" to listOf("vải thoáng mát", "có đủ size S đến XL", "không nhăn nhiều", "giặt máy được", "được đổi size trong 7 ngày", "có sẵn hàng, giao nhanh"),
        "my_pham" to listOf("có số công bố sản phẩm", "kết cấu mỏng, không bết", "không mùi", "nhỏ gọn, dễ mang theo", "hạn dùng còn dài", "có tem chính hãng"),
        "nha_hang" to listOf("nấu trong ngày", "giao trong 30 phút quanh quán", "suất đầy đặn", "chọn được món", "có chỗ để xe", "nhận đặt tiệc"),
        "ca_phe" to listOf("rang xay tại quán", "chỗ ngồi yên tĩnh", "có ổ cắm và wifi", "chọn được độ ngọt", "mở cửa từ sáng sớm", "có giao tận nơi"),
        "bat_dong_san" to listOf("đã có sổ", "gần trường, gần chợ", "đường ô tô vào được", "xem nhà được ngay", "có sẵn nội thất", "giá thương lượng trực tiếp với chủ"),
        "noi_that" to listOf("giao và lắp tại nhà", "gỗ dày, chắc", "làm theo kích thước riêng", "bảo hành 12 tháng", "dễ lau chùi", "gấp gọn được"),
        "nong_san" to listOf("hái trong ngày", "có địa chỉ vườn rõ ràng", "được đổi nếu hư hỏng", "đóng thùng kỹ, gửi đi tỉnh được", "đúng mùa", "cho ăn thử"),
        "khac" to listOf("có ảnh thật", "được đổi trả trong 7 ngày", "có bảo hành", "có sẵn hàng, giao nhanh", "được xem hàng trước khi trả tiền", "có người hướng dẫn sử dụng"),
    )
    private fun <V> Map<String, V>.at(id: String) = this[id] ?: getValue("khac")

    fun price(industry: String) = Hint("Giá bán cho khách", "Số tiền khách phải trả, đừng ghi giá nhập. Đang giảm giá hay có phí giao thì ghi luôn.", prices.at(industry))
    fun customer(industry: String) = Hint("Món này bán cho ai?", "Người hay mua món này nhất: nam hay nữ, khoảng bao nhiêu tuổi, làm gì. Không cần ghi tên ai. Bấm gợi ý hoặc tự ghi.", customers.at(industry).first(), customers.at(industry))
    fun advantage(industry: String) = Hint("Món này có gì hay?", "Lý do khách nên mua: chất liệu, kích cỡ, độ tươi, bảo hành, cách giao. Chỉ bấm điều đúng với món của bạn, điều không có thì đừng chọn.", advantages.at(industry).take(2).joinToString(", "), advantages.at(industry))

    private class Rule(val key: Regex, val help: String, val example: String)
    private fun r(key: String, help: String, example: String) = Rule(Regex(key), help, example)
    /** Xếp từ riêng tới chung, gặp dòng hợp đầu tiên thì dùng. */
    private val rules = listOf(
        r("^dán.*(prompt)", "Sao chép câu lệnh cũ của bạn rồi dán vào đây.", "dán câu lệnh vào đây"),
        r("^dán.*số", "Chép các con số từ sổ bán hàng hoặc từ sàn, mỗi dòng một số.", "ví dụ: tháng 10 bán 42, tháng 11 bán 55"),
        r("^dán", "Sao chép nội dung đó ở nơi khác rồi dán vào đây. Nhớ xóa tên, số điện thoại của khách.", "chạm giữ rồi bấm Dán"),
        r("người làm.*đơn|đơn.*người làm", "Shop có mấy người làm, mỗi ngày khoảng bao nhiêu đơn.", "ví dụ: 2 người, 15 đơn một ngày"),
        r("căn hoặc phòng", "Bạn đang lo mấy căn hoặc mấy phòng, có mấy người cùng làm.", "ví dụ: 12 phòng, 2 người"),
        r("^nghề", "Bạn làm nghề gì, tiệm lớn hay nhỏ, bán món hoặc làm việc gì là chính.", "ví dụ: tiệm sửa điện thoại, 2 thợ, chủ yếu thay màn hình"),
        r("^vị trí", "Nhà đất ở đâu, rộng bao nhiêu, giá bao nhiêu, hiện đang thế nào.", "ví dụ: gần chợ Bà Chiểu, 62 m2, 2,4 tỷ, đang để trống"),
        r("từng khoản", "Ghi từng khoản tiền vào hoặc ra và số tiền của nó.", "ví dụ: tiền thuê 5 triệu, điện 1 triệu, lương 8 triệu"),
        r("^tên, giá|^tên.*giá", "Tên món bạn bán và giá khách phải trả.", "ví dụ: bún bò, 45.000đ một tô"),
        r("%|tỷ lệ", "Ghi số phần trăm.", "ví dụ: 10%"),
        r("số phút|^phút", "Mấy phút, chỉ cần ghi con số.", "ví dụ: 15"),
        r("số đo|kích thước|rộng x cao|^cỡ", "Đo món hàng rồi ghi dài, rộng, cao hoặc cỡ.", "ví dụ: 100 x 60 x 75 cm"),
        r("^số liệu|dữ kiện", "Con số hoặc thông tin bạn biết chắc là đúng.", "ví dụ: bán 120 cái, 5 cái bị trả"),
        r("^số", "Chỉ cần ghi con số. Chưa biết chắc thì ước lượng hoặc bỏ trống.", "ví dụ: 10"),
        r("ngày|tháng|^giờ|thời gian", "Ghi ngày, giờ hoặc tháng bạn muốn nói tới.", "ví dụ: 20/1 hoặc 17 giờ"),
        r("^giá|số tiền", "Ghi số tiền, kèm chữ nghìn, triệu hoặc đồng cho rõ.", "ví dụ: 250.000đ"),
        r("^m2|diện tích", "Diện tích tính bằng mét vuông.", "ví dụ: 62 m2"), r("^kg", "Cân nặng tính bằng ký.", "ví dụ: 5 kg"),
        r("chính sách", "Shop cho đổi trả, bảo hành, giao hàng thế nào.", "ví dụ: đổi trong 7 ngày, khách trả phí gửi lại"),
        r("khu|nơi|địa điểm", "Tên khu vực, đường hoặc chỗ bạn muốn nói tới.", "ví dụ: quanh chợ Bến Thành"),
        r("lý do", "Vì sao lại như vậy, ghi thật và ngắn.", "ví dụ: hàng về trễ vì mưa bão"),
        r("lỗi|vấn đề", "Chuyện gì đang không ổn, ghi như kể cho bạn nghe.", "ví dụ: giao nhầm màu"),
        r("^5 món|liệt kê|danh sách", "Ghi từng thứ một, cách nhau bằng dấu phẩy.", "ví dụ: áo sơ mi, quần jean, váy liền"),
        r("^món|sản phẩm|tên món|loại hàng|dịch vụ", "Tên món hoặc dịch vụ bạn muốn nói tới.", "ví dụ: kệ sách gỗ 5 tầng"),
        r("^tả|tóm tắt", "Tả vài chữ về điều bạn thấy.", "ví dụ: nền trắng, áo treo móc, ánh sáng cửa sổ"),
        r("^tên", "Ghi tên. Tên của khách thì đừng ghi.", "ví dụ: Shop Nhà Mây"),
        r("^chủ đề|nội dung|tiêu đề|từ khóa|câu hỏi", "Điều bạn muốn nói tới, vài chữ là đủ.", "ví dụ: cách chọn size áo"),
        r("^việc|mục tiêu|quyết định", "Bạn muốn làm xong việc gì.", "ví dụ: trả lời tin nhắn nhanh hơn"),
        r("/", "Chọn một trong các ý ghi ở tên ô.", "ghi ý bạn chọn"),
    )
    private const val OPEN = "Ghi ngắn gọn điều đúng với việc của bạn. Chưa có thì bỏ trống, AI sẽ hỏi lại."

    /** [name] là chữ trong ngoặc vuông của mẫu, [label] là tên ô đã đặt cho dễ hiểu. */
    fun of(name: String, label: String, industry: String): Hint = when (val k = name.lowercase()) {
        PRICE -> price(industry); CUSTOMER -> customer(industry); ADVANTAGE -> advantage(industry)
        "điền câu khách hay hỏi" -> Hint(label, "Câu khách hay nhắn hỏi trước khi mua.", "ví dụ: có ship tỉnh không ạ?")
        "điền câu trả lời của shop" -> Hint(label, "Bạn thường trả lời câu đó thế nào.", "ví dụ: dạ có, phí 30.000đ ạ")
        "điền điều khách hay lo" -> Hint(label, "Điều làm khách chần chừ chưa mua.", "ví dụ: sợ mặc không vừa")
        "điền cách shop trả lời" -> Hint(label, "Bạn làm gì để khách yên tâm hơn.", "ví dụ: được đổi size trong 7 ngày")
        "điền tiêu chí so sánh" -> Hint(label, "Khách hay so món này với chỗ khác ở điểm nào.", "ví dụ: giá, chất vải, bảo hành")
        "điền câu mở đầu" -> Hint(label, "Câu đầu tiên để khách dừng lại xem.", "ví dụ: Mặc đi làm cả ngày vẫn mát")
        "điền lời mời khách nhắn tin" -> Hint(label, "Câu mời khách nhắn cho shop.", "ví dụ: Nhắn chiều cao, cân nặng để em tư vấn size")
        "điền câu giới thiệu" -> Hint(label, "Một câu nói món này là gì.", "ví dụ: Đây là áo linen mặc đi làm")
        else -> rules.firstOrNull { it.key.containsMatchIn(k) }?.let { Hint(label, it.help, it.example) }
            // Ô "ghi" chung chung: đoán theo tên ô lấy từ chữ đứng trước.
            ?: rules.firstOrNull { k == "ghi" && it.key.containsMatchIn(label.lowercase()) && !it.key.pattern.startsWith("^dán") }?.let { Hint(label, it.help, it.example) }
            ?: Hint(label, OPEN, "ghi vài chữ là đủ")
    }

    /** Bấm gợi ý: chưa có thì thêm vào, có rồi thì bỏ ra. */
    fun toggle(value: String, pick: String): String {
        val now = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }; val own = pick.split(",").map { it.trim() }
        return (if (own.all { it in now }) now - own.toSet() else now + own.filter { it !in now }).joinToString(", ")
    }
    fun has(value: String, pick: String): Boolean { val now = value.split(",").map { it.trim() }; return pick.split(",").all { it.trim() in now } }
}
