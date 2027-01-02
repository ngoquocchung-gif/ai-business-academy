package com.ngoquocchung.aikinhdoanhbanhang.core

/** Khu quay video và live: xếp công cụ theo đúng trình tự người bán sẽ làm, thay cho một danh sách mấy trăm dòng. */
object Studio {
    /** [own] là bước nhận thêm các việc riêng của ngành đang chọn. */
    data class Step(val name: String, val hint: String, val ids: List<String>, val own: Boolean = false)

    val live = listOf(
        Step("Chuẩn bị", "Hàng, đèn, mạng, lịch báo khách", listOf("chung_2_053", "chung_2_056", "b_tk23", "chung_2_059", "b_tk24")),
        Step("Mở đầu buổi live", "Câu chào và khung nói từng phút", listOf("livestream", "chung_2_045", "b_tk09")),
        Step("Đang live", "Trả lời khách, chốt đơn, lấp lúc vắng", listOf("b_tk10", "chung_2_052", "chung_2_046", "chung_2_048"), true),
        Step("Gặp chuyện khó", "Hết hàng, bị chê, mất tiếng, mất mạng", listOf("chung_2_050", "b_tk11", "chung_2_049", "chung_2_051")),
        Step("Sau buổi live", "Xem lại và cắt thành video ngắn", listOf("b_tk27", "chung_2_057", "chung_2_054")),
    )
    val video = listOf(
        Step("Chọn ý để quay", "Chưa biết quay gì thì bắt đầu ở đây", listOf("b_vd01", "b_tk12", "chung_2_001", "b_vd18"), true),
        Step("Viết kịch bản", "Quay gì, nói gì ở từng giây", listOf("tiktok_30s", "b_vd02", "b_vd06", "b_vd37")),
        Step("Quay bằng điện thoại", "Góc máy, tiếng, ánh sáng", listOf("chung_2_017", "b_vd04", "b_vd05", "b_vd36")),
        Step("Cắt ghép", "Dựng nhanh, phụ đề, nhạc", listOf("b_vd09", "b_vd07", "b_vd08")),
        Step("Đăng và xem lại", "Tiêu đề, kiểm tra, số người xem", listOf("b_vd20", "b_vd31", "b_tk21")),
    )
    /** Việc nên làm đầu tiên. Gói miễn phí không có việc thứ nhất thì dùng việc thứ hai. */
    fun first(all: List<PromptItem>, isLive: Boolean): PromptItem? = (if (isLive) listOf("chung_2_045", "livestream") else listOf("tiktok_30s", "video")).firstNotNullOfOrNull { id -> all.firstOrNull { it.id == id } }

    fun tools(step: Step, all: List<PromptItem>, industry: String, isLive: Boolean): List<PromptItem> {
        val own = if (!step.own) emptyList() else all.filter { it.need == "video" && it.industry == industry && (it.group == "Livestream" || "live" in it.title.lowercase()) == isLive }.take(4)
        return own + step.ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
    }

    /** Bỏ ký hiệu trình bày để chữ chạy dễ đọc thành lời. */
    fun spoken(text: String): String = text.lines().map { l ->
        l.trim().replace(Regex("^(#{1,6}|>|[-*•])\\s+"), "").replace(Regex("\\*\\*|__|`"), "").replace(Regex("^\\|\\s*|\\s*\\|$"), "").replace(Regex("\\s*\\|\\s*"), ". ")
    }.filterNot { Regex("[-:=_*.\\s]+").matches(it) }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
}
