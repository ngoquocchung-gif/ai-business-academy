package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.app.Application
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ngoquocchung.aikinhdoanhbanhang.AcademyApp
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.AiException
import com.ngoquocchung.aikinhdoanhbanhang.core.AiTools
import com.ngoquocchung.aikinhdoanhbanhang.core.Blanks
import com.ngoquocchung.aikinhdoanhbanhang.core.Cast
import com.ngoquocchung.aikinhdoanhbanhang.core.ChatDraft
import com.ngoquocchung.aikinhdoanhbanhang.core.Draft
import com.ngoquocchung.aikinhdoanhbanhang.core.Fn
import com.ngoquocchung.aikinhdoanhbanhang.core.Functions
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Guide
import com.ngoquocchung.aikinhdoanhbanhang.core.Hints
import com.ngoquocchung.aikinhdoanhbanhang.core.Industry
import com.ngoquocchung.aikinhdoanhbanhang.core.Kind
import com.ngoquocchung.aikinhdoanhbanhang.core.Studio
import com.ngoquocchung.aikinhdoanhbanhang.core.LiveCall
import com.ngoquocchung.aikinhdoanhbanhang.core.Made
import com.ngoquocchung.aikinhdoanhbanhang.core.Options
import com.ngoquocchung.aikinhdoanhbanhang.core.Profile
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptEngine
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptItem
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptPack
import com.ngoquocchung.aikinhdoanhbanhang.core.Turn
import com.ngoquocchung.aikinhdoanhbanhang.core.WorkDraft
import com.ngoquocchung.aikinhdoanhbanhang.data.FavoriteRow
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import com.ngoquocchung.aikinhdoanhbanhang.data.Media
import com.ngoquocchung.aikinhdoanhbanhang.data.Photo
import com.ngoquocchung.aikinhdoanhbanhang.data.ScheduleRow
import com.ngoquocchung.aikinhdoanhbanhang.data.Settings
import com.ngoquocchung.aikinhdoanhbanhang.work.Reminder
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Ui(
    val ready: Boolean = false, val profile: Profile = Profile(), val industries: List<Industry> = emptyList(),
    val free: PromptPack = PromptPack(emptyList()), val pro: PromptPack? = null,
    val journal: List<JournalRow> = emptyList(), val journalReady: Boolean = false, val schedule: List<ScheduleRow> = emptyList(), val favorites: Set<String> = emptySet(), val scenes: Map<String, List<String>> = emptyMap(),
    val settings: Settings = Settings(), val grant: Grant? = null, val today: Long = LocalDate.now().toEpochDay(),
) {
    val industry: Industry get() = industries.firstOrNull { it.id == profile.industry } ?: industries.last()
    val vars: Map<String, String> get() = PromptEngine.vars(profile, industry)
    val tools: List<PromptItem> get() = free.prompts + pro?.prompts.orEmpty()
    /** Món của người dùng còn thiếu giá, khách hay ưu điểm. */
    val missing: Boolean get() = listOf("gia", "khach", "uu_diem").any { vars[it].orEmpty().startsWith("[") }
    /** Tranh của một kiểu. Thời trang thì người mẫu mặc món hàng, ngành khác thì cầm. */
    fun scene(id: String): List<String> = (if (industry.id == "thoi_trang") null else scenes["$id+cam"]) ?: scenes[id].orEmpty()
    fun fill(s: String) = PromptEngine.fill(s, vars)
}

/** Lựa chọn trên màn hình Tạo. */
data class Making(val photo: Photo? = null, val kind: Kind = Kind.IMAGE, val cast: Cast = Cast.PRODUCT, val options: Options = Options())

/** Kết quả đang xem. [request] là việc đã giao cho Gemini; trống nghĩa là [ready] được dựng sẵn trên máy. */
data class Work(
    val id: Long = 0, val name: String = "", val kind: Kind = Kind.IMAGE, val photo: Photo? = null, val ready: String = "", val request: String = "",
    /** Việc sẽ giao cho Gemini ngay khi người dùng nối xong key. */
    val wish: String = "",
    val seconds: Int = 8, val ratio: String = "", val busy: Boolean = false, val error: AiError? = null, val made: Made? = null,
    /** Mã kiểu đã bấm, để hiện lại đúng tranh. */
    val scene: String = "",
)

