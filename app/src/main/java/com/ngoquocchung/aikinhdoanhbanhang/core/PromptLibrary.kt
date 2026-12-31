package com.ngoquocchung.aikinhdoanhbanhang.core

/** Lọc kho mẫu. Mẫu của ngành khác chỉ hiện trong nhãn riêng để danh sách chính luôn hợp với người dùng. */
object PromptLibrary {
    const val ALL = "Tất cả"
    const val FAVORITE = "Yêu thích"
    const val MINE = "Ngành của tôi"
    const val OTHER = "Ngành khác"

    fun groups(all: List<PromptItem>, industry: String): List<String> = buildList {
        add(ALL); add(FAVORITE)
        if (all.any { it.industry == industry }) add(MINE)
        addAll(all.filter { it.industry.isEmpty() || it.industry == industry }.map { it.group }.distinct())
        if (all.any { it.industry.isNotEmpty() && it.industry != industry }) add(OTHER)
    }

    fun pick(all: List<PromptItem>, group: String, industry: String, favorites: Set<String>, query: String): List<PromptItem> {
        val q = query.trim()
        return all.filter { p ->
            val fits = p.industry.isEmpty() || p.industry == industry
            val inGroup = when (group) {
                ALL -> fits
                FAVORITE -> p.id in favorites
                MINE -> p.industry == industry
                OTHER -> !fits
                else -> fits && p.group == group
            }
            inGroup && (q.isEmpty() || p.title.contains(q, true) || p.channel.contains(q, true) || p.group.contains(q, true))
        }
    }
}
