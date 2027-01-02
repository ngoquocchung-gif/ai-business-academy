package com.ngoquocchung.aikinhdoanhbanhang.core

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString

/** Micro và loa. Tách riêng để kiểm thử cuộc gọi không cần điện thoại. */
interface Sound {
    /** Còn tiếng chưa phát hết. */
    val playing: Boolean
    /** Bật micro và loa. [onMic] nhận từng mẩu tiếng, [onLost] báo máy có cuộc gọi hoặc app khác lấy loa. false là máy không cho. */
    fun start(onMic: (ByteArray) -> Unit, onLost: () -> Unit): Boolean
    fun play(pcm: ByteArray)
    /** Ngừng nói ngay, bỏ phần chưa phát. */
    fun hush()
    fun stop()
}

enum class CallState { OFF, CALLING, LISTENING, SPEAKING }
data class GuideUi(val state: CallState = CallState.OFF, val heard: String = "", val said: String = "", val muted: Boolean = false, val notice: String = "", val needsKey: Boolean = false, val model: String = "") {
    val on get() = state != CallState.OFF
}

/** Một cuộc nói chuyện trực tiếp với Gemini Live bằng key của người dùng. Mọi thay đổi chạy trên một luồng duy nhất của [scope]. */
class GuideCall(private val scope: CoroutineScope, private val sound: Sound, private val root: String, private val now: () -> Long = System::currentTimeMillis) {
    companion object {
        const val IDLE_MS = 180_000L; const val AWAY_MS = 120_000L; private const val READY_MS = 15_000L
        const val LOST = "Trợ lý đã tắt vì máy đang dùng loa hoặc micro cho việc khác."
        const val NO_MIC = "Không mở được micro. Đóng app khác đang ghi âm rồi thử lại."
        const val IDLE = "Trợ lý tự tắt vì một lúc không ai nói. Bấm Trợ lý để gọi lại."
    }
    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(0, TimeUnit.SECONDS).pingInterval(20, TimeUnit.SECONDS).build() }
    private val _ui = MutableStateFlow(GuideUi())
    val ui: StateFlow<GuideUi> = _ui

    private var key = ""; private var system = ""; private var hello = ""
    private var answer: (LiveCall) -> String = { "" }
    private var ws: WebSocket? = null
    /** Số thứ tự đường nối. Tin đến trễ của đường nối cũ bị bỏ qua. */
    private var line = 0
    private var at = 0; private var handle = ""; private var again = 0; private var since = 0L
    private var greeted = false; private var heardOn = false; private var turnOver = true; private var fresh = true; private var leaving = false
    private var note: (() -> String)? = null; private var noteAt = 0L; private var lastVoice = 0L; private var awayAt = 0L
    private var clock: Job? = null
    @Volatile private var mic: WebSocket? = null

    fun start(key: String, system: String, hello: String, answer: (LiveCall) -> String) {
        if (_ui.value.on) return
        this.key = key; this.system = system; this.hello = hello; this.answer = answer
        at = 0; handle = ""; again = 0; greeted = false; heardOn = false; turnOver = true; fresh = true; note = null; awayAt = 0; lastVoice = now()
        _ui.value = GuideUi(CallState.CALLING)
        connect()
        clock = scope.launch { while (true) { delay(200); tick() } }
    }

    fun stop(notice: String = "", needsKey: Boolean = false) {
        if (!_ui.value.on) return
        line++; mic = null; ws?.close(1000, null); ws = null; clock?.cancel(); clock = null
        if (heardOn) sound.stop(); heardOn = false
        _ui.value = GuideUi(notice = notice, needsKey = needsKey)
    }
    fun dismiss() { if (!_ui.value.on) _ui.value = GuideUi() }

    fun mute(on: Boolean) { if (_ui.value.on) { _ui.update { it.copy(muted = on) }; gate() } }

    /** App chạy nền thì ngừng nghe và ngừng nói; lâu quá thì tắt hẳn. */
    fun away(on: Boolean) {
        if (!_ui.value.on || on == (awayAt > 0)) return
        awayAt = if (on) now() else 0L; if (!on) lastVoice = now()
        if (on && heardOn) sound.hush()
        gate()
    }

    /** App báo cho trợ lý biết có chuyện mới. Chỉ giữ tin mới nhất và chờ lúc không ai đang nói mới gửi. [text] được tính đúng lúc gửi, nên luôn là chuyện đang xảy ra, không phải chuyện lúc trước. */
    fun note(text: () -> String) { if (_ui.value.on) { note = text; noteAt = now() } }
    fun forgetNote() { note = null }

    /** Mở hoặc đóng đường micro theo trạng thái hiện tại. */
    private fun gate() {
        val open = heardOn && greeted && !_ui.value.muted && awayAt == 0L && _ui.value.state != CallState.CALLING
        if (!open && mic != null) ws?.send(Live.QUIET)
        mic = if (open) ws else null
    }

    private fun connect() {
        val me = ++line; val old = ws; since = now(); leaving = false; mic = null
        val url = root.replaceFirst("http", "ws") + Live.PATH + "?key=" + java.net.URLEncoder.encode(key, "UTF-8")
        val first = Live.setup(Live.models[at], system, handle)
        fun run(f: () -> Unit) { scope.launch { if (me == line) f() } }
        ws = http.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) { webSocket.send(first) }
            override fun onMessage(webSocket: WebSocket, text: String) { val e = Live.read(text); if (e.isNotEmpty()) run { e.forEach { if (me == line) on(it) } } }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = onMessage(webSocket, bytes.utf8())
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); run { lost(Live.errorOf(code, reason)) } }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val e = if (response == null) AiError.NETWORK else Live.errorOf(response.code, runCatching { response.peekBody(20_000).string() }.getOrDefault(""))
                run { lost(e) }
            }
        })
        old?.close(1000, null)
    }

    /** Đường nối đứt: nối lại đúng cuộc đang dở, hoặc lùi sang bản miễn phí kế tiếp. */
    private fun lost(e: AiError) {
        val ready = _ui.value.state != CallState.CALLING
        mic = null
        when {
            e == AiError.KEY || e == AiError.REGION || e == AiError.VERIFY -> return stop(e.text, e.needsKey)
            // Đang nói chuyện mà đứt thì thử nối lại vài lần.
            e != AiError.QUOTA && (ready || handle.isNotEmpty() || greeted) && again < 3 -> { if (again > 0) handle = ""; again++ }
            e == AiError.NETWORK -> return stop(e.text)
            at < Live.models.lastIndex -> { at++; handle = ""; again = 0 }
            else -> return stop(if (e == AiError.QUOTA) "Các bản trợ lý miễn phí của key này đều hết lượt. Chờ một lát rồi gọi lại. Nếu hết lượt trong ngày, Google cấp lại vào khoảng 2 đến 3 giờ chiều." else e.text, e.needsKey)
        }
        _ui.update { it.copy(state = CallState.CALLING) }; since = now()
        val me = line
        scope.launch { delay(if (ready) 300L * again else 0L); if (me == line && _ui.value.on) connect() }
    }

    private fun on(e: LiveEvent) {
        when (e) {
            LiveEvent.Ready -> {
                if (!heardOn) {
                    heardOn = sound.start({ pcm -> mic?.let { if (it.queueSize() < 200_000) it.send(Live.audio(pcm)) } }, { scope.launch { stop(LOST) } })
                    if (!heardOn) return stop(NO_MIC)
                }
                _ui.update { it.copy(state = CallState.LISTENING, model = Live.models[at]) }
                turnOver = true
                if (!greeted) { greeted = true; ws?.send(Live.text(hello)) }
                gate()
            }
            is LiveEvent.Audio -> if (awayAt == 0L) { turnOver = false; again = 0; sound.play(e.pcm); _ui.update { it.copy(state = CallState.SPEAKING) } }
            is LiveEvent.Heard -> { lastVoice = now(); begin(); _ui.update { it.copy(heard = it.heard + e.text) } }
            is LiveEvent.Said -> { begin(); _ui.update { it.copy(said = it.said + e.text) } }
            LiveEvent.Interrupted -> { sound.hush(); turnOver = true; fresh = true; _ui.update { it.copy(state = CallState.LISTENING) } }
            LiveEvent.TurnDone -> { turnOver = true; fresh = true; if (leaving) { leaving = false; connect() } }
            is LiveEvent.Calls -> { lastVoice = now(); ws?.send(Live.replies(e.list.map { it to runCatching { answer(it) }.getOrDefault("Không làm được việc này.") })) }
            is LiveEvent.Handle -> handle = e.value
            LiveEvent.Leaving -> if (turnOver) connect() else leaving = true
        }
    }
    /** Lượt nói mới thì xóa chữ của lượt trước. */
    private fun begin() { if (fresh) { fresh = false; _ui.update { it.copy(heard = "", said = "") } } }

    private fun tick() {
        val t = now(); val s = _ui.value.state
        if (s == CallState.CALLING) { if (t - since > READY_MS) { since = t; line++; ws?.cancel(); ws = null; lost(AiError.BUSY) }; return }
        if (sound.playing) { lastVoice = t; return }
        if (s == CallState.SPEAKING && turnOver) _ui.update { it.copy(state = CallState.LISTENING) }
        if (awayAt > 0) { if (t - awayAt > AWAY_MS) stop(); return }
        if (t - lastVoice > IDLE_MS) return stop(IDLE)
        note?.let { if (turnOver && t - noteAt > 1_200 && t - lastVoice > 1_200) { note = null; ws?.send(Live.text(it())) } }
    }
}
