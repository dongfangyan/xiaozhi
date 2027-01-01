package info.dourok.voicebot.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import info.dourok.voicebot.MainActivity
import info.dourok.voicebot.R
import info.dourok.voicebot.device.DailyTaskManager
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.SceneAutoDetector

class XiaozhiWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE_MUSIC = "info.dourok.voicebot.widget.ACTION_TOGGLE_MUSIC"
        const val ACTION_CYCLE_THEME = "info.dourok.voicebot.widget.ACTION_CYCLE_THEME"
        const val EXTRA_SHORTCUT_TARGET = "shortcut_target"

        private const val PREFS_NAME = "xiaozhi_widget"
        private const val KEY_THEME_INDEX = "theme_index"

        private data class WidgetTheme(
            val label: String,
            val bgRes: Int,
            val isDark: Boolean
        )

        private val THEMES = listOf(
            WidgetTheme("樱粉", R.drawable.widget_bg_sakura, false),
            WidgetTheme("蜜桃", R.drawable.widget_bg_peach, false),
            WidgetTheme("薄荷", R.drawable.widget_bg_mint, false),
            WidgetTheme("抹茶", R.drawable.widget_bg_matcha, false),
            WidgetTheme("晴空", R.drawable.widget_bg_sky, false),
            WidgetTheme("葡萄", R.drawable.widget_bg_grape, false),
            WidgetTheme("深色", R.drawable.widget_bg_dark, true)
        )

        private fun getThemeIndex(context: Context): Int {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getInt(KEY_THEME_INDEX, 0).coerceIn(0, THEMES.lastIndex)
        }

        private fun cycleTheme(context: Context): Int {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val next = (getThemeIndex(context) + 1) % THEMES.size
            prefs.edit().putInt(KEY_THEME_INDEX, next).apply()
            return next
        }

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, XiaozhiWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateOne(context, mgr, id)
                }
            }
        }

        private fun pendingLaunch(context: Context, requestCode: Int, target: String): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_SHORTCUT_TARGET, target)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getActivity(context, requestCode, intent, flags)
        }

        private fun pendingMusicToggle(context: Context): PendingIntent {
            val intent = Intent(context, XiaozhiWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_MUSIC
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(context, 102, intent, flags)
        }

        private fun pendingCycleTheme(context: Context): PendingIntent {
            val intent = Intent(context, XiaozhiWidgetProvider::class.java).apply {
                action = ACTION_CYCLE_THEME
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(context, 105, intent, flags)
        }

        private fun updateOne(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_xiaozhi)
            val weather = SceneAutoDetector.loadCachedWeather(context)
            if (weather != null) {
                val emoji = when (weather.scene) {
                    "snow" -> "❄️"
                    "rain" -> "🌧️"
                    "sunny" -> "☀️"
                    else -> "☁️"
                }
                val zhLabel = SceneAutoDetector.localizeWeatherLabel(0, weather.label, weather.scene)
                val zhArea = SceneAutoDetector.localizeAreaName(weather.area)
                val chipText = if (zhArea.isNotBlank()) "$emoji $zhArea·$zhLabel" else "$emoji $zhLabel"
                views.setTextViewText(R.id.widget_weather, chipText)
                views.setTextViewText(R.id.widget_temp, if (weather.tempC.isNotBlank()) "${weather.tempC}°" else "--°")
            } else {
                views.setTextViewText(R.id.widget_weather, "🌤 同步中")
                views.setTextViewText(R.id.widget_temp, "--°")
            }

            // 今日任务进度 + 下一个未完成任务
            val taskSnap = DailyTaskManager.snapshot(context)
            views.setTextViewText(
                R.id.widget_task_progress,
                "今日任务 ${taskSnap.doneCount}/${taskSnap.totalCount}" +
                    if (taskSnap.streakDays > 0) " 🔥${taskSnap.streakDays}天" else ""
            )
            views.setTextViewText(
                R.id.widget_task_next,
                when {
                    taskSnap.totalCount == 0 -> "点我添加任务"
                    taskSnap.nextTask != null -> "▶ 下一个：${taskSnap.nextTask.name}"
                    else -> "🎆 今日全部完成"
                }
            )
            views.setOnClickPendingIntent(R.id.widget_task_row, pendingLaunch(context, 105, "tasks"))

            val isPlaying = LocalMusicPlayer.stateFlow.value.isPlaying
            views.setTextViewText(R.id.widget_btn_music, if (isPlaying) "⏸ 暂停" else "♪ 放歌")

            val theme = THEMES[getThemeIndex(context)]
            val primaryColor = if (theme.isDark) 0xFFF5F0F2.toInt() else 0xFF4A3E48.toInt()
            val secondaryColor = if (theme.isDark) 0xCCCAC2C8.toInt() else 0xFF96828C.toInt()
            val chipTextColor = if (theme.isDark) 0xFFEFE8EC.toInt() else 0xFF8C7884.toInt()
            val divider1Color = if (theme.isDark) 0x3DFFFFFF.toInt() else 0x66E6BECD.toInt()
            val divider2Color = if (theme.isDark) 0x2EFFFFFF.toInt() else 0x4DE6C8D4.toInt()

            views.setInt(R.id.widget_root, "setBackgroundResource", theme.bgRes)
            views.setTextViewText(R.id.widget_brand, "小智AI · ${theme.label}")
            views.setTextColor(R.id.widget_brand, secondaryColor)
            views.setTextColor(R.id.widget_weather, chipTextColor)
            views.setTextColor(R.id.widget_temp, primaryColor)
            views.setTextColor(R.id.widget_clock, primaryColor)
            views.setTextColor(R.id.widget_date, secondaryColor)
            views.setTextColor(R.id.widget_btn_wake, primaryColor)
            views.setTextColor(R.id.widget_btn_music, primaryColor)
            views.setTextColor(R.id.widget_btn_literacy, primaryColor)
            views.setTextColor(R.id.widget_btn_ir, primaryColor)
            views.setTextColor(R.id.widget_task_progress, primaryColor)
            views.setTextColor(R.id.widget_task_next, secondaryColor)
            views.setInt(R.id.widget_divider_1, "setBackgroundColor", divider1Color)
            views.setInt(R.id.widget_divider_2, "setBackgroundColor", divider2Color)

            views.setOnClickPendingIntent(R.id.widget_root, pendingLaunch(context, 100, "voice"))
            views.setOnClickPendingIntent(R.id.widget_brand, pendingCycleTheme(context))
            views.setOnClickPendingIntent(R.id.widget_btn_wake, pendingLaunch(context, 101, "voice"))
            views.setOnClickPendingIntent(R.id.widget_btn_music, pendingMusicToggle(context))
            views.setOnClickPendingIntent(R.id.widget_btn_literacy, pendingLaunch(context, 103, "literacy"))
            views.setOnClickPendingIntent(R.id.widget_btn_ir, pendingLaunch(context, 104, "ir"))

            mgr.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateOne(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_MUSIC -> {
                val st = LocalMusicPlayer.stateFlow.value
                if (st.isPlaying) {
                    LocalMusicPlayer.pause()
                } else if (st.currentTrack != null) {
                    LocalMusicPlayer.resume()
                } else {
                    LocalMusicPlayer.playByQuery(context, "随机")
                }
                refreshAll(context)
            }
            ACTION_CYCLE_THEME -> {
                cycleTheme(context)
                refreshAll(context)
            }
        }
    }
}
