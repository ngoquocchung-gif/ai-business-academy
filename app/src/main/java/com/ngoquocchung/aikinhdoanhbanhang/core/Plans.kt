package com.ngoquocchung.aikinhdoanhbanhang.core

/** Giá niêm yết, chỉ để người dùng xem khi chưa hỏi được Google Play. Lấy được giá thật thì luôn hiện giá thật. */
data class ListPrice(val planId: String, val vnd: Long)

object Plans {
    const val MONTHLY = "pro-thang"; const val YEARLY = "pro-nam"; const val FOREVER = "pro_tron_doi"
    val list = listOf(ListPrice(MONTHLY, 199_000), ListPrice(YEARLY, 999_000), ListPrice(FOREVER, 1_990_000))

    fun vnd(amount: Long): String = "%,d".format(java.util.Locale.GERMANY, amount) + "đ"
    fun name(id: String) = when (id) { YEARLY -> "Gói năm"; FOREVER -> "Gói trọn đời"; else -> "Gói tháng" }
}
