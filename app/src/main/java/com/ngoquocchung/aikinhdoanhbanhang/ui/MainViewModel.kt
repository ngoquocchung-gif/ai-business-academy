package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ngoquocchung.aikinhdoanhbanhang.AcademyApp
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.AiError
import com.ngoquocchung.aikinhdoanhbanhang.core.AiException
import com.ngoquocchung.aikinhdoanhbanhang.core.Cast
import com.ngoquocchung.aikinhdoanhbanhang.core.Catalog
import com.ngoquocchung.aikinhdoanhbanhang.core.VideoPrompt
import com.ngoquocchung.aikinhdoanhbanhang.core.VideoSpec
import com.ngoquocchung.aikinhdoanhbanhang.core.VideoStudio
import com.ngoquocchung.aikinhdoanhbanhang.data.Media
import com.ngoquocchung.aikinhdoanhbanhang.data.Photo
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import com.ngoquocchung.aikinhdoanhbanhang.core.Turn
import com.ngoquocchung.aikinhdoanhbanhang.core.Day
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Habit
import com.ngoquocchung.aikinhdoanhbanhang.core.Industry
import com.ngoquocchung.aikinhdoanhbanhang.core.Lesson
import com.ngoquocchung.aikinhdoanhbanhang.core.LessonMeta
import com.ngoquocchung.aikinhdoanhbanhang.core.Profile
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptEngine
import com.ngoquocchung.aikinhdoanhbanhang.core.PromptPack
import com.ngoquocchung.aikinhdoanhbanhang.core.Task
import com.ngoquocchung.aikinhdoanhbanhang.data.DayRow
import com.ngoquocchung.aikinhdoanhbanhang.data.FavoriteRow
import com.ngoquocchung.aikinhdoanhbanhang.data.JournalRow
import com.ngoquocchung.aikinhdoanhbanhang.data.LockedException
import com.ngoquocchung.aikinhdoanhbanhang.data.ProgressRow
import com.ngoquocchung.aikinhdoanhbanhang.data.ScheduleRow
import com.ngoquocchung.aikinhdoanhbanhang.data.Settings
import com.ngoquocchung.aikinhdoanhbanhang.data.TaskRow
import com.ngoquocchung.aikinhdoanhbanhang.work.Reminder
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Ui(
    val ready: Boolean = false, val profile: Profile = Profile(), val industries: List<Industry> = emptyList(), val catalog: Catalog? = null,
    val free: PromptPack = PromptPack(emptyList()), val pro: PromptPack? = null, val progress: Map<String, ProgressRow> = emptyMap(),
    val journal: List<JournalRow> = emptyList(), val schedule: List<ScheduleRow> = emptyList(), val favorites: Set<String> = emptySet(),
    val days: List<DayRow> = emptyList(), val tasks: List<TaskRow> = emptyList(), val settings: Settings = Settings(),
    val grant: Grant? = null, val today: Long = LocalDate.now().toEpochDay(),
) {
    val industry: Industry get() = industries.firstOrNull { it.id == profile.industry } ?: industries.last()
    val vars: Map<String, String> get() = PromptEngine.vars(profile, industry)
    val done: Set<String> get() = progress.values.filter { it.done }.map { it.lessonId }.toSet()
    val streak: Int get() = Habit.streak(learned, today)
    /** Ngày có học hoặc làm việc thật. Tích rồi bỏ tích thì không tính. */
    val learned: List<Long> get() = days.filter { Habit.active(it.minutes, it.xp) }.map { it.day }
    val xp: Int get() = days.sumOf { it.xp }
    val minutesToday: Int get() = days.firstOrNull { it.day == today }?.minutes ?: 0
    val lessons: List<LessonMeta> get() = catalog?.lessons.orEmpty().sortedWith(compareBy({ l -> catalog?.courses.orEmpty().indexOfFirst { it.id == l.courseId } }, { it.order }))
    val next: LessonMeta? get() = lessons.firstOrNull { it.id !in done && AccessPolicy.canOpen(it.id, grant) }
    fun taskDone(id: String) = tasks.any { it.day == today && it.taskId == id }
    fun fill(s: String) = PromptEngine.fill(s, vars)
    /** Điền cho lời giảng và ví dụ, không dùng cho prompt gửi đi. */
    fun demo(s: String) = PromptEngine.fill(s, PromptEngine.demo(profile, industry))
}

