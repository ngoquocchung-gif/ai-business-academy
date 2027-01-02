package com.ngoquocchung.aikinhdoanhbanhang.core

import kotlinx.serialization.Serializable

enum class Kind(val label: String) { IMAGE("Làm ảnh"), VIDEO("Làm video"), TEXT("Viết bài") }

/** Ai xuất hiện trong ảnh hoặc video. */
enum class Cast(val label: String, val rule: String) {
    PRODUCT("Chỉ sản phẩm", "Không có người, không có bàn tay, chỉ có sản phẩm và bối cảnh."),
    MODEL("Có người mẫu", "Một người mẫu Việt Nam trưởng thành, rõ ràng trên 25 tuổi, do AI tạo ra, không giống người thật nào, ăn mặc kín đáo, dùng hoặc mặc sản phẩm tự nhiên."),
    HANDS("Chỉ bàn tay", "Chỉ thấy bàn tay của một người lớn, không thấy mặt. Bàn tay đủ năm ngón, cầm sản phẩm tự nhiên."),
}

/** Một chức năng: khách đưa ảnh, bấm một cái là ra kết quả. [idea] là việc cần làm. */
data class Fn(val id: String, val name: String, val kind: Kind, val cast: Cast?, val idea: String, val free: Boolean = false)

/** Lựa chọn đi kèm. Để trống [backdrop] thì AI tự chọn bối cảnh hợp với món hàng. */
@Serializable
data class Options(val ratio: String = "4:5", val seconds: Int = 8, val videoRatio: String = "9:16", val backdrop: String = "", val tone: String = "Gần gũi", val note: String = "")

/** Kết quả của chức năng làm ảnh, làm video: prompt đem dán vào công cụ tạo ảnh, video. */
@Serializable
data class Made(val prompt: String, val meaning: String, val tip: String)

object Functions {
    val ratios = listOf("1:1", "4:5", "9:16", "16:9")
    val videoRatios = listOf("9:16", "16:9")
    val seconds = listOf(4, 6, 8, 10)
    val tones = listOf("Gần gũi", "Vui, hóm hỉnh", "Sang trọng", "Ngắn, thẳng")
    val backdrops = listOf("Tự chọn", "Nền trắng", "Nền màu", "Trong nhà", "Ngoài trời", "Quán cà phê", "Không khí Tết")

    private fun img(id: String, name: String, cast: Cast, idea: String, free: Boolean = false) = Fn("anh_$id", name, Kind.IMAGE, cast, idea, free)
    private fun vid(id: String, name: String, cast: Cast, idea: String, free: Boolean = false) = Fn("video_$id", name, Kind.VIDEO, cast, idea, free)
    private fun txt(id: String, name: String, idea: String, free: Boolean = false) = Fn("bai_$id", name, Kind.TEXT, null, idea, free)

