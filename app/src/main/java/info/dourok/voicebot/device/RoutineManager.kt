package info.dourok.voicebot.device

import android.content.Context
import info.dourok.voicebot.ir.IrDeviceStore
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.SceneAutoDetector

/**
 * 一句话联动模式：将音乐、红外家电、主题场景、定时器与屏幕亮度/息屏串联起来
 */
object RoutineManager {
    fun runRoutine(context: Context, routineName: String, timerMinutes: Int? = null): Pair<String, Boolean> {
        val r = routineName.lowercase().trim()
        return when (r) {
            "goodnight", "night", "sleep", "晚安", "晚安模式", "睡觉模式" -> {
                val actions = mutableListOf<String>()
                // 1. 停止音乐
                runCatching {
                    if (LocalMusicPlayer.stateFlow.value.isPlaying) {
                        LocalMusicPlayer.pause()
                        actions.add("暂停音乐")
                    }
                }
                // 2. 关闭已保存的空调（如有）
                val acs = IrDeviceStore.loadDevices(context).filter { it.type == "AC" }
                acs.forEach { ac ->
                    if (IrDeviceStore.executeAction(context, ac, "off").isSuccess) {
                        actions.add("关闭「${ac.name}」")
                    }
                }
                // 3. 切到夜晚场景
                SceneAutoDetector.setMcpScene("night", "晚安模式")
                actions.add("切夜晚场景")
                // 4. 若指定定时则设好，否则直接调暗/息屏
                if (timerMinutes != null && timerMinutes > 0) {
                    TimerManager.startTimer(context, timerMinutes * 60, "晚安定时", "night")
                    actions.add("${timerMinutes}分钟定时")
                } else {
                    DevicePowerController.brightnessOverrideFlow.value = 0.08f
                    DevicePowerController.screenSleepFlow.value = true
                    actions.add("调暗省电")
                }
                ("晚安模式已开启：" + actions.joinToString("、") + "，祝你做个好梦！") to false
            }

            "leave_home", "away", "出门", "出门模式", "离家" -> {
                val actions = mutableListOf<String>()
                runCatching {
                    LocalMusicPlayer.stop()
                    actions.add("停止音乐")
                }
                val devices = IrDeviceStore.loadDevices(context)
                devices.forEach { dev ->
                    if (IrDeviceStore.executeAction(context, dev, "off").isSuccess) {
                        actions.add("关闭「${dev.name}」")
                    }
                }
                DevicePowerController.execute(context, "screen_off", false)
                actions.add("关闭常亮/锁屏")
                ("出门模式已执行：" + actions.joinToString("、")) to false
            }

            "study_mode", "study", "focus", "pomodoro", "学习", "学习模式", "番茄钟", "专注模式" -> {
                runCatching {
                    if (LocalMusicPlayer.stateFlow.value.isPlaying) LocalMusicPlayer.pause()
                }
                val mins = (timerMinutes ?: 25).coerceIn(1, 180)
                val msg = TimerManager.startTimer(context, mins * 60, "专注番茄钟", "study")
                "已开启学习专注模式（暂停音乐 + 切学习场景），$msg" to false
            }

            "cooking_mode", "cooking", "做饭", "做饭模式" -> {
                SceneAutoDetector.setMcpScene("cooking", "做饭模式")
                val extra = if (timerMinutes != null && timerMinutes > 0) {
                    "，" + TimerManager.startTimer(context, timerMinutes * 60, "做饭定时", "cooking")
                } else ""
                "已开启做饭模式（切厨房场景）$extra" to false
            }

            "wake_up", "morning", "早安", "早安模式", "起床" -> {
                DevicePowerController.screenSleepFlow.value = false
                DevicePowerController.brightnessOverrideFlow.value = null
                SceneAutoDetector.setMcpScene(null)
                "早安！已恢复屏幕常亮、默认亮度与自动场景，元气满满的一天开始啦！" to false
            }

            else -> "不支持的联动模式：$routineName（支持 goodnight/leave_home/study_mode/cooking_mode/wake_up）" to true
        }
    }
}
