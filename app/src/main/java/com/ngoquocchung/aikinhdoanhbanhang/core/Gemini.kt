package com.ngoquocchung.aikinhdoanhbanhang.core

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
@Serializable
data class Turn(val mine: Boolean, val text: String)

enum class AiError(val text: String) {
    KEY("API key không dùng được. Hãy kiểm tra hoặc dán key khác."),
    QUOTA("Khóa này đang hết lượt miễn phí. Chờ một lát rồi thử lại. Nếu hết lượt trong ngày, Google cấp lại vào khoảng 2 đến 3 giờ chiều giờ Việt Nam."),
    BUSY("Gemini đang quá tải. Chờ một phút rồi thử lại."),
    NETWORK("Không kết nối được tới Gemini. Kiểm tra mạng rồi thử lại."),
    BLOCKED("Gemini không trả lời nội dung này. Thử viết lại yêu cầu cho rõ và nhẹ hơn."),
    VERIFY("Google cần xác minh tài khoản trước khi cho dùng miễn phí. Mở Google AI Studio bằng đúng Gmail đã tạo key, làm theo chỗ ghi Verification needed (xác minh bằng điện thoại), rồi quay lại thử."),
    NOFREE("Dự án Google của key này không có lượt miễn phí. Mở Google AI Studio, tạo key mới trong một dự án mới (Create API key in new project), rồi sao chép sang đây."),
    REGION("Gemini chưa hỗ trợ khu vực bạn đang ở."),
    OTHER("Gemini chưa trả lời được. Thử lại sau.");

    /** Lỗi phải sửa ở màn hình nối key. */
    val needsKey get() = this == KEY || this == VERIFY || this == NOFREE
}
class AiException(val error: AiError) : Exception(error.text)
data class Reply(val text: String, val cut: Boolean)