/** Cuộc trò chuyện với Gemini. Chỉ giữ trong lúc app mở; muốn giữ lâu thì lưu vào nhật ký. */
data class GeminiChat(
    val id: Long = 0, val title: String = "", val lessonId: String = "", val draft: String = "", val turns: List<Turn> = emptyList(),
    val busy: Boolean = false, val error: AiError? = null, val cut: Boolean = false, val model: String = "",
)
/** Xưởng video. [madeSeconds], [madeRatio], [madeCast] là lựa chọn lúc viết loạt prompt đang hiện. */
data class Studio(
    val photo: Photo? = null, val cast: Cast = Cast.PRODUCT, val styles: Set<String> = emptySet(), val seconds: Int = 8, val ratio: String = "9:16", val note: String = "",
    val busy: Boolean = false, val error: AiError? = null, val results: List<VideoPrompt> = emptyList(), val madeSeconds: Int = 8, val madeRatio: String = "9:16", val madeCast: Cast = Cast.PRODUCT, val madePhoto: Photo? = null,
    val rendering: Boolean = false, val waiting: Boolean = false, val video: Uri? = null, val videoError: AiError? = null,
)
data class KeyState(val busy: Boolean = false, val ok: Boolean = false, val message: String = "")

sealed interface LessonLoad {
    data object Loading : LessonLoad
    data object Locked : LessonLoad
    data object Failed : LessonLoad
    data class Ready(val lesson: Lesson, val step: Int) : LessonLoad
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val box = (app as AcademyApp).box
    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui
    private val _lesson = MutableStateFlow<LessonLoad>(LessonLoad.Loading)
    val lesson: StateFlow<LessonLoad> = _lesson

