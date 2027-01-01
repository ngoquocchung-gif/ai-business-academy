package com.ngoquocchung.aikinhdoanhbanhang.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ngoquocchung.aikinhdoanhbanhang.AcademyApp
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.Catalog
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
import java.time.LocalDate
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
    val journal: List<JournalRow> = emptyList(), val journalReady: Boolean = false, val schedule: List<ScheduleRow> = emptyList(), val favorites: Set<String> = emptySet(),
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
        keep(box.dao.journal()) { copy(journal = it, journalReady = true) }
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

    /** [at] là bước đang xem dở trước khi máy xoay hoặc app bị dựng lại; -1 là vừa vào bài. */
    fun openLesson(id: String, at: Int = -1) {
        // Bài vẫn đang mở thì giữ nguyên: tải lại sẽ làm mất chữ đang gõ.
        if (at >= 0 && (_lesson.value as? LessonLoad.Ready)?.lesson?.id == id && AccessPolicy.canOpen(id, box.billing.grant.value)) return
        _lesson.value = LessonLoad.Loading
        viewModelScope.launch {
            _lesson.value = try {
                val l = box.content.lesson(id, box.billing.grant.value)
                val old = box.dao.progressOf(id)
                LessonLoad.Ready(l, (if (at >= 0) at else if (old == null || old.done) 0 else old.step).coerceIn(0, l.steps.lastIndex))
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

    fun loadProPrompts() {
        if (_ui.value.grant == null || _ui.value.pro != null) return
        viewModelScope.launch {
            val pack = runCatching { box.content.proPrompts(box.billing.grant.value) }.getOrNull()
            if (pack != null) _ui.update { it.copy(pro = pack) }
        }
    }
}
