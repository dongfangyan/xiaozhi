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
    val reason: String? = null,
    val holdMs: Long = 5 * 60_000L
)

data class WeatherSnapshot(
    val scene: String?,
    val label: String,
    val tempC: String,
    val area: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val maxTempC: String = "",
    val minTempC: String = "",
    val humidity: String = ""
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
     * 判断文本是否明确要求退出手动/临时场景并恢复自动
     */
    fun isResetToAutoCommand(text: String): Boolean {
        val t = text.lowercase()
        return listOf(
            "恢复自动", "自动场景", "取消场景", "退出场景", "关闭场景",
            "回到默认", "恢复默认", "默认场景", "不要场景", "别显示场景"
        ).any { it in t }
    }

    /**
     * 从对话文本中智能识别场景意图（支持全部 12 种场景，覆盖口语化表达）
     * 返回 null 表示无明显场景意图
     */
    fun detectSceneFromText(text: String): AutoSceneInfo? {
        val t = text.lowercase().trim()
        if (t.isEmpty()) return null
        // 避免“没听清”之类无关回复误触发
        if (listOf("没听清", "再说一遍", "没有听懂", "听不懂").any { it in t }) return null

        return when {
            // 音乐 / 听歌（活动场景，保持 15 分钟）
            listOf(
                "听歌", "放歌", "放首歌", "放一首", "来首歌", "来一首", "播放音乐", "听音乐",
                "唱歌", "唱首歌", "唱一首", "音乐时间", "开始播放", "正在播放", "切歌", "下一首",
                "点歌", "儿歌", "这首歌", "想听"
            ).any { it in t } -> AutoSceneInfo("music", "听歌", holdMs = 15 * 60_000L)

            // 生日
            listOf(
                "生日快乐", "过生日", "生日蛋糕", "吹蜡烛", "今天我生日", "生日派对", "祝你生日"
            ).any { it in t } -> AutoSceneInfo("birthday", "生日", holdMs = 10 * 60_000L)

            // 新年 / 节日
            listOf(
                "新年快乐", "元旦快乐", "春节快乐", "除夕快乐", "过年好", "恭喜发财",
                "红包", "放烟花", "贴春联", "元宵快乐", "国庆快乐", "新年"
            ).any { it in t } -> AutoSceneInfo("newyear", "新年", holdMs = 10 * 60_000L)

            // 下雪
            listOf(
                "下雪", "飘雪", "雪花", "堆雪人", "暴雪", "小雪", "大雪", "雪景"
            ).any { it in t } -> AutoSceneInfo("snow", "下雪", holdMs = 6 * 60_000L)

            // 下雨
            listOf(
                "下雨", "阵雨", "暴雨", "雷阵雨", "毛毛雨", "小雨", "大雨", "带伞", "打伞", "雨天"
            ).any { it in t } -> AutoSceneInfo("rain", "下雨", holdMs = 6 * 60_000L)

            // 晴天
            listOf(
                "大晴天", "晴空万里", "阳光明媚", "出太阳", "天气真好", "好天气", "晴天"
            ).any { it in t } -> AutoSceneInfo("sunny", "晴天", holdMs = 6 * 60_000L)

            // 做饭 / 吃饭
            listOf(
                "做饭", "炒菜", "煮面", "做菜", "烧饭", "火锅", "进厨房", "去厨房", "煮饭", "煲汤", "烤肉"
            ).any { it in t } -> AutoSceneInfo("cooking", "做饭", holdMs = 15 * 60_000L)

            // 运动
            listOf(
                "跑步", "锻炼", "健身", "做运动", "去运动", "瑜伽", "哑铃", "跳绳", "骑车", "打球"
            ).any { it in t } -> AutoSceneInfo("sport", "运动", holdMs = 15 * 60_000L)

            // 旅行 / 出游
            listOf(
                "旅游", "旅行", "去度假", "出门玩", "出去玩", "坐飞机", "坐高铁", "自驾游", "景点", "出差"
            ).any { it in t } -> AutoSceneInfo("travel", "旅行", holdMs = 15 * 60_000L)

            // 学习
            listOf(
                "学习", "写作业", "刷题", "复习", "看书", "背书", "上课", "写论文", "考试", "读书"
            ).any { it in t } -> AutoSceneInfo("study", "学习", holdMs = 15 * 60_000L)

            // 办公 / 工作
            listOf(
                "上班", "办公", "加班", "开会", "写代码", "写报告", "工作", "打卡", "摸鱼"
            ).any { it in t } -> AutoSceneInfo("office", "办公", holdMs = 15 * 60_000L)

            // 夜晚 / 睡觉
            listOf(
                "晚安", "睡觉", "困了", "去睡", "做个好梦", "好梦", "早点睡", "熬夜", "失眠"
            ).any { it in t } -> AutoSceneInfo("night", "晚安", holdMs = 30 * 60_000L)

            else -> null
        }
    }

    /**
     * 读取/保存最近一次天气缓存（断网重启依然能显示）
     */
    fun saveCachedWeather(context: android.content.Context, snap: WeatherSnapshot) {
        val json = JSONObject().apply {
            put("scene", snap.scene ?: "")
            put("label", snap.label)
            put("tempC", snap.tempC)
            put("area", snap.area)
            put("updatedAtMs", snap.updatedAtMs)
            put("maxTempC", snap.maxTempC)
            put("minTempC", snap.minTempC)
            put("humidity", snap.humidity)
        }
        context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
            .edit().putString("cached_weather_json", json.toString()).apply()
    }

    fun loadCachedWeather(context: android.content.Context): WeatherSnapshot? {
        val raw = context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
            .getString("cached_weather_json", null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            WeatherSnapshot(
                scene = obj.optString("scene").takeIf { it.isNotBlank() },
                label = obj.optString("label", "多云"),
                tempC = obj.optString("tempC", ""),
                area = obj.optString("area", ""),
                updatedAtMs = obj.optLong("updatedAtMs", 0L),
                maxTempC = obj.optString("maxTempC", ""),
                minTempC = obj.optString("minTempC", ""),
                humidity = obj.optString("humidity", "")
            )
        }.getOrNull()
    }

    /**
     * 免费无 Key 获取实时天气（wttr.in 自动按 IP 或指定城市）
     */
    suspend fun fetchWeather(city: String = ""): WeatherSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val encodedCity = if (city.isNotBlank()) URLEncoder.encode(city.trim(), "UTF-8") else ""
            val urlStr = if (encodedCity.isNotEmpty()) {
                "https://wttr.in/$encodedCity?format=j1&lang=zh-cn"
            } else {
                "https://wttr.in/?format=j1&lang=zh-cn"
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
                val humidity = cur.optString("humidity", "")
                val today = root.optJSONArray("weather")?.optJSONObject(0)
                val maxTempC = today?.optString("maxtempC", "").orEmpty()
                val minTempC = today?.optString("mintempC", "").orEmpty()
                val descZh = cur.optJSONArray("lang_zh-cn")?.optJSONObject(0)?.optString("value").orEmpty().trim()
                val descEn = cur.optJSONArray("weatherDesc")?.optJSONObject(0)?.optString("value").orEmpty().trim()
                val rawArea = root.optJSONArray("nearest_area")
                    ?.optJSONObject(0)
                    ?.optJSONArray("areaName")
                    ?.optJSONObject(0)
                    ?.optString("value")
                    .orEmpty()
                    .trim()
                val area = if (city.isNotBlank()) city.trim() else localizeAreaName(rawArea)

                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val isDay = hour in 7..17
                val mappedScene = mapWeatherCodeToScene(code, descEn.ifBlank { descZh }, isDay)
                val label = localizeWeatherLabel(code, descZh.ifBlank { descEn }, mappedScene)
                Log.i(TAG, "Weather updated: area=$area code=$code temp=${tempC}C hi=$maxTempC lo=$minTempC hum=${humidity}% zh=$descZh -> label=$label scene=$mappedScene")
                WeatherSnapshot(
                    scene = mappedScene,
                    label = label,
                    tempC = tempC,
                    area = area,
                    maxTempC = maxTempC,
                    minTempC = minTempC,
                    humidity = humidity
                )
            } finally {
                conn.disconnect()
            }
        }.onFailure {
            Log.w(TAG, "Weather fetch skipped: ${it.message}")
        }.getOrNull()
    }

    fun localizeWeatherLabel(code: Int, raw: String, mappedScene: String? = null): String {
        val text = raw.trim()
        // 若本身已包含中文且不是乱码，直接用
        if (text.any { it in '\u4e00'..'\u9fff' }) return text
        val d = text.lowercase()
        return when {
            code == 113 || "sunny" in d -> "晴天"
            "clear" in d -> "晴朗"
            code == 116 || "partly cloudy" in d -> "局部多云"
            code == 119 || "cloudy" in d -> "多云"
            code == 122 || "overcast" in d -> "阴天"
            code == 143 || code == 149 || "mist" in d || "haze" in d || "smoky" in d || "smoke" in d -> "雾霾"
            code == 248 || code == 260 || "fog" in d -> "大雾"
            code in setOf(176, 263, 266, 293, 296, 353) || "light rain" in d || "drizzle" in d -> "小雨"
            code in setOf(299, 302, 356) || "moderate rain" in d -> "中雨"
            code in setOf(305, 308, 359) || "heavy rain" in d -> "大雨"
            code in setOf(200, 386, 389) || "thunder" in d -> "雷阵雨"
            code in setOf(317, 320, 362, 365) || "sleet" in d -> "雨夹雪"
            code in setOf(323, 326, 368) || "light snow" in d -> "小雪"
            code in setOf(329, 332, 371) || "moderate snow" in d -> "中雪"
            code in setOf(227, 230, 335, 338) || "heavy snow" in d || "blizzard" in d -> "大雪"
            mappedScene == "snow" -> "下雪"
            mappedScene == "rain" -> "下雨"
            mappedScene == "sunny" -> "晴天"
            else -> "多云"
        }
    }

    fun localizeAreaName(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        if (t.any { it in '\u4e00'..'\u9fff' }) return t
        val map = mapOf(
            "yutai" to "鱼台",
            "jining" to "济宁",
            "jinan" to "济南",
            "qingdao" to "青岛",
            "beijing" to "北京",
            "shanghai" to "上海",
            "guangzhou" to "广州",
            "shenzhen" to "深圳",
            "hangzhou" to "杭州",
            "nanjing" to "南京",
            "suzhou" to "苏州",
            "wuhan" to "武汉",
            "chengdu" to "成都",
            "xian" to "西安",
            "hefei" to "合肥",
            "zhengzhou" to "郑州",
            "tianjin" to "天津",
            "chongqing" to "重庆",
            "tokyo" to "东京"
        )
        return map[t.lowercase()] ?: ""
    }

    /**
     * 根据天气快照（实时温度、最高/最低温、湿度、天气现象）生成穿衣/温差/雾霾/雨雪提醒
     */
    fun buildWeatherAdvice(ws: WeatherSnapshot?): String? {
        if (ws == null) return null
        val zh = localizeWeatherLabel(0, ws.label, ws.scene)
        val temp = ws.tempC.trim().toIntOrNull()
        val maxT = ws.maxTempC.trim().toIntOrNull()
        val minT = ws.minTempC.trim().toIntOrNull()
        val hum = ws.humidity.trim().toIntOrNull()
        val tips = mutableListOf<String>()
        when {
            ws.scene == "snow" || "雪" in zh -> tips.add("外面下雪，路面湿滑记得防寒防滑")
            ws.scene == "rain" || "雨" in zh -> tips.add("外面有雨，出门记得带伞")
            "霾" in zh || "雾" in zh || "沙" in zh || "尘" in zh -> tips.add("今天${zh}，出门戴口罩、室内开净化器")
        }
        if (maxT != null && minT != null && (maxT - minT) >= 8) {
            tips.add("昼夜温差${maxT - minT}°，注意叠穿方便增减衣")
        } else if (temp != null) {
            when {
                temp <= 0 -> tips.add("气温零下，穿厚外套注意保暖")
                temp <= 12 -> tips.add("天气偏凉，出门加件外套")
                temp >= 30 -> tips.add("气温较高，注意防晒多喝水")
            }
        }
        if (tips.isEmpty() && hum != null && hum <= 30) {
            tips.add("空气干燥（湿度${hum}%），多喝水或开加湿器")
        } else if (tips.size == 1 && hum != null && hum <= 30 && "口罩" !in tips.first()) {
            tips.add("空气偏干多喝水")
        }
        return tips.take(2).joinToString("，").takeIf { it.isNotBlank() }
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
