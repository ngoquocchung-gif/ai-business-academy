package com.ngoquocchung.aikinhdoanhbanhang.core

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.addJsonObject

/** Một lượt trò chuyện. [mine] là của người dùng, còn lại là Gemini. */
data class Turn(val mine: Boolean, val text: String)

enum class AiError(val text: String) {
    KEY("API key không dùng được. Hãy kiểm tra hoặc dán key khác."),
    QUOTA("Mọi bản Gemini miễn phí của key này đều hết lượt lúc này. Chờ một lát rồi thử lại. Nếu hết lượt trong ngày, Google cấp lại vào khoảng 2 đến 3 giờ chiều giờ Việt Nam."),
    BUSY("Gemini đang quá tải. Chờ một phút rồi thử lại."),
    NETWORK("Không kết nối được tới Gemini. Kiểm tra mạng rồi thử lại."),
    BLOCKED("Gemini không trả lời nội dung này. Thử viết lại yêu cầu cho rõ và nhẹ hơn."),
    REGION("Gemini chưa hỗ trợ khu vực bạn đang ở."),
    BILLING("Key này chưa tạo được video. Google chỉ cho tạo video bằng key đã bật thanh toán và còn hạn mức. Bạn vẫn dùng được nút Mở Flow."),
    UNSURE("Mất kết nối lúc gửi yêu cầu. Video có thể vẫn được tạo và bị tính tiền. Xem mục Usage trong Google AI Studio trước khi bấm tạo lại."),
    SLOW("Chưa lấy được video. Video có thể đã tạo xong, bấm Lấy lại video để thử tiếp mà không mất thêm tiền."),
    OTHER("Gemini chưa trả lời được. Thử lại sau."),
}
class AiException(val error: AiError) : Exception(error.text)
data class Reply(val text: String, val cut: Boolean)

