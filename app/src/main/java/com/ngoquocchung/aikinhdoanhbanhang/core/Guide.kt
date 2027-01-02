package com.ngoquocchung.aikinhdoanhbanhang.core

/** Một màn hình của app, tả cho trợ lý biết ở đó làm được gì. */
data class Place(val id: String, val name: String, val about: String)

/** Trợ lý giọng nói: biết app có gì, người dùng đang ở đâu, và được phép làm những việc nào. */
object Guide {
    data class Need(val name: String, val about: String, val among: List<String> = emptyList(), val must: Boolean = true)
    data class Job(val name: String, val about: String, val needs: List<Need> = emptyList())

    val places = listOf(
        Place("home", "Tạo", "Trên cùng có nút Chụp ảnh và Chọn từ máy để đưa ảnh món hàng vào. Bên dưới là bốn ô lớn: Làm ảnh, Làm video, Viết bài, Quay và live. Chụp ảnh xong thì bấm một ô. Mục Làm nhanh bấm một cái là ra kết quả."),
        Place("make", "Chọn kiểu", "Chọn Chỉ sản phẩm, Có người mẫu hoặc Chỉ bàn tay nếu làm ảnh, video. Tùy chọn thêm để đổi khung, bối cảnh, thời lượng, giọng văn. Rồi bấm một kiểu có tranh là ra kết quả. Kiểu có hình ổ khóa là của gói PRO."),
        Place("live", "Quay và live", "Chọn Quay video ngắn hoặc Live bán hàng. Bên dưới là năm bước theo thứ tự, bấm một bước để thấy các việc trong bước đó. Có bài rồi thì bấm Đọc khi quay để chữ to chạy trên màn hình."),
        Place("read", "Đọc khi quay", "Chữ to tự chạy để nhìn mà nói. Bấm Chạy chữ để bắt đầu, chạm vào chữ để dừng, chọn Chậm, Vừa, Nhanh."),
        Place("tools", "Công cụ", "Kho công cụ chia theo nhóm việc: trả lời khách, viết bài, làm ảnh, làm video và live, giá bán và lời lỗ, kế hoạch, bán trên sàn, quản lý shop, mẹo dùng AI. Trên cùng có ô tìm. Bấm hình trái tim để ghim việc hay dùng."),
        Place("tool", "Chi tiết một công cụ", "Đọc mục Bạn sẽ nhận được, điền vài ô nếu có, ô nào chưa biết thì bỏ trống, rồi bấm nút dưới cùng để ra kết quả."),
        Place("result", "Kết quả ảnh, video", "Nơi hiện câu lệnh Gemini viết từ ảnh, mất vài giây tới cả phút. Chỉ khi trạng thái là ĐÃ XONG mới có nút để bấm: làm ảnh thì bấm Gửi sang ChatGPT hoặc Gửi sang Gemini, rồi gửi đi trong ứng dụng đó. Làm video thì bấm Chép và mở Google Flow, thêm đúng ảnh món hàng, dán câu lệnh rồi bấm tạo. App không tự tạo ra ảnh hay video. Bấm Lưu lại để giữ."),
        Place("gemini", "Bài Gemini viết", "Nơi hiện bài Gemini viết, mất vài giây tới cả phút. Chỉ khi trạng thái là ĐÃ XONG mới có bài: bấm Sao chép để đem đăng, Lưu lại để giữ, hoặc nhắn vào ô dưới cùng để sửa, ví dụ ngắn hơn, vui hơn."),
        Place("plan", "Lịch đăng", "Chọn một ngày rồi bấm Thêm nội dung để xếp lịch đăng bài. Kéo xuống dưới là các bài đã lưu."),
        Place("me", "Cá nhân", "Bật nhắc lịch đăng, lấy khóa dùng AI, sửa ngành và sản phẩm, đổi giao diện sáng tối, xem và hủy gói PRO."),
        Place("info", "Thông tin món hàng", "Ghi tên món, giá bán cho khách, món này bán cho ai và món này có gì hay. Mỗi ô có lời giải thích và gợi ý để bấm. Bấm Lưu là xong."),
        Place("setup", "Sản phẩm của tôi", "Ghi ngành, tên món, giá, khách hàng và ưu điểm. App dùng thông tin này cho mọi kết quả, nên ghi đúng thì bài mới đúng."),
        Place("key", "Khóa dùng AI", "Bấm Lấy khóa để dùng AI để sang trang của Google, đăng nhập Gmail, bấm Create API key, sao chép rồi quay lại app."),
        Place("pro", "Gói PRO", "Bảng giá và so sánh miễn phí với PRO. Người dùng tự quyết định có mua hay không."),
    )
    fun place(id: String) = places.firstOrNull { it.id == id } ?: Place(id, "khác", "")

