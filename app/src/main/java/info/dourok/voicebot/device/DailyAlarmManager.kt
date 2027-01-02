package info.dourok.voicebot.device

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import info.dourok.voicebot.ui.SceneAutoDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class DailyAlarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean = true,
    /** "daily" | "weekday" | "once" */
    val repeat: String = "daily",
    val scene: String? = null,
    val lastTriggeredDate: String = ""
) {
    fun formattedTime(): String = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    fun repeatLabel(): String = when (repeat) {
        "weekday" -> "工作日"
        "once" -> "一次"
        else -> "每天"
    }
}

/**
 * 定点闹钟 / 固定日程提醒（存 app_prefs JSON）：
 * - 支持「每天 / 工作日 / 一次」三种重复模式
 * - 到点自动唤醒息屏、切换对应场景、播放本地 TTS 语音播报、响铃震动并弹出闹钟卡片
 * - 支持「稍后 5 分钟」（复用 TimerManager）与「知道了」一键关闭
 */
object DailyAlarmManager {
    private const val TAG = "DailyAlarmManager"
    private const val PREFS = "app_prefs"
    private const val KEY_ALARMS = "daily_alarms_json"
    private const val KEY_SEEDED = "daily_alarms_seeded"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var alarmJob: Job? = null
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    private val _alarmsFlow = MutableStateFlow<List<DailyAlarm>>(emptyList())
    val alarmsFlow: StateFlow<List<DailyAlarm>> = _alarmsFlow

    /** 正在响铃/提醒中的闹钟（UI 据此弹出全屏毛玻璃闹钟卡片） */
    val activeAlertFlow = MutableStateFlow<DailyAlarm?>(null)

    @Volatile
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun todayKey(cal: Calendar = Calendar.getInstance()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

    fun inferScene(label: String): String? = when {
        listOf("起床", "早安", "上学", "出门").any { it in label } -> "sunny"
        listOf("刷牙", "早睡", "睡觉", "晚安", "午睡").any { it in label } -> "night"
        listOf("接娃", "接宝宝", "放学", "通勤").any { it in label } -> "travel"
        listOf("学习", "作业", "阅读", "复习", "背单词").any { it in label } -> "study"
        listOf("做饭", "吃饭", "喝水", "午饭", "晚饭", "早饭").any { it in label } -> "cooking"
        listOf("运动", "跑步", "锻炼", "散步").any { it in label } -> "sport"
        else -> null
    }

    private fun defaultAlarms(): List<DailyAlarm> = listOf(
        DailyAlarm(UUID.randomUUID().toString(), 7, 30, "起床", enabled = false, repeat = "daily", scene = "sunny"),
        DailyAlarm(UUID.randomUUID().toString(), 18, 0, "接娃", enabled = false, repeat = "weekday", scene = "travel"),
        DailyAlarm(UUID.randomUUID().toString(), 21, 30, "刷牙早睡", enabled = false, repeat = "daily", scene = "night")
    )

    private fun parseAlarms(raw: String?): List<DailyAlarm> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val label = o.optString("label").trim().ifBlank { "闹钟提醒" }
                DailyAlarm(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    hour = o.optInt("hour", 8).coerceIn(0, 23),
                    minute = o.optInt("minute", 0).coerceIn(0, 59),
                    label = label.take(20),
                    enabled = o.optBoolean("enabled", true),
                    repeat = o.optString("repeat", "daily").takeIf { it in setOf("daily", "weekday", "once") } ?: "daily",
                    scene = o.optString("scene", "").takeIf { it.isNotBlank() } ?: inferScene(label),
                    lastTriggeredDate = o.optString("lastTriggeredDate", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeAlarms(list: List<DailyAlarm>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("hour", a.hour)
                    .put("minute", a.minute)
                    .put("label", a.label)
                    .put("enabled", a.enabled)
                    .put("repeat", a.repeat)
                    .put("scene", a.scene ?: "")
                    .put("lastTriggeredDate", a.lastTriggeredDate)
            )
        }
        return arr.toString()
    }

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        val sp = prefs(context)
        val list = if (!sp.getBoolean(KEY_SEEDED, false)) {
            val seed = defaultAlarms()
            sp.edit()
                .putBoolean(KEY_SEEDED, true)
                .putString(KEY_ALARMS, serializeAlarms(seed))
                .apply()
            seed
        } else {
            parseAlarms(sp.getString(KEY_ALARMS, null))
        }
        _alarmsFlow.value = list.sortedWith(compareBy({ it.hour }, { it.minute }))
        loaded = true
    }