/** Cuộc trò chuyện với Gemini. Chỉ giữ trong lúc app mở; muốn giữ lâu thì lưu lại. */
data class GeminiChat(
    val id: Long = 0, val title: String = "", val photo: Photo? = null, val turns: List<Turn> = emptyList(),
    val busy: Boolean = false, val error: AiError? = null, val cut: Boolean = false, val model: String = "",
)
data class KeyState(val busy: Boolean = false, val ok: Boolean = false, val message: String = "")

/** Không mở màn hình nào, ở lại chỗ cũ. */
const val STAY = "o-lai"

class MainViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    val box = (app as AcademyApp).box
    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui

    init {
        viewModelScope.launch {
            val ind = box.content.industries(); val free = box.content.freePrompts(); val scenes = box.content.scenes()
            _ui.update { it.copy(industries = ind, free = free, scenes = scenes) }
            // Chờ hồ sơ đọc xong mới hiện màn hình đầu, tránh nháy sang phần chào mừng.
            keep(box.prefs.profile) { copy(profile = it, ready = true) }
            keep(box.prefs.settings) { copy(settings = it) }
        }
        keep(box.dao.journal()) { copy(journal = it, journalReady = true) }
        keep(box.dao.schedule()) { copy(schedule = it) }
        keep(box.dao.favorites()) { copy(favorites = it.toSet()) }
        keep(box.billing.grant) { copy(grant = it, pro = if (it == null) null else pro) }
        box.billing.start()
    }
    private fun <V> keep(flow: Flow<V>, put: Ui.(V) -> Ui) { flow.onEach { v -> _ui.update { it.put(v) } }.launchIn(viewModelScope) }

    /** Mỗi lần quay lại app: đổi ngày nếu qua nửa đêm và hỏi lại quyền PRO. */
    fun resumed() {
        _ui.update { it.copy(today = LocalDate.now().toEpochDay()) }
        box.billing.refresh(false)
    }

    fun saveProfile(p: Profile) = viewModelScope.launch { box.prefs.saveProfile(p) }
    /** Điền nốt chỗ trống trong câu lệnh đang xem và nhớ cho lần sau. */
    fun fillInfo(price: String, customer: String, advantage: String) {
        remember(price, customer, advantage)
        val put = listOf(Hints.PRICE to price, Hints.CUSTOMER to customer, Hints.ADVANTAGE to advantage).filter { it.second.isNotEmpty() }
        fun String.filled() = put.fold(this) { s, (k, v) -> s.replace("[$k]", v) }
        _work.update { w -> w.copy(ready = w.ready.filled(), request = w.request.filled(), wish = w.wish.filled(), made = w.made?.let { it.copy(prompt = it.prompt.filled()) }) }
    }
    private fun remember(price: String, customer: String, advantage: String) {
        val p = _ui.value.profile
        val n = p.copy(price = p.price.ifBlank { price }, customer = p.customer.ifBlank { customer }, advantage = p.advantage.ifBlank { advantage })
        if (n != p) saveProfile(n)
    }
    /** Ô giá, khách, ưu điểm điền ở một công cụ cũng được nhớ lại. */
    fun rememberSlots(slots: List<Blanks.Slot>, values: List<String>) {
        fun of(k: String) = slots.firstOrNull { it.name == k }?.let { values.getOrNull(it.at) }.orEmpty().trim()
        remember(of(Hints.PRICE), of(Hints.CUSTOMER), of(Hints.ADVANTAGE))
    }
    fun saveSettings(s: Settings) = viewModelScope.launch {
        val old = _ui.value.settings
        box.prefs.saveSettings(s)
        if (old.reminder != s.reminder) Reminder.set(getApplication(), s.reminder)
    }
    fun toggleFavorite(id: String) = viewModelScope.launch { if (id in _ui.value.favorites) box.dao.removeFavorite(id) else box.dao.addFavorite(FavoriteRow(id)) }
    fun saveJournal(row: JournalRow) = viewModelScope.launch { box.dao.putJournal(row) }
    fun saveResult(title: String, text: String) = saveJournal(JournalRow(lessonId = "", title = title, content = text, createdAt = System.currentTimeMillis()))
    fun deleteJournal(id: Long) = viewModelScope.launch { box.dao.deleteJournal(id) }
    fun saveSchedule(row: ScheduleRow) = viewModelScope.launch { box.dao.putSchedule(listOf(row)) }
    fun deleteSchedule(id: Long) = viewModelScope.launch { box.dao.deleteSchedule(id) }

    fun loadProPrompts() {
        if (_ui.value.grant == null || _ui.value.pro != null) return
        viewModelScope.launch {
            val pack = runCatching { box.content.proPrompts(box.billing.grant.value) }.getOrNull()
            if (pack != null) _ui.update { it.copy(pro = pack) }
        }
    }

    // ---- Chụp ảnh, bấm một kiểu, ra kết quả ----
    private val _making = MutableStateFlow(Making())
    val making: StateFlow<Making> = _making
    private val _work = MutableStateFlow(Work())
    val work: StateFlow<Work> = _work
    private var working: Job? = null

    fun choose(change: Making.() -> Making) = _making.update { it.change() }
    fun setPhoto(uri: Uri) = viewModelScope.launch {
        restoring?.join()
        val used = draft().photos
        val p = withContext(Dispatchers.IO) { box.photos.clean(used); runCatching { box.photos.keep(Media.photo(getApplication(), uri)) }.getOrNull() }
        box.vault.key.value?.let { k -> viewModelScope.launch(Dispatchers.IO) { p?.light; runCatching { box.gemini.warm(k) } } }
        if (p == null) Toast.makeText(getApplication(), "Không mở được ảnh này, hãy chọn ảnh khác", Toast.LENGTH_LONG).show() else _making.update { it.copy(photo = p) }
    }

    /** Kiểu PRO người dùng miễn phí vừa bấm, đang hỏi có xem quảng cáo để dùng một lần không. */
    private val _locked = MutableStateFlow<Fn?>(null)
    val locked: StateFlow<Fn?> = _locked
    fun closeLocked() { _locked.value = null }

    /** Trả về màn hình cần mở. [earned] là đã xem hết quảng cáo để dùng kiểu này một lần. */
    fun run(f: Fn, earned: Boolean = false): String {
        val u = _ui.value; val m = _making.value
        if (!earned && !AccessPolicy.canRun(f, u.grant)) { if (!box.ads.canReward) return "pro"; _locked.value = f; return STAY }
        val o = m.options; val key = box.vault.key.value
        if (f.kind == Kind.TEXT && key != null) return chat(f.name, Functions.writeRequest(f, o, u.vars, m.photo != null), m.photo)
        return start(f.name, f.kind, Functions.ready(f, o, u.vars), if (f.kind == Kind.TEXT) Functions.writeRequest(f, o, u.vars, m.photo != null) else Functions.promptRequest(f, o, u.vars.getValue("san_pham")), f.id)
    }

    /** Công cụ lấy từ kho mẫu. [text] là mẫu đã điền xong. */
    fun run(p: PromptItem, text: String): String {
        val m = _making.value; val key = box.vault.key.value
        val kind = AiTools.kindOf(p.template)
        if (kind == Kind.TEXT) {
            val photo = m.photo.takeIf { AiTools.readsPhoto(p.template) }
            if (key != null && (photo != null || AiTools.runsInApp(p.template))) return chat(p.title, text, photo)
            return start(p.title, kind, text, if (AiTools.runsInApp(p.template)) text else "")
        }
        return start(p.title, kind, text, Functions.promptRequest(kind, p.title, text, m.options, _ui.value.vars.getValue("san_pham")))
    }

    private fun start(name: String, kind: Kind, ready: String, request: String, scene: String = ""): String {
        val m = _making.value; val smart = kind != Kind.TEXT && request.isNotEmpty() && m.photo != null && box.vault.key.value != null
        working?.cancel()
        _work.value = Work(
            System.nanoTime(), name, kind, m.photo, ready, if (smart) request else "", if (smart) "" else request, m.options.seconds, if (kind == Kind.VIDEO) m.options.videoRatio else m.options.ratio,
            made = if (smart) null else Made(ready, "", ""), scene = scene,
        )
        if (smart) again()
        return "result"
    }
    fun again() {
        val w = _work.value; val key = box.vault.key.value; val photo = w.photo
        if (key == null || photo == null || w.request.isEmpty() || w.busy) return
        working?.cancel(); _work.update { it.copy(busy = true, error = null) }
        working = viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { box.gemini.make(key, photo.light, w.request) } }
            _work.update { now ->
                if (now.id != w.id) now
                else r.fold({ now.copy(busy = false, made = it) }, { now.copy(busy = false, error = (it as? AiException)?.error ?: AiError.OTHER) })
            }
        }
    }
    /** Vừa nối key xong thì làm tiếp việc đang dở. Trả về màn hình cần mở, trống là ở lại. */
    fun carryOn(): String {
        val w = _work.value
        if (w.wish.isEmpty() || box.vault.key.value == null) return ""
        if (w.kind == Kind.TEXT) { _work.update { it.copy(wish = "") }; return chat(w.name, w.wish, w.photo) }
        if (w.photo != null) { _work.update { it.copy(request = w.wish, wish = "", made = null) }; again() }
        return ""
    }
    /** Gemini hết lượt hoặc mất mạng thì vẫn có prompt dựng sẵn để dùng ngay. */
    fun useReady() = _work.update { it.copy(error = null, request = "", made = Made(it.ready, "", "")) }

    // ---- Gemini viết bài và trò chuyện tiếp ----
    private val _chat = MutableStateFlow(GeminiChat())
    val chat: StateFlow<GeminiChat> = _chat
    private val _keyState = MutableStateFlow(KeyState())
    val keyState: StateFlow<KeyState> = _keyState
    private var asking: Job? = null

    private fun chat(title: String, text: String, photo: Photo?): String {
        asking?.cancel(); _chat.value = GeminiChat(System.nanoTime(), title, photo)
        send(text)
        return "gemini"
    }
    fun send(text: String) { _chat.update { it.copy(turns = it.turns + Turn(true, text)) }; retry() }
    fun retry() {
        val key = box.vault.key.value ?: return
        val now = _chat.value
        asking?.cancel(); _chat.update { it.copy(busy = true, error = null, cut = false) }
        asking = viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { box.gemini.ask(key, now.turns, now.photo?.light) } }
            _chat.update { c ->
                if (c.id != now.id) c
                else r.fold({ c.copy(turns = c.turns + Turn(false, it.text), busy = false, cut = it.cut, model = box.gemini.used) }, { c.copy(busy = false, error = (it as? AiException)?.error ?: AiError.OTHER) })
            }
        }
    }
    fun hide(text: String) = _chat.update { c -> c.copy(turns = c.turns.map { if (!it.mine && it.text == text) it.copy(text = "Nội dung đã ẩn.") else it }) }

    private var tried = ""
    /** Gọi khi app hiện lại sau lúc người dùng sang Google lấy key: thấy key vừa sao chép thì tự kiểm tra và lưu. */
    fun takeCopiedKey(clip: String) {
        val key = Gemini.findKey(clip) ?: return
        if (key == tried || key == box.vault.key.value || _keyState.value.busy) return
        tried = key
        // Đang ở màn hình khóa thì kết quả hiện ngay trên đó, chỗ khác thì báo bằng dòng chữ nổi.
        val loud = place != "key"
        if (loud) toast("Đang kiểm tra khóa...")
        saveKey(key) { if (loud) toast(it) }
    }
    private fun toast(s: String) = Toast.makeText(getApplication(), s, Toast.LENGTH_LONG).show()

    /** Sang thẳng trang lấy khóa. Người dùng sao chép khóa rồi quay lại thì [takeCopiedKey] tự lo phần còn lại. */
    fun fetchKey() {
        box.vault.waiting = true; tried = ""
        toast("Bấm Create API key, sao chép khóa rồi quay lại app")
        getApplication<Application>().openUrl("https://aistudio.google.com/apikey")
    }

    fun saveKey(raw: String, failed: (String) -> Unit = {}) {
        val key = Gemini.findKey(raw)
        if (key == null) { _keyState.value = KeyState(message = "Chưa thấy API key trong nội dung vừa dán. Key bắt đầu bằng AIza hoặc AQ., hãy sao chép lại cả chuỗi."); return }
        _keyState.value = KeyState(busy = true)
        viewModelScope.launch {
            val e = withContext(Dispatchers.IO) { box.gemini.check(key) }
            // Hết lượt hoặc quá tải vẫn là key đúng, chỉ là chưa chạy được ngay.
            // Mất mạng hoặc chờ xác minh thì lần quay lại sau được thử lại chính key đó.
            if (e == AiError.NETWORK || e == AiError.VERIFY) tried = ""
            if (e == null || e == AiError.QUOTA || e == AiError.BUSY) { box.vault.waiting = false; Toast.makeText(getApplication(), "Xong, AI dùng được rồi", Toast.LENGTH_SHORT).show() }
            _keyState.value = when (e) {
                null, AiError.QUOTA, AiError.BUSY -> if (box.vault.save(key)) KeyState(ok = true, message = if (e == null) "Key dùng được và đã lưu." else "Đã lưu key. ${e.text}") else KeyState(ok = true, message = "Key dùng được, nhưng máy không lưu được. Lần sau mở app bạn cần dán lại.")
                AiError.NETWORK -> KeyState(message = "Chưa kiểm tra được vì không có mạng. Key chưa được lưu.")
                else -> KeyState(message = e.text)
            }
            if (!_keyState.value.ok) failed(_keyState.value.message)
        }
    }
    fun clearKey() { box.vault.clear(); _keyState.value = KeyState() }
    fun clearKeyState() { _keyState.value = KeyState() }

    // ---- Giữ việc đang làm khi Android tắt app chạy nền (hay gặp lúc đang chụp ảnh hoặc sang ChatGPT) ----
    private var restoring: Job? = null

    private fun draft(): Draft {
        val m = _making.value; val w = _work.value; val c = _chat.value
        return Draft(
            m.photo?.name.orEmpty(), m.kind, m.cast, m.options,
            WorkDraft(w.id, w.name, w.kind, w.photo?.name.orEmpty(), w.ready, w.request, w.wish, w.seconds, w.ratio, w.busy, w.error, w.made, w.scene),
            ChatDraft(c.id, c.title, c.photo?.name.orEmpty(), c.turns, c.busy, c.error, c.cut, c.model),
        )
    }

    private fun restore(old: Draft) {
        val w = old.work; val c = old.chat
        // Chữ hiện lại ngay; ảnh đọc từ tệp nên vào sau một chút.
        _making.value = Making(null, old.kind, old.cast, old.options)
        _work.value = Work(w.id, w.name, w.kind, null, w.ready, w.request, w.wish, w.seconds, w.ratio, w.busy, w.error, w.made, w.scene)
        _chat.value = GeminiChat(c.id, c.title, null, c.turns, c.busy, c.error, c.cut, c.model)
        restoring = viewModelScope.launch {
            val got = withContext(Dispatchers.IO) { old.photos.associateWith { box.photos.load(it) } }
            _making.update { it.copy(photo = got[old.photo]) }
            // Đang chờ Gemini mà app bị tắt thì hỏi lại từ đầu.
            _work.update { if (it.id != w.id) it else it.copy(photo = got[w.photo], busy = false, error = if (w.busy && got[w.photo] == null) AiError.OTHER else it.error) }
            _chat.update { if (it.id != c.id) it else it.copy(photo = got[c.photo], busy = false) }
            if (w.busy && _work.value.id == w.id) again()
            if (c.busy && _chat.value.id == c.id) retry()
        }
    }

    /** Lời đang đưa lên máy nhắc chữ. */
    val reading = MutableStateFlow("")
    fun read(text: String) { reading.value = Studio.spoken(text) }

    // ---- Trợ lý giọng nói ----
    val guide = box.guide
    private val _open = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** Màn hình trợ lý muốn mở cho người dùng. */
    val open: SharedFlow<String> = _open
    private var place = "home"; private var toolId = ""
    /** Màn hình vừa được trợ lý mở: trợ lý đã biết rồi, không cần báo lại. */
    private var byGuide = ""

    fun startGuide() {
        val key = box.vault.key.value ?: return
        val u = _ui.value
        loadProPrompts()
        guide.start(key, Guide.system(u.vars, u.industry.name, u.grant != null), Guide.hello(Guide.place(place)), ::answer)
    }
    /** Người dùng chuyển màn hình. [id] là mã công cụ nếu đang mở một công cụ. */
    fun seen(route: String, id: String) {
        val now = route.substringBefore('/')
        if (now == place && id == toolId) return
        place = now; toolId = id
        val mine = byGuide == "$now/$id"; byGuide = ""
        if (mine) guide.forgetNote() else guide.note { Guide.moved(Guide.place(place), toolName(), progress()) }
    }
    /** Việc Gemini đang làm ở màn hình này. Trống nếu màn hình này không có kết quả. */
    private fun progress(): String = when (place) {
        "result" -> _work.value.let { if (it.id == 0L) "" else Guide.progress(it.name, it.busy, it.error) }
        "gemini" -> _chat.value.let { if (it.id == 0L) "" else Guide.progress(it.title, it.busy, it.error) }
        else -> ""
    }
    private fun toolName() = if (place == "tool") _ui.value.tools.firstOrNull { it.id == toolId }?.title.orEmpty() else ""
    private fun go(route: String, now: String, id: String = ""): String {
        if (place != now || toolId != id) { byGuide = "$now/$id"; _open.tryEmit(route) }
        return "Đã mở màn hình ${Guide.place(now).name}. ${Guide.place(now).about}"
    }

    private fun answer(c: LiveCall): String {
        val u = _ui.value; val m = _making.value
        return when (c.name) {
            "xem_man_hinh" -> {
                val p = Guide.place(place)
                (progress() + " Đang ở màn hình ${p.name}${toolName().let { if (it.isEmpty()) "" else ": $it" }}. ${p.about} " +
                    (if (m.photo == null) "Chưa có ảnh món hàng. " else "Đã có ảnh món hàng. ") + (if (place == "make") "Đang chọn ${m.kind.label}." else "")).trim()
            }
            "mo_man_hinh" -> c.args["man_hinh"]?.takeIf { it in Guide.open }?.let { go(it, it) } ?: "Không có màn hình này."
            "tim_cong_cu" -> {
                val found = Guide.search(u.tools, u.industry.id, c.args["viec"].orEmpty())
                (if (found.isEmpty()) "Không thấy công cụ nào hợp." else found.joinToString("\n") { "mã ${it.id}: ${it.title}. ${u.fill(it.gives)}" }) +
                    if (u.grant == null) "\nGói miễn phí chỉ có vài công cụ mẫu, kho đầy đủ nằm trong gói PRO." else ""
            }
            "mo_cong_cu" -> u.tools.firstOrNull { it.id == c.args["ma"] }?.let { "Công cụ ${it.title}. " + go("tool/${it.id}", "tool", it.id) } ?: "Không có mã này, hãy tìm lại bằng tim_cong_cu."
            "chon_viec" -> {
                val kind = Guide.kinds[c.args["loai"]] ?: return "Chưa rõ loại nội dung."
                choose { copy(kind = kind, cast = Guide.casts[c.args["trong_hinh"]] ?: cast) }
                val now = _making.value
                "Đã chọn ${kind.label}. " + go("make/${kind.name}", "make", kind.name) + " Các kiểu có sẵn: " + Functions.of(kind, now.cast).joinToString(", ") { it.name + if (AccessPolicy.canRun(it, u.grant)) "" else " (PRO)" } + (if (now.photo == null) ". Chưa có ảnh món hàng." else ". Đã có ảnh món hàng.")
            }
            else -> "App không làm được việc này."
        }
    }
    init {
        _making.map { it.photo != null }.distinctUntilChanged().drop(1).onEach { if (it) guide.note { "[APP] Người dùng vừa đưa ảnh món hàng vào app xong." } }.launchIn(viewModelScope)
        _work.map { it.id to it.busy }.distinctUntilChanged().drop(1).onEach { (id, _) -> if (id != 0L && place == "result") guide.note { Guide.news(progress()) } }.launchIn(viewModelScope)
        _chat.map { it.id to it.busy }.distinctUntilChanged().drop(1).onEach { (id, _) -> if (id != 0L && place == "gemini") guide.note { Guide.news(progress()) } }.launchIn(viewModelScope)
    }
    override fun onCleared() { guide.stop() }

    // Nằm cuối lớp vì cần các biến ở trên đã có sẵn.
    init {
        val old = Draft.unpack(saved.get<Bundle>("dang_lam")?.getString("viec"))
        if (old != null) restore(old) else restoring = viewModelScope.launch(Dispatchers.IO) { box.photos.clean(emptySet()) }
        saved.setSavedStateProvider("dang_lam") { bundleOf("viec" to draft().pack()) }
    }
}
