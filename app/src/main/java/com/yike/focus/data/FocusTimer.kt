package com.yike.focus.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * 全局唯一的专注计时器。
 * 用墙钟时间算已用时长，并把状态写进 SharedPreferences，
 * 这样切后台、进程被杀再回来都还接得上。
 */
object FocusTimer {

    private const val PREFS = "focus_timer"
    private const val KEY = "running"

    data class State(
        val todoId: Long?,
        val title: String,
        val mode: TimerMode,
        val totalSeconds: Int,
        val startWall: Long,
        val pausedAtWall: Long? = null,
        val pausedAccumMs: Long = 0L,
        val kind: String = "focus",
        /** 本次是否由清单的「连续执行」启动 */
        val fromSet: Boolean = false,
        /** 补录模式：非空表示结束时把这段时长记到这一天 */
        val backfillDate: String? = null,
    ) {
        val isCountdown: Boolean get() = mode == TimerMode.COUNTDOWN
        val isPaused: Boolean get() = pausedAtWall != null
    }

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state.asStateFlow()

    private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        val raw = p.getString(KEY, null) ?: return
        runCatching {
            val o = JSONObject(raw)
            val s = State(
                todoId = if (o.isNull("todoId")) null else o.getLong("todoId"),
                title = o.getString("title"),
                mode = TimerMode.valueOf(o.getString("mode")),
                totalSeconds = o.optInt("total", 0),
                startWall = o.getLong("startWall"),
                pausedAtWall = if (o.isNull("pausedAt")) null else o.getLong("pausedAt"),
                pausedAccumMs = o.optLong("pausedAccum", 0L),
                kind = o.optString("kind", "focus"),
                fromSet = o.optBoolean("fromSet", false),
                backfillDate = if (o.isNull("backfillDate")) null else o.optString("backfillDate"),
            )
            // 超过 12 小时、或者倒计时早就归零的残留状态，一律当作已结束
            val expired = s.isCountdown && remainingSeconds(s) <= 0
            if (System.currentTimeMillis() - s.startWall > 12 * 3600_000L || expired) {
                p.edit().remove(KEY).apply()
            } else {
                _state.value = s
            }
        }.onFailure { p.edit().remove(KEY).apply() }
    }

    private fun persist() {
        val p = prefs ?: return
        val s = _state.value
        if (s == null) {
            p.edit().remove(KEY).apply()
            return
        }
        val o = JSONObject().apply {
            put("todoId", s.todoId ?: JSONObject.NULL)
            put("title", s.title)
            put("mode", s.mode.name)
            put("total", s.totalSeconds)
            put("startWall", s.startWall)
            put("pausedAt", s.pausedAtWall ?: JSONObject.NULL)
            put("pausedAccum", s.pausedAccumMs)
            put("kind", s.kind)
            put("fromSet", s.fromSet)
            put("backfillDate", s.backfillDate ?: JSONObject.NULL)
        }
        p.edit().putString(KEY, o.toString()).apply()
    }

    /** 补录：和正常待办完全一样，只是结算时把记录写到指定日期 */
    /** 补录；不计时的待办直接落一条记录，返回 false 表示不用进计时页 */
    fun startBackfill(todo: Todo, date: String): Boolean {
        if (todo.timerMode == TimerMode.NONE) {
            val now = runCatching {
                java.time.LocalDate.parse(date)
                    .atTime(java.time.LocalTime.now())
                    .atZone(java.time.ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
            TodoStore.insertSession(
                FocusSession(
                    todoId = todo.id,
                    title = todo.title,
                    startTs = now,
                    endTs = now,
                    seconds = 0,
                    kind = "focus",
                    abandoned = false,
                    manual = true,
                )
            )
            Repeat.markDone(todo)
            return false
        }
        PomodoroSettings.lastTodoId = todo.id
        val minutes = StartTodo.minutesFor(todo) ?: todo.durationMin
        _state.value = State(
            todoId = todo.id,
            title = todo.title,
            mode = todo.timerMode,
            totalSeconds = if (todo.timerMode == TimerMode.COUNTDOWN) minutes * 60 else 0,
            startWall = System.currentTimeMillis(),
            backfillDate = date,
        )
        persist()
        return true
    }

    fun start(todo: Todo, overrideMinutes: Int? = null, fromSet: Boolean = false) {
        PomodoroSettings.lastTodoId = todo.id
        val minutes = overrideMinutes ?: todo.durationMin
        _state.value = State(
            todoId = todo.id,
            title = todo.title,
            mode = todo.timerMode,
            totalSeconds = if (todo.timerMode == TimerMode.COUNTDOWN) minutes * 60 else 0,
            startWall = System.currentTimeMillis(),
            fromSet = fromSet,
        )
        persist()
        runCatching { AppPause.suspendSelected() }
    }

    fun startLock(minutes: Int) {
        _state.value = State(
            todoId = null,
            title = "锁机",
            mode = TimerMode.COUNTDOWN,
            totalSeconds = minutes * 60,
            startWall = System.currentTimeMillis(),
            kind = "lock",
        )
        persist()
    }

    /** 休息时解除暂停，让用户能自由用机 */
    fun resumePausedApps() {
        runCatching { AppPause.resumeAllQuietly() }
    }

    fun startRest(
        minutes: Int,
        long: Boolean = false,
        todoId: Long? = null,
        todoTitle: String = "休息",
        fromSet: Boolean = false,
    ) {
        runCatching { AppPause.resumeAllQuietly() }
        _state.value = State(
            todoId = todoId,
            title = todoTitle,
            mode = TimerMode.COUNTDOWN,
            totalSeconds = minutes * 60,
            startWall = System.currentTimeMillis(),
            kind = if (long) "rest_long" else "relax",
            fromSet = fromSet,
        )
        persist()
        runCatching { AppPause.suspendSelected() }
    }

    fun startFree(title: String, minutes: Int) {
        _state.value = State(
            todoId = null,
            title = title,
            mode = TimerMode.COUNTDOWN,
            totalSeconds = minutes * 60,
            startWall = System.currentTimeMillis(),
        )
        persist()
    }

    /** 重开：从当前这一轮重新计时 */
    fun restart() {
        val s = _state.value ?: return
        _state.value = s.copy(
            startWall = System.currentTimeMillis(),
            pausedAtWall = null,
            pausedAccumMs = 0L,
        )
        persist()
    }

    fun pause() {
        val s = _state.value ?: return
        if (s.isPaused) return
        _state.value = s.copy(pausedAtWall = System.currentTimeMillis())
        persist()
    }

    fun resume() {
        val s = _state.value ?: return
        val pausedAt = s.pausedAtWall ?: return
        _state.value = s.copy(
            pausedAtWall = null,
            pausedAccumMs = s.pausedAccumMs + (System.currentTimeMillis() - pausedAt),
        )
        persist()
    }

    private fun elapsedMs(s: State): Long {
        val now = s.pausedAtWall ?: System.currentTimeMillis()
        return (now - s.startWall - s.pausedAccumMs).coerceAtLeast(0L)
    }

    fun elapsedSeconds(s: State? = _state.value): Int {
        s ?: return 0
        return (elapsedMs(s) / 1000L).toInt()
    }

    fun remainingSeconds(s: State? = _state.value): Int {
        s ?: return 0
        if (!s.isCountdown) return 0
        return (s.totalSeconds - elapsedSeconds(s)).coerceAtLeast(0)
    }

    /** 结束并写库 */
    /** 最近一次写入的专注记录 id（备注弹窗用） */
    @Volatile
    var lastSessionId: Long = 0L
        private set

    fun stop(abandoned: Boolean): FocusSession? {
        val s = _state.value ?: return null
        val used = elapsedSeconds(s)
        _state.value = null
        persist()
        if (used < 60 && !abandoned) return null
        val endTs = if (s.backfillDate != null) {
            runCatching {
                java.time.LocalDate.parse(s.backfillDate)
                    .atTime(java.time.LocalTime.now())
                    .atZone(java.time.ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        } else System.currentTimeMillis()
        val session = FocusSession(
            todoId = s.todoId,
            title = s.title,
            startTs = if (s.backfillDate != null) endTs - used * 1000L else s.startWall,
            endTs = endTs,
            seconds = used,
            kind = s.kind,
            abandoned = abandoned,
            manual = s.backfillDate != null,
        )
        lastSessionId = TodoStore.insertSession(session)
        runCatching { com.yike.focus.receiver.YikeWidgetProvider.refresh(com.yike.focus.templateApp) }
        return session
    }

    fun cancel() {
        _state.value = null
        persist()
    }
}
