package info.dourok.voicebot.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import info.dourok.voicebot.ir.IrDeviceStore
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.LiteracyState
import info.dourok.voicebot.ui.SceneAutoDetector
import info.dourok.voicebot.widget.XiaozhiWidgetProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OfflineCmdResult(
    val handled: Boolean,
    val reply: String,
    val speak: Boolean = true
)

/**
 * 纯离线本地指令引擎（同时服务于 Vosk 离线语音识别 与 断网文字输入）
 * 零网络依赖，覆盖：报时/电量、本地音乐、红外家电、联动模式、倒计时、识字卡片、音量/亮度、场景、息屏。
 */
object OfflineCommandEngine {

    private fun normalize(raw: String): String {
        return raw.replace(Regex("\\s+"), "")
            .replace("，", "")
            .replace("。", "")
            .replace("！", "")
            .replace("？", "")
            .replace(",", "")
            .replace(".", "")
            .lowercase(Locale.getDefault())
            .trim()
    }

    private fun parseChineseNumber(raw: String): Int? {
        raw.toIntOrNull()?.let { return it }
        val digits = mapOf(
            '零' to 0, '一' to 1, '二' to 2, '两' to 2, '三' to 3, '四' to 4,
            '五' to 5, '六' to 6, '七' to 7, '八' to 8, '九' to 9
        )
        if (raw.isEmpty()) return null
        if (raw == "半") return 0
        if (raw == "十") return 10
        val tenIdx = raw.indexOf('十')
        if (tenIdx >= 0) {
            val tens = if (tenIdx == 0) 1 else (digits[raw[tenIdx - 1]] ?: return null)
            val ones = if (tenIdx == raw.lastIndex) 0 else (digits[raw[tenIdx + 1]] ?: return null)
            return tens * 10 + ones
        }
        return if (raw.length == 1) digits[raw[0]] else null
    }

    fun getTimeAnnouncement(context: Context): String {
        val now = Date()
        val timeFmt = SimpleDateFormat("H点m分", Locale.CHINESE)
        val dateFmt = SimpleDateFormat("M月d日EEEE", Locale.CHINESE)
        val battery = readBatteryPct(context)
        val batText = if (battery >= 0) "，平板电量百分之$battery" else ""
        return "现在是${dateFmt.format(now)}，${timeFmt.format(now)}$batText"
    }

    private fun readBatteryPct(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (level >= 0 && scale > 0) level * 100 / scale else -1
    }

