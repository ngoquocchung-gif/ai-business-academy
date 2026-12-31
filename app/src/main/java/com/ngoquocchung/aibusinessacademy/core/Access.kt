package com.ngoquocchung.aibusinessacademy.core

import java.math.BigInteger
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Giấy quyền do máy chủ ký sau khi đã hỏi Google Play. */
@Serializable
data class Grant(val sub: String, val plan: String, val state: String, val exp: Long, val renews: Boolean = false, val until: Long = 0)

/**
 * App chỉ tin giấy quyền có chữ ký ECDSA của máy chủ, đúng mã cài đặt và còn hạn.
 * Sửa cờ trong máy hay mở bằng deep link đều không tạo ra được chữ ký này.
 */
class GrantVerifier(publicKeyBase64: String) {
    private val json = Json { ignoreUnknownKeys = true }
    private val key: PublicKey? = runCatching {
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)))
    }.getOrNull()

    fun verify(token: String, installId: String, nowSec: Long): Grant? = runCatching {
        val k = key ?: return null
        val (body, sig) = token.split(".").also { require(it.size == 2) }
        val ok = Signature.getInstance("SHA256withECDSA").run {
            initVerify(k); update(body.toByteArray()); verify(rawToDer(Base64.getUrlDecoder().decode(sig)))
        }
        if (!ok) return null
        json.decodeFromString(Grant.serializer(), String(Base64.getUrlDecoder().decode(body)))
            .takeIf { it.sub == installId && it.exp > nowSec }
    }.getOrNull()

    companion object {
        /** WebCrypto trả chữ ký dạng r||s, còn Java cần dạng DER. */
        fun rawToDer(raw: ByteArray): ByteArray {
            require(raw.size == 64)
            fun int(b: ByteArray) = BigInteger(1, b).toByteArray().let { byteArrayOf(2, it.size.toByte()) + it }
            val seq = int(raw.copyOfRange(0, 32)) + int(raw.copyOfRange(32, 64))
            return byteArrayOf(0x30, seq.size.toByte()) + seq
        }
    }
}

object AccessPolicy {
    const val FREE_LESSONS = 5
    /** Danh sách cố định trong mã, không lấy từ dữ liệu tải về, để không ai mở thêm bài bằng cách sửa danh mục. */
    val freeIds = (1..FREE_LESSONS).map { "nm%02d".format(it) }.toSet()
    fun canOpen(lessonId: String, grant: Grant?): Boolean = lessonId in freeIds || grant != null
    fun showAds(grant: Grant?): Boolean = grant == null
}
