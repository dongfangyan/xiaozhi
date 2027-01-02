package info.dourok.voicebot.device

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class DailyTask(
    val id: String,
    val name: String,
    val category: String,
    val minutes: Int,
    val repeatDaily: Boolean,
    /** 最近一次完成的日期 yyyy-MM-dd，空表示从未完成 */
    val doneDate: String = ""
) {
    fun isDoneToday(today: String): Boolean = doneDate == today
}

data class DailyTaskSnapshot(
    val tasks: List<DailyTask>,
    val doneCount: Int,
    val totalCount: Int,
    val streakDays: Int,
    val nextTask: DailyTask?
)

/**
 * 每日任务数据层：任务存 app_prefs JSON。
 * 重复任务次日自动恢复未完成（完成状态按日期判断）；
 * 非重复任务完成次日自动归档移除；全部完成记一天连续打卡。
 */
object DailyTaskManager {
    private const val PREFS = "app_prefs"
    private const val KEY_TASKS = "daily_tasks_json"
    private const val KEY_SEEDED = "daily_tasks_seeded"
    private const val KEY_STREAK = "daily_tasks_streak"
    private const val KEY_LAST_ALL_DONE = "daily_tasks_last_all_done_date"

    val CATEGORIES = listOf("学习", "健康", "生活", "工作")

    val tasksFlow = MutableStateFlow<List<DailyTask>>(emptyList())
    val streakFlow = MutableStateFlow(0)

    /** 小组件点击「今日任务」时由 MainActivity 置 true，ChatScreen 监听打开面板 */
    val panelOpenFlow = MutableStateFlow(false)

    /** 正在进行专注倒计时的任务 ID（UI 与 MCP 共享，到点自动打勾） */
    val runningTaskIdFlow = MutableStateFlow<String?>(null)