/** Gọi thẳng Gemini bằng key của chính người dùng, không qua máy chủ nào của app. */
class Gemini(private val root: String = "https://generativelanguage.googleapis.com/v1beta", private val discover: Boolean = true) {
    private val base = "$root/models"
    companion object {
        /**
         * Các bản có lượt miễn phí, mới nhất đứng trước (đối chiếu trang giá của Google 01/01/2027). Bản nào hết lượt miễn phí, quá tải hoặc bị Google gỡ thì lùi xuống bản kế.
         * Không thêm bản chỉ có trả phí (Argon, Neon, Carbon, Pro): key đã bật thanh toán sẽ bị tính tiền cao mà người dùng không biết.
         */
        val models = listOf("gemini-helium", "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-3-flash-preview")
        private val flash = Regex("gemini-(\\d+)(?:\\.(\\d+))?-flash(-lite)?")
        private fun rank(id: String) = flash.matchEntire(id)?.destructured?.let { (a, b, lite) -> a.toInt() * 1000 + (b.toIntOrNull() ?: 0) * 10 + if (lite.isEmpty()) 1 else 0 }

        /** Ghép danh sách sẵn có với các bản Flash mới hơn mà Google vừa ra (dòng Flash luôn có lượt miễn phí), bỏ bản key này không thấy. */
        fun order(seen: Set<String>): List<String> {
            if (seen.isEmpty()) return models
            val newest = models.mapNotNull { rank(it) }.max()
            val fresh = seen.filter { id -> id !in models && (rank(id) ?: 0) > newest }.sortedByDescending { rank(it) }
            return (fresh + models.filter { it in seen }).ifEmpty { models }
        }

        /**
         * Mức suy nghĩ thấp nhất mỗi bản cho phép (đối chiếu tài liệu Google 02/01/2027). Viết prompt hay bài ngắn không cần nghĩ lâu,
         * mà Helium và Hydrogen mặc định nghĩ ở mức cao nên người dùng phải chờ. Bản lạ dùng "low" vì bản nào cũng nhận.
         */
        fun level(model: String) = if (model in listOf("gemini-helium", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-3-flash-preview")) "minimal" else "low"

        /** Nghỉ bản này bao lâu (mili giây) sau khi Google báo lỗi. Hết lượt trong ngày thì chờ tới nửa đêm giờ Thái Bình Dương, lúc Google cấp lượt mới. */
        fun restFor(code: Int, text: String, now: Long): Long = when {
            code == 404 || Regex("limit: 0\\b").containsMatchIn(text) -> 86_400_000L
            code == 429 && "PerDay" in text -> {
                val zone = java.time.ZoneId.of("America/Los_Angeles"); val t = java.time.Instant.ofEpochMilli(now).atZone(zone)
                t.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - now
            }
            code == 429 -> ((Regex("retry in ([0-9.]+)\\s*s|retryDelay\"\\s*:\\s*\"([0-9.]+)s").find(text)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }?.toDoubleOrNull() ?: 60.0) * 1000).toLong().coerceIn(15_000, 600_000)
            // Chờ mãi không trả lời: để lâu hơn mới thử lại, kẻo lần nào cũng phải chờ.
            code == 0 -> 600_000L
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

        /** [photo] là ảnh JPEG, gửi kèm lượt đầu tiên. */
        fun body(turns: List<Turn>, photo: ByteArray? = null, level: String = ""): String = buildJsonObject {
            if (level.isNotEmpty()) putJsonObject("generationConfig") { putJsonObject("thinkingConfig") { put("thinkingLevel", level) } }
            put("systemInstruction", buildJsonObject { putJsonArray("parts") { addJsonObject { put("text", RULES) } } })
            putJsonArray("contents") {
                turns.forEachIndexed { i, t ->
                    addJsonObject { put("role", if (t.mine) "user" else "model"); putJsonArray("parts") {
                        if (i == 0 && photo != null) addJsonObject { putJsonObject("inlineData") { put("mimeType", "image/jpeg"); put("data", b64(photo)) } }
                        addJsonObject { put("text", t.text) }
                    } }
                }
            }
        }.toString()

        fun madeBody(photo: ByteArray, request: String, level: String = ""): String = buildJsonObject {
            putJsonArray("contents") { addJsonObject { put("role", "user"); putJsonArray("parts") {
                addJsonObject { putJsonObject("inlineData") { put("mimeType", "image/jpeg"); put("data", b64(photo)) } }; addJsonObject { put("text", request) }
            } } }
            putJsonObject("generationConfig") {
                put("responseMimeType", "application/json")
                if (level.isNotEmpty()) putJsonObject("thinkingConfig") { put("thinkingLevel", level) }
                putJsonObject("responseSchema") {
                    put("type", "OBJECT"); putJsonObject("properties") { listOf("prompt", "meaning", "tip").forEach { k -> putJsonObject(k) { put("type", "STRING") } } }
                    putJsonArray("required") { listOf("prompt", "meaning", "tip").forEach { add(JsonPrimitive(it)) } }
                }
            }
        }.toString()

        fun readMade(text: String): Made {
            val e = json.parseToJsonElement(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```"))
            val o = (e as? JsonArray)?.firstOrNull() as? JsonObject ?: e as? JsonObject ?: throw AiException(AiError.OTHER)
            fun part(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
            return Made(part("prompt").ifEmpty { throw AiException(AiError.OTHER) }, part("meaning"), part("tip"))
        }

        private fun b64(b: ByteArray) = java.util.Base64.getEncoder().encodeToString(b)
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
            listOf("API_KEY_INVALID", "API key not valid", "API key expired", "API key not found", "reported as leaked", "API_KEY_SERVICE_BLOCKED", "unregistered callers").any { it in text } || code == 401 -> AiError.KEY
            "location is not supported" in text -> AiError.REGION
            "VERIFICATION_REQUIRED" in text -> AiError.VERIFY
            code == 403 || Regex("limit: 0\\b").containsMatchIn(text) || "FAILED_PRECONDITION" in text -> AiError.NOFREE
            code == 429 -> AiError.QUOTA
            code >= 500 -> AiError.BUSY
            else -> AiError.OTHER
        }
        /** Nhiều bản cùng từ chối thì báo lý do người dùng xử lý được nhất. */
        private val weight = listOf(AiError.OTHER, AiError.NETWORK, AiError.NOFREE, AiError.BUSY, AiError.QUOTA, AiError.VERIFY)
        private val status = Regex("\"(?:status|reason)\"\\s*:\\s*\"([A-Z_]+)\"")
    }

    /** Bản vừa trả lời gần nhất, để cho người dùng biết. */
    @Volatile var used: String = ""; private set
    /** Mã lỗi Google trả về ở lần hỏng gần nhất, để người dùng đọc lại khi cần hỗ trợ. Không chứa key hay nội dung. */
    @Volatile var trace: String = ""; private set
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

    /** Hỏi trước Google xem có những bản nào, để lúc người dùng bấm thì không phải chờ thêm bước này. */
    fun warm(apiKey: String) { candidates(apiKey) }

    /** Gọi trên luồng nền. Ném [AiException] khi mọi bản Gemini đều không trả lời. */
    fun ask(apiKey: String, turns: List<Turn>, photo: ByteArray? = null): Reply = run(apiKey, { body(turns, photo, it) }) { read(it) }

    /** Gemini nhìn ảnh rồi viết ra một prompt làm ảnh hoặc làm video. */
    fun make(apiKey: String, photo: ByteArray, request: String): Made =
        run(apiKey, { madeBody(photo, request, it) }) { readMade(read(it, false).text) }

    /** Thử lần lượt từng bản miễn phí. Một bản từ chối thì sang bản kế; chỉ dừng ngay khi lỗi nằm ở chính key, khu vực hoặc mạng. */
    private fun <R> run(apiKey: String, body: (String) -> String, order: (List<String>) -> List<String> = { it }, parse: (String) -> R): R {
        var last = AiError.OTHER; val log = mutableListOf<String>()
        for (m in order(candidates(apiKey))) {
            var code = 0; var text = ""
            val e = try {
                call("$base/$m:generateContent", apiKey, body(level(m))).let { code = it.first; text = it.second }
                // Bản nào không nhận mức suy nghĩ này thì hỏi lại theo mặc định của nó.
                if (code == 400 && "thinking" in text.lowercase()) call("$base/$m:generateContent", apiKey, body("")).let { code = it.first; text = it.second }
                if (code == 200) { val r = parse(text); used = m; rest.remove(m); trace = ""; return r }
                errorOf(code, text)
            } catch (x: AiException) { x.error } catch (x: IllegalArgumentException) { AiError.OTHER }
            log += "$m $code " + status.findAll(text).map { it.groupValues[1] }.distinct().joinToString(" ")
            trace = log.joinToString("\n") { it.trim() }
            if (e in listOf(AiError.KEY, AiError.REGION, AiError.NETWORK, AiError.BLOCKED)) throw AiException(e)
            // Bản không tồn tại (404) không che mất lý do thật của bản khác.
            if (code != 404 && weight.indexOf(e) > weight.indexOf(last)) last = e
            // Yêu cầu sai dạng với riêng bản này thì lần sau vẫn thử lại, vì nội dung mỗi lần một khác.
            if (code != 200 && code != 400) rest[m] = System.currentTimeMillis().let { it + restFor(code, text, it) }
        }
        throw AiException(last)
    }

    private fun obj(text: String) = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()

    /** null là key dùng được. Hỏi thử một câu thật, vì xem được danh sách chưa chắc đã được dùng. Thử bản nhẹ trước để dành lượt của bản mới. */
    fun check(apiKey: String): AiError? = try {
        run(apiKey, { body(listOf(Turn(true, "Trả lời đúng một chữ: chào")), level = it) }, { it.reversed() }) { }; null
    } catch (e: AiException) { e.error }

    private fun call(url: String, apiKey: String, body: String?): Pair<Int, String> {
        val c = try { URL(url).openConnection() as HttpURLConnection } catch (e: IOException) { throw AiException(AiError.NETWORK) }
        try {
            c.connectTimeout = 10_000; c.readTimeout = 30_000
            c.setRequestProperty("x-goog-api-key", apiKey)
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            return code to stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        } catch (e: java.net.SocketTimeoutException) { throw AiException(AiError.BUSY) } catch (e: IOException) { throw AiException(AiError.NETWORK) } finally { c.disconnect() }
    }
}
