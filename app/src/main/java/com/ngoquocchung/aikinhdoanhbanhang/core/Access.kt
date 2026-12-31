package com.ngoquocchung.aikinhdoanhbanhang.core

import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/** Quyền PRO trên máy này. [checkedAt] là lúc gần nhất Google Play xác nhận, tính bằng mili giây. */
data class Grant(val checkedAt: Long, val renews: Boolean, val forever: Boolean = false)

object AccessPolicy {
    const val FREE_LESSONS = 5
    private const val OFFLINE_MS = 7 * 86_400_000L

    /** Danh sách cố định trong mã, không lấy từ dữ liệu, để không ai mở thêm bài bằng cách sửa danh mục. */
    val freeIds = (1..FREE_LESSONS).map { "nm%02d".format(it) }.toSet()
    fun canOpen(lessonId: String, grant: Grant?): Boolean = lessonId in freeIds || grant != null
    fun showAds(grant: Grant?): Boolean = grant == null

    /** Không hỏi được Google Play thì lần xác nhận cũ còn giá trị 7 ngày; gói trọn đời thì không hết. Chỉnh đồng hồ lùi lại thì phải hỏi lại. */
    fun remembered(grant: Grant?, now: Long): Grant? = grant?.takeIf { it.forever || (now >= it.checkedAt && now - it.checkedAt < OFFLINE_MS) }
}

/** Kiểm tra chữ ký của Google trên giao dịch. Chưa điền khóa giấy phép trong Play Console thì bỏ qua bước này. */
class PurchaseCheck(licenseKey: String) {
    private val on = licenseKey.isNotBlank()
    private val key: PublicKey? = runCatching { KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(licenseKey))) }.getOrNull()

    fun genuine(json: String, signature: String): Boolean = !on || runCatching {
        Signature.getInstance("SHA1withRSA").run { initVerify(key); update(json.toByteArray()); verify(Base64.getDecoder().decode(signature)) }
    }.getOrDefault(false)
}

/** Mã cho người xét duyệt của Google Play xem hết phần PRO. Mã gốc chỉ nằm trong Play Console; ở đây chỉ có dấu vân tay SHA-256. */
object ReviewCode {
    private const val PRINT = "afa28b5293d6e4bcaecf05a784f96275e751b7d837a9f439af72381b69dd2f1f"
    fun ok(code: String): Boolean =
        java.security.MessageDigest.getInstance("SHA-256").digest("aikdbh:${code.trim().uppercase(java.util.Locale.ROOT)}".toByteArray()).joinToString("") { "%02x".format(it) } == PRINT
}