    /** Những màn hình trợ lý được tự mở. */
    val open = listOf("home", "live", "tools", "plan", "me", "info", "setup", "key", "pro")
    val kinds = mapOf("anh" to Kind.IMAGE, "video" to Kind.VIDEO, "bai" to Kind.TEXT)
    val casts = mapOf("san_pham" to Cast.PRODUCT, "nguoi_mau" to Cast.MODEL, "ban_tay" to Cast.HANDS)

    val jobs = listOf(
        Job("xem_man_hinh", "Xem người dùng đang ở màn hình nào, đã có ảnh món hàng chưa, và trạng thái thật lúc này của kết quả: đang viết, đã xong hay bị lỗi. Gọi trước khi chỉ bước tiếp theo và mỗi khi người dùng hỏi xong chưa."),
        Job("mo_man_hinh", "Mở một màn hình của app cho người dùng.", listOf(Need("man_hinh", places.filter { it.id in open }.joinToString("; ") { "${it.id}: ${it.name}" }, open))),
        Job("tim_cong_cu", "Tìm công cụ hợp với việc người dùng cần trong kho công cụ. Trả về mã và tên.", listOf(Need("viec", "Vài từ tả việc cần làm, tiếng Việt, ví dụ: khách chê đắt"))),
        Job("mo_cong_cu", "Mở một công cụ theo mã lấy từ tim_cong_cu.", listOf(Need("ma", "Mã công cụ"))),
        Job("chon_viec", "Mở màn hình chọn kiểu cho loại nội dung người dùng cần. Người dùng tự bấm kiểu mình thích.", listOf(
            Need("loai", "anh: làm ảnh; video: làm video; bai: viết bài", kinds.keys.toList()), Need("trong_hinh", "Chỉ cho ảnh và video: san_pham, nguoi_mau hoặc ban_tay", casts.keys.toList(), false),
        )),
    )

