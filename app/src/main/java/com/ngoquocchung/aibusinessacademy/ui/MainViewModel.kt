package com.ngoquocchung.aibusinessacademy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ngoquocchung.aibusinessacademy.AcademyApp
import com.ngoquocchung.aibusinessacademy.core.AccessPolicy
import com.ngoquocchung.aibusinessacademy.core.Catalog
import com.ngoquocchung.aibusinessacademy.core.Day
import com.ngoquocchung.aibusinessacademy.core.Grant
import com.ngoquocchung.aibusinessacademy.core.Habit
import com.ngoquocchung.aibusinessacademy.core.Industry
import com.ngoquocchung.aibusinessacademy.core.Lesson
import com.ngoquocchung.aibusinessacademy.core.LessonMeta
import com.ngoquocchung.aibusinessacademy.core.Profile
import com.ngoquocchung.aibusinessacademy.core.PromptEngine
import com.ngoquocchung.aibusinessacademy.core.PromptPack
import com.ngoquocchung.aibusinessacademy.core.Task
import com.ngoquocchung.aibusinessacademy.data.DayRow
import com.ngoquocchung.aibusinessacademy.data.FavoriteRow
import com.ngoquocchung.aibusinessacademy.data.JournalRow
import com.ngoquocchung.aibusinessacademy.data.LockedException
import com.ngoquocchung.aibusinessacademy.data.ProgressRow
import com.ngoquocchung.aibusinessacademy.data.ScheduleRow
import com.ngoquocchung.aibusinessacademy.data.Settings
import com.ngoquocchung.aibusinessacademy.data.TaskRow
import com.ngoquocchung.aibusinessacademy.work.Reminder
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
    val journal: List<JournalRow> = emptyList(), val schedule: List<ScheduleRow> = emptyList(), val favorites: Set<String> = emptySet(),
    val days: List<DayRow> = emptyList(), val tasks: List<TaskRow> = emptyList(), val settings: Settings = Settings(),
    val grant: Grant? = null, val today: Long = LocalDate.now().toEpochDay(),
) {
    val industry: Industry get() = industries.firstOrNull { it.id == profile.industry } ?: industries.last()
    val vars: Map<String, String> get() = PromptEngine.vars(profile, industry)
    val done: Set<String> get() = progress.values.filter { it.done }.map { it.lessonId }.toSet()
    val streak: Int get() = Habit.streak(days.map { it.day }, today)
    val xp: Int get() = days.sumOf { it.xp }
    val minutesToday: Int get() = days.firstOrNull { it.day == today }?.minutes ?: 0
    val lessons: List<LessonMeta> get() = catalog?.lessons.orEmpty().sortedWith(compareBy({ l -> catalog?.courses.orEmpty().indexOfFirst { it.id == l.courseId } }, { it.order }))
    val next: LessonMeta? get() = lessons.firstOrNull { it.id !in done && AccessPolicy.canOpen(it.id, grant) }
    fun taskDone(id: String) = tasks.any { it.day == today && it.taskId == id }
    fun fill(s: String) = PromptEngine.fill(s, vars)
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
            log("app_open")
            runCatching { box.content.refreshCatalog(cat) }.getOrNull()?.let { c -> _ui.update { it.copy(catalog = c) } }
            box.analytics.flush()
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

    fun log(name: String, detail: String = "") = viewModelScope.launch { box.analytics.log(name, detail) }

    fun saveProfile(p: Profile) = viewModelScope.launch { box.prefs.saveProfile(p) }
    fun finishOnboarding(p: Profile, analytics: Boolean) = viewModelScope.launch {
        box.prefs.saveSettings(_ui.value.settings.copy(analytics = analytics)); box.prefs.saveProfile(p.copy(onboarded = true)); box.analytics.log("onboarding_done")
    }
    fun saveSettings(s: Settings) = viewModelScope.launch {
        val old = _ui.value.settings
        box.prefs.saveSettings(s)
        if (old.reminder != s.reminder) Reminder.set(getApplication(), s.reminder)
        if (old.analytics && !s.analytics) box.dao.clearEvents()
    }

    fun openLesson(id: String) {
        _lesson.value = LessonLoad.Loading
        viewModelScope.launch {
            val cat = _ui.value.catalog ?: box.content.catalog()
            _lesson.value = try {
                val l = box.content.lesson(id, cat, box.billing.grant.value, box.billing.token.value)
                val old = box.dao.progressOf(id)
                log("lesson_start", id)
                LessonLoad.Ready(l, if (old == null || old.done) 0 else old.step.coerceIn(0, l.steps.lastIndex))
            } catch (e: LockedException) { log("locked_view", id); LessonLoad.Locked } catch (e: Exception) { LessonLoad.Failed }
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
        if (first) log("lesson_done", id)
        box.analytics.flush()
        then()
    }
    fun addMinute() = viewModelScope.launch { box.dao.addToDay(LocalDate.now().toEpochDay(), 1, 0) }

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
        val cat = _ui.value.catalog ?: return
        if (_ui.value.grant == null || _ui.value.pro != null) return
        viewModelScope.launch {
            val pack = runCatching { box.content.proPrompts(cat, box.billing.grant.value, box.billing.token.value) }.getOrNull()
            if (pack != null) _ui.update { it.copy(pro = pack) }
        }
    }
    fun proSeen() = viewModelScope.launch { log("pro_view"); box.prefs.saveSettings(_ui.value.settings.copy(proSeen = true)) }
}
