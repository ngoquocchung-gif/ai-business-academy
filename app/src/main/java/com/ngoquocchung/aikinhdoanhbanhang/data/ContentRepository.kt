package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.Context
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.Catalog
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Industry
import com.ngoquocchung.aikinhdoanhbanhang.core.Lesson
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class LockedException : Exception("Bài này cần gói PRO")

/** Toàn bộ bài học và mẫu prompt nằm sẵn trong app, dùng được khi mất mạng. */
class ContentRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun asset(name: String) = context.assets.open("content/$name").bufferedReader().use { it.readText() }

    suspend fun industries(): List<Industry> = withContext(Dispatchers.IO) { json.decodeFromString(ListSerializer(Industry.serializer()), asset("industries.json")) }
    suspend fun freePrompts(): PromptPack = withContext(Dispatchers.IO) { json.decodeFromString(PromptPack.serializer(), asset("prompts_free.json")) }
    suspend fun catalog(): Catalog = withContext(Dispatchers.IO) { json.decodeFromString(Catalog.serializer(), asset("catalog.json")) }

    suspend fun lesson(id: String, grant: Grant?): Lesson = withContext(Dispatchers.IO) {
        if (!AccessPolicy.canOpen(id, grant)) throw LockedException()
        json.decodeFromString(Lesson.serializer(), asset("lessons/$id.json"))
    }
    suspend fun proPrompts(grant: Grant?): PromptPack = withContext(Dispatchers.IO) {
        if (grant == null) throw LockedException()
        json.decodeFromString(PromptPack.serializer(), asset("prompts_pro.json"))
    }
}
