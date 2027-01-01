package info.dourok.voicebot.device

import android.content.Context
import android.media.RingtoneManager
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

    val timerFlow = MutableStateFlow<TimerState?>(null)

    fun startTimer(
        context: Context,
        totalSeconds: Int,
        label: String = "倒计时",
        scene: String? = null
    ): String {
        val clamped = totalSeconds.coerceIn(5, 12 * 3600)
        job?.cancel()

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
        job = scope.launch {
            var left = clamped
            while (left > 0) {
                delay(1000L)
                left--
                timerFlow.value = TimerState(
                    label = label,
                    totalSeconds = clamped,
                    remainingSeconds = left,
                    isFinished = left == 0
                )
            }
            playAlarmChime(appCtx)
            Log.i(TAG, "Timer finished: $label")
            delay(30_000L)
            if (timerFlow.value?.isFinished == true && timerFlow.value?.label == label) {
                timerFlow.value = null
            }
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
        job?.cancel()
        job = null
        timerFlow.value = null
        return if (prev != null) "已取消「${prev.label}」倒计时" else "当前没有正在运行的倒计时"
    }

    fun dismiss() {
        job?.cancel()
        job = null
        timerFlow.value = null
    }

    fun statusText(): String {
        val cur = timerFlow.value ?: return "当前没有正在运行的倒计时"
        return if (cur.isFinished) "「${cur.label}」时间到啦！"
        else "「${cur.label}」还剩 ${cur.formattedRemaining()}"
    }

    private fun playAlarmChime(context: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.play()
        }.onFailure { Log.w(TAG, "Failed to play chime", it) }
    }
}