    val all: List<Fn> = listOf(
        img("nen_trang", "Nền trắng đăng sàn", Cast.PRODUCT, "Sản phẩm nằm giữa nền trắng tinh, chiếm khoảng 80% khung hình, bóng đổ mềm ngay dưới chân, đủ chuẩn làm ảnh chính trên sàn thương mại điện tử", true),
        img("nang_som", "Nắng sớm trên bàn gỗ", Cast.PRODUCT, "Sản phẩm đặt trên mặt bàn gỗ sáng cạnh cửa sổ, nắng sớm chiếu xiên, vài chiếc lá mờ phía sau", true),
        img("nen_mau", "Quảng cáo nền màu", Cast.PRODUCT, "Sản phẩm trên nền một màu đậm hợp với màu món hàng, ánh sáng studio sắc nét kiểu ảnh quảng cáo"),
        img("bay_phang", "Bày phẳng nhìn từ trên", Cast.PRODUCT, "Chụp thẳng từ trên xuống, sản phẩm bày phẳng gọn gàng, thêm hai ba món đồ phụ hợp cảnh"),
        img("treo_moc", "Treo móc, treo tường", Cast.PRODUCT, "Sản phẩm treo ngay ngắn trên móc hoặc tường sáng, thấy rõ dáng và độ rủ"),
        img("lo_lung", "Lơ lửng", Cast.PRODUCT, "Sản phẩm lơ lửng giữa không trung, tự phồng đúng dáng như có người mặc hoặc đang dùng, bóng đổ nhẹ phía dưới"),
        img("can_chat_lieu", "Cận chất liệu", Cast.PRODUCT, "Chụp rất gần để thấy rõ chất liệu, bề mặt và chi tiết hoàn thiện, hậu cảnh mờ"),
        img("buc_cao_cap", "Bục trưng bày cao cấp", Cast.PRODUCT, "Sản phẩm đặt trên bục đá tròn, nền chuyển màu dịu, ánh sáng viền sang trọng"),
        img("trong_shop", "Bày trong cửa hàng", Cast.PRODUCT, "Sản phẩm được trưng bày nổi bật trong một cửa hàng nhỏ sạch sẽ ở Việt Nam, đèn ấm"),
        img("tet", "Không khí Tết", Cast.PRODUCT, "Sản phẩm giữa không khí Tết Việt Nam: hoa mai hoặc hoa đào, màu đỏ vàng vừa phải, không che sản phẩm"),
        img("hop_qua", "Làm quà tặng", Cast.PRODUCT, "Sản phẩm nằm trong hộp quà mở nắp, giấy lót và ruy băng, cảm giác vừa được tặng"),
        img("bia", "Ảnh bìa chừa chỗ đặt chữ", Cast.PRODUCT, "Sản phẩm lệch một bên, nửa khung còn lại để trống, nền dịu để tự thêm chữ sau"),
        img("don_nen", "Dọn nền lộn xộn", Cast.PRODUCT, "Giữ nguyên góc chụp của ảnh gốc, chỉ xóa đồ thừa phía sau và thay bằng nền gọn, sạch, ánh sáng đều"),
        img("sang_net", "Làm sáng, rõ ảnh gốc", Cast.PRODUCT, "Giữ nguyên khung hình của ảnh gốc, chỉ chỉnh sáng, cân màu trắng, giảm nhiễu, làm rõ nét, không thay nền"),

        img("mau_nu", "Người mẫu nữ", Cast.MODEL, "Người mẫu nữ đứng tự nhiên trong studio sáng, thấy trọn sản phẩm từ trên xuống dưới", true),
        img("mau_nam", "Người mẫu nam", Cast.MODEL, "Người mẫu nam đứng tự nhiên trong studio sáng, thấy trọn sản phẩm từ trên xuống dưới"),
        img("dao_pho", "Dạo phố", Cast.MODEL, "Người mẫu đang bước trên phố Việt Nam lúc nắng đẹp, hậu cảnh mờ nhẹ, dáng đi thoải mái"),
        img("ca_phe", "Ngồi quán cà phê", Cast.MODEL, "Người mẫu ngồi trong quán cà phê ấm cúng cạnh cửa sổ, sản phẩm nổi bật trong khung"),
        img("cong_so", "Đi làm, công sở", Cast.MODEL, "Người mẫu ở văn phòng sáng sủa, gọn gàng, đang dùng sản phẩm trong lúc làm việc"),
        img("soi_guong", "Soi gương thử đồ", Cast.MODEL, "Người mẫu soi gương lớn trong phòng ngủ gọn gàng, tay cầm điện thoại che một phần mặt, như ảnh khách tự chụp"),
        img("tap_chi", "Kiểu tạp chí", Cast.MODEL, "Người mẫu tạo dáng dứt khoát, ánh sáng tương phản, phông nền tối giản như ảnh bìa tạp chí"),
        img("bien", "Đi biển, du lịch", Cast.MODEL, "Người mẫu dạo trên bãi biển lúc chiều, gió nhẹ, màu nắng ấm"),
        img("dang_day", "Dáng đầy đặn", Cast.MODEL, "Người mẫu có dáng người đầy đặn, tự tin và vui vẻ, sản phẩm vừa vặn, dễ hình dung cho khách ngoại cỡ"),
        img("trung_nien", "Khách trung niên", Cast.MODEL, "Người mẫu khoảng 45 đến 55 tuổi, gần gũi, đang dùng sản phẩm tại nhà"),
        img("tu_chup", "Khách tự chụp", Cast.MODEL, "Ảnh như khách tự chụp bằng điện thoại, ánh sáng đời thường, không quá hoàn hảo"),

        img("cam_tay", "Cầm trên tay", Cast.HANDS, "Một bàn tay cầm sản phẩm trước nền sáng, thấy rõ kích cỡ thật so với bàn tay", true),
        img("mo_hop", "Mở hộp", Cast.HANDS, "Hai bàn tay đang mở hộp trơn không có logo, sản phẩm vừa lộ ra"),
        img("dang_dung", "Đang dùng thử", Cast.HANDS, "Hai bàn tay đang dùng sản phẩm đúng công dụng trên mặt bàn, ánh sáng ban ngày"),
        img("so_co", "So kích cỡ", Cast.HANDS, "Bàn tay đặt cạnh sản phẩm để khách thấy đúng tỷ lệ, không phóng to sản phẩm"),
        img("trao_khach", "Trao cho khách", Cast.HANDS, "Một bàn tay trao sản phẩm đã gói gọn cho bàn tay khác qua quầy"),

        vid("xoay", "Xoay chậm một vòng", Cast.PRODUCT, "Sản phẩm xoay chậm một vòng trên nền studio sạch, máy quay đứng yên", true),
        vid("gio", "Treo móc, gió nhẹ", Cast.PRODUCT, "Sản phẩm treo gần cửa sổ sáng, khẽ đung đưa trong gió nhẹ"),
        vid("lo_lung", "Lơ lửng, tự phồng dáng", Cast.PRODUCT, "Sản phẩm bay lên lơ lửng rồi tự phồng ra đúng dáng thật"),
        vid("bay_phang", "Đồ tự xếp nhìn từ trên", Cast.PRODUCT, "Nhìn từ trên xuống, các món phụ trượt vào xếp gọn quanh sản phẩm"),
        vid("can", "Lướt cận chất liệu", Cast.PRODUCT, "Máy quay lướt thật gần dọc bề mặt, thấy rõ chất liệu và chi tiết"),
        vid("nang", "Nắng lướt qua", Cast.PRODUCT, "Sản phẩm đứng yên, vệt nắng cửa sổ lướt chậm qua từ trái sang phải"),
        vid("trong_shop", "Bày trong cửa hàng", Cast.PRODUCT, "Máy quay tiến chậm vào sản phẩm đang bày trong cửa hàng nhỏ gọn gàng"),
        vid("quang_cao", "Quảng cáo nền màu", Cast.PRODUCT, "Nền một màu đậm, ánh sáng sắc nét, một chuyển động máy dứt khoát như phim quảng cáo"),
        vid("tu_gap", "Tự gấp gọn", Cast.PRODUCT, "Sản phẩm tự gấp hoặc tự xếp gọn lại từng bước như phim tua hình"),
        vid("dao_pho", "Dạo phố", Cast.MODEL, "Người mẫu bước trên phố nắng, máy quay đi ngang theo", true),
        vid("san_dien", "Sàn diễn", Cast.MODEL, "Người mẫu bước thẳng về phía máy quay trong studio tối giản như trình diễn"),
        vid("soi_guong", "Soi gương thử đồ", Cast.MODEL, "Người mẫu ngắm sản phẩm trong gương phòng ngủ rồi mỉm cười"),
        vid("xoay_nguoi", "Xoay người khoe dáng", Cast.MODEL, "Người mẫu xoay một vòng cho thấy mặt trước, bên hông và phía sau"),
        vid("ca_phe", "Quán cà phê", Cast.MODEL, "Người mẫu thư giãn trong quán cà phê, sản phẩm luôn thấy rõ"),
        vid("cong_so", "Đi làm", Cast.MODEL, "Người mẫu dùng sản phẩm trong một khoảnh khắc làm việc thật ở văn phòng sáng"),
        vid("tu_quay", "Tự quay bằng điện thoại", Cast.MODEL, "Kiểu tự quay cầm tay, ánh sáng tự nhiên, hơi rung nhẹ, như khách kể trải nghiệm"),
        vid("bung_tay", "Búng tay biến đổi", Cast.MODEL, "Người mẫu mặc đồ thường búng tay một cái, cảnh chuyển sang đang dùng sản phẩm"),
        vid("mo_hop", "Mở hộp", Cast.HANDS, "Hai bàn tay mở hộp trơn không logo rồi nhấc sản phẩm ra", true),
        vid("vuot", "Vuốt chất liệu", Cast.HANDS, "Bàn tay vuốt và kéo nhẹ chất liệu để thấy cảm giác thật"),
        vid("dua_len", "Đưa lên trước ống kính", Cast.HANDS, "Hai bàn tay đưa sản phẩm lên trước ống kính rồi nghiêng chậm"),
        vid("gap_goi", "Gấp gọn, cho vào túi", Cast.HANDS, "Hai bàn tay gấp hoặc xếp sản phẩm gọn gàng rồi cho vào túi"),
        vid("dung_thu", "Dùng thử tại bàn", Cast.HANDS, "Hai bàn tay dùng sản phẩm trên bàn gỗ dưới ánh sáng ban ngày"),

        txt("facebook", "Bài bán hàng Facebook", "Viết một bài bán hàng Facebook khoảng 100 chữ, mở đầu bằng tình huống khách hay gặp, kết bằng lời mời nhắn tin", true),
        txt("caption", "3 caption ngắn", "Viết 3 caption khác hẳn nhau, mỗi caption dưới 40 chữ, kèm 3 hashtag", true),
        txt("tiktok", "Kịch bản TikTok 30 giây", "Viết kịch bản video dọc 30 giây chia 5 cảnh có mốc giây, mỗi cảnh ghi hình quay, lời nói và chữ trên màn hình"),
        txt("mo_ta_san", "Tên và mô tả đăng sàn", "Viết 3 tên sản phẩm có từ khóa khách hay tìm và một mô tả đăng Shopee, TikTok Shop gồm điểm chính, cách dùng, chính sách. Thông số nào thiếu thì để trống cho tôi điền"),
        txt("zalo", "Tin nhắn Zalo cho khách quen", "Viết một tin Zalo dưới 50 chữ giới thiệu món này cho khách quen, có câu để khách từ chối nhận tin"),
        txt("mo_dau", "10 câu mở đầu", "Viết 10 câu mở đầu dưới 15 chữ, mỗi câu một góc khác nhau"),
        txt("tra_loi", "Trả lời khách hay hỏi", "Đoán 5 câu khách hay hỏi nhất về món này và viết câu trả lời lịch sự dưới 3 dòng cho từng câu"),
        txt("che_dat", "Khách chê đắt", "Viết 3 cách trả lời khi khách chê đắt, ghi nhận ý khách trước, không nói xấu nơi khác, kết bằng một câu hỏi"),
        txt("livestream", "Lời bán trên livestream", "Viết lời nói 3 phút giới thiệu món này trên livestream: chào, cho xem gì, điểm đáng mua, giá, câu mời đặt"),
        txt("story", "5 khung story", "Viết chữ cho 5 khung story, mỗi khung dưới 12 chữ, khung cuối là lời mời nhắn tin"),
        txt("quang_cao", "Mẫu quảng cáo trả tiền", "Viết 3 mẫu quảng cáo Facebook, mỗi mẫu gồm câu chính dưới 25 chữ, tiêu đề dưới 8 chữ và mô tả ngắn"),
        txt("cham_anh", "Chấm ảnh này để bán hàng", "Chấm ảnh từ 1 đến 10 về ánh sáng, nền, bố cục, độ rõ của sản phẩm. Chỉ ra 3 điểm cần sửa và cách chụp lại bằng điện thoại"),
        txt("khach_hop", "Món này bán cho ai", "Đoán 3 nhóm khách hợp với món này, lý do họ mua, nơi dễ gặp họ và một câu chào cho từng nhóm. Ghi rõ đây là phỏng đoán"),
    )
    fun of(kind: Kind, cast: Cast?) = all.filter { it.kind == kind && (kind == Kind.TEXT || it.cast == cast) }

