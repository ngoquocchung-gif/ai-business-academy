package com.ngoquocchung.aikinhdoanhbanhang.core

/** Ghép thông tin của người dùng vào mẫu. Chạy trên máy, không gọi mạng. */
object PromptEngine {
    data class Piece(val text: String, val filled: Boolean)

    private val hole = Regex("\\{([a-z_]+)\\}")

    fun vars(profile: Profile, industry: Industry): Map<String, String> {
        fun pick(own: String, sample: String) = own.trim().ifEmpty { sample }
        return industry.vars + mapOf(
            "san_pham" to pick(profile.product, industry.products.first()),
            "gia" to pick(profile.price, industry.price),
            "khach" to pick(profile.customer, industry.customer),
            "uu_diem" to pick(profile.advantage, industry.advantage),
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
