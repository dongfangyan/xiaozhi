package info.dourok.voicebot.ui

import android.icu.util.ChineseCalendar
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar

data class AutoSceneInfo(
    val scene: String?,
    val reason: String? = null
)

data class WeatherSnapshot(
    val scene: String?,
    val label: String,
    val tempC: String,
    val area: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

object SceneAutoDetector {
    private const val TAG = "SceneAutoDetector"

    val VALID_SCENES = setOf(
        "snow", "rain", "newyear", "office", "sunny", "study",
        "birthday", "night", "sport", "cooking", "travel", "music"
    )

    /** 语音/MCP 主动指定的临时场景覆盖（null 表示交回自动检测） */
    val mcpOverrideSceneFlow = MutableStateFlow<AutoSceneInfo?>(null)

    fun setMcpScene(scene: String?, reason: String? = null) {
        val norm = scene?.lowercase()?.trim()
        if (norm.isNullOrEmpty() || norm == "auto" || norm == "自动" || norm == "none") {
            mcpOverrideSceneFlow.value = null
        } else if (norm in VALID_SCENES) {
            mcpOverrideSceneFlow.value = AutoSceneInfo(norm, reason ?: "语音")
        }
    }

    /**
     * 按当前公历 + 农历自动识别节日场景（100% 离线，实时生效）
     */
    fun detectFestivalScene(
        cal: Calendar = Calendar.getInstance(),
        birthdayMonth: Int = -1,
        birthdayDay: Int = -1
    ): AutoSceneInfo? {
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val day = cal.get(Calendar.DAY_OF_MONTH)

        // 用户生日
        if (birthdayMonth == month && birthdayDay == day) {
            return AutoSceneInfo("birthday", "生日")
        }

        // 公历节日
        when {
            month == 1 && day in 1..3 -> return AutoSceneInfo("newyear", "元旦")
            month == 12 && day == 31 -> return AutoSceneInfo("newyear", "跨年")
            month == 10 && day in 1..7 -> return AutoSceneInfo("newyear", "国庆")
            month == 12 && day in 24..25 -> return AutoSceneInfo("snow", "圣诞")
        }

        // 农历春节 & 元宵（除夕到正月十五）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                val lunar = ChineseCalendar()
                lunar.timeInMillis = cal.timeInMillis
                val lMonth = lunar.get(ChineseCalendar.MONTH) + 1 // 1..12
                val lDay = lunar.get(ChineseCalendar.DAY_OF_MONTH)
                val isLeap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
                if (!isLeap) {
                    if (lMonth == 1 && lDay in 1..7) return AutoSceneInfo("newyear", "春节")
                    if (lMonth == 1 && lDay in 14..15) return AutoSceneInfo("newyear", "元宵")
                    if (lMonth == 12 && lDay >= 29) {
                        // 简单检查明天是不是正月初一（除夕）
                        val tomorrow = ChineseCalendar()
                        tomorrow.timeInMillis = cal.timeInMillis + 24L * 3600L * 1000L
                        if (tomorrow.get(ChineseCalendar.MONTH) == 0 &&
                            tomorrow.get(ChineseCalendar.DAY_OF_MONTH) == 1
                        ) {
                            return AutoSceneInfo("newyear", "除夕")
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * 按当前时间识别夜晚场景
     */
    fun detectTimeScene(cal: Calendar = Calendar.getInstance()): AutoSceneInfo? {
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (minutes >= 21 * 60 + 30 || minutes < 6 * 60 + 30) {
            AutoSceneInfo("night", "夜晚")
        } else {
            null
        }
    }

    /**
     * 从对话文本中智能识别临时氛围场景（仅在自动模式下短暂生效）
     */
    fun detectSceneFromText(text: String): AutoSceneInfo? {
        val t = text.lowercase()
        return when {
            listOf("生日快乐", "过生日", "生日蛋糕").any { it in t } -> AutoSceneInfo("birthday", "生日")
            listOf("新年快乐", "元旦快乐", "春节快乐", "除夕快乐", "过年好", "恭喜发财").any { it in t } -> AutoSceneInfo("newyear", "新年")
            listOf("下雪了", "正在下雪", "飘雪", "堆雪人", "暴雪", "小雪", "大雪").any { it in t } -> AutoSceneInfo("snow", "下雪")
            listOf("下雨了", "正在下雨", "阵雨", "暴雨", "雷阵雨", "毛毛雨", "带伞").any { it in t } -> AutoSceneInfo("rain", "下雨")
            listOf("大晴天", "晴空万里", "阳光明媚", "出太阳了").any { it in t } -> AutoSceneInfo("sunny", "晴天")
            listOf("做饭", "炒菜", "煮面", "火锅", "烧饭").any { it in t } -> AutoSceneInfo("cooking", "做饭")
            listOf("跑步", "锻炼", "健身", "做运动", "瑜伽").any { it in t } -> AutoSceneInfo("sport", "运动")
            listOf("旅游", "旅行", "去度假", "坐飞机", "坐高铁").any { it in t } -> AutoSceneInfo("travel", "旅行")
            listOf("写作业", "去学习", "刷题", "复习", "看书").any { it in t } -> AutoSceneInfo("study", "学习")
            listOf("上班了", "去办公", "加班", "开会").any { it in t } -> AutoSceneInfo("office", "办公")
            listOf("晚安", "快睡觉", "去睡觉", "做个好梦").any { it in t } -> AutoSceneInfo("night", "晚安")
            else -> null
        }
    }

    /**
     * 免费无 Key 获取实时天气（wttr.in 自动按 IP 或指定城市）
     */
    suspend fun fetchWeather(city: String = ""): WeatherSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val encodedCity = if (city.isNotBlank()) URLEncoder.encode(city.trim(), "UTF-8") else ""
            val urlStr = if (encodedCity.isNotEmpty()) {
                "https://wttr.in/$encodedCity?format=j1"
            } else {
                "https://wttr.in/?format=j1"
            }
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "curl/8.0")
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val cur = root.optJSONArray("current_condition")?.optJSONObject(0) ?: return@runCatching null
                val code = cur.optString("weatherCode").toIntOrNull() ?: 0
                val tempC = cur.optString("temp_C", "")
                val desc = cur.optJSONArray("weatherDesc")?.optJSONObject(0)?.optString("value").orEmpty()
                val area = root.optJSONArray("nearest_area")
                    ?.optJSONObject(0)
                    ?.optJSONArray("areaName")
                    ?.optJSONObject(0)
                    ?.optString("value")
                    .orEmpty()

                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val isDay = hour in 7..17
                val mappedScene = mapWeatherCodeToScene(code, desc, isDay)
                val label = when (mappedScene) {
                    "snow" -> "下雪"
                    "rain" -> "下雨"
                    "sunny" -> "晴天"
                    else -> desc.ifBlank { "多云" }
                }
                Log.i(TAG, "Weather updated: area=$area code=$code temp=${tempC}C desc=$desc -> scene=$mappedScene")
                WeatherSnapshot(
                    scene = mappedScene,
                    label = label,
                    tempC = tempC,
                    area = area
                )
            } finally {
                conn.disconnect()
            }
        }.onFailure {
            Log.w(TAG, "Weather fetch skipped: ${it.message}")
        }.getOrNull()
    }

    private fun mapWeatherCodeToScene(code: Int, desc: String, isDay: Boolean): String? {
        val snowCodes = setOf(
            179, 182, 185, 227, 230, 281, 284, 317, 320, 323, 326, 329,
            332, 335, 338, 350, 362, 365, 368, 371, 374, 377, 392, 395
        )
        val rainCodes = setOf(
            176, 200, 263, 266, 293, 296, 299, 302, 305, 308, 311, 314,
            353, 356, 359, 386, 389
        )
        val d = desc.lowercase()
        return when {
            code in snowCodes || "snow" in d || "sleet" in d || "blizzard" in d -> "snow"
            code in rainCodes || "rain" in d || "drizzle" in d || "shower" in d || "thunder" in d -> "rain"
            (code == 113 || "sunny" in d || "clear" in d) && isDay -> "sunny"
            else -> null
        }
    }
}
