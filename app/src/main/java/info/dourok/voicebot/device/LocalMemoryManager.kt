package info.dourok.voicebot.device

import android.content.Context
import android.icu.util.ChineseCalendar
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyMemory(
    val date: String,
    val lunar: String = "",
    val role: String = "慕思",
    val scene: String = "",
    val weather: String = "",
    val tasksDone: Int = 0,
    val tasksTotal: Int = 0,
    val trackCounts: Map<String, Int> = emptyMap(),
    val literacyChars: List<String> = emptyList(),
    val chatCount: Int = 0,
    val highlightQuote: String = "",
    val manualNotes: List<String> = emptyList(),
    val mood: String = "温暖充实",
    val summary: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalMusicPlays: Int get() = trackCounts.values.sum()
    val topTrack: Pair<String, Int>? get() = trackCounts.maxByOrNull { it.value }?.toPair()
}

/**
 * 本地记忆管理器（全存本地，零上传）：
 * - 存储位置策略（方案 A）：
 *   1. 优先外置 SD 卡顶层：/storage/<VOL>/XiaozhiMemory/memories.json（卸载重装不丢）
 *   2. 兜底外置 SD 卡应用目录：<SD>/Android/data/<pkg>/files/XiaozhiMemory/memories.json
 *   3. 兜底内部私有目录：filesDir/XiaozhiMemory/memories.json
 * - 隐私：支持「只记任务，不记对话」（开启后清空并停止落盘对话原话与条数）与「一键清空本地记忆」。
 * - 蒸馏：100% 本地规则模板生成第一人称短记忆，断网毫秒级可用。
 */
object LocalMemoryManager {
    private const val TAG = "LocalMemoryManager"
    private const val PREFS = "app_prefs"
    private const val KEY_TASKS_ONLY = "memory_tasks_only"
    private const val KEY_AUTO_NIGHT = "memory_auto_night"
    private const val FOLDER_NAME = "XiaozhiMemory"
    private const val FILE_NAME = "memories.json"

    private val _entriesFlow = MutableStateFlow<List<DailyMemory>>(emptyList())
    val entriesFlow: StateFlow<List<DailyMemory>> = _entriesFlow

    val panelOpenFlow = MutableStateFlow(false)
    val tasksOnlyFlow = MutableStateFlow(false)
    val autoNightFlow = MutableStateFlow(true)
    val storagePathFlow = MutableStateFlow("")

    @Volatile
    private var loaded = false

    @Volatile
    private var cachedFile: File? = null

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun formatLunar(dateKey: String): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return ""
        return runCatching {
            val cal = Calendar.getInstance()
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)?.let { cal.time = it }
            val lunar = ChineseCalendar()
            lunar.timeInMillis = cal.timeInMillis
            val isLeap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
            val mIdx = lunar.get(ChineseCalendar.MONTH)
            val d = lunar.get(ChineseCalendar.DAY_OF_MONTH)
            val months = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
            val nums = arrayOf("一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
            val dayStr = when {
                d == 10 -> "初十"
                d == 20 -> "二十"
                d == 30 -> "三十"
                d < 10 -> "初${nums[d - 1]}"
                d < 20 -> "十${nums[d - 11]}"
                else -> "廿${nums[d - 21]}"
            }
            "农历${if (isLeap) "闰" else ""}${months.getOrElse(mIdx) { "" }}月$dayStr"
        }.getOrDefault("")
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun canWriteDir(dir: File): Boolean {
        return runCatching {
            if (!dir.exists() && !dir.mkdirs()) return false
            val probe = File(dir, ".probe_write")
            probe.writeText("ok")
            probe.delete()
            true
        }.getOrDefault(false)
    }

