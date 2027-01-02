package com.ngoquocchung.aikinhdoanhbanhang.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Việc đang làm dở, để dựng lại đúng màn hình khi Android tắt app chạy nền. Ảnh nằm trong tệp riêng, ở đây chỉ ghi tên tệp. */
@Serializable
data class Draft(
    val photo: String = "", val kind: Kind = Kind.IMAGE, val cast: Cast = Cast.PRODUCT, val options: Options = Options(),
    val work: WorkDraft = WorkDraft(), val chat: ChatDraft = ChatDraft(),
) {
    val photos: Set<String> get() = setOf(photo, work.photo, chat.photo) - ""

    /** Android giới hạn phần được nhớ. Cuộc trò chuyện quá dài thì bỏ phần đó, giữ phần còn lại. */
    fun pack(): String = json.encodeToString(this).let { if (it.length <= LIMIT) it else json.encodeToString(copy(chat = ChatDraft())) }

    companion object {
        const val LIMIT = 150_000
        private val json = Json { ignoreUnknownKeys = true }
        fun unpack(text: String?): Draft? = text?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}

@Serializable
data class WorkDraft(
    val id: Long = 0, val name: String = "", val kind: Kind = Kind.IMAGE, val photo: String = "", val ready: String = "", val request: String = "", val wish: String = "",
    val seconds: Int = 8, val ratio: String = "", val busy: Boolean = false, val error: AiError? = null, val made: Made? = null, val scene: String = "",
)

@Serializable
data class ChatDraft(
    val id: Long = 0, val title: String = "", val photo: String = "", val turns: List<Turn> = emptyList(),
    val busy: Boolean = false, val error: AiError? = null, val cut: Boolean = false, val model: String = "",
)