    private const val KEEP = "Giữ nguyên hình dáng, màu sắc, họa tiết, chất liệu, chữ và logo của sản phẩm."
    private const val SAFE = "Không có trẻ em, không giống người nổi tiếng, không thêm chữ, hình mờ hay nhãn hiệu khác."
    private fun Options.scene() = if (backdrop.isBlank()) "" else " Bối cảnh: ${backdrop.lowercase()}."
    private fun Options.wish() = if (note.isBlank()) "" else " Ý thêm: ${note.trim().take(300)}."
    private fun ratioOf(kind: Kind, o: Options) = if (kind == Kind.VIDEO) o.videoRatio else o.ratio

    /** Prompt dựng sẵn, dùng khi chưa nối Gemini. Không biết trong ảnh có gì nên chỉ dựa vào tên món. */
    fun ready(f: Fn, o: Options, vars: Map<String, String>): String = when (f.kind) {
        Kind.TEXT -> "Cho sản phẩm trong ảnh tôi đính kèm: ${f.idea.replaceFirstChar { it.lowercase() }}.\n\n${facts(vars)}\nGiọng: ${o.tone.lowercase()}.${o.wish()}\n\nChỉ dùng điều thấy trong ảnh và thông tin trên, không bịa số liệu. Thiếu gì thì hỏi lại tôi."
        else -> frame(f.kind, o) + ": ${f.idea}.${o.scene()} ${f.cast?.rule.orEmpty()} $KEEP $SAFE${o.wish()}"
    }
    private fun frame(kind: Kind, o: Options) =
        if (kind == Kind.VIDEO) "Tạo video ${o.videoRatio}, dài ${o.seconds} giây, dùng đúng sản phẩm trong ảnh tôi đính kèm" else "Tạo một ảnh thật như ảnh chụp, tỷ lệ ${o.ratio}, dùng đúng sản phẩm trong ảnh tôi đính kèm"
    private fun facts(v: Map<String, String>) = "Sản phẩm: ${v["san_pham"]}, giá ${v["gia"]}. Khách hàng: ${v["khach"]}. Ưu điểm có thật: ${v["uu_diem"]}."

