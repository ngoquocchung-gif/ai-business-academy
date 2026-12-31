package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Giữ API key Gemini của người dùng, mã hóa bằng Android Keystore. Không nằm trong bản sao lưu của Google. */
class KeyVault(context: Context) {
    private val box = context.getSharedPreferences("khoa_gemini", Context.MODE_PRIVATE)
    private val _key = MutableStateFlow(load())
    val key: StateFlow<String?> = _key

    /** Người dùng vừa sang Google lấy key: trong một giờ tới, app được xem bộ nhớ tạm khi họ quay lại. Ngoài lúc đó app không đọc bộ nhớ tạm. */
    var waiting: Boolean
        get() = System.currentTimeMillis() - box.getLong("cho", 0L) in 0..3_600_000L
        set(on) { box.edit().putLong("cho", if (on) System.currentTimeMillis() else 0L).apply() }

    /** false là máy không mã hóa được; khi đó key chỉ dùng tới lúc tắt app. */
    fun save(value: String): Boolean {
        _key.value = value
        return runCatching {
            val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secret()) }
            val sealed = c.iv + c.doFinal(value.toByteArray())
            box.edit().putString("k", Base64.encodeToString(sealed, Base64.NO_WRAP)).apply()
        }.isSuccess
    }
    fun clear() { box.edit().clear().apply(); _key.value = null }

    private fun load(): String? = runCatching {
        val raw = Base64.decode(box.getString("k", null) ?: return null, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, raw, 0, 12)) }
        String(c.doFinal(raw, 12, raw.size - 12))
    }.getOrNull()

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("gemini", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("gemini", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
}
