package info.dourok.voicebot.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import info.dourok.voicebot.AudioRecorder
import info.dourok.voicebot.NavigationEvents
import info.dourok.voicebot.OpusDecoder
import info.dourok.voicebot.OpusEncoder
import info.dourok.voicebot.OpusStreamPlayer
import info.dourok.voicebot.data.SettingsRepository
import info.dourok.voicebot.data.model.DeviceInfo
import info.dourok.voicebot.data.model.TransportType
import info.dourok.voicebot.device.DailyTaskManager
import info.dourok.voicebot.device.DevicePowerController
import info.dourok.voicebot.device.OfflineCommandEngine
import info.dourok.voicebot.device.OfflineVoiceRecognizer
import info.dourok.voicebot.mcp.McpManager
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.protocol.AbortReason
import info.dourok.voicebot.protocol.AudioState
import info.dourok.voicebot.protocol.ListeningMode
import info.dourok.voicebot.protocol.MqttProtocol
import info.dourok.voicebot.protocol.Protocol
import info.dourok.voicebot.protocol.WebsocketProtocol
import info.dourok.voicebot.ui.components.ExternalThemeManager
import info.dourok.voicebot.ui.components.ExternalThemePack
import info.dourok.voicebot.ui.theme.AppThemeState
import info.dourok.voicebot.widget.XiaozhiWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ChatViewMode @Inject constructor(
    @ApplicationContext private val context: Context,
    @NavigationEvents private val navigationEvents: MutableSharedFlow<String>,
    deviceInfo: DeviceInfo,
    settings: SettingsRepository
) : ViewModel() {
    companion object {
        private const val TAG = "ChatViewModel"
    }

    private val mcpManager = McpManager(context)

    private val protocol: Protocol = when (settings.transportType) {
        TransportType.MQTT -> {
            val cfg = settings.mqttConfig
            if (cfg != null) {
                MqttProtocol(context, cfg)
            } else {
                WebsocketProtocol(deviceInfo, settings.webSocketUrl ?: "wss://api.tenclass.net/xiaozhi/v1/", "test-token")
            }
        }
        TransportType.WebSockets -> {
            WebsocketProtocol(deviceInfo, settings.webSocketUrl ?: "wss://api.tenclass.net/xiaozhi/v1/", "test-token")
        }
    }

    val display = Display()
    val statusHintFlow = MutableStateFlow("正在连接小智服务器...")
    val keepScreenOnFlow = MutableStateFlow(true)
    val deskModeFlow = MutableStateFlow(true)
    val faceModeFlow = MutableStateFlow(
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).let { sp ->
            val saved = sp.getString("face_mode", "EXT:paofu") ?: "EXT:paofu"
            if (saved == "PAOFU") {
                sp.edit().putString("face_mode", "EXT:paofu").apply()
                "EXT:paofu"
            } else saved
        }
    )
    val sceneFlow = MutableStateFlow(
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getString("paofu_scene", null)
    )
    val deskThemeNameFlow = MutableStateFlow(
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).let { sp ->
            val saved = sp.getString("desk_theme", "SAKURA_FRESH") ?: "SAKURA_FRESH"
            val normalized = if (saved == "BLACK_GOLD") "BLACK_GOLD" else "SAKURA_FRESH"
            if (saved != normalized) {
                sp.edit().putString("desk_theme", normalized).apply()
            }
            AppThemeState.isDarkFlow.value = normalized == "BLACK_GOLD"
            normalized
        }
    )
    val emotionPreviewActiveFlow = MutableStateFlow(false)
    val weatherFlow = MutableStateFlow<WeatherSnapshot?>(SceneAutoDetector.loadCachedWeather(context))
    /** 手动定位城市：空字符串 = 按 IP 自动定位 */
    val weatherCityFlow = MutableStateFlow(
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getString("weather_city", "")?.trim() ?: ""
    )
    val weatherRefreshingFlow = MutableStateFlow(false)
    val weatherErrorFlow = MutableStateFlow<String?>(null)
    val weatherUpdatedAtFlow = MutableStateFlow(weatherFlow.value?.updatedAtMs ?: 0L)
    val weatherRecentCitiesFlow = MutableStateFlow(loadRecentWeatherCities())
    private var weatherRefreshJob: Job? = null
    private var weatherRefreshGeneration = 0
    val externalPacksFlow = MutableStateFlow<List<ExternalThemePack>>(emptyList())
    val offlineModeFlow = MutableStateFlow(false)
    val isDisconnectedFlow = MutableStateFlow(false)
    val autoDayNightFlow = MutableStateFlow(
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("auto_day_night", true)
    )
    private var lastAutoNightState: Boolean? = null
    private var autoNightBrightnessApplied = false
    private var reconnectJob: Job? = null

    var encoder: OpusEncoder? = null
    var decoder: OpusDecoder? = null
    var recorder: AudioRecorder? = null
    var player: OpusStreamPlayer? = null
    private var recordingJob: Job? = null
    private var playbackJob: Job? = null
    var aborted: Boolean = false
    var keepListening: Boolean = true
    val deviceStateFlow = MutableStateFlow(DeviceState.IDLE)
    var deviceState: DeviceState
        get() = deviceStateFlow.value
        set(value) {
            deviceStateFlow.value = value
        }

    init {
        refreshExternalThemes()
        startSession()
        observeProtocolEvents()
        startWeatherRefreshLoop()
    }

    fun refreshExternalThemes() {
        viewModelScope.launch(Dispatchers.IO) {
            val packs = ExternalThemeManager.scanPacks(context)
            externalPacksFlow.value = packs
        }
    }

    private fun loadRecentWeatherCities(): List<String> =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getString("weather_recent_cities", "")
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.take(5)
            ?: emptyList()

    private fun rememberRecentWeatherCity(city: String) {
        val updated = (listOf(city) + weatherRecentCitiesFlow.value.filterNot {
            it.equals(city, ignoreCase = true)
        }).take(5)
        weatherRecentCitiesFlow.value = updated
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("weather_recent_cities", updated.joinToString("\n")).apply()
    }

    /** 手动定位到指定城市：写偏好并立即刷新；空输入等同自动定位 */
    fun setWeatherCity(city: String) {
        val target = city.trim()
        if (target.isEmpty()) {
            clearWeatherCity()
            return
        }
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("weather_city", target).apply()
        weatherCityFlow.value = target
        refreshWeatherNow(recordRecentOnSuccess = true)
    }

    /** 回到 IP 自动定位并立即刷新 */
    fun clearWeatherCity() {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("weather_city", "").apply()
        weatherCityFlow.value = ""
        refreshWeatherNow()
    }

    /** 立即按当前定位（手动城市或自动）刷新一次天气 */
    fun refreshWeatherNow(recordRecentOnSuccess: Boolean = false) {
        weatherRefreshJob?.cancel()
        val generation = ++weatherRefreshGeneration
        val city = weatherCityFlow.value
        weatherRefreshJob = viewModelScope.launch {
            refreshWeatherOnce(city, generation, recordRecentOnSuccess)
        }
    }

    private suspend fun refreshWeatherOnce(
        city: String,
        generation: Int,
        recordRecentOnSuccess: Boolean = false
    ) {
        weatherRefreshingFlow.value = true
        weatherErrorFlow.value = null
        try {
            val snap = SceneAutoDetector.fetchWeather(city)
            // 已被更新的请求取代时丢弃旧结果，避免慢请求覆盖新城市
            if (generation != weatherRefreshGeneration) return
            if (snap != null) {
                weatherFlow.value = snap
                weatherUpdatedAtFlow.value = snap.updatedAtMs
                SceneAutoDetector.saveCachedWeather(context, snap)
                XiaozhiWidgetProvider.refreshAll(context)
                if (recordRecentOnSuccess && city.isNotBlank()) {
                    rememberRecentWeatherCity(city)
                }
            } else {
                weatherErrorFlow.value = if (weatherFlow.value != null) {
                    "刷新失败，已保留上次天气"
                } else {
                    "天气刷新失败，请检查网络后重试"
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            if (generation == weatherRefreshGeneration) {
                weatherRefreshingFlow.value = false
            }
        }
    }

    private fun startWeatherRefreshLoop() {
        viewModelScope.launch {
            while (true) {
                // 与手动刷新共用同一条链路：更新 weatherFlow（场景背景随之切换）、
                // 写缓存并刷新桌面小组件；手动刷新进行中则跳过本轮，避免竞态
                if (!weatherRefreshingFlow.value) {
                    val generation = ++weatherRefreshGeneration
                    refreshWeatherOnce(weatherCityFlow.value, generation)
                }
                delay(30L * 60L * 1000L) // 每 30 分钟静默刷新一次
            }
        }
    }

    private fun startOfflineVoiceFallback() {
        offlineModeFlow.value = true
        recorder?.stopRecording()
        recorder = null
        val hasMic = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            deviceState = DeviceState.IDLE
            statusHintFlow.value = "断网离线模式（无麦克风权限，可点时钟报时或输入文字）"
            return
        }
        viewModelScope.launch {
            val ok = OfflineVoiceRecognizer.ensureModelLoaded(context)
            if (!ok) {
                deviceState = DeviceState.IDLE
                statusHintFlow.value = "断网离线模式（可用本地音乐/遥控/文字指令）"
                return@launch
            }
            val started = OfflineVoiceRecognizer.startListening(
                context = context,
                onPartial = { p ->
                    statusHintFlow.value = "离线听：$p"
                },
                onFinalResult = { text ->
                    handleOfflineUtterance(text)
                }
            )
            deviceState = if (started) DeviceState.LISTENING else DeviceState.IDLE
            statusHintFlow.value = if (started) "离线语音已就绪，请直接说指令" else "离线语音启动失败"
        }
    }

    private fun handleOfflineUtterance(text: String) {
        viewModelScope.launch {
            display.setChatMessage("user", text)
            val res = OfflineCommandEngine.execute(context, text)
            if (res.handled) {
                display.setChatMessage("assistant", res.reply)
                display.setEmotion("happy")
                statusHintFlow.value = "离线已执行：${res.reply.take(18)}"
                if (res.speak) OfflineVoiceRecognizer.speakLocal(context, res.reply)
            } else {
                val hint = "离线模式支持：几点了 / 电量 / 放歌 / 暂停 / 下一首 / 开空调 / 关空调 / 晚安模式 / 10分钟倒计时 / 识字"
                display.setChatMessage("assistant", "没匹配到本地指令：$text")
                statusHintFlow.value = hint
            }
        }
    }

    fun announceTimeLocally() {
        val msg = OfflineCommandEngine.getTimeAnnouncement(context)
        display.setChatMessage("assistant", msg)
        statusHintFlow.value = msg
        OfflineVoiceRecognizer.speakLocal(context, msg)
    }

    private fun startSession() {
        deviceState = DeviceState.STARTING
        statusHintFlow.value = "正在连接小智服务器..."

        viewModelScope.launch {
            protocol.start()
            deviceState = DeviceState.CONNECTING
            val opened = protocol.openAudioChannel()
            if (!opened) {
                Log.e(TAG, "Failed to open audio channel, switching to offline voice mode")
                isDisconnectedFlow.value = true
                startOfflineVoiceFallback()
                scheduleAutoReconnect()
                return@launch
            }
            isDisconnectedFlow.value = false
            reconnectJob?.cancel()
            offlineModeFlow.value = false
            OfflineVoiceRecognizer.stopListening()

            startAudioPlayback()
            protocol.sendStartListening(ListeningMode.AUTO_STOP)
            delay(300)
            startAudioRecording()
        }
    }

    private fun startAudioPlayback() {
        if (playbackJob?.isActive == true) return
        playbackJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 24000
                val channels = 1
                val frameSizeMs = 60
                player = OpusStreamPlayer(sampleRate, channels, frameSizeMs)
                decoder = OpusDecoder(sampleRate, channels, frameSizeMs)
                player?.start(protocol.incomingAudioFlow.map {
                    deviceState = DeviceState.SPEAKING
                    decoder?.decode(it)
                })
            } catch (e: Exception) {
                Log.e(TAG, "Playback init failed", e)
                statusHintFlow.value = "音频播放初始化失败: ${e.message}"
            }
        }
    }

    private fun startAudioRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            deviceState = DeviceState.IDLE
            statusHintFlow.value = "未授予麦克风权限（仍可使用文字输入）"
            return
        }
        if (recordingJob?.isActive == true) return
        recordingJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 16000
                val channels = 1
                val frameSizeMs = 60
                encoder = OpusEncoder(sampleRate, channels, frameSizeMs)
                recorder = AudioRecorder(sampleRate, channels, frameSizeMs)
                val audioFlow = recorder?.startRecording()
                val opusFlow = audioFlow?.map { encoder?.encode(it) }
                deviceState = DeviceState.LISTENING
                statusHintFlow.value = "我在听，直接说话吧"
                opusFlow?.collect {
                    if (protocol.isAudioChannelOpened() && deviceState == DeviceState.LISTENING) {
                        it?.let { packet -> protocol.sendAudio(packet) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recording init failed", e)
                deviceState = DeviceState.IDLE
                statusHintFlow.value = "录音初始化失败: ${e.message}"
            }
        }
    }

    private fun scheduleAutoReconnect() {
        if (reconnectJob?.isActive == true || protocol.isAudioChannelOpened()) return
        reconnectJob = viewModelScope.launch {
            val delays = listOf(3_000L, 6_000L, 12_000L, 30_000L)
            var attempt = 0
            while (!protocol.isAudioChannelOpened()) {
                val waitMs = delays[attempt.coerceAtMost(delays.lastIndex)]
                attempt++
                delay(waitMs)
                if (protocol.isAudioChannelOpened()) {
                    isDisconnectedFlow.value = false
                    break
                }
                if (deviceState == DeviceState.CONNECTING) continue
                Log.i(TAG, "Auto-reconnect attempt #$attempt...")
                val ok = protocol.openAudioChannel()
                if (ok) {
                    isDisconnectedFlow.value = false
                    offlineModeFlow.value = false
                    OfflineVoiceRecognizer.stopListening()
                    startAudioPlayback()
                    if (keepListening) {
                        protocol.sendStartListening(ListeningMode.AUTO_STOP)
                        startAudioRecording()
                        deviceState = DeviceState.LISTENING
                        statusHintFlow.value = "已自动重连，我在听"
                    } else {
                        deviceState = DeviceState.IDLE
                        statusHintFlow.value = "已重新连接"
                    }
                    break
                }
            }
        }
    }

    fun reconnectNow() {
        reconnectJob?.cancel()
        viewModelScope.launch {
            deviceState = DeviceState.CONNECTING
            isDisconnectedFlow.value = false
            statusHintFlow.value = "正在重新连接..."
            val ok = protocol.openAudioChannel()
            if (ok) {
                offlineModeFlow.value = false
                OfflineVoiceRecognizer.stopListening()
                keepListening = true
                startAudioPlayback()
                protocol.sendStartListening(ListeningMode.AUTO_STOP)
                startAudioRecording()
                deviceState = DeviceState.LISTENING
                statusHintFlow.value = "已重新连接，我在听"
            } else {
                isDisconnectedFlow.value = true
                startOfflineVoiceFallback()
                statusHintFlow.value = "重连失败，点此重试（后台自动重连中）"
                scheduleAutoReconnect()
            }
        }
    }

    private fun observeProtocolEvents() {
        viewModelScope.launch {
            protocol.networkErrorFlow.collect { err ->
                Log.w(TAG, "Network error: $err")
                statusHintFlow.value = "网络异常，点此重连（自动重连中）"
                deviceState = DeviceState.IDLE
                isDisconnectedFlow.value = true
                scheduleAutoReconnect()
            }
        }

        viewModelScope.launch {
            protocol.audioChannelStateFlow.collect { state ->
                if (state == AudioState.CLOSED) {
                    deviceState = DeviceState.IDLE
                    statusHintFlow.value = "已断开连接，点此重连"
                    isDisconnectedFlow.value = true
                    scheduleAutoReconnect()
                } else if (state == AudioState.OPENED) {
                    isDisconnectedFlow.value = false
                    reconnectJob?.cancel()
                }
            }
        }

        viewModelScope.launch {
            protocol.incomingJsonFlow.collect { json ->
                val type = json.optString("type")
                when (type) {
                    "tts" -> {
                        when (json.optString("state")) {
                            "start" -> schedule {
                                aborted = false
                                LocalMusicPlayer.setDucked(true)
                                if (deviceState == DeviceState.IDLE || deviceState == DeviceState.LISTENING) {
                                    deviceState = DeviceState.SPEAKING
                                }
                                statusHintFlow.value = "小智说话中..."
                            }

                            "stop" -> schedule {
                                if (deviceState == DeviceState.SPEAKING) {
                                    withContext(Dispatchers.IO) {
                                        player?.waitForPlaybackCompletion()
                                    }
                                    LocalMusicPlayer.setDucked(false)
                                    if (keepListening && protocol.isAudioChannelOpened()) {
                                        protocol.sendStartListening(ListeningMode.AUTO_STOP)
                                        deviceState = DeviceState.LISTENING
                                        statusHintFlow.value = "我在听，直接说话吧"
                                    } else {
                                        deviceState = DeviceState.IDLE
                                        statusHintFlow.value = "待机中"
                                    }
                                } else {
                                    LocalMusicPlayer.setDucked(false)
                                }
                            }

                            "sentence_start" -> {
                                val text = json.optString("text")
                                if (text.isNotEmpty()) {
                                    Log.i(TAG, "<< $text")
                                    schedule {
                                        display.setChatMessage("assistant", text)
                                        // 服务器未下发或仍停留在 neutral/thinking 时，按回复语气补一个自然表情
                                        val cur = display.emotionFlow.value.lowercase()
                                        if (cur == "neutral" || cur == "thinking") {
                                            inferEmotionFromText(text)?.let { display.setEmotion(it) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "stt" -> {
                        val text = json.optString("text")
                        if (text.isNotEmpty()) {
                            Log.i(TAG, ">> $text")
                            schedule {
                                emotionPreviewActiveFlow.value = false
                                display.setChatMessage("user", text)
                                // 用户刚说完话：立刻切到“思考”或问题对应的自然表情，增强互动感
                                display.setEmotion(inferUserEmotion(text))
                            }
                        }
                    }

                    "llm" -> {
                        val emotion = json.optString("emotion")
                        if (emotion.isNotEmpty()) {
                            schedule {
                                emotionPreviewActiveFlow.value = false
                                display.setEmotion(emotion)
                            }
                        }
                    }

                    "mcp" -> {
                        schedule {
                            val reply = withContext(Dispatchers.Main) {
                                mcpManager.handleMcpMessage(json, protocol.currentSessionId())
                            }
                            if (reply != null) {
                                Log.i(TAG, "MCP send: $reply")
                                protocol.sendText(reply)
                            }
                        }
                    }

                    "iot" -> {
                        Log.i(TAG, "IOT commands: ${json.optJSONArray("commands")}")
                    }
                }
            }
        }
    }

    private fun inferUserEmotion(text: String): String {
        val t = text.trim()
        return when {
            listOf("为什么", "怎么", "什么意思", "啥意思", "真的吗", "确定吗", "不明白", "不懂", "奇怪", "？", "?").any { it in t } -> "confused"
            listOf("难过", "伤心", "哭", "惨", "倒霉", "累了", "不开心").any { it in t } -> "sad"
            listOf("哈哈", "开心", "高兴", "太好了", "棒", "厉害").any { it in t } -> "happy"
            listOf("晚安", "困", "睡").any { it in t } -> "sleepy"
            else -> "thinking"
        }
    }

    private fun inferEmotionFromText(text: String): String? {
        val t = text.trim()
        return when {
            listOf("哈哈", "嘿嘿", "笑死", "好笑").any { it in t } -> "laughing"
            listOf("开心", "高兴", "太棒", "真棒", "太好", "恭喜", "欢迎", "厉害").any { it in t } -> "happy"
            listOf("爱你", "喜欢你", "抱抱", "摸摸", "乖", "贴心").any { it in t } -> "loving"
            listOf("抱歉", "对不起", "不好意思", "遗憾", "难过", "伤心", "心疼", "别哭").any { it in t } -> "sad"
            listOf("哇", "天啊", "竟然", "居然", "没想到", "惊讶", "真的吗").any { it in t } -> "surprised"
            listOf("疑惑", "不太确定", "不太清楚", "为什么", "难道", "可能吧").any { it in t } -> "confused"
            listOf("生气", "可恶", "哼", "讨厌", "气死").any { it in t } -> "angry"
            listOf("晚安", "好梦", "早点睡", "休息吧", "困").any { it in t } -> "sleepy"
            listOf("害羞", "脸红", "哪里哪里").any { it in t } -> "embarrassed"
            listOf("好吃", "美味", "香喷喷", "饿").any { it in t } -> "delicious"
            listOf("眨眼", "悄悄", "秘密", "嘻嘻").any { it in t } -> "winking"
            listOf("没问题", "放心", "交给我", "包在我身上").any { it in t } -> "confident"
            else -> null
        }
    }

    fun sendTextMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (!protocol.isAudioChannelOpened()) {
                // 先尝试本地离线指令兜底（秒执行，不用等联网超时）
                val offlineRes = OfflineCommandEngine.execute(context, trimmed)
                if (offlineRes.handled) {
                    display.setChatMessage("user", trimmed)
                    display.setChatMessage("assistant", offlineRes.reply)
                    display.setEmotion("happy")
                    statusHintFlow.value = "离线已执行"
                    if (offlineRes.speak) OfflineVoiceRecognizer.speakLocal(context, offlineRes.reply)
                    return@launch
                }
                deviceState = DeviceState.CONNECTING
                statusHintFlow.value = "正在重新连接..."
                if (!protocol.openAudioChannel()) {
                    startOfflineVoiceFallback()
                    display.setChatMessage("user", trimmed)
                    display.setChatMessage("assistant", "当前断网，本地支持：几点了/电量/放歌/暂停/下一首/开空调/关空调/晚安模式/倒计时/识字")
                    return@launch
                }
                offlineModeFlow.value = false
                OfflineVoiceRecognizer.stopListening()
                startAudioPlayback()
            }
            emotionPreviewActiveFlow.value = false
            display.setChatMessage("user", trimmed)
            display.setEmotion(inferUserEmotion(trimmed))
            statusHintFlow.value = "思考中..."
            protocol.sendUserText(trimmed)
        }
    }

    fun toggleKeepScreenOn() {
        keepScreenOnFlow.value = !keepScreenOnFlow.value
    }

    fun toggleDeskMode() {
        deskModeFlow.value = !deskModeFlow.value
    }

    fun toggleFaceMode() {
        val extModes = externalPacksFlow.value.map { "EXT:${it.id}" }
        val modes = buildList {
            addAll(extModes)
            add("ROBOT")
            add("EMOJI")
        }
        val idx = modes.indexOf(faceModeFlow.value)
        val next = modes[(idx + 1) % modes.size]
        faceModeFlow.value = next
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("face_mode", next).apply()
    }

    private val sceneCycleList: List<String?> = listOf(
        null, "snow", "rain", "newyear", "office", "sunny", "study",
        "birthday", "night", "sport", "cooking", "travel", "music"
    )

    fun setScene(scene: String?) {
        emotionPreviewActiveFlow.value = false
        sceneFlow.value = scene
        if (scene == null) SceneAutoDetector.setMcpScene(null)
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().apply {
            if (scene == null) remove("paofu_scene") else putString("paofu_scene", scene)
            apply()
        }
    }

    fun cycleScene() {
        val activeExtPack = faceModeFlow.value.takeIf { it.startsWith("EXT:") }?.let { mode ->
            val id = mode.removePrefix("EXT:")
            externalPacksFlow.value.firstOrNull { it.id == id }
        }
        val cycleList: List<String?> = if (activeExtPack != null && activeExtPack.scenes.isNotEmpty()) {
            listOf(null) + activeExtPack.scenes
        } else {
            sceneCycleList
        }
        val currentIdx = cycleList.indexOf(sceneFlow.value)
        val next = cycleList[(currentIdx + 1) % cycleList.size]
        setScene(next)
    }

    private val previewEmotions = listOf(
        "happy", "laughing", "funny", "loving", "embarrassed", "surprised",
        "shocked", "thinking", "winking", "cool", "relaxed", "delicious",
        "kissy", "confident", "sleepy", "silly", "confused", "sparkle",
        "angry", "sad", "crying", "neutral"
    )
    private var previewIndex = 0

    fun previewNextEmotion() {
        emotionPreviewActiveFlow.value = true
        if (sceneFlow.value != null) {
            sceneFlow.value = null
            SceneAutoDetector.setMcpScene(null)
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit()
                .remove("paofu_scene").apply()
        } else {
            SceneAutoDetector.setMcpScene(null)
        }
        val activeExtPack = faceModeFlow.value.takeIf { it.startsWith("EXT:") }?.let { mode ->
            val id = mode.removePrefix("EXT:")
            externalPacksFlow.value.firstOrNull { it.id == id }
        }
        val list = if (activeExtPack != null && activeExtPack.emotions.isNotEmpty()) {
            activeExtPack.emotions
        } else {
            previewEmotions
        }
        display.setEmotion(list[previewIndex % list.size])
        previewIndex++
    }

    fun toggleAutoDayNight() {
        val next = !autoDayNightFlow.value
        autoDayNightFlow.value = next
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_day_night", next).apply()
        if (next) {
            lastAutoNightState = null
            applyAutoDayNightIfNeeded()
        } else if (autoNightBrightnessApplied) {
            DevicePowerController.brightnessOverrideFlow.value = null
            autoNightBrightnessApplied = false
        }
    }

    fun applyAutoDayNightIfNeeded(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        if (!autoDayNightFlow.value) return
        val isNight = hour >= 22 || hour < 7
        if (isNight == lastAutoNightState) return
        lastAutoNightState = isNight
        val target = if (isNight) "BLACK_GOLD" else "SAKURA_FRESH"
        deskThemeNameFlow.value = target
        AppThemeState.isDarkFlow.value = isNight
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("desk_theme", target).apply()
        if (isNight) {
            if (DevicePowerController.brightnessOverrideFlow.value == null) {
                DevicePowerController.brightnessOverrideFlow.value = 0.15f
                autoNightBrightnessApplied = true
            }
        } else if (autoNightBrightnessApplied) {
            DevicePowerController.brightnessOverrideFlow.value = null
            autoNightBrightnessApplied = false
        }
    }

    fun toggleDeskTheme() {
        val next = if (deskThemeNameFlow.value == "BLACK_GOLD") "SAKURA_FRESH" else "BLACK_GOLD"
        deskThemeNameFlow.value = next
        AppThemeState.isDarkFlow.value = next == "BLACK_GOLD"
        lastAutoNightState = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).let { it >= 22 || it < 7 }
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("desk_theme", next).apply()
    }

    fun setFaceMode(mode: String) {
        faceModeFlow.value = mode
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("face_mode", mode).apply()
    }

    fun setDeskTheme(name: String) {
        deskThemeNameFlow.value = name
        AppThemeState.isDarkFlow.value = name == "BLACK_GOLD"
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("desk_theme", name).apply()
    }

    fun setAutoDayNight(enabled: Boolean) {
        if (autoDayNightFlow.value != enabled) toggleAutoDayNight()
    }

    fun toggleChatState() {
        viewModelScope.launch {
            when (deviceState) {
                DeviceState.IDLE, DeviceState.FATAL_ERROR -> {
                    deviceState = DeviceState.CONNECTING
                    statusHintFlow.value = "正在连接..."
                    if (!protocol.isAudioChannelOpened()) {
                        if (!protocol.openAudioChannel()) {
                            isDisconnectedFlow.value = true
                            startOfflineVoiceFallback()
                            scheduleAutoReconnect()
                            return@launch
                        }
                    }
                    isDisconnectedFlow.value = false
                    reconnectJob?.cancel()
                    offlineModeFlow.value = false
                    OfflineVoiceRecognizer.stopListening()
                    keepListening = true
                    startAudioPlayback()
                    protocol.sendStartListening(ListeningMode.AUTO_STOP)
                    startAudioRecording()
                    if (recorder != null) {
                        deviceState = DeviceState.LISTENING
                        statusHintFlow.value = "我在听，直接说话吧"
                    }
                }

                DeviceState.SPEAKING -> {
                    abortSpeaking(AbortReason.NONE)
                    if (keepListening && protocol.isAudioChannelOpened()) {
                        protocol.sendStartListening(ListeningMode.AUTO_STOP)
                        deviceState = DeviceState.LISTENING
                        statusHintFlow.value = "已打断，我在听..."
                    }
                }

                DeviceState.LISTENING -> {
                    if (offlineModeFlow.value) {
                        OfflineVoiceRecognizer.stopListening()
                        deviceState = DeviceState.IDLE
                        statusHintFlow.value = "离线语音已暂停，点击重连或继续离线聆听"
                    } else {
                        protocol.sendStopListening()
                        deviceState = DeviceState.IDLE
                        statusHintFlow.value = "已暂停聆听，点击继续对话"
                    }
                }

                else -> {
                    Log.e(TAG, "Protocol not initialized or invalid state: $deviceState")
                }
            }
        }
    }

    fun abortSpeaking(reason: AbortReason) {
        Log.i(TAG, "Abort speaking")
        aborted = true
        LocalMusicPlayer.setDucked(false)
        viewModelScope.launch {
            protocol.sendAbortSpeaking(reason)
        }
    }

    private fun schedule(task: suspend () -> Unit) {
        viewModelScope.launch {
            task()
        }
    }

    override fun onCleared() {
        reconnectJob?.cancel()
        weatherRefreshJob?.cancel()
        recordingJob?.cancel()
        playbackJob?.cancel()
        protocol.dispose()
        OfflineVoiceRecognizer.release()
        encoder?.release()
        decoder?.release()
        player?.stop()
        recorder?.stopRecording()
        super.onCleared()
    }
}

enum class DeviceState {
    UNKNOWN,
    STARTING,
    WIFI_CONFIGURING,
    IDLE,
    CONNECTING,
    LISTENING,
    SPEAKING,
    UPGRADING,
    ACTIVATING,
    FATAL_ERROR
}

class Display {
    val chatFlow = MutableStateFlow<List<Message>>(listOf())
    val emotionFlow = MutableStateFlow("neutral")
    val lastUserFlow = MutableStateFlow("")
    val lastAssistantFlow = MutableStateFlow("")

    fun setChatMessage(sender: String, message: String) {
        chatFlow.value = chatFlow.value + Message(sender, message)
        if (sender == "user") lastUserFlow.value = message
        else if (sender == "assistant") lastAssistantFlow.value = message
    }

    fun setEmotion(emotion: String) {
        emotionFlow.value = emotion
    }
}

val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

data class Message(
    val sender: String = "",
    val message: String = "",
    val nowInString: String = df.format(System.currentTimeMillis())
)