    /** 按方案 A 解析记忆文件路径：优先 SD 卡顶层 /storage/<VOL>/XiaozhiMemory/memories.json */
    @Synchronized
    fun resolveMemoryFile(context: Context, forceReprobe: Boolean = false): File {
        if (!forceReprobe) {
            cachedFile?.let { f ->
                if (f.parentFile?.exists() == true || canWriteDir(f.parentFile ?: context.filesDir)) {
                    return f
                }
            }
        }
        val appCtx = context.applicationContext
        val candidates = mutableListOf<File>()

        // 1. 优先可移动 SD 卡顶层目录（/storage/<VOL>/XiaozhiMemory）
        runCatching {
            val storageDir = File("/storage")
            storageDir.listFiles()?.forEach { vol ->
                val name = vol.name
                if (vol.isDirectory && name != "emulated" && name != "self" && name != "enc_emulated") {
                    candidates.add(File(vol, FOLDER_NAME))
                }
            }
        }
        // 通过 getExternalFilesDirs 推导外置 SD 卡根目录（与 ExternalThemeManager 一致）
        runCatching {
            appCtx.getExternalFilesDirs(null).forEach { dir ->
                val path = dir?.absolutePath ?: return@forEach
                val idx = path.indexOf("/Android/data/")
                if (idx > 0 && !path.startsWith(Environment.getExternalStorageDirectory().absolutePath)) {
                    candidates.add(File(path.substring(0, idx), FOLDER_NAME))
                }
            }
        }
        // 2. 兜底：外置 SD 卡应用专属目录（免写权限）
        runCatching {
            appCtx.getExternalFilesDirs(null).forEach { dir ->
                if (dir != null && dir.absolutePath.indexOf("/emulated/") < 0) {
                    candidates.add(File(dir, FOLDER_NAME))
                }
            }
        }
        // 3. 兜底：内部存储私有目录
        candidates.add(File(appCtx.filesDir, FOLDER_NAME))

        val chosenDir = candidates.distinctBy { it.absolutePath }.firstOrNull { canWriteDir(it) }
            ?: File(appCtx.filesDir, FOLDER_NAME).apply { mkdirs() }
        val file = File(chosenDir, FILE_NAME)
        cachedFile = file
        storagePathFlow.value = file.absolutePath
        Log.d(TAG, "Resolved local memory path: ${file.absolutePath}")
        return file
    }

    @Synchronized
    fun ensureLoaded(context: Context, forceReprobe: Boolean = false) {
        val sp = prefs(context)
        tasksOnlyFlow.value = sp.getBoolean(KEY_TASKS_ONLY, false)
        autoNightFlow.value = sp.getBoolean(KEY_AUTO_NIGHT, true)
        if (loaded && !forceReprobe) return

        val file = resolveMemoryFile(context, forceReprobe)
        val parsed = runCatching {
            if (!file.exists()) return@runCatching emptyList<DailyMemory>()
            parseEntries(file.readText())
        }.getOrElse {
            Log.e(TAG, "Failed to read memories from ${file.absolutePath}", it)
            emptyList()
        }
        var sanitizedAny = false
        val cleaned = parsed.map { entry ->
            if (entry.highlightQuote.isNotBlank() && !isWorthRememberingQuote(entry.highlightQuote)) {
                sanitizedAny = true
                val stripped = entry.copy(highlightQuote = "")
                stripped.copy(summary = distillSummary(stripped, tasksOnlyFlow.value))
            } else {
                entry
            }
        }.sortedByDescending { it.date }
        _entriesFlow.value = cleaned
        loaded = true
        if (sanitizedAny) persist(context, cleaned)
    }

    /** 过滤短误识别、语气词与控制口令，避免垃圾短句污染「今日摘录」 */
    fun isWorthRememberingQuote(raw: String): Boolean {
        val clean = raw.trim().trim('“', '”', '"', '「', '」')
        val core = clean.replace(Regex("[\\s\\p{Punct}，。！？、；：（）【】《》…—～·]"), "")
        if (core.isEmpty()) return false
        val commandNoise = listOf(
            "几点了", "现在几点", "天气", "打开", "关闭", "暂停", "下一首", "上一首",
            "音量", "亮度", "静音", "关机", "息屏", "播放", "重连", "听得到", "测试一下",
            "你好", "在吗", "拜拜", "再见", "嗯嗯", "啊啊", "哦哦", "喂喂"
        )
        if (commandNoise.any { it in core }) return false
        // 含明确情感/生活关键词的短句放行（至少 2 字）
        val meaningfulShortKeys = listOf("早睡", "晚睡", "好累", "开心", "高兴", "难过", "晚安", "早安", "想你", "打卡", "加油")
        if (core.length >= 2 && meaningfulShortKeys.any { it in core }) return true
        // 以典型 ASR 语气词开头的短 fragment（如「哎幼园」）直接过滤
        if (core.length < 6 && Regex("^[哎呃啊嗯哦呀哈噢嗯呐].*").matches(core)) return false
        // 常规句子至少 5 个有效字符才纳入摘录
        return core.length >= 5
    }

