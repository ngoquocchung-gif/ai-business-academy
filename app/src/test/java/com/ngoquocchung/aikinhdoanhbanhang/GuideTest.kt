package com.ngoquocchung.aikinhdoanhbanhang

import com.ngoquocchung.aikinhdoanhbanhang.core.*
import java.io.File
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.*
import org.junit.Test

class GuideTest {
    private val tools = listOf("prompts_free.json", "prompts_pro.json").flatMap { Json.decodeFromString(PromptPack.serializer(), File("src/main/assets/content/$it").readText()).prompts }

    private class FakeSound(var allow: Boolean = true) : Sound {
        @Volatile override var playing = false
        @Volatile var mic: ((ByteArray) -> Unit)? = null; @Volatile var played = 0; @Volatile var hushed = 0; @Volatile var stopped = 0
        override fun start(onMic: (ByteArray) -> Unit, onLost: () -> Unit): Boolean { mic = onMic; return allow }
        override fun play(pcm: ByteArray) { played += pcm.size }
        override fun hush() { hushed++ }
        override fun stop() { stopped++; mic = null }
    }
    /** Một đường nối phía Google giả. */
    private class Peer : WebSocketListener() {
        val got = LinkedBlockingQueue<String>(); @Volatile var ws: WebSocket? = null
        override fun onOpen(webSocket: WebSocket, response: Response) { ws = webSocket }
        override fun onMessage(webSocket: WebSocket, text: String) { got.add(text) }
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null) }
        fun next() = Json.parseToJsonElement(checkNotNull(got.poll(5, TimeUnit.SECONDS)) { "không nhận được gì" }).jsonObject
        fun nextText(): JsonObject { while (true) { val m = next(); if ("audio" !in m["realtimeInput"]?.jsonObject.orEmpty()) return m } }
        fun send(s: String) { ws!!.send(s.encodeUtf8()) }
    }
    private fun until(what: String, ok: () -> Boolean) { repeat(300) { if (ok()) return; Thread.sleep(20) }; fail("chờ mãi không thấy: $what") }

    private fun call(vararg peers: Peer, sound: FakeSound = FakeSound(), clock: () -> Long = System::currentTimeMillis, test: (GuideCall, FakeSound, ((GuideCall) -> Unit) -> Unit) -> Unit) {
        val pool = Executors.newSingleThreadExecutor(); val scope = CoroutineScope(SupervisorJob() + pool.asCoroutineDispatcher()); val server = MockWebServer()
        peers.forEach { server.enqueue(MockResponse().withWebSocketUpgrade(it)) }; server.start()
        val g = GuideCall(scope, sound, "http://127.0.0.1:${server.port}", clock)
        try { test(g, sound) { f -> scope.launch { f(g) } } } finally { scope.launch { g.stop() }; Thread.sleep(100); scope.cancel(); pool.shutdown(); runCatching { server.shutdown() } }
    }
    private fun GuideCall.begin(answer: (LiveCall) -> String = { "xong" }) = start("AIzaKHOA", "lời dặn", "chào đi", answer)

    @Test fun `noi chuyen, mo man hinh va bi chen ngang`() { val a = Peer(); call(a) { g, sound, on ->
        on { it.begin { c -> "đã làm ${c.name} ${c.args["man_hinh"]}" } }
        val setup = a.next()["setup"]!!.jsonObject
        assertEquals("models/${Live.models[0]}", setup["model"]!!.jsonPrimitive.content); assertTrue("lời dặn" in setup.toString())
        a.send("""{"setupComplete":{}}"""); assertEquals("chào đi", a.nextText()["realtimeInput"]!!.jsonObject["text"]!!.jsonPrimitive.content)
        until("đang nghe") { g.ui.value.state == CallState.LISTENING }
        until("micro") { sound.mic!!(ByteArray(1280) { 7 }); "audio" in a.got.joinToString() }
        a.send("""{"serverContent":{"modelTurn":{"parts":[{"inlineData":{"mimeType":"audio/pcm;rate=24000","data":"${Base64.getEncoder().encodeToString(ByteArray(4800))}"}}]},"outputTranscription":{"text":"Chào anh"}}}""")
        until("đang nói") { g.ui.value.state == CallState.SPEAKING && g.ui.value.said == "Chào anh" }; assertEquals(4800, sound.played)
        a.send("""{"serverContent":{"interrupted":true}}"""); until("ngừng nói") { sound.hushed == 1 && g.ui.value.state == CallState.LISTENING }
        a.send("""{"toolCall":{"functionCalls":[{"id":"7","name":"mo_man_hinh","args":{"man_hinh":"plan"}}]}}""")
        val r = a.nextText()["toolResponse"]!!.jsonObject["functionResponses"]!!.jsonArray[0].jsonObject
        assertEquals("7", r["id"]!!.jsonPrimitive.content); assertEquals("đã làm mo_man_hinh plan", r["response"]!!.jsonObject["result"]!!.jsonPrimitive.content)
        // Tắt micro hoặc sang app khác thì không tiếng nào được gửi đi.
        on { it.mute(true) }; assertTrue("audioStreamEnd" in a.nextText().toString()); a.got.clear(); sound.mic!!(ByteArray(1280)); Thread.sleep(200); assertTrue(a.got.isEmpty())
        on { it.mute(false) }; on { it.away(true) }; until("ngừng nghe") { a.got.any { "audioStreamEnd" in it } }; a.got.clear(); sound.mic!!(ByteArray(1280)); Thread.sleep(200); assertTrue(a.got.isEmpty())
        on { it.away(false) }; on { it.note { "tin mới" } }; assertEquals("tin mới", a.nextText()["realtimeInput"]!!.jsonObject["text"]!!.jsonPrimitive.content)
        on { it.stop() }; until("đã tắt") { !g.ui.value.on && sound.stopped == 1 }
    } }
    @Test fun `het luot thi lui ban, dut thi noi lai dung cuoc`() { val a = Peer(); val b = Peer(); val c = Peer(); call(a, b, c) { g, _, on ->
        on { it.begin() }; a.next(); a.ws!!.close(1011, "You exceeded your current quota")
        assertEquals("models/${Live.models[1]}", b.next()["setup"]!!.jsonObject["model"]!!.jsonPrimitive.content)
        b.send("""{"setupComplete":{}}"""); b.nextText(); b.send("""{"sessionResumptionUpdate":{"resumable":true,"newHandle":"ma-noi"}}"""); Thread.sleep(200)
        b.ws!!.close(1001, "going away")
        val s = c.next()["setup"]!!.jsonObject; assertEquals("models/${Live.models[1]}", s["model"]!!.jsonPrimitive.content); assertEquals("ma-noi", s["sessionResumption"]!!.jsonObject["handle"]!!.jsonPrimitive.content)
        c.send("""{"setupComplete":{}}"""); until("nghe lại") { g.ui.value.state == CallState.LISTENING }; Thread.sleep(300)
        // Nối lại thì không chào lần nữa.
        assertTrue(c.got.none { "chào đi" in it })
    } }
    @Test fun `key sai, khong co micro va het moi ban thi bao ro`() {
        val a = Peer(); call(a) { g, _, on -> on { it.begin() }; a.next(); a.ws!!.close(1007, "API key not valid. Please pass a valid API key."); until("báo key") { g.ui.value.notice == AiError.KEY.text && g.ui.value.needsKey } }
        val b = Peer(); call(b, sound = FakeSound(false)) { g, _, on -> on { it.begin() }; b.next(); b.send("""{"setupComplete":{}}"""); until("báo micro") { g.ui.value.notice == GuideCall.NO_MIC } }
        val all = Array(Live.models.size) { Peer() }
        call(*all) { g, _, on -> on { it.begin() }; all.forEach { it.next(); it.ws!!.close(1011, "quota") }; until("báo hết lượt") { !g.ui.value.on && "hết lượt" in g.ui.value.notice } }
    }
    @Test fun `tin gui cho tro ly la trang thai luc gui, khong phai luc xep hang`() { val a = Peer(); var busy = true; call(a) { g, _, on ->
        on { it.begin() }; a.next(); a.send("""{"setupComplete":{}}"""); a.nextText(); until("nghe") { g.ui.value.state == CallState.LISTENING }
        on { it.note { Guide.news(Guide.progress("Nắng sớm", busy, null)) } }; assertTrue("CHƯA XONG" in a.nextText().toString())
        on { it.note { Guide.news(Guide.progress("Nắng sớm", busy, null)) }; busy = false }; val m = a.nextText().toString(); assertTrue(m, "ĐÃ XONG" in m && "CHƯA XONG" !in m)
    } }
    @Test fun `ta man hinh khong duoc noi truoc la da xong`() {
        for (p in Guide.places) assertFalse(p.id, Regex("đã (viết )?xong").containsMatchIn(p.about))
        assertTrue("BỊ LỖI" in Guide.progress("x", false, AiError.QUOTA)); assertTrue("ĐANG VIẾT" in Guide.progress("x", true, AiError.QUOTA))
        assertTrue("CHƯA XONG" in Guide.moved(Guide.place("result"), "", Guide.progress("x", true, null)))
    }
    @Test fun `khong ai noi thi tu tat`() { var t = 1_000_000L; val a = Peer(); call(a, clock = { t }) { g, _, on ->
        on { it.begin() }; a.next(); a.send("""{"setupComplete":{}}"""); until("nghe") { g.ui.value.state == CallState.LISTENING }
        t += GuideCall.IDLE_MS + 1_000; until("tự tắt") { g.ui.value.notice == GuideCall.IDLE }
    } }
    @Test fun `loi dan va viec cua tro ly khop voi app`() {
        for (m in Live.models) { val s = Json.parseToJsonElement(Live.setup(m, "x", "")).jsonObject["setup"]!!.jsonObject; assertEquals(Guide.jobs.size, s["tools"]!!.jsonArray[0].jsonObject["functionDeclarations"]!!.jsonArray.size) }
        assertTrue(Guide.open.all { id -> Guide.places.any { it.id == id } })
        val said = Guide.system(mapOf("san_pham" to "Mũ len", "gia" to "90k"), "Thời trang", false); assertTrue("Mũ len" in said && "miễn phí" in said && Guide.places.all { it.about in said })
        assertTrue(Live.read("rác").isEmpty()); assertTrue(Live.read("""{"usageMetadata":{}}""").isEmpty())
    }
    @Test fun `noi tu nhien van tim ra cong cu`() {
        fun top(s: String) = Guide.search(tools, "khac", s).map { it.title }
        assertTrue(top("khách chê đắt").toString(), top("em ơi khách chê đắt thì trả lời sao").any { "chê đắt" in it.lowercase() })
        for (s in listOf("tính lãi", "giảm giá", "livestream bán hàng", "khách nghi lừa đảo", "đổi nền ảnh")) assertTrue(s, top(s).isNotEmpty())
        assertTrue(Guide.search(tools, "khac", "").isEmpty()); assertTrue(Guide.search(tools, "khac", "khách").all { it.industry.isEmpty() || it.industry == "khac" })
    }
}
