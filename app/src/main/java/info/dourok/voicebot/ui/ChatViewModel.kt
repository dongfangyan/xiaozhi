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
            if (!sp.getBoolean("paofu_theme_migrated_v9", false) && faceModeFlow.value == "PAOFU") {
                sp.edit().putString("desk_theme", "PAOFU_COZY").putBoolean("paofu_theme_migrated_v9", true).apply()
                "PAOFU_COZY"
            } else {
                sp.getString("desk_theme", "PAOFU_COZY") ?: "PAOFU_COZY"
            }
        }
    )
    val weatherFlow = MutableStateFlow<WeatherSnapshot?>(null)
    val externalPacksFlow = MutableStateFlow<List<ExternalThemePack>>(emptyList())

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

    private fun startWeatherRefreshLoop() {
        viewModelScope.launch {
            while (true) {
                val city = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .getString("weather_city", "") ?: ""
                val snap = SceneAutoDetector.fetchWeather(city)
                if (snap != null) weatherFlow.value = snap
                delay(30L * 60L * 1000L) // 每 30 分钟静默刷新一次
            }
        }
    }

    private fun startSession() {
        deviceState = DeviceState.STARTING
        statusHintFlow.value = "正在连接小智服务器..."

        viewModelScope.launch {
            protocol.start()
            deviceState = DeviceState.CONNECTING
            val opened = protocol.openAudioChannel()
            if (!opened) {
                Log.e(TAG, "Failed to open audio channel")
                deviceState = DeviceState.IDLE
                statusHintFlow.value = "连接失败，点击下方按钮重试或检查设置"
                return@launch
            }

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

    private fun observeProtocolEvents() {
        viewModelScope.launch {
            protocol.networkErrorFlow.collect { err ->
                Log.w(TAG, "Network error: $err")
                statusHintFlow.value = "网络异常: $err"
                deviceState = DeviceState.IDLE
            }
        }

        viewModelScope.launch {
            protocol.audioChannelStateFlow.collect { state ->
                if (state == AudioState.CLOSED) {
                    deviceState = DeviceState.IDLE
                    statusHintFlow.value = "已断开连接，点击按钮重新对话"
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
                                display.setChatMessage("user", text)
                            }
                        }
                    }

                    "llm" -> {
                        val emotion = json.optString("emotion")
                        if (emotion.isNotEmpty()) {
                            schedule {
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

    fun sendTextMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (!protocol.isAudioChannelOpened()) {
                deviceState = DeviceState.CONNECTING
                statusHintFlow.value = "正在重新连接..."
                if (!protocol.openAudioChannel()) {
                    deviceState = DeviceState.IDLE
                    statusHintFlow.value = "连接失败，请检查网络或设置"
                    return@launch
                }
                startAudioPlayback()
            }
            display.setChatMessage("user", trimmed)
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
        when {
            next.startsWith("EXT:") -> {
                val packId = next.removePrefix("EXT:")
                val packTheme = externalPacksFlow.value.firstOrNull { it.id == packId }?.defaultThemeName
                if (!packTheme.isNullOrBlank()) {
                    deskThemeNameFlow.value = packTheme
                    prefs.edit().putString("desk_theme", packTheme).apply()
                }
            }
            next == "ROBOT" && (deskThemeNameFlow.value == "PAOFU_COZY" || deskThemeNameFlow.value == "MUSI_MIST") -> {
                deskThemeNameFlow.value = "CYBER_CYAN"
                prefs.edit().putString("desk_theme", "CYBER_CYAN").apply()
            }
        }
    }

    private val sceneCycleList: List<String?> = listOf(
        null, "snow", "rain", "newyear", "office", "sunny", "study",
        "birthday", "night", "sport", "cooking", "travel", "music"
    )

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
        sceneFlow.value = next
        if (next == null) SceneAutoDetector.setMcpScene(null)
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().apply {
            if (next == null) remove("paofu_scene") else putString("paofu_scene", next)
            apply()
        }
    }

    private val previewEmotions = listOf(
        "happy", "laughing", "funny", "loving", "embarrassed", "surprised",
        "shocked", "thinking", "winking", "cool", "relaxed", "delicious",
        "kissy", "confident", "sleepy", "silly", "confused", "sparkle",
        "angry", "sad", "crying", "neutral"
    )
    private var previewIndex = 0

    fun previewNextEmotion() {
        if (sceneFlow.value != null) {
            sceneFlow.value = null
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .edit().remove("paofu_scene").apply()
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

    fun toggleDeskTheme() {
        val next = when (deskThemeNameFlow.value) {
            "PAOFU_COZY" -> "MUSI_MIST"
            "MUSI_MIST" -> "CYBER_CYAN"
            "CYBER_CYAN" -> "WARM_CUTE"
            "WARM_CUTE" -> "NEON_SAKURA"
            else -> "PAOFU_COZY"
        }
        deskThemeNameFlow.value = next
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putString("desk_theme", next).apply()
    }

    fun toggleChatState() {
        viewModelScope.launch {
            when (deviceState) {
                DeviceState.IDLE, DeviceState.FATAL_ERROR -> {
                    deviceState = DeviceState.CONNECTING
                    statusHintFlow.value = "正在连接..."
                    if (!protocol.isAudioChannelOpened()) {
                        if (!protocol.openAudioChannel()) {
                            deviceState = DeviceState.IDLE
                            statusHintFlow.value = "连接失败，点击重试"
                            return@launch
                        }
                    }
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
                    protocol.sendStopListening()
                    deviceState = DeviceState.IDLE
                    statusHintFlow.value = "已暂停聆听，点击继续对话"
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
        recordingJob?.cancel()
        playbackJob?.cancel()
        protocol.dispose()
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