    private fun parseEntries(raw: String): List<DailyMemory> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val list = mutableListOf<DailyMemory>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = o.optString("date").trim()
            if (date.isBlank()) continue
            val trackMap = mutableMapOf<String, Int>()
            o.optJSONObject("trackCounts")?.let { tc ->
                tc.keys().forEach { k ->
                    trackMap[k] = tc.optInt(k, 1).coerceAtLeast(1)
                }
            }
            val chars = mutableListOf<String>()
            o.optJSONArray("literacyChars")?.let { ca ->
                for (j in 0 until ca.length()) {
                    ca.optString(j).takeIf { it.isNotBlank() }?.let { chars.add(it) }
                }
            }
            val notes = mutableListOf<String>()
            o.optJSONArray("manualNotes")?.let { na ->
                for (j in 0 until na.length()) {
                    na.optString(j).takeIf { it.isNotBlank() }?.let { notes.add(it) }
                }
            }
            list.add(
                DailyMemory(
                    date = date,
                    lunar = o.optString("lunar", ""),
                    role = o.optString("role", "慕思").ifBlank { "慕思" },
                    scene = o.optString("scene", ""),
                    weather = o.optString("weather", ""),
                    tasksDone = o.optInt("tasksDone", 0),
                    tasksTotal = o.optInt("tasksTotal", 0),
                    trackCounts = trackMap,
                    literacyChars = chars,
                    chatCount = o.optInt("chatCount", 0),
                    highlightQuote = o.optString("highlightQuote", ""),
                    manualNotes = notes,
                    mood = o.optString("mood", "温暖充实").ifBlank { "温暖充实" },
                    summary = o.optString("summary", ""),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun serializeEntries(entries: List<DailyMemory>): String {
        val arr = JSONArray()
        entries.sortedByDescending { it.date }.forEach { e ->
            val tc = JSONObject()
            e.trackCounts.forEach { (k, v) -> tc.put(k, v) }
            val ca = JSONArray()
            e.literacyChars.forEach { ca.put(it) }
            val na = JSONArray()
            e.manualNotes.forEach { na.put(it) }
            arr.put(
                JSONObject()
                    .put("date", e.date)
                    .put("lunar", e.lunar)
                    .put("role", e.role)
                    .put("scene", e.scene)
                    .put("weather", e.weather)
                    .put("tasksDone", e.tasksDone)
                    .put("tasksTotal", e.tasksTotal)
                    .put("trackCounts", tc)
                    .put("literacyChars", ca)
                    .put("chatCount", e.chatCount)
                    .put("highlightQuote", e.highlightQuote)
                    .put("manualNotes", na)
                    .put("mood", e.mood)
                    .put("summary", e.summary)
                    .put("updatedAtMs", e.updatedAtMs)
            )
        }
        return arr.toString(2)
    }

    @Synchronized
    private fun persist(context: Context, entries: List<DailyMemory>) {
        val sorted = entries.sortedByDescending { it.date }.take(365)
        _entriesFlow.value = sorted
        runCatching {
            val file = resolveMemoryFile(context)
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(serializeEntries(sorted))
            if (file.exists()) file.delete()
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }.onFailure {
            Log.e(TAG, "Failed writing memory to SD card, retrying internal", it)
            runCatching {
                val fallback = File(File(context.applicationContext.filesDir, FOLDER_NAME).apply { mkdirs() }, FILE_NAME)
                fallback.writeText(serializeEntries(sorted))
                cachedFile = fallback
                storagePathFlow.value = fallback.absolutePath
            }
        }
    }

    private fun getOrCreateTodayLocked(date: String): DailyMemory {
        return _entriesFlow.value.firstOrNull { it.date == date }
            ?: DailyMemory(date = date, lunar = formatLunar(date))
    }

    @Synchronized
    private fun upsert(context: Context, entry: DailyMemory) {
        val next = _entriesFlow.value.filterNot { it.date == entry.date } + entry
        persist(context, next)
    }

    fun setTasksOnly(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        prefs(context).edit().putBoolean(KEY_TASKS_ONLY, enabled).apply()
        tasksOnlyFlow.value = enabled
        // 立刻重新蒸馏今日记忆文案以体现隐私模式
        val today = todayKey()
        _entriesFlow.value.firstOrNull { it.date == today }?.let { cur ->
            val sanitized = if (enabled) cur.copy(chatCount = 0, highlightQuote = "") else cur
            upsert(context, sanitized.copy(summary = distillSummary(sanitized, enabled), updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun setAutoNight(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        prefs(context).edit().putBoolean(KEY_AUTO_NIGHT, enabled).apply()
        autoNightFlow.value = enabled
    }

    fun clearAll(context: Context) {
        ensureLoaded(context)
        _entriesFlow.value = emptyList()
        runCatching { resolveMemoryFile(context).delete() }
        runCatching { File(File(context.applicationContext.filesDir, FOLDER_NAME), FILE_NAME).delete() }
    }

    /** 记录播放的歌名与次数（去重累计） */
    fun recordTrackPlayed(context: Context, title: String) {
        val clean = title.trim().take(36)
        if (clean.isBlank()) return
        ensureLoaded(context)
        val cur = getOrCreateTodayLocked(todayKey())
        val map = cur.trackCounts.toMutableMap()
        map[clean] = (map[clean] ?: 0) + 1
        val updated = cur.copy(
            trackCounts = map,
            updatedAtMs = System.currentTimeMillis()
        )
        upsert(context, updated.copy(summary = distillSummary(updated, tasksOnlyFlow.value)))
    }

    /** 记录今日识字（按汉字去重） */
    fun recordLiteracyChar(context: Context, char: String) {
        val clean = char.trim().take(4)
        if (clean.isBlank()) return
        ensureLoaded(context)
        val cur = getOrCreateTodayLocked(todayKey())
        if (clean in cur.literacyChars) return
        val nextChars = cur.literacyChars + clean
        val updated = cur.copy(
            literacyChars = nextChars,
            updatedAtMs = System.currentTimeMillis()
        )
        upsert(context, updated.copy(summary = distillSummary(updated, tasksOnlyFlow.value)))
    }

    /** 记录对话条数与值得记住的一句高光（隐私开启时直接跳过，不落盘） */
    fun recordChat(context: Context, text: String, isUser: Boolean) {
        ensureLoaded(context)
        if (tasksOnlyFlow.value) return
        val clean = text.trim().replace(Regex("\\s+"), " ").take(64)
        if (clean.length < 3) return
        val cur = getOrCreateTodayLocked(todayKey())
        var quote = cur.highlightQuote
        var mood = cur.mood
        if (isUser && isWorthRememberingQuote(clean)) {
            val meaningfulKeys = listOf("早睡", "晚睡", "累", "开心", "高兴", "难过", "喜欢", "目标", "计划", "学习", "背完", "打卡", "睡", "加油", "想", "希望", "不错", "棒", "谢谢")
            if (meaningfulKeys.any { it in clean } || quote.isBlank() || !isWorthRememberingQuote(quote)) {
                quote = clean
            }
            mood = when {
                listOf("开心", "高兴", "棒", "完成", "通关", "喜欢").any { it in clean } -> "超开心"
                listOf("累", "困", "晚睡", "头疼").any { it in clean } -> "有点疲惫"
                listOf("难过", "烦", "焦虑", "郁闷").any { it in clean } -> "需要抱抱"
                listOf("学习", "背", "复习", "加油", "目标").any { it in clean } -> "专注充实"
                else -> cur.mood
            }
        }
        val updated = cur.copy(
            chatCount = cur.chatCount + 1,
            highlightQuote = quote,
            mood = mood,
            updatedAtMs = System.currentTimeMillis()
        )
        upsert(context, updated.copy(summary = distillSummary(updated, false)))
    }

    /** 同步今日快照（任务进度、角色、场景、天气），并更新本地第一人称短记忆 */
    fun syncTodaySnapshot(
        context: Context,
        role: String,
        scene: String?,
        weather: String?
    ): DailyMemory {
        ensureLoaded(context)
        DailyTaskManager.ensureLoaded(context)
        val snap = DailyTaskManager.snapshot(context)
        val today = todayKey()
        val cur = getOrCreateTodayLocked(today)
        val safeRole = role.trim().ifBlank { cur.role.ifBlank { "慕思" } }
        val safeScene = scene?.trim().takeUnless { it.isNullOrBlank() } ?: cur.scene
        val safeWeather = weather?.trim().takeUnless { it.isNullOrBlank() } ?: cur.weather
        val tasksOnly = tasksOnlyFlow.value
        val updated = cur.copy(
            lunar = cur.lunar.ifBlank { formatLunar(today) },
            role = safeRole,
            scene = safeScene,
            weather = safeWeather,
            tasksDone = snap.doneCount,
            tasksTotal = snap.totalCount,
            chatCount = if (tasksOnly) 0 else cur.chatCount,
            highlightQuote = if (tasksOnly) "" else cur.highlightQuote,
            updatedAtMs = System.currentTimeMillis()
        )
        val withSummary = updated.copy(summary = distillSummary(updated, tasksOnly))
        upsert(context, withSummary)
        return withSummary
    }

    /** 补记一句手动/语音记忆 */
    fun addManualNote(context: Context, note: String, date: String = todayKey()): DailyMemory? {
        val clean = note.trim().take(80)
        if (clean.isBlank()) return null
        ensureLoaded(context)
        val cur = getOrCreateTodayLocked(date)
        val nextNotes = cur.manualNotes + clean
        val tasksOnly = tasksOnlyFlow.value
        val updated = cur.copy(
            manualNotes = nextNotes,
            highlightQuote = if (!tasksOnly && cur.highlightQuote.isBlank()) clean else cur.highlightQuote,
            updatedAtMs = System.currentTimeMillis()
        )
        val withSummary = updated.copy(summary = distillSummary(updated, tasksOnly))
        upsert(context, withSummary)
        return withSummary
    }

    /** 100% 本地规则模板蒸馏：把当天数据合成一篇自然的第一人称短记忆 */
    fun distillSummary(entry: DailyMemory, tasksOnly: Boolean): String {
        val parts = mutableListOf<String>()
        if (entry.tasksTotal > 0) {
            if (entry.tasksDone >= entry.tasksTotal) {
                parts.add("今天真棒，${entry.tasksDone}/${entry.tasksTotal} 个小任务全部通关啦")
            } else {
                parts.add("今天完成了 ${entry.tasksDone}/${entry.tasksTotal} 个小任务")
            }
        }
        if (entry.literacyChars.isNotEmpty()) {
            val sample = entry.literacyChars.take(4).joinToString("、")
            parts.add("宝宝认识了 ${entry.literacyChars.size} 个字（$sample）")
        }
        val top = entry.topTrack
        if (top != null) {
            parts.add(
                if (top.second >= 2) "循环听了 ${top.second} 遍《${top.first}》"
                else "播放了 ${entry.totalMusicPlays} 首本地音乐（如《${top.first}》）"
            )
        }
        if (entry.weather.isNotBlank()) {
            parts.add("天气是${entry.weather}")
        }
        val sentence1 = if (parts.isEmpty()) {
            "今天我安安静静地陪在桌边，期待明天的新故事～"
        } else {
            parts.joinToString("，") + "。"
        }
        val tail = buildString {
            if (!tasksOnly && entry.highlightQuote.isNotBlank()) {
                val q = entry.highlightQuote.trim().trim('“', '”', '"')
                if ("早睡" in q || "早点睡" in q) {
                    append(" 你还说想早睡，我记在小本本里啦，明天一定温柔提醒你哦～")
                } else if ("累" in q) {
                    append(" 听得出你今天有点辛苦，好好伸个懒腰休息一下吧～")
                } else {
                    append(" 我记住了你说过的「$q」。")
                }
            }
            if (entry.manualNotes.isNotEmpty()) {
                append(" 补充记忆：${entry.manualNotes.last()}。")
            }
        }
        return (sentence1 + tail).trim()
    }

    /** 供「主动关心」早间 7–9 点拼接昨日记忆 */
    fun getYesterdayCareLine(context: Context): String? {
        ensureLoaded(context)
        val y = _entriesFlow.value.firstOrNull { it.date == yesterdayKey() }
            ?: _entriesFlow.value.firstOrNull { it.date != todayKey() }
            ?: return null
        val tasksOnly = tasksOnlyFlow.value
        if (!tasksOnly && y.highlightQuote.isNotBlank()) {
            val q = y.highlightQuote.trim().trim('“', '”', '"')
            return when {
                "早睡" in q || "早点睡" in q -> "昨天你说想早睡，今晚记得早点休息哦"
                "累" in q -> "昨天你有点累，今天记得多喝水多放松呀"
                else -> "昨天你说过“$q”，今天也要顺顺利利哦"
            }
        }
        if (y.tasksTotal > 0) {
            return if (y.tasksDone >= y.tasksTotal) "昨天任务全通关啦，今天继续保持呀"
            else "昨天完成了${y.tasksDone}/${y.tasksTotal}个任务，今天也一起加油吧"
        }
        return null
    }

    fun getYesterdayOrLatest(context: Context): DailyMemory? {
        ensureLoaded(context)
        return _entriesFlow.value.firstOrNull { it.date == yesterdayKey() }
            ?: _entriesFlow.value.firstOrNull()
    }

    fun findByQuery(context: Context, query: String): List<DailyMemory> {
        ensureLoaded(context)
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return _entriesFlow.value.take(5)
        if ("昨天" in q) {
            return _entriesFlow.value.filter { it.date == yesterdayKey() }.ifEmpty { _entriesFlow.value.take(1) }
        }
        if ("今天" in q) {
            return _entriesFlow.value.filter { it.date == todayKey() }.ifEmpty { _entriesFlow.value.take(1) }
        }
        return _entriesFlow.value.filter { e ->
            e.date.contains(q) ||
                e.summary.lowercase(Locale.getDefault()).contains(q) ||
                e.highlightQuote.lowercase(Locale.getDefault()).contains(q) ||
                e.manualNotes.any { it.lowercase(Locale.getDefault()).contains(q) } ||
                e.trackCounts.keys.any { it.lowercase(Locale.getDefault()).contains(q) } ||
                e.literacyChars.any { it.contains(q) }
        }.take(5)
    }

    fun formatForSpeech(entry: DailyMemory, tasksOnly: Boolean): String {
        val text = if (entry.summary.isNotBlank()) entry.summary else distillSummary(entry, tasksOnly)
        return "${entry.date}，${entry.role}的本地记忆。$text"
    }

    /** 导出全部本地记忆 JSON 到用户选定的 SAF 文档 Uri（可直接选外置 SD 卡顶层目录） */
    fun exportBackupToUri(context: Context, uri: Uri): Result<Int> = runCatching {
        ensureLoaded(context)
        val entries = _entriesFlow.value
        val json = serializeEntries(entries)
        val out = context.contentResolver.openOutputStream(uri)
            ?: error("无法写入所选位置")
        out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        entries.size
    }

    /** 从备份 JSON 恢复/合并到本地记忆（同日保留更新时间戳更大的一条，避免覆盖新记录） */
    fun importBackupFromUri(context: Context, uri: Uri): Result<Int> = runCatching {
        ensureLoaded(context)
        val input = context.contentResolver.openInputStream(uri)
            ?: error("无法读取备份文件")
        val raw = input.use { it.bufferedReader(Charsets.UTF_8).readText() }
        val incoming = parseEntries(raw)
        if (incoming.isEmpty()) error("备份文件里没有有效的记忆记录")
        val merged = _entriesFlow.value.associateBy { it.date }.toMutableMap()
        incoming.forEach { item ->
            val existing = merged[item.date]
            if (existing == null || item.updatedAtMs >= existing.updatedAtMs) {
                merged[item.date] = item
            }
        }
        persist(context, merged.values.toList())
        incoming.size
    }

    /** 生成用于系统分享的可读文本 */
    fun buildShareText(context: Context): String {
        ensureLoaded(context)
        val list = _entriesFlow.value
        if (list.isEmpty()) return "暂无本地记忆。"
        val tasksOnly = tasksOnlyFlow.value
        return buildString {
            appendLine("📖 小智本地记忆（共 ${list.size} 条）")
            appendLine()
            list.take(30).forEach { e ->
                appendLine("【${e.date}】${e.role}${if (e.weather.isNotBlank()) " · ${e.weather}" else ""} · 任务 ${e.tasksDone}/${e.tasksTotal}")
                appendLine(e.summary.ifBlank { distillSummary(e, tasksOnly) })
                if (!tasksOnly && e.highlightQuote.isNotBlank()) {
                    appendLine("摘录：「${e.highlightQuote}」")
                }
                appendLine()
            }
        }.trim()
    }
}
