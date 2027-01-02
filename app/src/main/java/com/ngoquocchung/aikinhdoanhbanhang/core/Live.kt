package com.ngoquocchung.aikinhdoanhbanhang.core

import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Việc trợ lý nhờ app làm, ví dụ mở một màn hình. */
data class LiveCall(val id: String, val name: String, val args: Map<String, String>)

sealed interface LiveEvent {
    data object Ready : LiveEvent
    class Audio(val pcm: ByteArray) : LiveEvent
    /** Chữ của điều người dùng vừa nói. */
    data class Heard(val text: String) : LiveEvent
    /** Chữ của điều trợ lý đang nói. */
    data class Said(val text: String) : LiveEvent
    data object Interrupted : LiveEvent
    data object TurnDone : LiveEvent
    data class Calls(val list: List<LiveCall>) : LiveEvent
    /** Mã để nối lại đúng cuộc nói chuyện đang dở. */
    data class Handle(val value: String) : LiveEvent
    /** Google sắp đóng đường nối này. */
    data object Leaving : LiveEvent
}

/** Lời nhắn qua lại với Gemini Live. Âm thanh gửi đi 16 kHz, nhận về 24 kHz, đều là PCM 16 bit một kênh. */
object Live {
    /** Các bản nói chuyện trực tiếp có lượt miễn phí, mới nhất đứng trước (đối chiếu trang giá của Google 02/01/2027). Live 1 chỉ có 20 lượt mỗi ngày nên phải có bản lùi. */
    val models = listOf("gemini-live-1", "gemini-4-live", "gemini-3.8-live", "gemini-3.1-flash-live-preview")
    const val PATH = "/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    const val MIC_RATE = 16_000
    const val VOICE_RATE = 24_000
    private val json = Json { ignoreUnknownKeys = true }

    fun setup(model: String, system: String, handle: String): String = buildJsonObject {
        putJsonObject("setup") {
            put("model", "models/$model")
            putJsonObject("generationConfig") { putJsonArray("responseModalities") { add(JsonPrimitive("AUDIO")) } }
            putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", system) } } }
            putJsonObject("inputAudioTranscription") { }
            putJsonObject("outputAudioTranscription") { }
            putJsonObject("sessionResumption") { if (handle.isNotEmpty()) put("handle", handle) }
            putJsonObject("contextWindowCompression") { putJsonObject("slidingWindow") { } }
            putJsonArray("tools") { addJsonObject { putJsonArray("functionDeclarations") { Guide.jobs.forEach { j -> addJsonObject {
                put("name", j.name); put("description", j.about)
                // Chờ app làm xong rồi mới nói tiếp, tránh báo "đã mở" khi chưa mở. Bản 3.1 chưa có lựa chọn này.
                if (!model.startsWith("gemini-3.1")) put("behavior", "BLOCKING")
                if (j.needs.isNotEmpty()) putJsonObject("parameters") {
                    put("type", "OBJECT")
                    putJsonObject("properties") { j.needs.forEach { n -> putJsonObject(n.name) {
                        put("type", "STRING"); put("description", n.about)
                        if (n.among.isNotEmpty()) putJsonArray("enum") { n.among.forEach { add(JsonPrimitive(it)) } }
                    } } }
                    putJsonArray("required") { j.needs.filter { it.must }.forEach { add(JsonPrimitive(it.name)) } }
                }
            } } } } }
        }
    }.toString()

    fun audio(pcm: ByteArray): String = """{"realtimeInput":{"audio":{"mimeType":"audio/pcm;rate=$MIC_RATE","data":"${Base64.getEncoder().encodeToString(pcm)}"}}}"""
    /** Báo micro đã tắt, để Gemini không chờ nghe tiếp. */
    const val QUIET = """{"realtimeInput":{"audioStreamEnd":true}}"""
    fun text(s: String): String = buildJsonObject { putJsonObject("realtimeInput") { put("text", s) } }.toString()
    fun replies(list: List<Pair<LiveCall, String>>): String = buildJsonObject {
        putJsonObject("toolResponse") { putJsonArray("functionResponses") { list.forEach { (c, r) -> addJsonObject { put("id", c.id); put("name", c.name); putJsonObject("response") { put("result", r) } } } } }
    }.toString()

    private fun JsonObject.obj(k: String) = this[k] as? JsonObject
    private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun JsonObject.yes(k: String) = (this[k] as? JsonPrimitive)?.booleanOrNull == true

    /** Một lời nhắn của Google có thể mang nhiều việc. Gặp thứ lạ thì bỏ qua. */
    fun read(text: String): List<LiveEvent> {
        val m = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return emptyList()
        return buildList {
            if (m.obj("setupComplete") != null) add(LiveEvent.Ready)
            m.obj("sessionResumptionUpdate")?.let { if (it.yes("resumable") && it.str("newHandle").isNotEmpty()) add(LiveEvent.Handle(it.str("newHandle"))) }
            m.obj("serverContent")?.let { s ->
                s.obj("inputTranscription")?.str("text")?.takeIf { it.isNotEmpty() }?.let { add(LiveEvent.Heard(it)) }
                if (s.yes("interrupted")) add(LiveEvent.Interrupted)
                (s.obj("modelTurn")?.get("parts") as? JsonArray).orEmpty().filterIsInstance<JsonObject>().forEach { p ->
                    val d = p.obj("inlineData") ?: return@forEach
                    val pcm = runCatching { Base64.getDecoder().decode(d.str("data")) }.getOrNull() ?: return@forEach
                    // Đầu câu đôi khi có mẩu tiếng trống vài byte, phát ra sẽ nghe lụp bụp.
                    if (d.str("mimeType").startsWith("audio/") && pcm.size > 4) add(LiveEvent.Audio(pcm))
                }
                s.obj("outputTranscription")?.str("text")?.takeIf { it.isNotEmpty() }?.let { add(LiveEvent.Said(it)) }
                if (s.yes("turnComplete")) add(LiveEvent.TurnDone)
            }
            (m.obj("toolCall")?.get("functionCalls") as? JsonArray)?.filterIsInstance<JsonObject>()?.map { c ->
                LiveCall(c.str("id"), c.str("name"), c.obj("args").orEmpty().mapValues { (_, v) -> (v as? JsonPrimitive)?.contentOrNull.orEmpty() })
            }?.takeIf { it.isNotEmpty() }?.let { add(LiveEvent.Calls(it)) }
            if (m.obj("goAway") != null) add(LiveEvent.Leaving)
        }
    }

    /** Lý do Google đóng đường nối. */
    fun errorOf(code: Int, reason: String): AiError = when {
        "quota" in reason.lowercase() || "RESOURCE_EXHAUSTED" in reason -> AiError.QUOTA
        else -> Gemini.errorOf(code, reason)
    }
}