    @Synchronized
    private fun persist(context: Context, list: List<DailyAlarm>) {
        val sorted = list.sortedWith(compareBy({ it.hour }, { it.minute }))
        _alarmsFlow.value = sorted
        prefs(context).edit().putString(KEY_ALARMS, serializeAlarms(sorted)).apply()
    }

    fun addAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        label: String,
        repeat: String = "daily"
    ): DailyAlarm {
        ensureLoaded(context)
        val cleanLabel = label.trim().ifBlank { "日程提醒" }.take(20)
        val safeRepeat = repeat.takeIf { it in setOf("daily", "weekday", "once") } ?: "daily"
        val alarm = DailyAlarm(
            id = UUID.randomUUID().toString(),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = cleanLabel,
            enabled = true,
            repeat = safeRepeat,
            scene = inferScene(cleanLabel)
        )
        persist(context, _alarmsFlow.value + alarm)
        return alarm
    }

    fun toggleEnabled(context: Context, id: String, enabled: Boolean) {
        ensureLoaded(context)
        persist(context, _alarmsFlow.value.map {
            if (it.id == id) it.copy(enabled = enabled, lastTriggeredDate = if (enabled) "" else it.lastTriggeredDate) else it
        })
    }

    fun deleteAlarm(context: Context, id: String) {
        ensureLoaded(context)
        persist(context, _alarmsFlow.value.filterNot { it.id == id })
    }

    fun findByQuery(context: Context, query: String): DailyAlarm? {
        ensureLoaded(context)
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return null
        return _alarmsFlow.value.firstOrNull {
            it.label.lowercase(Locale.getDefault()).contains(q) || it.formattedTime().contains(q)
        }
    }

    /** 每秒由界面时钟协程调用，命中当前 HH:mm 即触发一次 */
    fun checkDueAlarms(context: Context) {
        ensureLoaded(context)
        val cal = Calendar.getInstance()
        val nowHour = cal.get(Calendar.HOUR_OF_DAY)
        val nowMin = cal.get(Calendar.MINUTE)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val isWeekday = dow in Calendar.MONDAY..Calendar.FRIDAY
        val today = todayKey(cal)

        val current = _alarmsFlow.value
        val due = current.firstOrNull { a ->
            a.enabled &&
                a.hour == nowHour &&
                a.minute == nowMin &&
                a.lastTriggeredDate != today &&
                (a.repeat != "weekday" || isWeekday)
        } ?: return

        val updated = current.map { a ->
            if (a.id == due.id) {
                a.copy(
                    lastTriggeredDate = today,
                    enabled = if (a.repeat == "once") false else a.enabled
                )
            } else a
        }
        persist(context, updated)
        triggerAlarm(context.applicationContext, due)
    }

    private fun triggerAlarm(appCtx: Context, alarm: DailyAlarm) {
        Log.i(TAG, "Alarm triggered: ${alarm.formattedTime()} ${alarm.label}")
        // 1. 唤醒息屏并恢复亮度
        DevicePowerController.screenSleepFlow.value = false
        DevicePowerController.brightnessOverrideFlow.value = null
        // 2. 自动切换对应场景
        val scene = alarm.scene ?: inferScene(alarm.label)
        if (!scene.isNullOrBlank()) {
            SceneAutoDetector.setMcpScene(scene, alarm.label)
        }
        // 3. 弹出闹钟提醒卡片
        activeAlertFlow.value = alarm
        // 4. 本地 TTS 语音播报
        val speakText = "现在是${alarm.formattedTime()}，到时间${alarm.label}啦！"
        OfflineVoiceRecognizer.speakLocal(appCtx, speakText)
        // 5. 循环响铃震动（最多 90 秒）
        startRingLoop(appCtx)
    }

    fun dismissAlert() {
        stopRingLoop()
        activeAlertFlow.value = null
    }

    fun snoozeAlert(context: Context, minutes: Int = 5) {
        val cur = activeAlertFlow.value
        stopRingLoop()
        activeAlertFlow.value = null
        if (cur != null) {
            TimerManager.startTimer(context, minutes * 60, "${cur.label}（稍后）")
        }
    }

    private fun startRingLoop(context: Context) {
        stopRingLoop()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context, uri)
        }.onFailure { Log.w(TAG, "Ringtone error", it) }
        vibrator = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
        alarmJob = scope.launch {
            val deadline = System.currentTimeMillis() + 90_000L
            while (System.currentTimeMillis() < deadline) {
                runCatching { if (ringtone?.isPlaying != true) ringtone?.play() }
                runCatching {
                    val v = vibrator
                    if (v != null && v.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            v.vibrate(VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            v.vibrate(450L)
                        }
                    }
                }
                delay(2200L)
            }
            stopRingLoop()
        }
    }

    private fun stopRingLoop() {
        alarmJob?.cancel()
        alarmJob = null
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