    private var loaded = false

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    private fun yesterday(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun defaultTasks(): List<DailyTask> = listOf(
        DailyTask(UUID.randomUUID().toString(), "专注 2 轮", "学习", 50, true),
        DailyTask(UUID.randomUUID().toString(), "背单词 20 个", "学习", 20, true),
        DailyTask(UUID.randomUUID().toString(), "行测刷题", "学习", 30, true),
        DailyTask(UUID.randomUUID().toString(), "运动 10 分钟", "健康", 10, true),
        DailyTask(UUID.randomUUID().toString(), "看书 20 分钟", "生活", 20, true)
    )

    /** 归一化：非重复任务昨日已完成则归档移除；重复任务靠 doneDate 判断今日状态，无需改写 */
    private fun normalize(tasks: List<DailyTask>, today: String): List<DailyTask> =
        tasks.filter { it.repeatDaily || it.doneDate.isBlank() || it.doneDate == today }

    private fun effectiveStreak(streak: Int, lastAllDone: String, today: String): Int =
        if (lastAllDone == today || lastAllDone == yesterday()) streak else 0

    private fun parseTasks(raw: String?): List<DailyTask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name").trim()
                if (name.isBlank()) return@mapNotNull null
                DailyTask(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = name,
                    category = o.optString("category", "生活").ifBlank { "生活" },
                    minutes = o.optInt("minutes", 20).coerceIn(1, 720),
                    repeatDaily = o.optBoolean("repeatDaily", true),
                    doneDate = o.optString("doneDate", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serialize(tasks: List<DailyTask>): String {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("category", t.category)
                    .put("minutes", t.minutes)
                    .put("repeatDaily", t.repeatDaily)
                    .put("doneDate", t.doneDate)
            )
        }
        return arr.toString()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** 首次进入播种默认任务；每次调用做日期归一化。ChatScreen 打开时调用。 */
    fun ensureLoaded(context: Context) {
        val sp = prefs(context)
        val today = today()
        var tasks: List<DailyTask>
        if (!sp.getBoolean(KEY_SEEDED, false)) {
            tasks = defaultTasks()
            sp.edit()
                .putBoolean(KEY_SEEDED, true)
                .putString(KEY_TASKS, serialize(tasks))
                .apply()
        } else {
            tasks = normalize(parseTasks(sp.getString(KEY_TASKS, null)), today)
            sp.edit().putString(KEY_TASKS, serialize(tasks)).apply()
        }
        tasksFlow.value = tasks
        streakFlow.value = effectiveStreak(
            sp.getInt(KEY_STREAK, 0),
            sp.getString(KEY_LAST_ALL_DONE, "") ?: "",
            today
        )
        loaded = true
    }

    /** 小组件等无状态场景只读快照：未播种时返回默认任务，不写盘 */
    fun snapshot(context: Context): DailyTaskSnapshot {
        val sp = prefs(context)
        val today = today()
        val tasks = if (!sp.getBoolean(KEY_SEEDED, false)) {
            defaultTasks()
        } else {
            normalize(parseTasks(sp.getString(KEY_TASKS, null)), today)
        }
        val done = tasks.count { it.isDoneToday(today) }
        return DailyTaskSnapshot(
            tasks = tasks,
            doneCount = done,
            totalCount = tasks.size,
            streakDays = effectiveStreak(
                sp.getInt(KEY_STREAK, 0),
                sp.getString(KEY_LAST_ALL_DONE, "") ?: "",
                today
            ),
            nextTask = tasks.firstOrNull { !it.isDoneToday(today) }
        )
    }

    private fun persist(context: Context, tasks: List<DailyTask>) {
        tasksFlow.value = tasks
        prefs(context).edit().putString(KEY_TASKS, serialize(tasks)).apply()
    }

    fun addTask(
        context: Context,
        name: String,
        category: String,
        minutes: Int,
        repeatDaily: Boolean
    ): DailyTask? {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return null
        if (!loaded) ensureLoaded(context)
        val task = DailyTask(
            id = UUID.randomUUID().toString(),
            name = trimmed.take(24),
            category = if (category in CATEGORIES) category else "生活",
            minutes = minutes.coerceIn(1, 720),
            repeatDaily = repeatDaily
        )
        persist(context, tasksFlow.value + task)
        return task
    }

    fun deleteTask(context: Context, id: String) {
        if (!loaded) ensureLoaded(context)
        persist(context, tasksFlow.value.filter { it.id != id })
        updateStreakAfterChange(context)
    }

    /** 打勾/取消打勾。返回操作后是否全部完成（供 UI 庆祝）。 */
    fun setDone(context: Context, id: String, done: Boolean): Boolean {
        if (!loaded) ensureLoaded(context)
        val today = today()
        val tasks = tasksFlow.value.map {
            if (it.id == id) it.copy(doneDate = if (done) today else "") else it
        }
        persist(context, tasks)
        return updateStreakAfterChange(context)
    }

    fun toggleDone(context: Context, id: String): Boolean {
        if (!loaded) ensureLoaded(context)
        val today = today()
        val current = tasksFlow.value.firstOrNull { it.id == id } ?: return false
        return setDone(context, id, !current.isDoneToday(today))
    }

    /** 按名称模糊查找任务（优先精确匹配，其次包含匹配，忽略大小写与空白） */
    fun findTaskByQuery(context: Context, query: String): DailyTask? {
        if (!loaded) ensureLoaded(context)
        val raw = query.trim()
        if (raw.isEmpty()) return null
        val compact = raw.replace(Regex("\\s+"), "").lowercase(Locale.getDefault())
        val tasks = tasksFlow.value
        return tasks.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: tasks.firstOrNull { it.name.replace(Regex("\\s+"), "").lowercase(Locale.getDefault()) == compact }
            ?: tasks.firstOrNull { it.name.replace(Regex("\\s+"), "").lowercase(Locale.getDefault()).contains(compact) }
            ?: tasks.firstOrNull { compact.contains(it.name.replace(Regex("\\s+"), "").lowercase(Locale.getDefault())) }
    }

    /** 全部完成记一天打卡；同日取消完成则回退（保留昨日已累计的连续天数）。返回当前是否全部完成。 */
    private fun updateStreakAfterChange(context: Context): Boolean {
        val sp = prefs(context)
        val today = today()
        val tasks = tasksFlow.value
        val allDone = tasks.isNotEmpty() && tasks.all { it.isDoneToday(today) }
        val lastAllDone = sp.getString(KEY_LAST_ALL_DONE, "") ?: ""
        var streak = sp.getInt(KEY_STREAK, 0)
        when {
            allDone && lastAllDone != today -> {
                streak = if (lastAllDone == yesterday()) streak + 1 else 1
                sp.edit().putInt(KEY_STREAK, streak).putString(KEY_LAST_ALL_DONE, today).apply()
            }
            !allDone && lastAllDone == today -> {
                if (streak > 1) {
                    streak -= 1
                    sp.edit().putInt(KEY_STREAK, streak).putString(KEY_LAST_ALL_DONE, yesterday()).apply()
                } else {
                    sp.edit().putInt(KEY_STREAK, 0).putString(KEY_LAST_ALL_DONE, "").apply()
                }
            }
        }
        streakFlow.value = effectiveStreak(
            sp.getInt(KEY_STREAK, 0),
            sp.getString(KEY_LAST_ALL_DONE, "") ?: "",
            today
        )
        return allDone
    }
}