    init {
        viewModelScope.launch {
            val ind = box.content.industries(); val cat = box.content.catalog(); val free = box.content.freePrompts()
            _ui.update { it.copy(industries = ind, catalog = cat, free = free) }
            // Chờ hồ sơ đọc xong mới hiện màn hình đầu, tránh nháy sang phần chào mừng.
            keep(box.prefs.profile) { copy(profile = it, ready = true) }
            keep(box.prefs.settings) { copy(settings = it) }
        }
        keep(box.dao.progress()) { rows -> copy(progress = rows.associateBy { it.lessonId }) }
        keep(box.dao.journal()) { copy(journal = it) }
        keep(box.dao.schedule()) { copy(schedule = it) }
        keep(box.dao.favorites()) { copy(favorites = it.toSet()) }
        keep(box.dao.days()) { copy(days = it) }
        keep(box.dao.tasksDone()) { copy(tasks = it) }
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
    fun finishOnboarding(p: Profile) = saveProfile(p.copy(onboarded = true))
    fun saveSettings(s: Settings) = viewModelScope.launch {
        val old = _ui.value.settings
        box.prefs.saveSettings(s)
        if (old.reminder != s.reminder) Reminder.set(getApplication(), s.reminder)
    }

    fun openLesson(id: String) {
        _lesson.value = LessonLoad.Loading
        viewModelScope.launch {
            _lesson.value = try {
                val l = box.content.lesson(id, box.billing.grant.value)
                val old = box.dao.progressOf(id)
                LessonLoad.Ready(l, if (old == null || old.done) 0 else old.step.coerceIn(0, l.steps.lastIndex))
            } catch (e: LockedException) { LessonLoad.Locked } catch (e: Exception) { LessonLoad.Failed }
        }
    }
    fun goStep(step: Int) {
        val now = _lesson.value as? LessonLoad.Ready ?: return
        _lesson.value = now.copy(step = step)
        viewModelScope.launch {
            val done = box.dao.progressOf(now.lesson.id)?.done ?: false
            box.dao.putProgress(ProgressRow(now.lesson.id, step, done, System.currentTimeMillis()))
        }
    }
    fun finishLesson(id: String, then: () -> Unit) = viewModelScope.launch {
        val first = box.dao.progressOf(id)?.done != true
        box.dao.putProgress(ProgressRow(id, 0, true, System.currentTimeMillis()))
        box.dao.addToDay(_ui.value.today, 0, if (first) Habit.LESSON_XP else 10)
        then()
    }
    private var spare = 0L
    /** Cộng thời gian học, giữ lại phần lẻ dưới một phút cho lần sau. */
    fun study(ms: Long) {
        spare += maxOf(0L, ms)
        val minutes = (spare / 60_000).toInt()
        if (minutes == 0) return
        spare %= 60_000
        viewModelScope.launch { box.dao.addToDay(LocalDate.now().toEpochDay(), minutes, 0) }
    }

    fun toggleTask(t: Task) = viewModelScope.launch {
        val day = _ui.value.today
        if (_ui.value.taskDone(t.id)) { if (box.dao.removeTask(day, t.id) > 0) box.dao.addToDay(day, 0, -t.xp) }
        else if (box.dao.addTask(TaskRow(day, t.id)) != -1L) box.dao.addToDay(day, 0, t.xp)
    }
    fun toggleFavorite(id: String) = viewModelScope.launch { if (id in _ui.value.favorites) box.dao.removeFavorite(id) else box.dao.addFavorite(FavoriteRow(id)) }
    fun saveJournal(row: JournalRow) = viewModelScope.launch { box.dao.putJournal(row) }
    fun deleteJournal(id: Long) = viewModelScope.launch { box.dao.deleteJournal(id) }
    fun saveSchedule(row: ScheduleRow) = viewModelScope.launch { box.dao.putSchedule(listOf(row)) }
    fun deleteSchedule(id: Long) = viewModelScope.launch { box.dao.deleteSchedule(id) }
    fun planWeek(days: List<Day>) = viewModelScope.launch {
        val u = _ui.value
        val rows = days.mapIndexed { i, d -> ScheduleRow(day = u.today + i, time = "20:00", channel = d.channel, title = u.fill(d.title)) }
        // Bấm hai lần không tạo việc trùng.
        box.dao.putSchedule(rows.filter { r -> u.schedule.none { it.day == r.day && it.title == r.title } })
    }

    private val _chat = MutableStateFlow(GeminiChat())
    val chat: StateFlow<GeminiChat> = _chat
    private val _keyState = MutableStateFlow(KeyState())
    val keyState: StateFlow<KeyState> = _keyState
    private var asking: Job? = null

    fun openChat(title: String, prompt: String, lessonId: String = "") {
        // Mở lại đúng câu lệnh vừa chạy thì thấy lại câu trả lời cũ, không tốn thêm lượt.
        if (_chat.value.let { it.draft == prompt && it.title == title && it.turns.isNotEmpty() }) return
        asking?.cancel(); _chat.value = GeminiChat(System.nanoTime(), title, lessonId, prompt)
    }
    fun send(text: String) { _chat.update { it.copy(turns = it.turns + Turn(true, text)) }; retry() }
    fun retry() {
        val key = box.vault.key.value ?: return
        val now = _chat.value
        asking?.cancel(); _chat.update { it.copy(busy = true, error = null, cut = false) }
        asking = viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { box.gemini.ask(key, now.turns) } }
            _chat.update { c ->
                if (c.id != now.id) c
                else r.fold({ c.copy(turns = c.turns + Turn(false, it.text), busy = false, cut = it.cut, model = box.gemini.used) }, { c.copy(busy = false, error = (it as? AiException)?.error ?: AiError.OTHER) })
            }
        }
    }
    fun hide(text: String) = _chat.update { c -> c.copy(turns = c.turns.map { if (!it.mine && it.text == text) it.copy(text = "Nội dung đã ẩn.") else it }) }

    private val _studio = MutableStateFlow(Studio())
    val studio: StateFlow<Studio> = _studio
    fun editStudio(change: Studio.() -> Studio) = _studio.update { it.change() }
    fun setPhoto(uri: Uri) = viewModelScope.launch {
        val p = withContext(Dispatchers.IO) { runCatching { Media.photo(getApplication(), uri) }.getOrNull() }
        if (p == null) Toast.makeText(getApplication(), "Không mở được ảnh này, hãy chọn ảnh khác", Toast.LENGTH_LONG).show() else _studio.update { it.copy(photo = p, error = null) }
    }
    fun writeVideoPrompts(product: String) {
        val key = box.vault.key.value ?: return; val s = _studio.value; val photo = s.photo ?: return
        if (s.busy || _ui.value.grant == null) return
        val all = VideoStudio.of(s.cast)
        val spec = VideoSpec(s.cast, all.filter { it.name in s.styles }.ifEmpty { all.take(VideoStudio.MAX_STYLES) }, s.seconds, s.ratio, product, s.note)
        _studio.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { box.gemini.videoPrompts(key, photo.jpeg, spec) } }
            _studio.update { now -> r.fold(
                { now.copy(busy = false, results = it, madeSeconds = spec.seconds, madeRatio = spec.ratio, madeCast = spec.cast, madePhoto = photo) },
                { now.copy(busy = false, error = (it as? AiException)?.error ?: AiError.OTHER) },
            ) }
        }
    }
    /** Có tính tiền vào key của người dùng, nên chỉ gọi sau khi họ đã đồng ý ở hộp hỏi. */
    fun makeVideo(p: VideoPrompt) {
        val key = box.vault.key.value ?: return; val s = _studio.value; val photo = s.madePhoto ?: return
        if (s.rendering) return
        _studio.update { it.copy(rendering = true, video = null, videoError = null, waiting = false) }
        box.scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { box.gemini.startVideo(key, photo.jpeg, p.prompt, s.madeRatio, s.madeCast).also { box.pending.id = it } } }
            r.fold({ take(key, it) }, { e -> _studio.update { it.copy(rendering = false, videoError = (e as? AiException)?.error ?: AiError.UNSURE) } })
        }
    }
    /** Mở lại xưởng video mà còn video đang chờ thì lấy tiếp, không tạo mới. */
    fun resumeVideo() {
        val id = box.pending.id ?: return; val key = box.vault.key.value ?: return
        if (_studio.value.rendering) return
        _studio.update { it.copy(rendering = true, videoError = null, waiting = false) }
        box.scope.launch { take(key, id) }
    }
    fun dropVideo() { box.pending.id = null; _studio.update { it.copy(videoError = null, waiting = false) } }
    private suspend fun take(key: String, id: String) {
        val app = getApplication<Application>(); val temp = File(app.cacheDir, "video-tam.mp4")
        val r = withContext(Dispatchers.IO) { runCatching { box.gemini.fetchVideo(key, id, temp); Media.saveVideo(app, temp) }.also { temp.delete() } }
        r.fold(
            { uri -> box.pending.id = null; _studio.update { it.copy(rendering = false, video = uri) }; Toast.makeText(app, "Video đã lưu vào máy", Toast.LENGTH_LONG).show() },
            { e ->
                val why = (e as? AiException)?.error ?: AiError.SLOW
                // Google từ chối hoặc không còn video thì thôi chờ; lỗi khác thì giữ mã để lấy lại.
                if (why == AiError.BLOCKED || why == AiError.OTHER) box.pending.id = null
                _studio.update { it.copy(rendering = false, videoError = why, waiting = box.pending.id != null) }
            },
        )
    }

    fun saveKey(raw: String) {
        val key = Gemini.findKey(raw)
        if (key == null) { _keyState.value = KeyState(message = "Chưa thấy API key trong nội dung vừa dán. Key bắt đầu bằng AIza hoặc AQ., hãy sao chép lại cả chuỗi."); return }
        _keyState.value = KeyState(busy = true)
        viewModelScope.launch {
            val e = withContext(Dispatchers.IO) { box.gemini.check(key) }
            // Hết lượt hoặc quá tải vẫn là key đúng, chỉ là chưa chạy được ngay.
            _keyState.value = when (e) {
                null, AiError.QUOTA, AiError.BUSY -> if (box.vault.save(key)) KeyState(ok = true, message = if (e == null) "Key dùng được và đã lưu." else "Đã lưu key. ${e.text}") else KeyState(ok = true, message = "Key dùng được, nhưng máy không lưu được. Lần sau mở app bạn cần dán lại.")
                AiError.NETWORK -> KeyState(message = "Chưa kiểm tra được vì không có mạng. Key chưa được lưu.")
                else -> KeyState(message = e.text)
            }
        }
    }
    fun clearKey() { box.vault.clear(); _keyState.value = KeyState() }
    fun clearKeyState() { _keyState.value = KeyState() }

    fun loadProPrompts() {
        if (_ui.value.grant == null || _ui.value.pro != null) return
        viewModelScope.launch {
            val pack = runCatching { box.content.proPrompts(box.billing.grant.value) }.getOrNull()
            if (pack != null) _ui.update { it.copy(pro = pack) }
        }
    }
}