    /** Việc giao cho Gemini khi viết bài: nhìn ảnh rồi trả lời luôn. */
    fun writeRequest(f: Fn, o: Options, vars: Map<String, String>, photo: Boolean) = "${if (photo) "Nhìn kỹ ảnh sản phẩm đính kèm trước, tả đúng thứ bạn thấy. " else ""}${f.idea}.\n\nThông tin tôi biết: ${facts(vars)} Chỗ còn trong ngoặc vuông là tôi chưa ghi: đừng chép nguyên dấu ngoặc, hãy viết sao cho vẫn dùng được và nhắc tôi bổ sung ở cuối.${if (photo) " Nếu tên món không khớp với ảnh thì tin vào ảnh." else ""}\nGiọng: ${o.tone.lowercase()}.${o.wish()}\nTrả lời thẳng vào kết quả, không dạo đầu."

    /** Việc giao cho Gemini khi làm ảnh, video: phân tích ảnh rồi viết ra prompt. */
    fun promptRequest(f: Fn, o: Options, product: String): String = promptRequest(f.kind, f.name, "${f.idea}.${o.scene()} ${f.cast?.rule.orEmpty()}", o, product)

    fun promptRequest(kind: Kind, name: String, task: String, o: Options, product: String): String = buildString {
        val video = kind == Kind.VIDEO
        append("Phân tích ảnh sản phẩm đính kèm: loại món, màu, họa tiết, chất liệu, chi tiết, chữ và logo. Người bán gọi món này là \"${product.replace('"', ' ')}\"; nếu không khớp với ảnh thì tin vào ảnh.\n")
        append("Rồi viết một prompt hoàn chỉnh để ${if (video) "công cụ tạo video như Google Flow" else "ChatGPT hoặc Gemini"} làm ra ${if (video) "video" else "ảnh"} kiểu \"$name\".\nYêu cầu của kiểu này: $task\n")
        if (video) append("Prompt viết bằng tiếng Anh, 60 đến 110 từ, mở đầu bằng \"${o.seconds}-second video, ${o.videoRatio}.\". Chỉ một hành động đơn giản vừa ${o.seconds} giây, chia mốc kiểu [0-2s]. Nêu chuyển động máy, ánh sáng, bối cảnh, âm thanh tự nhiên. ")
        else append("Prompt viết bằng tiếng Việt, 70 đến 130 từ, mở đầu bằng \"${frame(kind, o)}\". Nêu góc máy, ánh sáng, bối cảnh, vị trí sản phẩm trong khung. ")
        append("Prompt phải tả đúng món trong ảnh và dặn rõ: $KEEP $SAFE Kiểu này không hợp với món hàng thì điều chỉnh cho hợp lý mà vẫn giữ tinh thần. Không hứa công dụng.${o.wish()}\n")
        append("Trả về một đối tượng JSON gồm: prompt; meaning (tiếng Việt, một hai câu ngắn tả ${if (video) "video" else "ảnh"} sẽ ra sao); tip (tiếng Việt, một mẹo ngắn để ra đẹp hơn).")
    }
}

/** Biến mẫu có chỗ trong ngoặc vuông thành công cụ có ô điền. */
object Blanks {
    private val hole = Regex("\\[([^\\]\\n]{1,80})\\]")
    /** Mỗi ô kèm vài chữ đứng trước để người dùng hiểu cần ghi gì. */
    data class Slot(val at: Int, val label: String, val hint: String, val name: String = "")

