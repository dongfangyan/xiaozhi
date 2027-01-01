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
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.SceneAutoDetector

class XiaozhiWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE_MUSIC = "info.dourok.voicebot.widget.ACTION_TOGGLE_MUSIC"
        const val EXTRA_SHORTCUT_TARGET = "shortcut_target"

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

            val isPlaying = LocalMusicPlayer.stateFlow.value.isPlaying
            views.setTextViewText(R.id.widget_btn_music, if (isPlaying) "⏸ 暂停" else "♪ 放歌")

            views.setOnClickPendingIntent(R.id.widget_root, pendingLaunch(context, 100, "voice"))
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
        if (intent.action == ACTION_TOGGLE_MUSIC) {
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
    }
}
