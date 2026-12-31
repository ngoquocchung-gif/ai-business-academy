package com.ngoquocchung.aibusinessacademy.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.ngoquocchung.aibusinessacademy.core.AccessPolicy
import com.ngoquocchung.aibusinessacademy.core.Catalog
import com.ngoquocchung.aibusinessacademy.core.Grant
import com.ngoquocchung.aibusinessacademy.core.Industry
import com.ngoquocchung.aibusinessacademy.core.Lesson
import com.ngoquocchung.aibusinessacademy.core.PromptPack
import com.ngoquocchung.aibusinessacademy.net.Api
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class LockedException : Exception("Bài này cần gói PRO")
class IntegrityException : Exception("Dữ liệu tải về bị lỗi")

/** Bài miễn phí nằm trong app. Bài PRO chỉ có trên máy chủ, tải về thì mã hóa bằng khóa của Android Keystore. */
class ContentRepository(private val context: Context, private val api: Api) {
    private val json = Json { ignoreUnknownKeys = true }
    private val vault = Vault(File(context.filesDir, "pro"))
    private val catalogFile = File(context.filesDir, "catalog.json")

    private fun asset(name: String) = context.assets.open("content/$name").bufferedReader().use { it.readText() }

    suspend fun industries(): List<Industry> = withContext(Dispatchers.IO) {
        json.decodeFromString(ListSerializer(Industry.serializer()), asset("industries.json"))
    }
    suspend fun freePrompts(): PromptPack = withContext(Dispatchers.IO) { json.decodeFromString(PromptPack.serializer(), asset("prompts_free.json")) }

    suspend fun catalog(): Catalog = withContext(Dispatchers.IO) {
        val builtIn = json.decodeFromString(Catalog.serializer(), asset("catalog.json"))
        val cached = runCatching { json.decodeFromString(Catalog.serializer(), catalogFile.readText()) }.getOrNull()
        if (cached != null && cached.contentVersion > builtIn.contentVersion) cached else builtIn
    }

    /** Trả danh mục mới nếu máy chủ có phiên bản cao hơn. Chỉ ghi đè tệp cũ khi dữ liệu đọc được. */
    suspend fun refreshCatalog(current: Catalog): Catalog? = withContext(Dispatchers.IO) {
        val text = api.get("/v1/catalog")
        val fresh = json.decodeFromString(Catalog.serializer(), text)
        if (fresh.contentVersion <= current.contentVersion) return@withContext null
        val tmp = File(context.filesDir, "catalog.tmp"); tmp.writeText(text)
        if (!tmp.renameTo(catalogFile)) { catalogFile.writeText(text); tmp.delete() }
        fresh
    }

    suspend fun lesson(id: String, catalog: Catalog, grant: Grant?, token: String): Lesson = withContext(Dispatchers.IO) {
        if (!AccessPolicy.canOpen(id, grant)) throw LockedException()
        if (id in AccessPolicy.freeIds) return@withContext json.decodeFromString(Lesson.serializer(), asset("lessons/$id.json"))
        val meta = catalog.lessons.firstOrNull { it.id == id } ?: throw IntegrityException()
        val key = "$id.v${meta.version}"
        val text = vault.read(key) ?: download("/v1/lessons/$id", token, meta.sha256).also { vault.write(key, it) }
        json.decodeFromString(Lesson.serializer(), text)
    }

    suspend fun proPrompts(catalog: Catalog, grant: Grant?, token: String): PromptPack = withContext(Dispatchers.IO) {
        if (grant == null) throw LockedException()
        val key = "prompts.v${catalog.contentVersion}"
        val text = vault.read(key) ?: download("/v1/prompts", token, "").also { vault.write(key, it) }
        json.decodeFromString(PromptPack.serializer(), text)
    }

    /** Thử 3 lần, mỗi lần kiểm tra mã SHA-256 trong danh mục. */
    private suspend fun download(path: String, token: String, sha256: String): String {
        var last: Exception = IntegrityException()
        repeat(3) { n ->
            try {
                val text = api.get(path, token)
                if (sha256.isEmpty() || sha(text) == sha256) return text
                last = IntegrityException()
            } catch (e: com.ngoquocchung.aibusinessacademy.net.HttpError) {
                if (e.code == 401 || e.code == 403) throw LockedException()
                last = e
            } catch (e: java.io.IOException) { last = e }
            if (n < 2) delay(800L * (n + 1))
        }
        throw last
    }

    private fun sha(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

private class Vault(private val dir: File) {
    private val alias = "pro_content"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build(),
            )
            generateKey()
        }
    }

    /** Đọc hỏng thì xóa tệp để lần sau tải lại. */
    fun read(name: String): String? {
        val f = File(dir, name)
        if (!f.exists()) return null
        return runCatching {
            val raw = f.readBytes(); val n = raw[0].toInt()
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 1, n))
                String(doFinal(raw, 1 + n, raw.size - 1 - n))
            }
        }.getOrElse { f.delete(); null }
    }

    fun write(name: String, text: String) {
        runCatching {
            dir.mkdirs()
            dir.listFiles()?.filter { it.name.substringBefore(".v") == name.substringBefore(".v") }?.forEach { it.delete() }
            val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            File(dir, name).writeBytes(byteArrayOf(c.iv.size.toByte()) + c.iv + c.doFinal(text.toByteArray()))
        }
    }
}