    /** Chỗ "[điền giá bán]" lặp lại nhiều lần trong mẫu thì chỉ hỏi một lần. */
    private fun same(name: String) = name.takeIf { it.startsWith("điền ") }

    fun slots(template: String): List<Slot> = hole.findAll(template).toList().distinctBy { same(it.groupValues[1]) ?: it.range.first }.mapIndexed { i, m ->
        val name = m.groupValues[1].lowercase().removePrefix("điền ").replaceFirstChar { it.uppercase() }
        val before = template.substring(0, m.range.first).substringAfterLast('\n').substringAfterLast(']').trim(' ', ',', ':', '.', ';', '(', '“').split(Regex("[.;:!?,] ")).last()
            .replace(Regex("[{}]"), "").trim().takeLast(46).let { s -> if (s.length == 46) s.substringAfter(' ') else s }
        Slot(i, if (name in listOf("Ghi", "Dán", "Số", "Liệt kê", "Tả")) (before.ifEmpty { "Nội dung" }).replaceFirstChar { it.uppercase() } else name, if (name == "Dán") "Dán nội dung vào đây" else name, m.groupValues[1])
    }

    /** Ô bỏ trống thì giữ nguyên ngoặc vuông, để AI biết mà hỏi lại. */
    fun fill(template: String, values: List<String>): String {
        var i = 0; val asked = HashMap<String, Int>()
        return hole.replace(template) { m -> val at = same(m.groupValues[1])?.let { asked.getOrPut(it) { i++ } } ?: i++; values.getOrNull(at)?.trim()?.ifEmpty { null } ?: m.value }
    }
}
