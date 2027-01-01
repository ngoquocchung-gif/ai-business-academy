package com.ngoquocchung.aikinhdoanhbanhang.core

/** Nhóm theo việc người bán đang cần, thay cho tên nhóm chuyên môn. [hint] kể vài việc bên trong. */
enum class Need(val id: String, val label: String, val hint: String, val icon: String) {
    REPLY("khach", "Trả lời khách", "Chê đắt, hỏi rồi im, hàng lỗi", "chat"),
    POST("bai", "Viết bài đăng", "Facebook, Zalo, quảng cáo", "pen"),
    IMAGE("anh", "Làm ảnh", "Đổi nền, ảnh bìa, bộ ảnh", "camera"),
    VIDEO("video", "Làm video, live", "Kịch bản quay, lời live", "video"),
    MONEY("tien", "Giá bán, lời lỗ", "Tính lãi, giảm giá, phí sàn", "card"),
    PLAN("kehoach", "Kế hoạch, ý tưởng", "Lịch đăng, mở shop, bán chậm", "calendar"),
    MARKET("san", "Bán trên sàn", "Tên, mô tả, từ khóa", "bag"),
    SHOP("shop", "Quản lý shop", "Kho, gói hàng, nhập hàng", "crate"),
    AI("ai", "Mẹo dùng AI", "Hỏi sao cho ra đúng ý", "spark"),
}

/** Lọc kho mẫu. Mẫu của ngành khác chỉ hiện trong nhãn riêng để danh sách chính luôn hợp với người dùng. */
object PromptLibrary {
    const val ALL = "Tất cả"
    const val FAVORITE = "Yêu thích"
    const val MINE = "Ngành của tôi"
    const val OTHER = "Ngành khác"

    private val folded = HashMap<String, String>()
    /** Bỏ dấu để gõ "khach" cũng ra "khách". */
    fun fold(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

    fun groups(all: List<PromptItem>, industry: String): List<String> = buildList {
        add(ALL); add(FAVORITE)
        if (all.any { it.industry == industry }) add(MINE)
        addAll(all.filter { it.industry.isEmpty() || it.industry == industry }.map { it.group }.distinct())
        if (all.any { it.industry.isNotEmpty() && it.industry != industry }) add(OTHER)
    }

    const val TOP = "Hay dùng"
    /** Các nhãn trong một nhóm việc. Nhãn trống thì không hiện. */
    fun tabs(all: List<PromptItem>, need: Need, industry: String): List<String> {
        val mine = all.filter { it.need == need.id }
        return buildList {
            if (mine.any { it.top > 0 }) add(TOP)
            if (mine.any { it.industry.isNotEmpty() && it.industry == industry }) add(MINE)
            add(ALL)
            if (mine.any { it.industry.isNotEmpty() && it.industry != industry }) add(OTHER)
        }
    }
    fun ofNeed(all: List<PromptItem>, need: Need, tab: String, industry: String): List<PromptItem> = all.filter { it.need == need.id }.let { list ->
        when (tab) {
            TOP -> list.filter { it.top > 0 }.sortedBy { it.top }
            MINE -> list.filter { it.industry == industry }
            OTHER -> list.filter { it.industry.isNotEmpty() && it.industry != industry }
            else -> list.filter { it.industry.isEmpty() || it.industry == industry }.sortedBy { if (it.top > 0) it.top else 99 }
        }
    }

    fun pick(all: List<PromptItem>, group: String, industry: String, favorites: Set<String>, query: String): List<PromptItem> {
        val q = fold(query).split(" ").filter { it.isNotEmpty() }
        return all.filter { p ->
            val fits = p.industry.isEmpty() || p.industry == industry
            val inGroup = when (group) {
                ALL -> fits
                FAVORITE -> p.id in favorites
                MINE -> p.industry == industry
                OTHER -> !fits
                else -> fits && p.group == group
            }
            inGroup && (q.isEmpty() || folded.getOrPut(p.id) { fold("${p.title} ${p.gives} ${p.channel} ${p.group} ${p.template}") }.let { text -> q.all { it in text } })
        }
    }
}