/** Gọi thẳng Gemini bằng key của chính người dùng, không qua máy chủ nào của app. */
class Gemini(private val root: String = "https://generativelanguage.googleapis.com/v1beta", private val pause: Long = 5_000, private val discover: Boolean = true) {
    private val base = "$root/models"
    companion object {
        val videoModels = listOf("gemini-omni-1.2-flash", "gemini-omni-1.1-flash")
        private const val VIDEO_WAIT = 12 * 60_000L
        /**
         * Các bản có lượt miễn phí, mới nhất đứng trước (đối chiếu 31/12/2026). Bản nào hết lượt miễn phí, quá tải hoặc bị Google gỡ thì lùi xuống bản kế.
         * Không thêm bản chỉ có trả phí (Argon, Neon, Carbon, Pro): key đã bật thanh toán sẽ bị tính tiền cao mà người dùng không biết.
         */
        val models = listOf("gemini-helium", "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
        private val flash = Regex("gemini-(\\d+)(?:\\.(\\d+))?-flash(-lite)?")
        private fun rank(id: String) = flash.matchEntire(id)?.destructured?.let { (a, b, lite) -> a.toInt() * 1000 + (b.toIntOrNull() ?: 0) * 10 + if (lite.isEmpty()) 1 else 0 }

        /** Ghép danh sách sẵn có với các bản Flash mới hơn mà Google vừa ra (dòng Flash luôn có lượt miễn phí), bỏ bản key này không thấy. */
        fun order(seen: Set<String>): List<String> {
            if (seen.isEmpty()) return models
            val newest = models.mapNotNull { rank(it) }.max()
            val fresh = seen.filter { id -> id !in models && (rank(id) ?: 0) > newest }.sortedByDescending { rank(it) }
            return (fresh + models.filter { it in seen }).ifEmpty { models }
        }

        /** Nghỉ bản này bao lâu (mili giây) sau khi Google báo lỗi. Hết lượt trong ngày thì chờ tới nửa đêm giờ Thái Bình Dương, lúc Google cấp lượt mới. */
        fun restFor(code: Int, text: String, now: Long): Long = when {
            code == 404 || Regex("limit: 0\\b").containsMatchIn(text) -> 86_400_000L
            code == 429 && "PerDay" in text -> {
                val zone = java.time.ZoneId.of("America/Los_Angeles"); val t = java.time.Instant.ofEpochMilli(now).atZone(zone)
                t.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - now
            }
            code == 429 -> ((Regex("retry in ([0-9.]+)\\s*s|retryDelay\"\\s*:\\s*\"([0-9.]+)s").find(text)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }?.toDoubleOrNull() ?: 60.0) * 1000).toLong().coerceIn(15_000, 600_000)
            else -> 120_000L
        }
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

        fun videoBody(jpeg: ByteArray, request: String): String = buildJsonObject {
            putJsonArray("contents") { addJsonObject { put("role", "user"); putJsonArray("parts") {
                addJsonObject { putJsonObject("inlineData") { put("mimeType", "image/jpeg"); put("data", b64(jpeg)) } }; addJsonObject { put("text", request) }
            } } }
            putJsonObject("generationConfig") {
                put("responseMimeType", "application/json")
                putJsonObject("responseSchema") { put("type", "ARRAY"); putJsonObject("items") {
                    put("type", "OBJECT"); putJsonObject("properties") { listOf("name", "prompt", "meaning", "tip").forEach { k -> putJsonObject(k) { put("type", "STRING") } } }
                    putJsonArray("required") { listOf("name", "prompt", "meaning", "tip").forEach { add(JsonPrimitive(it)) } }
                } }
            }
        }.toString()

        fun readPrompts(text: String): List<VideoPrompt> {
            val list = json.parseToJsonElement(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")) as? JsonArray ?: throw AiException(AiError.OTHER)
            fun part(o: JsonObject, k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
            return list.filterIsInstance<JsonObject>().map { VideoPrompt(part(it, "name"), part(it, "prompt"), part(it, "meaning"), part(it, "tip")) }
                .filter { it.prompt.isNotEmpty() }.ifEmpty { throw AiException(AiError.OTHER) }
        }

        fun renderBody(model: String, jpeg: ByteArray, prompt: String, ratio: String, cast: Cast): String = buildJsonObject {
            put("model", model); put("background", true)
            putJsonArray("input") { addJsonObject { put("type", "image"); put("mime_type", "image/jpeg"); put("data", b64(jpeg)) }; addJsonObject { put("type", "text"); put("text", prompt) } }
            putJsonObject("response_format") { put("type", "video"); put("aspect_ratio", ratio); put("resolution", "720p"); put("delivery", "uri") }
            // Có người thì ảnh chỉ là mẫu tham khảo của món hàng; còn lại ảnh là khung hình đầu.
            putJsonObject("generation_config") { putJsonObject("video_config") { put("task", if (cast == Cast.MODEL) "reference_to_video" else "image_to_video") } }
        }.toString()

        private fun b64(b: ByteArray) = java.util.Base64.getEncoder().encodeToString(b)
        private fun videoIn(e: JsonElement?): JsonObject? = when (e) {
            is JsonObject -> if ((e["type"] as? JsonPrimitive)?.contentOrNull == "video" && (e["uri"] != null || e["data"] != null)) e else e.values.firstNotNullOfOrNull { videoIn(it) }
            is JsonArray -> e.firstNotNullOfOrNull { videoIn(it) }
            else -> null
        }
        private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull

        fun read(text: String, tidy: Boolean = true): Reply {
            val root = json.parseToJsonElement(text) as? JsonObject ?: throw AiException(AiError.OTHER)
            val first = (root["candidates"] as? JsonArray)?.firstOrNull() as? JsonObject ?: throw AiException(AiError.BLOCKED)
            val parts = ((first["content"] as? JsonObject)?.get("parts") as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            val out = parts.filter { (it["thought"] as? JsonPrimitive)?.booleanOrNull != true }.joinToString("") { (it["text"] as? JsonPrimitive)?.contentOrNull.orEmpty() }.trim()
            val end = (first["finishReason"] as? JsonPrimitive)?.contentOrNull
            if (out.isEmpty()) throw AiException(if (end == null || end == "STOP" || end == "MAX_TOKENS") AiError.OTHER else AiError.BLOCKED)
            return Reply(if (tidy) clean(out) else out, end == "MAX_TOKENS")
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

    /** Bản vừa trả lời gần nhất, để cho người dùng biết. */
    @Volatile var used: String = ""; private set
    private val rest = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile private var list = models
    @Volatile private var listAt = 0L
    @Volatile private var lastKey = ""

    private fun candidates(apiKey: String): List<String> {
        val now = System.currentTimeMillis()
        if (apiKey != lastKey) { lastKey = apiKey; rest.clear(); list = models; listAt = 0 }
        if (discover && now - listAt > 12 * 3_600_000L) {
            listAt = now
            runCatching {
                val (code, text) = call("$base?pageSize=1000", apiKey, null)
                if (code == 200) list = order((obj(text)?.get("models") as? JsonArray).orEmpty().filterIsInstance<JsonObject>().mapNotNull { it.str("name")?.removePrefix("models/") }.toSet())
            }
        }
        // Mọi bản đều đang nghỉ thì vẫn thử, để người dùng nhận đúng lý do từ Google.
        return list.filter { (rest[it] ?: 0) <= now }.ifEmpty { list }
    }

    /** Gọi trên luồng nền. Ném [AiException] khi mọi bản Gemini đều không trả lời. */
    fun ask(apiKey: String, turns: List<Turn>): Reply = run(apiKey, body(turns), true)

    fun videoPrompts(apiKey: String, jpeg: ByteArray, spec: VideoSpec): List<VideoPrompt> =
        try { readPrompts(run(apiKey, videoBody(jpeg, VideoStudio.request(spec)), false).text) } catch (e: IllegalArgumentException) { throw AiException(AiError.OTHER) }

    private fun run(apiKey: String, body: String, tidy: Boolean): Reply {
        var last = AiError.OTHER
        for (m in candidates(apiKey)) {
            val (code, text) = call("$base/$m:generateContent", apiKey, body)
            if (code == 200) { val r = try { read(text, tidy) } catch (e: IllegalArgumentException) { throw AiException(AiError.OTHER) }; used = m; rest.remove(m); return r }
            val e = errorOf(code, text)
            // Bản không tồn tại (404) không che mất lý do thật của bản khác.
            if (code != 404) last = e
            if (e == AiError.KEY || e == AiError.REGION || code == 400) throw AiException(e)
            rest[m] = System.currentTimeMillis().let { it + restFor(code, text, it) }
        }
        throw AiException(last)
    }

    /** Gửi yêu cầu tạo video, trả về mã theo dõi. Có tính tiền, nên chỉ thử bản khác khi Google báo không có bản đó, không bao giờ tự gửi lại. */
    fun startVideo(apiKey: String, jpeg: ByteArray, prompt: String, ratio: String, cast: Cast): String {
        for (m in videoModels) {
            val (code, text) = try { call("$root/interactions", apiKey, renderBody(m, jpeg, prompt, ratio, cast)) } catch (e: AiException) { throw AiException(AiError.UNSURE) }
            if (code == 200) return obj(text)?.str("id") ?: throw AiException(AiError.OTHER)
            if (code == 404) continue
            throw AiException(errorOf(code, text).let { if (code >= 500) AiError.UNSURE else if (it == AiError.QUOTA || (code == 403 && it == AiError.KEY) || "billing" in text.lowercase()) AiError.BILLING else it })
        }
        throw AiException(AiError.OTHER)
    }

    /** Chờ video [id] xong rồi ghi vào [out]. Mất mạng giữa chừng thì chờ tiếp, vì video đã được tính tiền. */
    fun fetchVideo(apiKey: String, id: String, out: File) {
        val end = System.nanoTime() + VIDEO_WAIT * 1_000_000
        while (System.nanoTime() < end) {
            val (code, text) = try { call("$root/interactions/$id", apiKey, null) } catch (e: AiException) { 0 to "" }
            val o = if (code == 200) obj(text) else null
            val video = videoIn(o?.get("steps") ?: o?.get("outputs"))
            if (video != null) {
                video.str("data")?.let { d -> out.writeBytes(java.util.Base64.getDecoder().decode(d)); return }
                // Chỉ lấy mã tệp rồi tự ghép địa chỉ của Google, để key không bao giờ gửi sang nơi khác.
                val file = Regex("files/([A-Za-z0-9_-]+)").find(video.str("uri").orEmpty())?.groupValues?.get(1) ?: throw AiException(AiError.OTHER)
                return download(apiKey, file, out, end)
            }
            if (o?.str("status") in listOf("failed", "cancelled", "incomplete", "completed")) throw AiException(AiError.BLOCKED)
            if (code == 404) throw AiException(AiError.OTHER)
            if (code == 401 || code == 403) throw AiException(AiError.KEY)
            Thread.sleep(pause)
        }
        throw AiException(AiError.SLOW)
    }
    private fun download(apiKey: String, file: String, out: File, end: Long) {
        while (System.nanoTime() < end) {
            val (code, text) = try { call("$root/files/$file", apiKey, null) } catch (e: AiException) { 0 to "" }
            val state = if (code == 200) obj(text)?.str("state") else null
            if (state == "FAILED") throw AiException(AiError.OTHER)
            if (state == "ACTIVE") try {
                val c = URL("$root/files/$file:download?alt=media").openConnection() as HttpURLConnection
                try {
                    c.connectTimeout = 15_000; c.readTimeout = 60_000; c.setRequestProperty("x-goog-api-key", apiKey)
                    if (c.responseCode == 200) { c.inputStream.use { i -> out.outputStream().use { i.copyTo(it) } }; if (out.length() > 0) return }
                } finally { c.disconnect() }
            } catch (e: IOException) { /* mất mạng: tải lại từ đầu */ }
            Thread.sleep(pause)
        }
        throw AiException(AiError.SLOW)
    }
    private fun obj(text: String) = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()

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