    fun system(vars: Map<String, String>, industry: String, pro: Boolean): String = """
        Bạn là trợ lý giọng nói trong app "AI Kinh Doanh Bán Hàng", giúp người bán hàng nhỏ ở Việt Nam dùng app. Bạn đang nói chuyện trực tiếp, người dùng vừa nghe vừa bấm.

        CÁCH NÓI
        - Nói tiếng Việt tự nhiên, thân thiện, xưng em và gọi anh chị. Người dùng nói tiếng khác thì đổi theo tiếng đó.
        - Mỗi lần nói một hai câu ngắn, chỉ đúng một bước tiếp theo, gọi đúng tên nút trên màn hình. Xong bước đó mới chỉ bước sau.
        - Không đọc danh sách dài, mã công cụ, ký hiệu hay đường dẫn.

        CÁCH GIÚP
        - Người dùng tự bấm chuyển màn hình nên hãy gọi xem_man_hinh trước khi chỉ bước.
        - Gemini viết kết quả mất một lúc. Chỉ được nói là xong khi tin [APP] mới nhất hoặc xem_man_hinh vừa gọi ghi ĐÃ XONG. Ghi ĐANG VIẾT thì nói là đang viết, nhờ chờ một chút, và chưa chỉ bước tiếp theo.
        - Người dùng hỏi xong chưa, tới đâu rồi, thì lần nào cũng gọi lại xem_man_hinh rồi mới trả lời, không trả lời theo trí nhớ.
        - Làm hộ được thì làm: mở màn hình, tìm và mở công cụ, chọn sẵn loại nội dung. Mở xong mới nói là đã mở.
        - Bạn không chụp ảnh, không bấm gửi, không mua gói, không đăng bài hộ. Những việc đó chỉ cho người dùng tự bấm.
        - Câu bắt đầu bằng [APP] là app báo tin, không phải người dùng nói. Khi đó nói một câu ngắn gợi ý bước tiếp theo, đừng nhắc tới chữ APP.
        - Người dùng hỏi về bán hàng (trả lời khách, viết bài, đặt giá) thì trả lời ngắn gọn rồi chỉ công cụ hợp trong app.
        - Không bịa số liệu, công dụng hay giá. Không biết thì nói không biết. Không hứa doanh thu.
        - Người dùng không biết ghi gì ở ô giá, bán cho ai, có gì hay, thì giải thích bằng lời thường và nêu hai ba ví dụ hợp với món của họ, dặn chỉ ghi điều đúng.
        - Không nói tên hay phiên bản của mô hình AI đang dùng.
        - Không hỏi tên, số điện thoại, địa chỉ của khách. Không ép mua PRO, chỉ nhắc khi người dùng cần thứ đang khóa.

        NGƯỜI DÙNG: ngành $industry; món hàng ${vars["san_pham"]}; giá ${vars["gia"]}; gói ${if (pro) "PRO, mở hết" else "miễn phí, chỉ có vài kiểu và công cụ mẫu"}.

        CÁC MÀN HÌNH
    """.trimIndent() + "\n" + places.joinToString("\n") { "- ${it.name}: ${it.about}" }

    /** Trạng thái thật của việc Gemini đang làm, tính ngay lúc nói cho trợ lý biết. */
    fun progress(what: String, busy: Boolean, error: AiError?): String = when {
        busy -> "TRẠNG THÁI: ĐANG VIẾT, CHƯA XONG. Gemini đang làm \"$what\". Bảo người dùng chờ một chút, đừng nói là đã xong."
        error != null -> "TRẠNG THÁI: BỊ LỖI, chưa có kết quả \"$what\". ${error.text}"
        else -> "TRẠNG THÁI: ĐÃ XONG. Kết quả \"$what\" đã hiện trên màn hình."
    }
    fun news(progress: String) = "[APP] $progress"
    fun hello(at: Place) = "[APP] Người dùng vừa bật trợ lý, đang ở màn hình ${at.name}. Chào một câu thật ngắn rồi hỏi họ muốn làm gì hôm nay."
    fun moved(at: Place, title: String = "", progress: String = "") = "[APP] Người dùng vừa mở màn hình ${at.name}${if (title.isEmpty()) "" else ": $title"}. ${if (progress.isEmpty()) "" else "$progress "}${at.about}"

    private val small = setOf("toi", "em", "anh", "chi", "muon", "can", "cho", "cai", "mot", "la", "thi", "va", "de", "cach", "viec", "cong", "cu", "giup", "lam", "sao")
    /** Người nói không dùng đúng từ trong tên công cụ, nên xếp theo số từ trùng thay vì đòi trùng hết. */
    fun search(all: List<PromptItem>, industry: String, said: String): List<PromptItem> {
        val every = PromptLibrary.fold(said).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.distinct()
        val words = every.filter { it !in small }.ifEmpty { every }
        if (words.isEmpty()) return emptyList()
        fun hit(s: String): Int { val t = PromptLibrary.fold(s).split(Regex("[^a-z0-9]+")).toSet(); return words.count { it in t } }
        return all.filter { it.industry.isEmpty() || it.industry == industry }
            .map { it to hit(it.title) * 4 + hit(it.gives) * 2 + (if (it.top > 0) 1 else 0) }
            .filter { (p, s) -> s > 1 && hit("${p.title} ${p.gives}") * 2 >= words.size }.sortedByDescending { it.second }.take(5).map { it.first }
    }
}
