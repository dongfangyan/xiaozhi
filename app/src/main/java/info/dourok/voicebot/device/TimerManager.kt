package info.dourok.voicebot.device

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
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
import kotlinx.coroutines.launch

data class TimerState(
    val label: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val isFinished: Boolean = false
) {
    fun formattedRemaining(): String {
        val s = remainingSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec)
        else "%02d:%02d".format(m, sec)
    }
}

object TimerManager {
    private const val TAG = "TimerManager"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var alarmJob: Job? = null
    private var alarmRingtone: Ringtone? = null
    private var alarmVibrator: Vibrator? = null

    val timerFlow = MutableStateFlow<TimerState?>(null)

    fun startTimer(
        context: Context,
        totalSeconds: Int,
        label: String = "倒计时",
        scene: String? = null
    ): String {
        val clamped = totalSeconds.coerceIn(5, 12 * 3600)
        job?.cancel()
        stopAlarm()

        val inferredScene = scene?.lowercase()?.takeIf { it in SceneAutoDetector.VALID_SCENES }
            ?: when {
                listOf("做饭", "炒菜", "煮", "炖", "烤", "火锅", "泡面", "蒸").any { it in label } -> "cooking"
                listOf("番茄", "学习", "作业", "阅读", "复习", "刷题").any { it in label } -> "study"
                listOf("午睡", "睡觉", "小睡", "起床", "闹钟").any { it in label } -> "night"
                listOf("运动", "跑步", "锻炼", "瑜伽", "跳绳").any { it in label } -> "sport"
                else -> null
            }

        if (inferredScene != null) {
            SceneAutoDetector.setMcpScene(inferredScene, label)
        }

        timerFlow.value = TimerState(
            label = label,
            totalSeconds = clamped,
            remainingSeconds = clamped,
            isFinished = false
        )

        val appCtx = context.applicationContext
        val endElapsedMs = SystemClock.elapsedRealtime() + clamped * 1000L
        job = scope.launch {
            var lastShown = clamped
            while (true) {
                val remainMs = endElapsedMs - SystemClock.elapsedRealtime()
                val remainSec = ((remainMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                if (remainSec != lastShown) {
                    lastShown = remainSec
                    timerFlow.value = TimerState(
                        label = label,
                        totalSeconds = clamped,
                        remainingSeconds = remainSec,
                        isFinished = remainSec == 0
                    )
                }
                if (remainSec == 0) break
                delay(minOf(500L, remainMs.coerceAtLeast(100L)))
            }
            Log.i(TAG, "Timer finished: $label")
            // 到点自动唤醒极暗睡眠/息屏状态
            DevicePowerController.screenSleepFlow.value = false
            startAlarmLoop(appCtx)
            // 响铃/震动最多 2 分钟后自动停，但到点卡片保留，等用户点「知道了」再清
            delay(120_000L)
            stopAlarm()
        }

        val min = clamped / 60
        val sec = clamped % 60
        val durText = buildString {
            if (min > 0) append("${min}分钟")
            if (sec > 0 || min == 0) append("${sec}秒")
        }
        return "已设置「$label」倒计时 $durText${if (inferredScene != null) "，已同步切换到对应场景" else ""}"
    }

    fun cancel(): String {
        val prev = timerFlow.value
        stopAlarm()
        job?.cancel()
        job = null
        timerFlow.value = null
        DailyTaskManager.runningTaskIdFlow.value = null
        return if (prev != null) "已取消「${prev.label}」倒计时" else "当前没有正在运行的倒计时"
    }

    fun dismiss() {
        stopAlarm()
        job?.cancel()
        job = null
        timerFlow.value = null
        DailyTaskManager.runningTaskIdFlow.value = null
    }

    fun statusText(): String {
        val cur = timerFlow.value ?: return "当前没有正在运行的倒计时"
        return if (cur.isFinished) "「${cur.label}」时间到啦！"
        else "「${cur.label}」还剩 ${cur.formattedRemaining()}"
    }

    /** 到点循环响铃+轻震动，dismiss/cancel/新定时时立刻停。无震动器/无权限设备 runCatching 兼容。 */
    private fun startAlarmLoop(context: Context) {
        stopAlarm()
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            alarmRingtone = RingtoneManager.getRingtone(context, uri)
        }.onFailure { Log.w(TAG, "Failed to get ringtone", it) }
        alarmVibrator = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
        alarmJob = scope.launch {
            while (true) {
                runCatching {
                    if (alarmRingtone?.isPlaying != true) alarmRingtone?.play()
                }.onFailure { Log.w(TAG, "Failed to play alarm", it) }
                runCatching {
                    val vibrator = alarmVibrator
                    if (vibrator != null && vibrator.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator.vibrate(
                                VibrationEffect.createWaveform(longArrayOf(0, 350, 250, 350), -1)
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator.vibrate(longArrayOf(0, 350, 250, 350), -1)
                        }
                    }
                }.onFailure { Log.w(TAG, "Vibrate skipped", it) }
                delay(3_000L)
            }
        }
    }

    private fun stopAlarm() {
        alarmJob?.cancel()
        alarmJob = null
        runCatching { alarmRingtone?.stop() }
        alarmRingtone = null
        runCatching { alarmVibrator?.cancel() }
        alarmVibrator = null
    }
}
