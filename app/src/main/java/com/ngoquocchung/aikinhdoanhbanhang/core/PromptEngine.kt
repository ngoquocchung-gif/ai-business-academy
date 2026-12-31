package com.ngoquocchung.aikinhdoanhbanhang.core

/** Ghép thông tin của người dùng vào mẫu. Chạy trên máy, không gọi mạng. */
object PromptEngine {
    data class Piece(val text: String, val filled: Boolean)

    private val hole = Regex("\\{([a-z_]+)\\}")

    /** Chỗ người dùng phải tự ghi khi món của họ khác món mẫu của ngành. */
    private val ask = mapOf(
        "cau_mo_dau" to "[điền câu mở đầu]", "loi_moi" to "[điền lời mời khách nhắn tin]", "lo_ngai" to "[điền điều khách hay lo]", "giai_lo_ngai" to "[điền cách shop trả lời]",
        "hoi_tu_van" to "[điền câu khách hay hỏi]", "tu_van_tot" to "[điền câu trả lời của shop]", "noi_gioi_thieu" to "[điền câu giới thiệu]", "tieu_chi_so" to "[điền tiêu chí so sánh]",
        "quay_can" to "Quay cận chi tiết thật của sản phẩm.", "giu_nguyen" to "hình dáng, màu sắc, chất liệu, chữ và logo thật",
    )
    private fun isSample(profile: Profile, industry: Industry) = profile.product.isBlank() || profile.product.trim() == industry.products.first()

    /** Dùng cho prompt sẽ gửi đi. Đã ghi tên món mà bỏ trống giá hay ưu điểm thì để chỗ điền, không lấy của hàng mẫu. */
    fun vars(profile: Profile, industry: Industry): Map<String, String> {
        val named = profile.product.isNotBlank()
        fun pick(own: String, sample: String, blank: String) = own.trim().ifEmpty { if (named) blank else sample }
        return build(
            profile, industry.vars + if (isSample(profile, industry)) emptyMap() else ask, pick(profile.product, industry.products.first(), ""),
            pick(profile.price, industry.price, "[điền giá bán]"), pick(profile.customer, industry.customer, "[điền khách hàng]"), pick(profile.advantage, industry.advantage, "[điền ưu điểm có thật]"),
        )
    }

    /** Dùng cho ví dụ trong bài. Món của người dùng chưa đủ giá và ưu điểm thì cả ví dụ dùng món mẫu, để không ghép nhầm. */
    fun demo(profile: Profile, industry: Industry): Map<String, String> {
        val own = isSample(profile, industry) || (profile.price.isNotBlank() && profile.advantage.isNotBlank())
        val p = if (own) profile else profile.copy(product = "", price = "", customer = "", advantage = "")
        fun pick(mine: String, sample: String) = mine.trim().ifEmpty { sample }
        return build(p, industry.vars, pick(p.product, industry.products.first()), pick(p.price, industry.price), pick(p.customer, industry.customer), pick(p.advantage, industry.advantage))
    }

    private fun build(profile: Profile, base: Map<String, String>, product: String, price: String, customer: String, advantage: String): Map<String, String> {
        return base + mapOf(
            "san_pham" to product, "gia" to price, "khach" to customer, "uu_diem" to advantage,
            "kenh" to profile.channels.sorted().joinToString(", ").ifEmpty { "Facebook" },
            "so_phut" to "30",
        )
    }

    /** Tách thành từng đoạn để giao diện tô nền phần được điền. Mẫu lồng nhau tối đa một lớp. */
    fun pieces(template: String, vars: Map<String, String>): List<Piece> {
        val out = mutableListOf<Piece>()
        var at = 0
        for (m in hole.findAll(template)) {
            if (m.range.first > at) out += Piece(template.substring(at, m.range.first), false)
            val value = vars[m.groupValues[1]]?.let { v -> hole.replace(v) { vars[it.groupValues[1]].orEmpty() } }
            out += Piece(value ?: "[CẦN ĐIỀN]", true)
            at = m.range.last + 1
        }
        if (at < template.length) out += Piece(template.substring(at), false)
        return out
    }

    fun fill(template: String, vars: Map<String, String>): String = pieces(template, vars).joinToString("") { it.text }
}
