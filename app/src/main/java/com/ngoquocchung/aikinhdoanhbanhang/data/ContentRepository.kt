package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.Context
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Industry
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class LockedException : Exception("Phần này cần gói PRO")

/** Toàn bộ mẫu prompt nằm sẵn trong app, dùng được khi mất mạng. */
class ContentRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun asset(name: String) = context.assets.open("content/$name").bufferedReader().use { it.readText() }

    suspend fun industries(): List<Industry> = withContext(Dispatchers.IO) { json.decodeFromString(ListSerializer(Industry.serializer()), asset("industries.json")) }
    suspend fun freePrompts(): PromptPack = withContext(Dispatchers.IO) { json.decodeFromString(PromptPack.serializer(), asset("prompts_free.json")) }

    /** Tranh nhỏ cho từng kiểu, theo mã kiểu. */
    suspend fun scenes(): Map<String, List<String>> = withContext(Dispatchers.IO) { json.decodeFromString(MapSerializer(String.serializer(), ListSerializer(String.serializer())), asset("scenes.json")) }

    suspend fun proPrompts(grant: Grant?): PromptPack = withContext(Dispatchers.IO) {
        if (grant == null) throw LockedException()
        json.decodeFromString(PromptPack.serializer(), asset("prompts_pro.json"))
    }
}
