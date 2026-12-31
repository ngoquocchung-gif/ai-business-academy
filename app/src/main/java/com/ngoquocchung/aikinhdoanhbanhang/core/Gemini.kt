package com.ngoquocchung.aikinhdoanhbanhang.core

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.addJsonObject

/** Một lượt trò chuyện. [mine] là của người dùng, còn lại là Gemini. */
data class Turn(val mine: Boolean, val text: String)

enum class AiError(val text: String) {
    KEY("API key không dùng được. Hãy kiểm tra hoặc dán key khác."),
    QUOTA("Key của bạn đã hết lượt dùng lúc này. Chờ một lát rồi thử lại, hoặc xem hạn mức trong Google AI Studio."),
    BUSY("Gemini đang quá tải. Chờ một phút rồi thử lại."),
    NETWORK("Không kết nối được tới Gemini. Kiểm tra mạng rồi thử lại."),
    BLOCKED("Gemini không trả lời nội dung này. Thử viết lại yêu cầu cho rõ và nhẹ hơn."),
    REGION("Gemini chưa hỗ trợ khu vực bạn đang ở."),
    OTHER("Gemini chưa trả lời được. Thử lại sau."),
}
class AiException(val error: AiError) : Exception(error.text)
data class Reply(val text: String, val cut: Boolean)

/** Gọi thẳng Gemini bằng key của chính người dùng, không qua máy chủ nào của app. */
class Gemini(private val base: String = "https://generativelanguage.googleapis.com/v1beta/models") {
    companion object {
        /** Thử lần lượt. Bản nào hết lượt, quá tải hoặc bị Google gỡ thì sang bản kế. */
        val models = listOf("gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
        private const val RULES = "Bạn giúp người bán hàng nhỏ ở Việt Nam. Trả lời bằng tiếng Việt trừ khi được yêu cầu ngôn ngữ khác. " +
            "Viết chữ thường để dán thẳng lên Facebook, Zalo: không dùng ký hiệu markdown như ** hay #, cần bảng thì trình bày thành từng dòng. " +
            "Không bịa số liệu, thiếu thông tin thì hỏi lại. Còn chỗ trong ngoặc vuông chưa điền thì hỏi người dùng trước."
        private val key = Regex("AIza[0-9A-Za-z_\\-]{30,}|AQ\\.[0-9A-Za-z_\\-.]{20,}")
        private val json = Json { ignoreUnknownKeys = true }

        /** Lấy key ra khỏi đoạn chữ vừa dán, kể cả khi dán thừa chữ. */
        fun findKey(text: String): String? = key.find(text)?.value
        fun mask(k: String) = k.take(4) + "…" + k.takeLast(4)

        fun body(turns: List<Turn>): String = buildJsonObject {
            put("systemInstruction", buildJsonObject { putJsonArray("parts") { addJsonObject { put("text", RULES) } } })
            putJsonArray("contents") {
                turns.forEach { t -> addJsonObject { put("role", if (t.mine) "user" else "model"); putJsonArray("parts") { addJsonObject { put("text", t.text) } } } }
            }
        }.toString()

        fun read(text: String): Reply {
            val root = json.parseToJsonElement(text) as? JsonObject ?: throw AiException(AiError.OTHER)
            val first = (root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject ?: throw AiException(AiError.BLOCKED)
            val parts = ((first["content"] as? JsonObject)?.get("parts") as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            val out = parts.filter { (it["thought"] as? JsonPrimitive)?.booleanOrNull != true }.joinToString("") { (it["text"] as? JsonPrimitive)?.contentOrNull.orEmpty() }.trim()
            val end = (first["finishReason"] as? JsonPrimitive)?.contentOrNull
            if (out.isEmpty()) throw AiException(if (end == null || end == "STOP" || end == "MAX_TOKENS") AiError.OTHER else AiError.BLOCKED)
            return Reply(clean(out), end == "MAX_TOKENS")
        }

        /** Bỏ ký hiệu markdown còn sót để chép đi là dùng được. */
        fun clean(s: String) = s.replace(Regex("(?m)^#{1,6} +"), "").replace(Regex("\\*\\*(.+?)\\*\\*"), "$1").replace(Regex("(?m)^(\\s*)\\* +"), "$1- ")

        fun errorOf(code: Int, text: String): AiError = when {
            "API_KEY_INVALID" in text || "API key not valid" in text || "API key expired" in text || code == 401 -> AiError.KEY
            "location is not supported" in text -> AiError.REGION
            code == 403 -> AiError.KEY
            code == 429 -> AiError.QUOTA
            code >= 500 -> AiError.BUSY
            else -> AiError.OTHER
        }
    }

    @Volatile private var good: String? = null

    /** Gọi trên luồng nền. Ném [AiException] khi mọi bản Gemini đều không trả lời. */
    fun ask(apiKey: String, turns: List<Turn>): Reply {
        val body = body(turns); var last = AiError.OTHER
        for (m in listOfNotNull(good) + models.filter { it != good }) {
            val (code, text) = call("$base/$m:generateContent", apiKey, body)
            if (code == 200) { val r = try { read(text) } catch (e: IllegalArgumentException) { throw AiException(AiError.OTHER) }; good = m; return r }
            val e = errorOf(code, text)
            // Bản không tồn tại (404) không che mất lý do thật của bản khác.
            if (code != 404) last = e
            if (e == AiError.KEY || e == AiError.REGION || code == 400) throw AiException(e)
        }
        throw AiException(last)
    }

    /** null là key dùng được. */
    fun check(apiKey: String): AiError? = try {
        val (code, text) = call("$base?pageSize=1", apiKey, null)
        if (code == 200) null else errorOf(code, text).let { if (it == AiError.OTHER) AiError.KEY else it }
    } catch (e: AiException) { e.error }

    private fun call(url: String, apiKey: String, body: String?): Pair<Int, String> {
        val c = try { URL(url).openConnection() as HttpURLConnection } catch (e: IOException) { throw AiException(AiError.NETWORK) }
        try {
            c.connectTimeout = 15_000; c.readTimeout = 120_000
            c.setRequestProperty("x-goog-api-key", apiKey)
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            return code to stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        } catch (e: IOException) { throw AiException(AiError.NETWORK) } finally { c.disconnect() }
    }
}