    fun execute(context: Context, input: String): OfflineCmdResult {
        val t = normalize(input)
        if (t.isEmpty()) return OfflineCmdResult(false, "")

        // 1. 报时 / 时间
        if (listOf("几点", "时间", "报时", "几号", "星期几").any { it in t }) {
            return OfflineCmdResult(true, getTimeAnnouncement(context))
        }

        // 2. 电量
        if (listOf("电量", "多少电", "有电吗", "剩余电").any { it in t }) {
            val pct = readBatteryPct(context)
            return OfflineCmdResult(true, if (pct >= 0) "当前平板电量百分之$pct" else "暂时读不到电量信息")
        }

        // 3. 联动模式
        if (listOf("晚安模式", "晚安").any { it in t }) {
            val (msg, _) = RoutineManager.runRoutine(context, "goodnight")
            return OfflineCmdResult(true, msg)
        }
        if (listOf("出门模式", "离家模式").any { it in t }) {
            val (msg, _) = RoutineManager.runRoutine(context, "leave_home")
            return OfflineCmdResult(true, msg)
        }
        if (listOf("学习模式", "专注模式", "番茄钟").any { it in t }) {
            val (msg, _) = RoutineManager.runRoutine(context, "study_mode")
            return OfflineCmdResult(true, msg)
        }
        if (listOf("早安模式", "早安").any { it in t }) {
            val (msg, _) = RoutineManager.runRoutine(context, "wake_up")
            return OfflineCmdResult(true, msg)
        }

        // 4. 倒计时
        if (listOf("取消倒计时", "停止倒计时", "关闭倒计时", "取消闹钟").any { it in t }) {
            return OfflineCmdResult(true, TimerManager.cancel())
        }
        if ("倒计时" in t || "提醒我" in t || "定时" in t) {
            val minMatch = Regex("([0-9一二两三四五六七八九十]+)分钟").find(t)
            val secMatch = Regex("([0-9一二两三四五六七八九十]+)秒").find(t)
            val mins = minMatch?.groupValues?.get(1)?.let(::parseChineseNumber) ?: 0
            val secs = secMatch?.groupValues?.get(1)?.let(::parseChineseNumber) ?: 0
            val total = mins * 60 + secs
            if (total > 0) {
                val label = when {
                    "做饭" in t || "煮" in t || "炖" in t -> "做饭"
                    "学习" in t || "番茄" in t -> "学习"
                    "午睡" in t || "睡" in t -> "午睡"
                    else -> "倒计时"
                }
                return OfflineCmdResult(true, TimerManager.startTimer(context, total, label))
            }
            return OfflineCmdResult(true, TimerManager.statusText())
        }

        // 5. 本地音乐控制
        if (listOf("下一首", "切歌", "换一首").any { it in t }) {
            val msg = LocalMusicPlayer.next(context).getOrElse { it.message ?: "切换失败" }
            return OfflineCmdResult(true, msg)
        }
        if (listOf("上一首").any { it in t }) {
            val msg = LocalMusicPlayer.previous(context).getOrElse { it.message ?: "切换失败" }
            return OfflineCmdResult(true, msg)
        }
        if (listOf("暂停音乐", "暂停播放", "暂停", "别放了", "停止音乐", "停止播放").any { it in t }) {
            val msg = if ("停止" in t || "别放" in t) LocalMusicPlayer.stop() else LocalMusicPlayer.pause()
            return OfflineCmdResult(true, msg)
        }
        if (listOf("继续播放", "继续放歌", "继续听").any { it in t }) {
            return OfflineCmdResult(true, LocalMusicPlayer.resume())
        }
        if (listOf("放歌", "放首歌", "来首歌", "听歌", "播放音乐", "听音乐", "随机放歌").any { it in t }) {
            val msg = LocalMusicPlayer.playByQuery(context, "随机").getOrElse { it.message ?: "未找到本地歌曲" }
            return OfflineCmdResult(true, msg)
        }

        // 6. 红外家电控制（空调 / 电视 / 风扇）
        if ("空调" in t || "电视" in t || "风扇" in t) {
            val devices = IrDeviceStore.loadDevices(context)
            if (devices.isEmpty()) {
                return OfflineCmdResult(true, "还没有配对红外家电，请先点顶部「遥控」添加设备")
            }
            val type = when {
                "空调" in t -> "AC"
                "电视" in t -> "TV"
                else -> "FAN"
            }
            val target = devices.firstOrNull { it.type == type } ?: devices.first()
            val tempMatch = Regex("([0-9一二两三四五六七八九十]+)度").find(t)
            val temp = tempMatch?.groupValues?.get(1)?.let(::parseChineseNumber)?.coerceIn(16, 30)
            val action = when {
                listOf("关", "停", "闭").any { it in t } -> "off"
                temp != null -> "set_temp"
                else -> "on"
            }
            val mode = when {
                "制热" in t -> "heat"
                "除湿" in t -> "dry"
                "送风" in t -> "fan"
                "自动" in t -> "auto"
                else -> "cool"
            }
            val msg = IrDeviceStore.executeAction(context, target, action, temp = temp, mode = mode)
                .getOrElse { "红外控制失败：${it.message}" }
            return OfflineCmdResult(true, msg)
        }

        // 7. 宝宝识字卡片
        if (listOf("关闭识字", "退出识字").any { it in t }) {
            LiteracyState.openFlow.value = false
            return OfflineCmdResult(true, "已关闭宝宝识字卡片")
        }
        if (listOf("识字", "认字", "卡片").any { it in t }) {
            val cat = when {
                "动物" in t -> "动物"
                "水果" in t -> "水果"
                "自然" in t -> "自然"
                "身体" in t -> "身体"
                "家人" in t -> "家人"
                "数字" in t -> "数字"
                else -> "全部"
            }
            LiteracyState.selectedCategoryFlow.value = cat
            LiteracyState.openFlow.value = true
            return OfflineCmdResult(true, "已打开宝宝识字大卡片")
        }

        // 8. 音量与亮度
        if (listOf("静音").any { it in t }) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            return OfflineCmdResult(true, "已静音")
        }
        if (listOf("声音大", "音量大", "大声一点").any { it in t }) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val next = (am.getStreamVolume(AudioManager.STREAM_MUSIC) + (max / 6).coerceAtLeast(1)).coerceAtMost(max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
            return OfflineCmdResult(true, "已调大音量")
        }
        if (listOf("声音小", "音量小", "小声一点").any { it in t }) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val next = (am.getStreamVolume(AudioManager.STREAM_MUSIC) - (max / 6).coerceAtLeast(1)).coerceAtLeast(0)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
            return OfflineCmdResult(true, "已调小音量")
        }
        if (listOf("暗一点", "调暗", "太亮").any { it in t }) {
            val cur = DevicePowerController.brightnessOverrideFlow.value ?: 0.5f
            DevicePowerController.brightnessOverrideFlow.value = (cur - 0.2f).coerceAtLeast(0.08f)
            return OfflineCmdResult(true, "已调暗屏幕")
        }
        if (listOf("亮一点", "调亮", "太暗").any { it in t }) {
            val cur = DevicePowerController.brightnessOverrideFlow.value ?: 0.5f
            DevicePowerController.screenSleepFlow.value = false
            DevicePowerController.brightnessOverrideFlow.value = (cur + 0.2f).coerceAtMost(1.0f)
            return OfflineCmdResult(true, "已调亮屏幕")
        }

        // 9. 息屏 / 唤醒 / 关机
        if (listOf("息屏", "关屏", "锁屏", "休眠").any { it in t }) {
            val (msg, _) = DevicePowerController.execute(context, "screen_off", false)
            return OfflineCmdResult(true, msg)
        }
        if (listOf("亮屏", "恢复常亮", "取消息屏").any { it in t }) {
            val (msg, _) = DevicePowerController.execute(context, "wake", false)
            return OfflineCmdResult(true, msg)
        }
        if (listOf("关机").any { it in t }) {
            val (msg, _) = DevicePowerController.execute(context, "shutdown", "确认" in t)
            return OfflineCmdResult(true, msg)
        }

        // 9.5 每日任务（查询 / 打卡 / 开始专注）
        if (listOf("今日任务", "有什么任务", "任务进度", "打开任务", "看看任务").any { it in t }) {
            DailyTaskManager.ensureLoaded(context)
            val snap = DailyTaskManager.snapshot(context)
            DailyTaskManager.panelOpenFlow.value = true
            val next = snap.nextTask?.let { "，下一个是${it.name}" } ?: if (snap.totalCount > 0) "，已全部完成！" else ""
            return OfflineCmdResult(true, "今日任务已完成${snap.doneCount}项，共${snap.totalCount}项$next")
        }
        if (listOf("完成任务", "打勾", "打卡").any { it in t }) {
            val kw = t.replace(Regex("^(把|将)?"), "")
                .replace(Regex("(完成任务|打个勾|打勾|打卡|已完成|完成)"), "")
                .trim()
            val task = if (kw.isNotEmpty()) DailyTaskManager.findTaskByQuery(context, kw) else DailyTaskManager.snapshot(context).nextTask
            if (task != null) {
                val allDone = DailyTaskManager.setDone(context, task.id, true)
                XiaozhiWidgetProvider.refreshAll(context)
                if (allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
                return OfflineCmdResult(true, "已将${task.name}标记为完成${if (allDone) "，今日任务全部完成！" else ""}")
            }
            return OfflineCmdResult(true, "没有找到匹配的任务，请打开今日任务面板查看")
        }
        if ("开始任务" in t) {
            val kw = t.substringAfter("开始任务").trim()
            DailyTaskManager.ensureLoaded(context)
            val task = if (kw.isNotEmpty()) DailyTaskManager.findTaskByQuery(context, kw) else DailyTaskManager.snapshot(context).nextTask
            if (task != null) {
                DailyTaskManager.runningTaskIdFlow.value = task.id
                val msg = TimerManager.startTimer(context, task.minutes * 60, task.name)
                XiaozhiWidgetProvider.refreshAll(context)
                return OfflineCmdResult(true, "开始${task.name}，$msg")
            }
            return OfflineCmdResult(true, "今天没有未完成的待办任务")
        }

        // 9.8 本地记忆（查询昨天 / 打开面板 / 补记一句）
        if (listOf("昨天干了什么", "昨天做了什么", "昨天怎么样", "读昨天", "昨天记忆").any { it in t }) {
            val hits = LocalMemoryManager.findByQuery(context, "昨天")
            LocalMemoryManager.panelOpenFlow.value = true
            return if (hits.isEmpty()) {
                OfflineCmdResult(true, "本地记忆里还没有昨天的记录，今天开始我会帮你记下来")
            } else {
                OfflineCmdResult(true, LocalMemoryManager.formatForSpeech(hits.first(), LocalMemoryManager.tasksOnlyFlow.value))
            }
        }
        if (listOf("本地记忆", "打开记忆", "看看记忆", "打开日记").any { it in t }) {
            LocalMemoryManager.ensureLoaded(context)
            LocalMemoryManager.panelOpenFlow.value = true
            val count = LocalMemoryManager.entriesFlow.value.size
            return OfflineCmdResult(true, "已打开本地记忆，共${count}条记录")
        }
        if (t.startsWith("记一下") || t.startsWith("帮我记一下")) {
            val note = t.removePrefix("帮我记一下").removePrefix("记一下").trim()
            if (note.isNotEmpty()) {
                LocalMemoryManager.addManualNote(context, note)
                return OfflineCmdResult(true, "好呀，已存到平板本地记忆：$note")
            }
        }

        // 9.9 定点闹钟查询
        if (listOf("有哪些闹钟", "查看闹钟", "闹钟列表", "几个闹钟").any { it in t }) {
            DailyAlarmManager.ensureLoaded(context)
            val enabled = DailyAlarmManager.alarmsFlow.value.filter { it.enabled }
            return if (enabled.isEmpty()) {
                OfflineCmdResult(true, "当前没有开启中的定点闹钟")
            } else {
                val summary = enabled.joinToString("，") { "${it.formattedTime()}${it.label}" }
                OfflineCmdResult(true, "已开启${enabled.size}个闹钟：$summary")
            }
        }

        // 10. 场景切换
        if (SceneAutoDetector.isResetToAutoCommand(t)) {
            SceneAutoDetector.setMcpScene(null)
            return OfflineCmdResult(true, "已恢复自动场景")
        }
        SceneAutoDetector.detectSceneFromText(t)?.let { sc ->
            if (sc.scene != null) {
                SceneAutoDetector.setMcpScene(sc.scene, sc.reason ?: "离线")
                return OfflineCmdResult(true, "已切换到${sc.reason ?: sc.scene}场景")
            }
        }

        return OfflineCmdResult(false, "")
    }
}
