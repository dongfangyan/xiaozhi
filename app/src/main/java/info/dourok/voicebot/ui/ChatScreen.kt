package info.dourok.voicebot.ui

import android.app.Activity
import android.icu.util.ChineseCalendar
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import info.dourok.voicebot.device.DailyAlarm
import info.dourok.voicebot.device.DailyAlarmManager
import info.dourok.voicebot.device.DailyTask
import info.dourok.voicebot.device.DailyTaskManager
import info.dourok.voicebot.device.DailyMemory
import info.dourok.voicebot.device.DevicePowerController
import info.dourok.voicebot.device.LocalMemoryManager
import info.dourok.voicebot.device.OfflineVoiceRecognizer
import info.dourok.voicebot.device.TimerManager
import info.dourok.voicebot.device.TimerState
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.widget.XiaozhiWidgetProvider
import info.dourok.voicebot.ui.components.DeskTheme
import info.dourok.voicebot.ui.components.ExternalThemePack
import info.dourok.voicebot.ui.components.PaofuFace
import info.dourok.voicebot.ui.components.RobotFace
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val emotionEmojiMap = mapOf(
    "neutral" to "😐",
    "happy" to "😊",
    "laughing" to "😂",
    "funny" to "🤡",
    "sad" to "😢",
    "angry" to "😠",
    "crying" to "😭",
    "loving" to "🥰",
    "embarrassed" to "😳",
    "surprised" to "😮",
    "shocked" to "😱",
    "thinking" to "🤔",
    "winking" to "😉",
    "cool" to "😎",
    "relaxed" to "😌",
    "delicious" to "😋",
    "kissy" to "😘",
    "confident" to "😏",
    "sleepy" to "😴",
    "silly" to "🤪",
    "confused" to "😕",
    "sparkle" to "✨"
)

private val emotionLabelMap = mapOf(
    "neutral" to "平静",
    "happy" to "开心",
    "laughing" to "大笑",
    "funny" to "搞怪",
    "sad" to "难过",
    "angry" to "生气",
    "crying" to "哭泣",
    "loving" to "喜爱",
    "embarrassed" to "害羞",
    "surprised" to "惊讶",
    "shocked" to "震惊",
    "thinking" to "思考中",
    "winking" to "眨眼",
    "cool" to "酷炫",
    "relaxed" to "放松",
    "delicious" to "馋了",
    "kissy" to "飞吻",
    "confident" to "自信",
    "sleepy" to "困倦",
    "silly" to "调皮",
    "confused" to "困惑",
    "sparkle" to "星星眼"
)

private val sceneLabelMap = mapOf(
    "snow" to "下雪",
    "rain" to "下雨",
    "newyear" to "新年",
    "office" to "办公",
    "sunny" to "晴天",
    "study" to "学习",
    "birthday" to "生日",
    "night" to "夜晚",
    "sport" to "运动",
    "cooking" to "做饭",
    "travel" to "旅行",
    "music" to "听歌"
)

@Composable
fun ChatScreen(
    viewModel: ChatViewMode = hiltViewModel(),
    onOpenSettings: () -> Unit = {},
    onOpenIrRemote: () -> Unit = {},
    onOpenMusic: () -> Unit = {}
) {
    val messages by viewModel.display.chatFlow.collectAsState()
    val emotion by viewModel.display.emotionFlow.collectAsState()
    val lastUserText by viewModel.display.lastUserFlow.collectAsState()
    val lastAssistantText by viewModel.display.lastAssistantFlow.collectAsState()
    val deviceState by viewModel.deviceStateFlow.collectAsState()
    val statusHint by viewModel.statusHintFlow.collectAsState()
    val keepScreenOn by viewModel.keepScreenOnFlow.collectAsState()
    val deskMode by viewModel.deskModeFlow.collectAsState()
    val faceMode by viewModel.faceModeFlow.collectAsState()
    val externalPacks by viewModel.externalPacksFlow.collectAsState()
    val selectedScene by viewModel.sceneFlow.collectAsState()
    val weatherSnap by viewModel.weatherFlow.collectAsState()
    val weatherCity by viewModel.weatherCityFlow.collectAsState()
    val weatherRefreshing by viewModel.weatherRefreshingFlow.collectAsState()
    val weatherError by viewModel.weatherErrorFlow.collectAsState()
    val weatherUpdatedAt by viewModel.weatherUpdatedAtFlow.collectAsState()
    val weatherRecentCities by viewModel.weatherRecentCitiesFlow.collectAsState()
    val mcpOverrideScene by SceneAutoDetector.mcpOverrideSceneFlow.collectAsState()
    val deskThemeName by viewModel.deskThemeNameFlow.collectAsState()
    val autoDayNight by viewModel.autoDayNightFlow.collectAsState()
    val emotionPreviewActive by viewModel.emotionPreviewActiveFlow.collectAsState()
    val isDisconnected by viewModel.isDisconnectedFlow.collectAsState()
    val playbackState by LocalMusicPlayer.stateFlow.collectAsState()

    val activeExternalPack = remember(faceMode, externalPacks) {
        if (faceMode.startsWith("EXT:")) {
            val id = faceMode.removePrefix("EXT:")
            externalPacks.firstOrNull { it.id == id }
        } else null
    }
    val isWebpCharacter = activeExternalPack != null

    val context = LocalContext.current

    // 自动检测节日与时间（每 15s 刷新）
    var festivalInfo by remember { mutableStateOf(SceneAutoDetector.detectFestivalScene()) }
    var timeSceneInfo by remember { mutableStateOf(SceneAutoDetector.detectTimeScene()) }
    var textSceneInfo by remember { mutableStateOf<AutoSceneInfo?>(null) }

    // 实时监听系统音乐播放（支持本地 MP3、B站、网易云、QQ音乐、抖音等任意音源；排除小智自己说话时的 TTS）
    var isSystemMusicActive by remember { mutableStateOf(false) }
    LaunchedEffect(deviceState) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        var activeStreak = 0
        var quietStreak = 0
        while (true) {
            val playing = (am?.isMusicActive == true) && deviceState != DeviceState.SPEAKING
            if (playing) {
                activeStreak++
                quietStreak = 0
                if (activeStreak >= 2) isSystemMusicActive = true
            } else {
                quietStreak++
                activeStreak = 0
                if (quietStreak >= 3) isSystemMusicActive = false
            }
            delay(1000L)
        }
    }

    // 当小智通过 MCP 主动调用 self.scene.set 时，自动解除之前可能遗留的手动锁定
    LaunchedEffect(mcpOverrideScene) {
        if (mcpOverrideScene != null && selectedScene != null) {
            viewModel.setScene(null)
        }
    }

    // 每次收到新消息（含重复短语）智能识别场景意图：用户说的话优先，其次小智回复
    val latestMsgCount = messages.size
    LaunchedEffect(latestMsgCount) {
        val lastMsg = messages.lastOrNull() ?: return@LaunchedEffect
        val text = lastMsg.message
        LocalMemoryManager.recordChat(context, text, lastMsg.sender == "user")
        if (SceneAutoDetector.isResetToAutoCommand(text)) {
            textSceneInfo = null
            SceneAutoDetector.setMcpScene(null)
            if (selectedScene != null) viewModel.setScene(null)
            return@LaunchedEffect
        }
        val detected = SceneAutoDetector.detectSceneFromText(text)
        if (detected != null) {
            // 对话里明确说到活动/听歌/场景时，解除旧的手动锁定立刻响应
            if (selectedScene != null) viewModel.setScene(null)
            textSceneInfo = detected
            delay(detected.holdMs)
            if (textSceneInfo == detected) textSceneInfo = null
        }
    }

    // 对话过程中若服务器下发具体情绪（疑惑/思考/开心/伤心等），临时优先展示情绪图；
    // 回到待机约 8 秒无新对话后再恢复自动场景（手动「换表情」预览时不会自动收回）
    var liveEmotionHold by remember { mutableStateOf(false) }
    LaunchedEffect(emotion, deviceState, emotionPreviewActive) {
        val emo = emotion.lowercase()
        if (emo != "neutral" && !emotionPreviewActive) {
            liveEmotionHold = true
            if (deviceState == DeviceState.IDLE || deviceState == DeviceState.FATAL_ERROR) {
                delay(8_000L)
                liveEmotionHold = false
            }
        } else {
            liveEmotionHold = false
        }
    }

    // 智能场景优先级：
    //   对话活跃情绪(非neutral) > 语音/MCP指令 > 本地/系统音乐播放(非说话时) > 对话识别场景 > 手动选择 > 节日 > 天气(雨雪/晴) > 夜晚
    val anyMusicPlaying = playbackState.isPlaying || isSystemMusicActive
    val isLiveChatEmotion = emotion.lowercase() != "neutral" && (
        deviceState == DeviceState.SPEAKING ||
            deviceState == DeviceState.LISTENING ||
            deviceState == DeviceState.CONNECTING ||
            deviceState == DeviceState.STARTING ||
            liveEmotionHold
        )
    val resolvedSceneInfo: AutoSceneInfo? = remember(
        selectedScene, mcpOverrideScene, anyMusicPlaying, playbackState.isPlaying,
        deviceState, textSceneInfo, festivalInfo, weatherSnap, timeSceneInfo,
        isWebpCharacter, activeExternalPack, emotionPreviewActive, isLiveChatEmotion
    ) {
        fun allowed(s: String?): Boolean {
            if (s == null) return false
            return activeExternalPack == null || s in activeExternalPack.scenes
        }
        when {
            !isWebpCharacter -> null
            isLiveChatEmotion && (deviceState == DeviceState.SPEAKING || deviceState == DeviceState.LISTENING) -> null
            mcpOverrideScene != null && allowed(mcpOverrideScene!!.scene) -> mcpOverrideScene
            anyMusicPlaying && deviceState != DeviceState.SPEAKING && allowed("music") -> {
                AutoSceneInfo("music", if (playbackState.isPlaying) "播放中" else "听歌")
            }
            textSceneInfo != null && allowed(textSceneInfo!!.scene) -> textSceneInfo
            selectedScene != null && allowed(selectedScene) -> AutoSceneInfo(selectedScene, "手动")
            emotionPreviewActive -> null
            isLiveChatEmotion -> null
            festivalInfo != null && allowed(festivalInfo!!.scene) -> festivalInfo
            weatherSnap?.scene != null && allowed(weatherSnap!!.scene) -> AutoSceneInfo(
                weatherSnap!!.scene,
                "${weatherSnap!!.label}${if (weatherSnap!!.tempC.isNotBlank()) " ${weatherSnap!!.tempC}°C" else ""}"
            )
            timeSceneInfo != null && allowed(timeSceneInfo!!.scene) -> timeSceneInfo
            else -> null
        }
    }
    val effectiveScene = resolvedSceneInfo?.scene

    val deskTheme = remember(deskThemeName) {
        if (deskThemeName == "BLACK_GOLD") DeskTheme.BLACK_GOLD else DeskTheme.SAKURA_FRESH
    }

    var showTextInput by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }

    val activity = context as? Activity
    val isScreenSleeping by DevicePowerController.screenSleepFlow.collectAsState()
    val brightnessOverride by DevicePowerController.brightnessOverrideFlow.collectAsState()
    val timerState by TimerManager.timerFlow.collectAsState()
    val dailyAlarms by DailyAlarmManager.alarmsFlow.collectAsState()
    val activeAlarm by DailyAlarmManager.activeAlertFlow.collectAsState()
    val showLiteracy by LiteracyState.openFlow.collectAsState()

    DisposableEffect(activity, keepScreenOn, isScreenSleeping, brightnessOverride) {
        val window = activity?.window
        if (keepScreenOn && !isScreenSleeping) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.attributes = window?.attributes?.apply {
                screenBrightness = brightnessOverride ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (isScreenSleeping) {
                window?.attributes = window?.attributes?.apply { screenBrightness = 0.01f }
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var lastLoadedDate by remember { mutableStateOf(DailyTaskManager.today()) }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("M月d日 EEEE", Locale.CHINESE)
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            festivalInfo = SceneAutoDetector.detectFestivalScene()
            timeSceneInfo = SceneAutoDetector.detectTimeScene()
            viewModel.applyAutoDayNightIfNeeded()
            DailyAlarmManager.checkDueAlarms(context)
            val curDate = DailyTaskManager.today()
            if (curDate != lastLoadedDate) {
                lastLoadedDate = curDate
                DailyTaskManager.ensureLoaded(context)
                XiaozhiWidgetProvider.refreshAll(context)
            }
            if (weatherSnap != null && (weatherSnap!!.maxTempC.isBlank() || weatherSnap!!.humidity.isBlank())) {
                viewModel.refreshWeatherNow()
            }
            delay(15000)
        }
    }

    var showMore by remember { mutableStateOf(false) }
    var proactiveLevel by remember { mutableStateOf(context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getString("proactive_level", "适中") ?: "适中") }
    var bgStyle by remember { mutableStateOf(context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).getString("bg_style", "贴图") ?: "贴图") }
    var proactiveHint by remember { mutableStateOf<String?>(null) }
    var dismissedProactiveHint by remember { mutableStateOf<String?>(null) }
    var showWeather by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var timerInitialTab by remember { mutableStateOf(0) }
    var showRolePanel by remember { mutableStateOf(false) }
    // 每日任务：面板开关走 DailyTaskManager.panelOpenFlow，小组件点击也能打开
    val showTasks by DailyTaskManager.panelOpenFlow.collectAsState()
    val dailyTasks by DailyTaskManager.tasksFlow.collectAsState()
    val taskStreak by DailyTaskManager.streakFlow.collectAsState()
    val runningTaskId by DailyTaskManager.runningTaskIdFlow.collectAsState()
    // 本地记忆（方案 A：优先外置 SD 卡 /storage/<VOL>/XiaozhiMemory/memories.json）
    val showMemory by LocalMemoryManager.panelOpenFlow.collectAsState()
    val memoryEntries by LocalMemoryManager.entriesFlow.collectAsState()
    val memoryTasksOnly by LocalMemoryManager.tasksOnlyFlow.collectAsState()
    val memoryAutoNight by LocalMemoryManager.autoNightFlow.collectAsState()
    val memoryStoragePath by LocalMemoryManager.storagePathFlow.collectAsState()
    LaunchedEffect(Unit) {
        DailyTaskManager.ensureLoaded(context)
        LocalMemoryManager.ensureLoaded(context)
        DailyAlarmManager.ensureLoaded(context)
    }
    // 任务倒计时到点自动打勾（手动打勾在面板里）
    LaunchedEffect(timerState?.isFinished, runningTaskId) {
        val taskId = runningTaskId
        if (timerState?.isFinished == true && taskId != null) {
            val allDone = DailyTaskManager.setDone(context, taskId, true)
            XiaozhiWidgetProvider.refreshAll(context)
            if (allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
            DailyTaskManager.runningTaskIdFlow.value = null
        }
    }

    val isLandscapeWide = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val todayKey = lastLoadedDate
    val taskDoneCount = dailyTasks.count { it.isDoneToday(todayKey) }
    val taskTotalCount = dailyTasks.size
    val currentMemoryRole = activeExternalPack?.label ?: "小智"
    val currentWeatherSummary = weatherSnap?.let {
        "${SceneAutoDetector.localizeWeatherLabel(0, it.label, it.scene)} ${it.tempC}°"
    }.orEmpty()
    val currentSceneLabel = effectiveScene?.let { sceneLabelMap[it] ?: it }.orEmpty()
    LaunchedEffect(taskDoneCount, taskTotalCount, currentMemoryRole, currentSceneLabel, currentWeatherSummary) {
        LocalMemoryManager.syncTodaySnapshot(
            context = context,
            role = currentMemoryRole,
            scene = currentSceneLabel,
            weather = currentWeatherSummary
        )
    }
    LaunchedEffect(isScreenSleeping, memoryAutoNight) {
        if (isScreenSleeping && memoryAutoNight) {
            LocalMemoryManager.syncTodaySnapshot(
                context = context,
                role = currentMemoryRole,
                scene = currentSceneLabel,
                weather = currentWeatherSummary
            )
        }
    }
    LaunchedEffect(proactiveLevel, weatherSnap?.label, weatherSnap?.maxTempC, weatherSnap?.minTempC, weatherSnap?.humidity, taskTotalCount, taskDoneCount, memoryEntries.size, memoryTasksOnly) {
        if (proactiveLevel == "安静") { proactiveHint = null; return@LaunchedEffect }
        val ws = weatherSnap
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val yesterdayCare = LocalMemoryManager.getYesterdayCareLine(context)
        val weatherAdvice = SceneAutoDetector.buildWeatherAdvice(ws)
        val zhWeather = ws?.let { SceneAutoDetector.localizeWeatherLabel(0, it.label, it.scene) }.orEmpty()
        val isAlertWeather = ws != null && (
            ws.scene == "rain" || ws.scene == "snow" ||
                "霾" in zhWeather || "雾" in zhWeather || "沙" in zhWeather
            )
        proactiveHint = when {
            hour in 7..9 && ws != null -> buildString {
                append("早上好，今天${ws.tempC}°$zhWeather")
                if (!weatherAdvice.isNullOrBlank()) append("，").append(weatherAdvice)
                if (!yesterdayCare.isNullOrBlank()) append("。").append(yesterdayCare)
            }
            hour in 7..9 && yesterdayCare != null -> "早上好～$yesterdayCare"
            isAlertWeather && !weatherAdvice.isNullOrBlank() -> weatherAdvice
            taskTotalCount > taskDoneCount && hour >= 20 -> "还有${taskTotalCount - taskDoneCount}个任务没完成，要一起收尾吗"
            proactiveLevel == "活泼" && !weatherAdvice.isNullOrBlank() -> weatherAdvice
            proactiveLevel == "活泼" -> "记得喝水，起来活动一下吧"
            else -> null
        }
    }
    val activeTask = dailyTasks.firstOrNull { it.id == runningTaskId }
        ?: dailyTasks.firstOrNull { !it.isDoneToday(todayKey) }
    val isTaskTimerRunning = runningTaskId != null && timerState != null && !timerState!!.isFinished
    val openWeatherPanel = {
        showMore = false
        showTimer = false
        showRolePanel = false
        DailyTaskManager.panelOpenFlow.value = false
        showWeather = true
    }
    val openTasksPanel = {
        showMore = false
        showWeather = false
        showTimer = false
        showRolePanel = false
        DailyTaskManager.ensureLoaded(context)
        DailyTaskManager.panelOpenFlow.value = true
    }
    val startActiveTask: (DailyTask) -> Unit = { task ->
        DailyTaskManager.runningTaskIdFlow.value = task.id
        TimerManager.startTimer(context, task.minutes * 60, task.name)
    }
    val completeActiveTask: (DailyTask) -> Unit = { task ->
        if (runningTaskId == task.id) TimerManager.dismiss()
        val allDone = DailyTaskManager.setDone(context, task.id, true)
        XiaozhiWidgetProvider.refreshAll(context)
        if (allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
    }
    val cancelActiveTask = {
        TimerManager.cancel()
        Unit
    }
    var showHomeTaskCard by remember {
        mutableStateOf(
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getBoolean("show_home_task_card", true)
        )
    }
    val setShowHomeTaskCard: (Boolean) -> Unit = { visible ->
        showHomeTaskCard = visible
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("show_home_task_card", visible).apply()
    }
    val density = LocalDensity.current
    val screenConfig = LocalConfiguration.current
    val screenWidthPx = with(density) { screenConfig.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { screenConfig.screenHeightDp.dp.toPx() }
    val cardWidthPx = with(density) { 220.dp.toPx() }
    val cardHeightPx = with(density) { 170.dp.toPx() }
    val startPadPx = with(density) { 20.dp.toPx() }
    val maxTaskOffsetX = (screenWidthPx - cardWidthPx - startPadPx * 2f).coerceAtLeast(0f)
    val maxTaskHalfY = ((screenHeightPx - cardHeightPx) / 2f - with(density) { 24.dp.toPx() }).coerceAtLeast(0f)
    var taskOffsetX by remember {
        mutableStateOf(
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getFloat("home_task_offset_x", 0f).coerceIn(0f, maxTaskOffsetX)
        )
    }
    var taskOffsetY by remember {
        mutableStateOf(
            context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                .getFloat("home_task_offset_y", 0f).coerceIn(-maxTaskHalfY, maxTaskHalfY)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(deskTheme.bgTop, deskTheme.bgBottom)))
            // 侧边条（更多/天气/定时/角色）打开时，点条外空白处关闭；表情区/Dock 等可点击子元素优先响应，不被挡住
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = showMore || showWeather || showTimer || showRolePanel
            ) { showMore = false; showWeather = false; showTimer = false; showRolePanel = false }
    ) {
        // 主页背景图：角色模式用贴图，矢量模式保持纯色背景
        val isVectorFace = faceMode == "ROBOT" || faceMode == "EMOJI"
        val usePureBg = isVectorFace || bgStyle == "纯色"
        val homeBg = remember(deskThemeName, usePureBg) {
            if (usePureBg) null else runCatching {
                context.assets.open(if (deskThemeName == "BLACK_GOLD") "ui/bg_dark.webp" else "ui/bg_light.webp").use {
                    BitmapFactory.decodeStream(it)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (homeBg != null) {
            Image(bitmap = homeBg, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (!usePureBg) Canvas(modifier = Modifier.fillMaxSize()) {
            val rnd = kotlin.random.Random(42)
            repeat(70) {
                val x = rnd.nextFloat() * size.width
                val y = rnd.nextFloat() * size.height
                val r = 1.5f + rnd.nextFloat() * 3.5f
                drawCircle(
                    color = if (deskThemeName == "BLACK_GOLD") Color.White.copy(alpha = 0.25f + rnd.nextFloat() * 0.5f)
                    else Color(0xFFFFC7D6).copy(alpha = 0.35f),
                    radius = r,
                    center = androidx.compose.ui.geometry.Offset(x, y)
                )
            }
        }
        // 已去掉角色场景自带背景，统一使用 App 双主题渐变（少女清新粉白 / 黑金）
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部：右侧只留设置按钮（更多已移到底部 Dock，时钟/天气居中且可点天气定位）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 左上标题（UI稿：AI桌宠 / 米苏小屋）
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(42.dp)
                            .background(deskTheme.accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text("🐾", fontSize = 20.sp) }
                    Column {
                        Text(
                            if (deskThemeName == "BLACK_GOLD") "米苏小屋" else "AI 桌宠",
                            fontSize = 19.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary
                        )
                        Text(
                            if (deskThemeName == "BLACK_GOLD") "MISU HOME" else "AI DESK COMPANION",
                            fontSize = 9.sp, color = deskTheme.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deskTheme.surface.copy(alpha = 0.6f),
                        modifier = Modifier.clickable(enabled = isDisconnected) { viewModel.reconnectNow() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(8.dp).background(if (isDisconnected) Color(0xFFD9534F) else Color(0xFF2FBF8F), CircleShape))
                            Text(if (isDisconnected) "未连接 · 重连" else "已连接", fontSize = 13.sp, color = deskTheme.textPrimary)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // 定稿顶部切换：矢量|角色、亮色|暗色|自动（老功能入口不变）
                SegmentedToggle(
                    options = listOf("矢量", "角色"),
                    selectedIndex = if (faceMode == "ROBOT" || faceMode == "EMOJI") 0 else 1,
                    deskTheme = deskTheme
                ) { idx ->
                    if (idx == 0) viewModel.setFaceMode("ROBOT")
                    else {
                        val firstExt = externalPacks.firstOrNull()
                        if (firstExt != null) viewModel.setFaceMode("EXT:${firstExt.id}")
                    }
                }
                SegmentedToggle(
                    options = listOf("亮色", "暗色", "自动"),
                    selectedIndex = when {
                        autoDayNight -> 2
                        deskThemeName == "BLACK_GOLD" -> 1
                        else -> 0
                    },
                    deskTheme = deskTheme
                ) { idx ->
                    when (idx) {
                        0 -> { viewModel.setAutoDayNight(false); viewModel.setDeskTheme("SAKURA_FRESH") }
                        1 -> { viewModel.setAutoDayNight(false); viewModel.setDeskTheme("BLACK_GOLD") }
                        else -> viewModel.setAutoDayNight(true)
                    }
                }
                // 设置单独放右上角，加大点击区，与其他按钮拉开距离防误触
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(56.dp)
                        .background(deskTheme.surface.copy(alpha = 0.55f), CircleShape)
                        .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.18f), CircleShape)
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "设置",
                        tint = deskTheme.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                }
            }

            if (deskMode) {
                DeskDockView(
                    modifier = Modifier.weight(1f),
                    deskTheme = deskTheme,
                    faceMode = faceMode,
                    externalPack = activeExternalPack,
                    scene = effectiveScene,
                    sceneReason = resolvedSceneInfo?.reason,
                    clockText = clockText,
                    dateText = dateText,
                    weatherSnap = weatherSnap,
                    timerState = timerState,
                    emotion = emotion,
                    deviceState = deviceState,
                    statusHint = statusHint,
                    lastUserText = lastUserText,
                    lastAssistantText = lastAssistantText,
                    nowPlayingTitle = playbackState.currentTrack?.title,
                    isMusicPlaying = playbackState.isPlaying,
                    onOpenMusic = onOpenMusic,
                    onTapWeather = { openWeatherPanel() },
                    onTapClock = { viewModel.announceTimeLocally() },
                    onTapEmoji = { viewModel.toggleChatState() },
                    onSwipeLeft = { viewModel.toggleFaceMode() },
                    onSwipeRight = { viewModel.cycleScene() },
                    onSwipeUp = { showWeather = false; showTimer = false; showRolePanel = false; showMore = true },
                    onSwipeDown = { DevicePowerController.screenSleepFlow.value = true },
                    onDoubleTapFace = { viewModel.previewNextEmotion() },
                    onExpandDialogue = { viewModel.toggleDeskMode() },
                    isDisconnected = isDisconnected,
                    onTapReconnect = { viewModel.reconnectNow() },
                    isCompactWidth = !isLandscapeWide,
                    portraitTaskSlot = if (!isLandscapeWide && showHomeTaskCard) {
                        {
                            HomeTaskCompactBar(
                                deskTheme = deskTheme,
                                doneCount = taskDoneCount,
                                totalCount = taskTotalCount,
                                streakDays = taskStreak,
                                activeTask = activeTask,
                                timerState = if (isTaskTimerRunning) timerState else null,
                                onOpenPanel = openTasksPanel,
                                onStart = startActiveTask,
                                onComplete = completeActiveTask,
                                onCancelTimer = cancelActiveTask,
                                onDismiss = { setShowHomeTaskCard(false) }
                            )
                        }
                    } else null
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = deskTheme.surface.copy(alpha = 0.65f),
                            modifier = Modifier.clickable { viewModel.toggleDeskMode() }
                        ) {
                            Text(
                                "‹ 返回桌搭",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = deskTheme.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                        Text(
                            text = emotionEmojiMap[emotion.lowercase()] ?: "😐",
                            style = TextStyle(fontSize = 40.sp, lineHeight = 44.sp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = statusHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = deskTheme.textSecondary
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        reverseLayout = true,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages.reversed()) { message ->
                            ChatMessageItem(message, deskTheme)
                        }
                    }
                }
            }

            if (showTextInput) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("输入指令，例如：打开B站 / 打开投屏", color = deskTheme.textSecondary.copy(alpha = 0.7f))
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = deskTheme.textPrimary,
                            unfocusedTextColor = deskTheme.textPrimary,
                            focusedBorderColor = deskTheme.accent,
                            unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.4f),
                            cursorColor = deskTheme.accent
                        )
                    )
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendTextMessage(inputText)
                                inputText = ""
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "发送",
                            tint = deskTheme.eyeColor
                        )
                    }
                }
            }

            // 底部毛玻璃 Dock：说话/音乐/识字/遥控/主题/输入 | 更多
            val btnLabel = when (deviceState) {
                DeviceState.LISTENING -> "暂停"
                DeviceState.SPEAKING -> "打断"
                DeviceState.CONNECTING, DeviceState.STARTING -> "连接中"
                else -> "说话"
            }
            val btnIcon = when (deviceState) {
                DeviceState.LISTENING -> Icons.Default.Mic
                DeviceState.SPEAKING -> Icons.Default.Stop
                else -> Icons.Default.MicOff
            }
            Box(
                modifier = Modifier
                    .widthIn(max = 860.dp).fillMaxWidth().padding(vertical = 8.dp)
                    .frostedGlass(deskTheme, RoundedCornerShape(36.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 说话主按钮
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.toggleChatState() },
                            modifier = Modifier.size(58.dp)
                                .shadow(12.dp, CircleShape, ambientColor = Color(0xFFF27BB5).copy(alpha = 0.6f), spotColor = Color(0xFFF27BB5).copy(alpha = 0.6f))
                                .background(
                                    Brush.verticalGradient(
                                        if (deviceState == DeviceState.SPEAKING)
                                            listOf(Color(0xFFF27B7B), Color(0xFFD9534F))
                                        else listOf(Color(0xFFFFB3D1), Color(0xFFF27BB5))
                                    ),
                                    CircleShape
                                )

                        ) {
                            Icon(btnIcon, contentDescription = btnLabel, tint = Color.White)
                        }
                        Text(btnLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = deskTheme.textPrimary)
                    }
                    DockItem(Icons.Default.MusicNote, "音乐", deskTheme, playbackState.isPlaying) { onOpenMusic() }
                    DockItem(Icons.Default.MenuBook, "识字", deskTheme, showLiteracy) { LiteracyState.openFlow.value = true }
                    DockItem(Icons.Default.SettingsRemote, "遥控", deskTheme, false) { onOpenIrRemote() }
                    DockItem(Icons.Default.Palette, "主题", deskTheme, false) { viewModel.toggleDeskTheme() }
                    DockItem(Icons.Default.Keyboard, "输入", deskTheme, showTextInput) { showTextInput = !showTextInput }
                    // 竖分隔线：把「更多」和常用功能隔开
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(40.dp)
                            .background(deskTheme.textSecondary.copy(alpha = 0.28f))
                    )
                    // 更多：accent 圆底 ···，点开右侧 240dp 毛玻璃条
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { showWeather = false; showTimer = false; showRolePanel = false; DailyTaskManager.panelOpenFlow.value = false; showMore = !showMore },
                            modifier = Modifier.size(54.dp)
                                .shadow(8.dp, CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        if (showMore) listOf(deskTheme.accent, deskTheme.accent)
                                        else listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.45f))
                                    ),
                                    CircleShape
                                )

                        ) {
                            Icon(
                                Icons.Default.MoreHoriz,
                                contentDescription = "更多",
                                tint = if (showMore) Color.White else deskTheme.textSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text("更多", fontSize = 12.sp, color = if (showMore) deskTheme.accent else deskTheme.textSecondary)
                    }
                }
            }
        }

        // 横屏三栏左栏：时钟+天气信息卡 + 今日任务卡（对齐慕思 UI 稿，毛玻璃无重叠）
        if (deskMode && isLandscapeWide) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 60.dp)
                    .width(248.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeWeatherAndClockCard(
                    deskTheme = deskTheme,
                    clockText = clockText,
                    dateText = dateText,
                    weatherSnap = weatherSnap,
                    onTapClock = { viewModel.announceTimeLocally() },
                    onTapWeather = { openWeatherPanel() }
                )
                if (showHomeTaskCard) {
                    HomeDailyTasksCard(
                        deskTheme = deskTheme,
                        tasks = dailyTasks,
                        todayKey = todayKey,
                        doneCount = taskDoneCount,
                        totalCount = taskTotalCount,
                        onToggleTask = { task ->
                            val allDone = DailyTaskManager.toggleDone(context, task.id)
                            XiaozhiWidgetProvider.refreshAll(context)
                            if (allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
                        },
                        onOpenAll = openTasksPanel
                    )
                }
            }
        }

        val hintText = proactiveHint
        if (deskMode && hintText != null && hintText != dismissedProactiveHint &&
            !showMore && !showWeather && !showTimer && !showRolePanel && !showTasks && !showMemory
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = if (isLandscapeWide) 62.dp else 248.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
                    .widthIn(max = if (isLandscapeWide) 520.dp else 380.dp)
                    .frostedGlass(deskTheme, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "💬 $hintText",
                        fontSize = 14.sp,
                        color = deskTheme.textPrimary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable { dismissedProactiveHint = hintText },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "关闭提醒",
                            tint = deskTheme.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 右侧角色切换：默认收起为贴边小标签，点击后展开完整「切换角色 · 5」卡片
        val fiveRoles = remember {
            listOf(
                Triple("米苏", "温柔 · 治愈", "酷酷绅士"),
                Triple("米橙", "活泼 · 开朗", "活泼开朗"),
                Triple("慕思", "安静 · 陪伴", "安静陪伴"),
                Triple("泡芙", "奶软 · 贪吃", "奶软贪吃"),
                Triple("米糕", "呆萌 · 晚安", "呆萌晚安")
            )
        }
        val currentRolePair = remember(externalPacks, faceMode) {
            fiveRoles.firstOrNull { (name, _, _) ->
                val pack = externalPacks.firstOrNull { it.label.contains(name) || it.id.contains(name, ignoreCase = true) }
                    ?: if (name == "泡芙") externalPacks.firstOrNull() else null
                pack != null && faceMode == "EXT:${pack.id}"
            }
        }
        val collapsedRolePack = remember(activeExternalPack, currentRolePair, externalPacks) {
            activeExternalPack ?: currentRolePair?.let { (name, _, _) ->
                externalPacks.firstOrNull { it.label.contains(name) || it.id.contains(name, ignoreCase = true) }
            }
        }
        val collapsedRoleName = currentRolePair?.first ?: activeExternalPack?.label?.take(2) ?: "角色"

        if (deskMode && !showRolePanel && !showMore && !showWeather && !showTimer && !showTasks && !showMemory) {
            RoleSwitcherTab(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                deskTheme = deskTheme,
                roleName = collapsedRoleName,
                rolePack = collapsedRolePack,
                onClick = {
                    showMore = false
                    showWeather = false
                    showTimer = false
                    DailyTaskManager.panelOpenFlow.value = false
                    showRolePanel = true
                }
            )
        }

        AnimatedVisibility(
            visible = deskMode && showRolePanel && !showMore && !showWeather && !showTimer && !showTasks && !showMemory,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            RoleSwitcherPanel(
                deskTheme = deskTheme,
                roles = fiveRoles,
                externalPacks = externalPacks,
                faceMode = faceMode,
                onSelectPack = { pack ->
                    viewModel.setFaceMode("EXT:${pack.id}")
                    showRolePanel = false
                },
                onClose = { showRolePanel = false }
            )
        }

        // 更多：右侧滑入毛玻璃条，不遮挡左侧表情区与底部 Dock
        AnimatedVisibility(
            visible = showMore,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = deskTheme.surface.copy(alpha = 0.78f),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
                    .width(240.dp)
                    .fillMaxHeight()
                    .border(
                        width = 1.dp,
                        color = deskTheme.textSecondary.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(36.dp)
                    )
                    // 吞掉条内点击，避免冒泡到根布局把面板关掉
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("更多", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                        IconButton(onClick = { showMore = false }) {
                            Icon(Icons.Default.Close, contentDescription = "关闭更多", tint = deskTheme.textSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    MoreRow("显示", if (deskMode) "桌搭" else "列表", deskTheme) { viewModel.toggleDeskMode() }
                    if (deskMode) {
                        val faceLabel = when {
                            activeExternalPack != null -> activeExternalPack.label
                            faceMode == "ROBOT" || faceMode.startsWith("EXT:") -> "大眼"
                            else -> "Emoji"
                        }
                        MoreRow("脸", faceLabel, deskTheme) { viewModel.toggleFaceMode() }
                        if (faceMode != "EMOJI") {
                            MoreRow("换表情", emotionLabelMap[emotion.lowercase()] ?: emotion, deskTheme) { viewModel.previewNextEmotion() }
                        }
                        if (isWebpCharacter) {
                            val sceneText = when {
                                selectedScene != null -> sceneLabelMap[selectedScene] ?: selectedScene!!
                                effectiveScene != null -> "自动·${sceneLabelMap[effectiveScene] ?: effectiveScene}"
                                else -> "自动"
                            }
                            MoreRow("场景", sceneText, deskTheme) { viewModel.cycleScene() }
                        }
                    }
                    MoreRow("主题", deskTheme.label, deskTheme) { viewModel.toggleDeskTheme() }
                    MoreRow("背景", bgStyle, deskTheme) {
                        bgStyle = if (bgStyle == "贴图") "纯色" else "贴图"
                        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putString("bg_style", bgStyle).apply()
                    }
                    MoreRow("主动关心", proactiveLevel, deskTheme) {
                        proactiveLevel = when (proactiveLevel) { "安静" -> "适中"; "适中" -> "活泼"; else -> "安静" }
                        dismissedProactiveHint = null
                        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().putString("proactive_level", proactiveLevel).apply()
                    }
                    MoreRow("昼夜自动", if (autoDayNight) "开启(22-7点)" else "关闭", deskTheme) { viewModel.toggleAutoDayNight() }
                    MoreRow("音色", "去控制台", deskTheme) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://xiaozhi.me/console/agents")))
                        }.onFailure {
                            Toast.makeText(context, "请在浏览器打开 xiaozhi.me/console/agents 更换音色", Toast.LENGTH_SHORT).show()
                        }
                    }
                    MoreRow("屏幕", if (keepScreenOn) "常亮" else "息屏", deskTheme) { viewModel.toggleKeepScreenOn() }
                    MoreRow(
                        "天气定位",
                        run {
                            val area = weatherSnap?.let { SceneAutoDetector.localizeAreaName(it.area) }.orEmpty()
                            when {
                                weatherCity.isNotBlank() -> weatherCity
                                area.isNotBlank() -> area
                                else -> "自动定位"
                            }
                        },
                        deskTheme
                    ) { openWeatherPanel() }
                    MoreRow(
                        "定时",
                        when {
                            timerState == null -> "未设置"
                            timerState!!.isFinished -> "时间到"
                            else -> timerState!!.formattedRemaining()
                        },
                        deskTheme
                    ) { timerInitialTab = 0; showMore = false; showWeather = false; showRolePanel = false; showTimer = true }
                    MoreRow(
                        "定点闹钟",
                        run {
                            val onCount = dailyAlarms.count { it.enabled }
                            if (onCount == 0) "未开启" else "${onCount} 个已开"
                        },
                        deskTheme
                    ) { timerInitialTab = 1; showMore = false; showWeather = false; showRolePanel = false; showTimer = true }
                    MoreRow(
                        "今日任务",
                        run {
                            val today = DailyTaskManager.today()
                            val done = dailyTasks.count { it.isDoneToday(today) }
                            if (dailyTasks.isEmpty()) "未设置" else "$done/${dailyTasks.size}"
                        },
                        deskTheme
                    ) {
                        showMore = false; showWeather = false; showTimer = false; showRolePanel = false
                        DailyTaskManager.ensureLoaded(context)
                        DailyTaskManager.panelOpenFlow.value = true
                    }
                    MoreRow("主页任务卡", if (showHomeTaskCard) "显示" else "隐藏", deskTheme) {
                        setShowHomeTaskCard(!showHomeTaskCard)
                    }
                    MoreRow(
                        "本地记忆",
                        if (memoryEntries.isEmpty()) "去记录" else "${memoryEntries.size} 条",
                        deskTheme
                    ) {
                        showMore = false; showWeather = false; showTimer = false; showRolePanel = false
                        DailyTaskManager.panelOpenFlow.value = false
                        LocalMemoryManager.ensureLoaded(context, forceReprobe = true)
                        LocalMemoryManager.syncTodaySnapshot(
                            context = context,
                            role = currentMemoryRole,
                            scene = currentSceneLabel,
                            weather = currentWeatherSummary
                        )
                        LocalMemoryManager.panelOpenFlow.value = true
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("手势速查", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    listOf(
                        "左滑" to "换角色", "右滑" to "换场景", "上滑" to "打开更多",
                        "下滑" to "息屏", "双击" to "切换表情", "轻点脸蛋" to "互动"
                    ).forEach { (gesture, action) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(gesture, fontSize = 14.sp, color = deskTheme.textPrimary)
                            Text(action, fontSize = 14.sp, color = deskTheme.textSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // 天气定位：右侧滑入毛玻璃条（与更多条同风格），不全挡表情区与 Dock
        AnimatedVisibility(
            visible = showWeather,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            WeatherSidePanel(
                deskTheme = deskTheme,
                weatherSnap = weatherSnap,
                weatherCity = weatherCity,
                refreshing = weatherRefreshing,
                error = weatherError,
                updatedAtMs = weatherUpdatedAt,
                recentCities = weatherRecentCities,
                onClose = { showWeather = false },
                onSetCity = { viewModel.setWeatherCity(it) },
                onAutoLocate = { viewModel.clearWeatherCity() },
                onRefresh = { viewModel.refreshWeatherNow() }
            )
        }

        // 定时 / 定点闹钟：右侧滑入毛玻璃条（与天气条同风格）
        AnimatedVisibility(
            visible = showTimer,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            TimerSidePanel(
                deskTheme = deskTheme,
                timerState = timerState,
                alarms = dailyAlarms,
                initialTab = timerInitialTab,
                onClose = { showTimer = false },
                onStart = { minutes, label ->
                    TimerManager.startTimer(context, minutes * 60, label)
                },
                onCancel = { TimerManager.cancel() },
                onToggleAlarm = { id, enabled -> DailyAlarmManager.toggleEnabled(context, id, enabled) },
                onDeleteAlarm = { id -> DailyAlarmManager.deleteAlarm(context, id) },
                onAddAlarm = { hour, minute, label, repeat ->
                    DailyAlarmManager.addAlarm(context, hour, minute, label, repeat)
                }
            )
        }

        // 定点闹钟响铃提醒弹层
        val firingAlarm = activeAlarm
        if (firingAlarm != null) {
            DailyAlarmAlertOverlay(
                deskTheme = deskTheme,
                alarm = firingAlarm,
                onDismiss = { DailyAlarmManager.dismissAlert() },
                onSnooze = { DailyAlarmManager.snoozeAlert(context, 5) }
            )
        }

        // 本地记忆：居中大毛玻璃双栏面板（SD卡本地存储 / 第一人称蒸馏 / 隐私设置 / 一键清空）
        if (showMemory) {
            LocalMemoryPanel(
                deskTheme = deskTheme,
                entries = memoryEntries,
                tasksOnly = memoryTasksOnly,
                autoNight = memoryAutoNight,
                storagePath = memoryStoragePath,
                isCompactWidth = !isLandscapeWide,
                onClose = { LocalMemoryManager.panelOpenFlow.value = false },
                onToggleTasksOnly = { LocalMemoryManager.setTasksOnly(context, it) },
                onToggleAutoNight = { LocalMemoryManager.setAutoNight(context, it) },
                onClearAll = { LocalMemoryManager.clearAll(context) },
                onDistillToday = {
                    LocalMemoryManager.syncTodaySnapshot(
                        context = context,
                        role = currentMemoryRole,
                        scene = currentSceneLabel,
                        weather = currentWeatherSummary
                    )
                },
                onAddNote = { dateKey, note ->
                    LocalMemoryManager.addManualNote(context, note, dateKey)
                },
                onSpeakEntry = { entry ->
                    OfflineVoiceRecognizer.speakLocal(
                        context,
                        LocalMemoryManager.formatForSpeech(entry, memoryTasksOnly)
                    )
                }
            )
        }

        // 每日任务：居中大毛玻璃卡（进度/打勾/开始/新建），小组件点击也可打开
        if (showTasks) {
            DailyTasksPanel(
                deskTheme = deskTheme,
                tasks = dailyTasks,
                streakDays = taskStreak,
                timerState = timerState,
                runningTaskId = runningTaskId,
                onClose = { DailyTaskManager.panelOpenFlow.value = false },
                onToggleDone = { task ->
                    val allDone = DailyTaskManager.toggleDone(context, task.id)
                    XiaozhiWidgetProvider.refreshAll(context)
                    if (allDone) SceneAutoDetector.setMcpScene("newyear", "今日任务全部完成")
                },
                onStartTask = { task ->
                    DailyTaskManager.runningTaskIdFlow.value = task.id
                    TimerManager.startTimer(context, task.minutes * 60, task.name)
                },
                onDeleteTask = { task ->
                    if (runningTaskId == task.id) DailyTaskManager.runningTaskIdFlow.value = null
                    DailyTaskManager.deleteTask(context, task.id)
                    XiaozhiWidgetProvider.refreshAll(context)
                },
                onAddTask = { name, category, minutes, repeat ->
                    DailyTaskManager.addTask(context, name, category, minutes, repeat)
                    XiaozhiWidgetProvider.refreshAll(context)
                }
            )
        }

        // 到点提醒：居中毛玻璃大卡 + 遮罩，点「知道了」停铃关闭
        if (timerState?.isFinished == true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(deskTheme.bgBottom.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(40.dp),
                    color = deskTheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(0.72f)
                        .border(
                            width = 1.dp,
                            color = deskTheme.accent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(40.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("⏰", fontSize = 56.sp)
                        Text(
                            "时间到！",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = deskTheme.textPrimary
                        )
                        Text(
                            timerState!!.label,
                            fontSize = 22.sp,
                            color = deskTheme.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = deskTheme.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { TimerManager.dismiss() }
                        ) {
                            Text(
                                "知道了 / 停止响铃",
                                modifier = Modifier.padding(vertical = 16.dp),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (deskTheme == DeskTheme.SAKURA_FRESH || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.NEON_SAKURA) Color.White else Color(0xFF1A1A20),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        if (showLiteracy) {
            LiteracyOverlay(onClose = { LiteracyState.openFlow.value = false })
        }

        // 息屏时钟（定稿）：夜里只留大时钟、日期、明天天气和睡着的角色，轻点唤醒
        if (isScreenSleeping) {
            NightClockOverlay(
                clockText = clockText,
                dateText = dateText,
                weatherSnap = weatherSnap,
                externalPack = activeExternalPack,
                onWake = { DevicePowerController.screenSleepFlow.value = false }
            )
        }
    }
}

@Composable
private fun NightClockOverlay(
    clockText: String,
    dateText: String,
    weatherSnap: WeatherSnapshot?,
    externalPack: ExternalThemePack?,
    onWake: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.screenWidthDp >= LocalConfiguration.current.screenHeightDp
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF04101F), Color(0xFF071426))))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onWake
            )
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NightClockText(clockText, dateText, weatherSnap)
                NightClockCharacter(externalPack)
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                NightClockText(clockText, dateText, weatherSnap)
                NightClockCharacter(externalPack)
            }
        }
        Text(
            "轻点唤醒",
            fontSize = 14.sp,
            color = Color(0xFF7E97AD),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun NightClockText(clockText: String, dateText: String, weatherSnap: WeatherSnapshot?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(clockText, fontSize = 96.sp, fontWeight = FontWeight.Light, color = Color(0xFFF2EDE4))
        Text(dateText, fontSize = 22.sp, color = Color(0xFFC8D6E2))
        if (weatherSnap != null) {
            val range = if (weatherSnap.minTempC.isNotBlank() && weatherSnap.maxTempC.isNotBlank())
                " ${weatherSnap.minTempC}-${weatherSnap.maxTempC}°C" else ""
            Text(
                "明天 ${weatherSnap.label}$range",
                fontSize = 18.sp,
                color = Color(0xFF9FB8CC)
            )
        }
    }
}

@Composable
private fun NightClockCharacter(externalPack: ExternalThemePack?) {
    Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        if (externalPack != null) {
            val sleepFile = externalPack.resolveFile(
                emotion = "sleepy",
                deviceState = DeviceState.IDLE,
                scene = "night",
                useLoop = false
            )
            PaofuFace(
                emotion = "sleepy",
                deviceState = DeviceState.IDLE,
                externalFile = sleepFile,
                petEmotion = null,
                petPulseKey = 0,
                scene = "night",
                onIdleChanged = {}
            )
        } else {
            Text("🌙💤", fontSize = 72.sp)
        }
    }
}

@Composable
private fun DockItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    deskTheme: DeskTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val gradient = when (label) {
        "音乐" -> listOf(Color(0xFFB79CFF), Color(0xFF7B5FE8))
        "识字" -> listOf(Color(0xFF8FE3C0), Color(0xFF2FBF8F))
        "遥控" -> listOf(Color(0xFFFFC48F), Color(0xFFF2994A))
        "主题" -> listOf(Color(0xFFFFB3D1), Color(0xFFF27BB5))
        "输入" -> listOf(Color(0xFF9AD6FF), Color(0xFF4FB3E8))
        else -> listOf(deskTheme.accent, deskTheme.accent)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .shadow(10.dp, CircleShape, ambientColor = gradient[1].copy(alpha = 0.5f), spotColor = gradient[1].copy(alpha = 0.5f))
                .background(Brush.verticalGradient(gradient), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (selected) deskTheme.accent else deskTheme.textPrimary)
    }
}

@Composable
private fun MoreRow(title: String, value: String, deskTheme: DeskTheme, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(deskTheme.surface.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = deskTheme.textPrimary)
        Text("$value ›", fontSize = 15.sp, color = deskTheme.accent)
    }
}

@Composable
private fun WeatherSidePanel(
    deskTheme: DeskTheme,
    weatherSnap: WeatherSnapshot?,
    weatherCity: String,
    refreshing: Boolean,
    error: String?,
    updatedAtMs: Long,
    recentCities: List<String>,
    onClose: () -> Unit,
    onSetCity: (String) -> Unit,
    onAutoLocate: () -> Unit,
    onRefresh: () -> Unit
) {
    var cityInput by remember(weatherCity) { mutableStateOf(weatherCity) }
    val accentContent =
        if (deskTheme == DeskTheme.SAKURA_FRESH || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.NEON_SAKURA) {
            Color.White
        } else {
            Color(0xFF1A1A20)
        }
    val wEmoji = when (weatherSnap?.scene) {
        "snow" -> "❄️"
        "rain" -> "🌧️"
        "sunny" -> "☀️"
        else -> "☁️"
    }
    val zhLabel = weatherSnap?.let {
        SceneAutoDetector.localizeWeatherLabel(0, it.label, it.scene)
    } ?: "暂无天气"
    val snapArea = weatherSnap?.let { SceneAutoDetector.localizeAreaName(it.area) }.orEmpty()
    val displayCity = when {
        weatherCity.isNotBlank() -> weatherCity
        snapArea.isNotBlank() -> snapArea
        else -> "自动定位"
    }
    val updatedText = remember(updatedAtMs) {
        if (updatedAtMs > 0L) {
            "更新于 " + SimpleDateFormat("M月d日 HH:mm", Locale.CHINESE).format(Date(updatedAtMs))
        } else {
            "尚未更新"
        }
    }
    fun submitCity() {
        val target = cityInput.trim()
        if (target.isNotEmpty() && !refreshing) onSetCity(target)
    }

    Surface(
        shape = RoundedCornerShape(36.dp),
        color = deskTheme.surface.copy(alpha = 0.86f),
        shadowElevation = 18.dp,
        modifier = Modifier
            .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
            .width(300.dp)
            .fillMaxHeight()
            .border(
                width = 1.dp,
                color = deskTheme.textSecondary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(36.dp)
            )
            // 吞掉条内点击，避免冒泡到根布局把面板关掉
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("天气定位", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "关闭天气定位", tint = deskTheme.textSecondary)
                }
            }

            // 当前天气大字
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(wEmoji, fontSize = 34.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (weatherSnap?.tempC.isNullOrBlank()) "--°" else "${weatherSnap!!.tempC}°",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Light,
                        color = deskTheme.textPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(zhLabel, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = deskTheme.textPrimary)
                }
                val advice = SceneAutoDetector.buildWeatherAdvice(weatherSnap)
                if (!advice.isNullOrBlank()) {
                    Text(
                        text = "💡 $advice",
                        fontSize = 12.sp,
                        color = deskTheme.accent,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = deskTheme.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(displayCity, fontSize = 15.sp, color = deskTheme.textPrimary)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deskTheme.accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (weatherCity.isNotBlank()) "手动" else "自动",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 12.sp,
                            color = deskTheme.accent
                        )
                    }
                }
                Text(updatedText, fontSize = 13.sp, color = deskTheme.textSecondary)
                if (error != null) {
                    Text(error, fontSize = 13.sp, color = Color(0xFFD9534F))
                }
            }

            // 城市输入 + 定位
            OutlinedTextField(
                value = cityInput,
                onValueChange = { cityInput = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !refreshing,
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                placeholder = {
                    Text("输入城市，如 天津 / Tianjin", color = deskTheme.textSecondary.copy(alpha = 0.7f))
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submitCity() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = deskTheme.textPrimary,
                    unfocusedTextColor = deskTheme.textPrimary,
                    disabledTextColor = deskTheme.textSecondary,
                    focusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                    unfocusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                    disabledContainerColor = deskTheme.surface.copy(alpha = 0.35f),
                    focusedBorderColor = deskTheme.accent,
                    unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.35f),
                    cursorColor = deskTheme.accent
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.accent,
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (cityInput.isBlank() || refreshing) 0.45f else 1f)
                        .clickable(enabled = cityInput.isNotBlank() && !refreshing) { submitCity() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = accentContent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            if (refreshing) "定位中…" else "定位到此",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentContent
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (refreshing) 0.45f else 1f)
                        .border(
                            width = 1.dp,
                            color = deskTheme.textSecondary.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(enabled = !refreshing) { onAutoLocate() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = deskTheme.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("自动定位", fontSize = 15.sp, color = deskTheme.textPrimary)
                    }
                }
            }

            // 最近城市
            if (recentCities.isNotEmpty()) {
                Text("最近城市", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = deskTheme.textSecondary)
                recentCities.chunked(2).forEach { rowCities ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCities.forEach { city ->
                            val selected = city.equals(weatherCity, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) {
                                    deskTheme.accent.copy(alpha = 0.22f)
                                } else {
                                    deskTheme.surface.copy(alpha = 0.5f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (refreshing) 0.45f else 1f)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) {
                                            deskTheme.accent.copy(alpha = 0.6f)
                                        } else {
                                            deskTheme.textSecondary.copy(alpha = 0.25f)
                                        },
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = !refreshing) { onSetCity(city) }
                            ) {
                                Text(
                                    text = city,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    fontSize = 14.sp,
                                    color = if (selected) deskTheme.accent else deskTheme.textPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowCities.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 立即刷新
            Surface(
                shape = RoundedCornerShape(50),
                color = deskTheme.surface.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (refreshing) 0.45f else 1f)
                    .border(
                        width = 1.dp,
                        color = deskTheme.textSecondary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(enabled = !refreshing) { onRefresh() }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = deskTheme.accent
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            tint = deskTheme.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (refreshing) "刷新中…" else "立即刷新",
                        fontSize = 15.sp,
                        color = deskTheme.textPrimary
                    )
                }
            }
            Text(
                "换城市后主界面天气卡片与桌面小组件会同步更新；自动定位按当前网络位置。",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = deskTheme.textSecondary.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TimerSidePanel(
    deskTheme: DeskTheme,
    timerState: TimerState?,
    alarms: List<DailyAlarm> = emptyList(),
    initialTab: Int = 0,
    onClose: () -> Unit,
    onStart: (minutes: Int, label: String) -> Unit,
    onCancel: () -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteAlarm: (String) -> Unit = {},
    onAddAlarm: (Int, Int, String, String) -> Unit = { _, _, _, _ -> }
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var customMinutes by remember { mutableStateOf("") }
    var customLabel by remember { mutableStateOf("") }
    var alarmHour by remember { mutableStateOf("07") }
    var alarmMinute by remember { mutableStateOf("30") }
    var alarmLabel by remember { mutableStateOf("") }
    var alarmRepeat by remember { mutableStateOf("daily") }
    val accentContent =
        if (deskTheme == DeskTheme.SAKURA_FRESH || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.NEON_SAKURA) {
            Color.White
        } else {
            Color(0xFF1A1A20)
        }
    val presets = listOf(
        3 to "倒计时", 5 to "倒计时", 10 to "倒计时",
        15 to "做饭", 25 to "番茄钟", 30 to "倒计时"
    )
    val running = timerState != null && !timerState.isFinished

    Box(
        modifier = Modifier
            .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
            .width(300.dp)
            .fillMaxHeight()
            .frostedGlass(deskTheme, RoundedCornerShape(32.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (activeTab == 0) "定时倒计时" else "定点闹钟", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "关闭定时", tint = deskTheme.textSecondary)
                }
            }

            // 倒计时 / 定点闹钟 分段切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(deskTheme.surface.copy(alpha = 0.45f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("倒计时", "定点闹钟").forEachIndexed { idx, title ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) deskTheme.accent else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            title,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) accentContent else deskTheme.textSecondary
                        )
                    }
                }
            }

            if (activeTab == 1) {
                // 定点闹钟列表
                if (alarms.isEmpty()) {
                    Text(
                        "还没有定点闹钟，在下方添加一个吧",
                        fontSize = 13.sp,
                        color = deskTheme.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        alarms.forEach { alarm ->
                            val sceneTip = alarm.scene?.let { sceneLabelMap[it] ?: it }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(deskTheme.surface.copy(alpha = if (alarm.enabled) 0.65f else 0.35f))
                                    .border(
                                        1.dp,
                                        if (alarm.enabled) deskTheme.accent.copy(alpha = 0.45f)
                                        else deskTheme.textSecondary.copy(alpha = 0.14f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        alarm.formattedTime(),
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (alarm.enabled) deskTheme.textPrimary else deskTheme.textSecondary
                                    )
                                    Text(
                                        buildString {
                                            append(alarm.label)
                                            append(" · ")
                                            append(alarm.repeatLabel())
                                            if (!sceneTip.isNullOrBlank()) append(" · $sceneTip")
                                        },
                                        fontSize = 11.sp,
                                        color = deskTheme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { onToggleAlarm(alarm.id, it) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = deskTheme.accent)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteAlarm(alarm.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "删除闹钟",
                                        tint = deskTheme.textSecondary.copy(alpha = 0.7f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(deskTheme.textSecondary.copy(alpha = 0.16f))
                )

                Text("新增闹钟", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = deskTheme.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = alarmHour,
                        onValueChange = { alarmHour = it.filter { c -> c.isDigit() }.take(2) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("时", fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = deskTheme.textPrimary,
                            unfocusedTextColor = deskTheme.textPrimary,
                            focusedBorderColor = deskTheme.accent,
                            unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.3f)
                        )
                    )
                    Text(":", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                    OutlinedTextField(
                        value = alarmMinute,
                        onValueChange = { alarmMinute = it.filter { c -> c.isDigit() }.take(2) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("分", fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = deskTheme.textPrimary,
                            unfocusedTextColor = deskTheme.textPrimary,
                            focusedBorderColor = deskTheme.accent,
                            unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.3f)
                        )
                    )
                }
                OutlinedTextField(
                    value = alarmLabel,
                    onValueChange = { alarmLabel = it.take(12) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("标签（如：起床 / 接娃 / 刷牙早睡）", fontSize = 12.sp, color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = deskTheme.textPrimary,
                        unfocusedTextColor = deskTheme.textPrimary,
                        focusedBorderColor = deskTheme.accent,
                        unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.3f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("daily" to "每天", "weekday" to "工作日", "once" to "一次").forEach { (key, label) ->
                        val active = alarmRepeat == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) deskTheme.accent else deskTheme.surface.copy(alpha = 0.45f))
                                .clickable { alarmRepeat = key }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) accentContent else deskTheme.textSecondary
                            )
                        }
                    }
                }
                val hNum = alarmHour.toIntOrNull()
                val mNum = alarmMinute.toIntOrNull()
                val validAlarm = hNum != null && hNum in 0..23 && mNum != null && mNum in 0..59
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(deskTheme.accent)
                        .alpha(if (validAlarm) 1f else 0.45f)
                        .clickable(enabled = validAlarm) {
                            onAddAlarm(hNum!!, mNum!!, alarmLabel.trim().ifBlank { "日程提醒" }, alarmRepeat)
                            alarmLabel = ""
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("添加闹钟", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accentContent)
                }
                Text(
                    "到点会自动亮屏、语音播报并切换到对应场景。也可以对小智说“每天7点半提醒起床”。",
                    fontSize = 11.sp,
                    color = deskTheme.textSecondary.copy(alpha = 0.8f),
                    lineHeight = 16.sp
                )
            } else {

            if (running) {
                // 运行中：大号倒计时 + 进度条 + 取消
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        timerState!!.formattedRemaining(),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Light,
                        color = deskTheme.textPrimary
                    )
                    Text(timerState.label, fontSize = 16.sp, color = deskTheme.textSecondary)
                    val progress = if (timerState.totalSeconds > 0) {
                        1f - timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
                    } else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(deskTheme.textSecondary.copy(alpha = 0.22f), RoundedCornerShape(50))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(deskTheme.accent, RoundedCornerShape(50))
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFD9534F).copy(alpha = 0.6f), RoundedCornerShape(50))
                        .clickable { onCancel() }
                ) {
                    Text(
                        "取消定时",
                        modifier = Modifier.padding(vertical = 13.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD9534F),
                        textAlign = TextAlign.Center
                    )
                }
                Text(
                    "也可以点下面预设重新开始一个新定时。",
                    fontSize = 12.sp,
                    color = deskTheme.textSecondary.copy(alpha = 0.8f)
                )
            }

            Text("快捷预设", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = deskTheme.textSecondary)
            presets.chunked(2).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPresets.forEach { (minutes, label) ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = deskTheme.accent.copy(alpha = 0.16f),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, deskTheme.accent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                                .clickable { onStart(minutes, label) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "$minutes 分钟",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = deskTheme.textPrimary
                                )
                                if (label != "倒计时") {
                                    Text(label, fontSize = 12.sp, color = deskTheme.accent)
                                }
                            }
                        }
                    }
                }
            }

            Text("自定义", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = deskTheme.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { customMinutes = it.filter { c -> c.isDigit() }.take(3) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    placeholder = { Text("分钟", color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = deskTheme.textPrimary,
                        unfocusedTextColor = deskTheme.textPrimary,
                        focusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        unfocusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        focusedBorderColor = deskTheme.accent,
                        unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.35f),
                        cursorColor = deskTheme.accent
                    )
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it.take(12) },
                    modifier = Modifier.weight(1.2f),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    placeholder = { Text("标签（可选）", color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        val m = customMinutes.toIntOrNull()
                        if (m != null && m > 0) onStart(m, customLabel.trim().ifBlank { "倒计时" })
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = deskTheme.textPrimary,
                        unfocusedTextColor = deskTheme.textPrimary,
                        focusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        unfocusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        focusedBorderColor = deskTheme.accent,
                        unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.35f),
                        cursorColor = deskTheme.accent
                    )
                )
            }
            val customValid = (customMinutes.toIntOrNull() ?: 0) > 0
            Surface(
                shape = RoundedCornerShape(50),
                color = deskTheme.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (customValid) 1f else 0.45f)
                    .clickable(enabled = customValid) {
                        onStart(customMinutes.toInt(), customLabel.trim().ifBlank { "倒计时" })
                    }
            ) {
                Text(
                    "开始定时",
                    modifier = Modifier.padding(vertical = 13.dp),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentContent,
                    textAlign = TextAlign.Center
                )
            }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DailyAlarmAlertOverlay(
    deskTheme: DeskTheme,
    alarm: DailyAlarm,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val textStrong = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.86f)
                .frostedGlass(deskTheme, RoundedCornerShape(30.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("⏰", fontSize = 44.sp)
                Text(
                    alarm.formattedTime(),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = textStrong
                )
                Text(
                    "到时间${alarm.label}啦！",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = deskTheme.accent,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(deskTheme.surface.copy(alpha = 0.6f))
                            .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                            .clickable(onClick = onSnooze)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("稍后 5 分钟", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textStrong)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(deskTheme.accent)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("知道了", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTasksPanel(
    deskTheme: DeskTheme,
    tasks: List<DailyTask>,
    streakDays: Int,
    timerState: TimerState?,
    runningTaskId: String?,
    onClose: () -> Unit,
    onToggleDone: (DailyTask) -> Unit,
    onStartTask: (DailyTask) -> Unit,
    onDeleteTask: (DailyTask) -> Unit,
    onAddTask: (name: String, category: String, minutes: Int, repeatDaily: Boolean) -> Unit
) {
    var showNewTask by remember { mutableStateOf(false) }
    val today = DailyTaskManager.today()
    val doneCount = tasks.count { it.isDoneToday(today) }
    val allDone = tasks.isNotEmpty() && doneCount == tasks.size
    val accentContent =
        if (deskTheme == DeskTheme.SAKURA_FRESH || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.NEON_SAKURA) {
            Color.White
        } else {
            Color(0xFF1A1A20)
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deskTheme.bgBottom.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(40.dp),
            color = deskTheme.surface.copy(alpha = 0.92f),
            shadowElevation = 24.dp,
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.92f)
                .border(
                    1.dp,
                    deskTheme.textSecondary.copy(alpha = 0.18f),
                    RoundedCornerShape(40.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("今日任务", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "连续打卡 $streakDays 天 🔥",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = deskTheme.accent
                        )
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, contentDescription = "关闭今日任务", tint = deskTheme.textSecondary)
                        }
                    }
                }

                // 进度条
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(deskTheme.textSecondary.copy(alpha = 0.18f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    if (tasks.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(doneCount.toFloat() / tasks.size.toFloat())
                                .fillMaxHeight()
                                .background(deskTheme.accent, RoundedCornerShape(50))
                        )
                    }
                    Text(
                        if (tasks.isEmpty()) "还没有任务，点下面添加" else "已完成 $doneCount / ${tasks.size}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = deskTheme.textPrimary
                    )
                }

                if (allDone) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = deskTheme.accent.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, deskTheme.accent.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                    ) {
                        Text(
                            "🎆 今日任务全部完成，太棒了！连续打卡 $streakDays 天",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = deskTheme.textPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    tasks.forEach { task ->
                        val done = task.isDoneToday(today)
                        val running = runningTaskId == task.id && timerState != null && !timerState.isFinished
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = deskTheme.surface.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    deskTheme.textSecondary.copy(alpha = 0.16f),
                                    RoundedCornerShape(28.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // 打勾圆圈
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            if (done) deskTheme.accent else Color.Transparent,
                                            CircleShape
                                        )
                                        .border(2.dp, deskTheme.accent, CircleShape)
                                        .clickable { onToggleDone(task) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Text("✓", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accentContent)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.name,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (done) deskTheme.textSecondary else deskTheme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${task.category} · ${task.minutes}分钟${if (task.repeatDaily) " · 每天" else ""}",
                                        fontSize = 13.sp,
                                        color = deskTheme.textSecondary
                                    )
                                }
                                if (!done) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (running) deskTheme.surface.copy(alpha = 0.5f) else deskTheme.accent,
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                deskTheme.accent.copy(alpha = 0.6f),
                                                RoundedCornerShape(50)
                                            )
                                            .clickable(enabled = !running) { onStartTask(task) }
                                    ) {
                                        Text(
                                            if (running) timerState!!.formattedRemaining() else "开始",
                                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (running) deskTheme.accent else accentContent
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "删除任务",
                                        tint = deskTheme.textSecondary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showNewTask = true }
                ) {
                    Text(
                        "＋ 添加任务",
                        modifier = Modifier.padding(vertical = 14.dp),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentContent,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showNewTask) {
            NewTaskDialog(
                deskTheme = deskTheme,
                accentContent = accentContent,
                onDismiss = { showNewTask = false },
                onConfirm = { name, category, minutes, repeat ->
                    onAddTask(name, category, minutes, repeat)
                    showNewTask = false
                }
            )
        }
    }
}

@Composable
private fun NewTaskDialog(
    deskTheme: DeskTheme,
    accentContent: Color,
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String, minutes: Int, repeatDaily: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("学习") }
    var minutesChoice by remember { mutableStateOf(25) } // -1 = 自定义
    var customMinutes by remember { mutableStateOf("") }
    var repeatDaily by remember { mutableStateOf(true) }
    val minutes = if (minutesChoice > 0) minutesChoice else (customMinutes.toIntOrNull() ?: 0)
    val valid = name.isNotBlank() && minutes > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(deskTheme.bgBottom.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(40.dp),
            color = deskTheme.surface.copy(alpha = 0.96f),
            shadowElevation = 24.dp,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(0.8f)
                .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.18f), RoundedCornerShape(40.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { }
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = 26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("新建任务", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭新建任务", tint = deskTheme.textSecondary)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("任务名称，如 看书", color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = deskTheme.textPrimary,
                        unfocusedTextColor = deskTheme.textPrimary,
                        focusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        unfocusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                        focusedBorderColor = deskTheme.accent,
                        unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.35f),
                        cursorColor = deskTheme.accent
                    )
                )
                Text("分类", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DailyTaskManager.CATEGORIES.forEach { cat ->
                        val selected = category == cat
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) deskTheme.accent else deskTheme.accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, deskTheme.accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .clickable { category = cat }
                        ) {
                            Text(
                                cat,
                                modifier = Modifier.padding(vertical = 11.dp),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accentContent else deskTheme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Text("时长", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = deskTheme.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(10, 20, 25, 30, -1).forEach { choice ->
                        val selected = minutesChoice == choice
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) deskTheme.accent else deskTheme.accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, deskTheme.accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .clickable { minutesChoice = choice }
                        ) {
                            Text(
                                if (choice > 0) "${choice}分" else "自定义",
                                modifier = Modifier.padding(vertical = 11.dp),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accentContent else deskTheme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (minutesChoice < 0) {
                    OutlinedTextField(
                        value = customMinutes,
                        onValueChange = { customMinutes = it.filter { c -> c.isDigit() }.take(3) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        placeholder = { Text("自定义分钟数", color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = deskTheme.textPrimary,
                            unfocusedTextColor = deskTheme.textPrimary,
                            focusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                            unfocusedContainerColor = deskTheme.surface.copy(alpha = 0.55f),
                            focusedBorderColor = deskTheme.accent,
                            unfocusedBorderColor = deskTheme.textSecondary.copy(alpha = 0.35f),
                            cursorColor = deskTheme.accent
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("每天重复", fontSize = 16.sp, color = deskTheme.textPrimary)
                    // 自绘开关，避免引入额外组件样式差异
                    Box(
                        modifier = Modifier
                            .width(58.dp)
                            .height(32.dp)
                            .background(
                                if (repeatDaily) deskTheme.accent
                                else deskTheme.textSecondary.copy(alpha = 0.35f),
                                RoundedCornerShape(50)
                            )
                            .clickable { repeatDaily = !repeatDaily }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (repeatDaily) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 3.dp)
                                .size(26.dp)
                                .background(deskTheme.surface, CircleShape)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (valid) 1f else 0.45f)
                        .clickable(enabled = valid) {
                            onConfirm(name.trim(), category, minutes, repeatDaily)
                        }
                ) {
                    Text(
                        "添加任务",
                        modifier = Modifier.padding(vertical = 15.dp),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentContent,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    deskTheme: DeskTheme,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .shadow(8.dp, RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .shadow(if (selected) 6.dp else 0.dp, RoundedCornerShape(50))
                    .background(
                        if (selected) Brush.verticalGradient(listOf(Color.White, Color(0xFFEAF2FF))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Color(0xFF2E6FE8) else deskTheme.textSecondary
                )
            }
        }
    }
}

@Composable
private fun DeskDockView(
    modifier: Modifier = Modifier,
    deskTheme: DeskTheme,
    faceMode: String,
    externalPack: ExternalThemePack? = null,
    scene: String?,
    sceneReason: String? = null,
    clockText: String,
    dateText: String,
    weatherSnap: WeatherSnapshot? = null,
    timerState: TimerState? = null,
    emotion: String,
    deviceState: DeviceState,
    statusHint: String,
    lastUserText: String,
    lastAssistantText: String,
    nowPlayingTitle: String? = null,
    isMusicPlaying: Boolean = false,
    onOpenMusic: () -> Unit = {},
    onTapWeather: () -> Unit = {},
    onTapClock: () -> Unit = {},
    isDisconnected: Boolean = false,
    onTapReconnect: () -> Unit = {},
    isCompactWidth: Boolean = false,
    portraitTaskSlot: (@Composable () -> Unit)? = null,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onDoubleTapFace: () -> Unit = {},
    onExpandDialogue: () -> Unit = {},
    onTapEmoji: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live2d_pulse")
    // 01 待机呼吸：2.8s 周期 Ease-In-Out，缩放 100% -> 103%，轻摆 ±2°（脚底为轴）
    val idleBreath by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_breath"
    )
    val idleSwayDeg by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_sway"
    )
    // 02 说话口型：轻弹跳 4dp + 声纹节奏缩放
    val speakWavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "speak_wave"
    )
    val speakBounceDp by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speak_bounce"
    )
    val speakRhythm by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speak_rhythm"
    )
    // 03 倾听歪头：平滑歪头 ~8° + 耳部发光脉冲
    val listenPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "listen_pulse"
    )
    val targetTiltDeg = when (deviceState) {
        DeviceState.LISTENING -> 8f
        DeviceState.SPEAKING -> idleSwayDeg * 0.45f
        else -> idleSwayDeg
    }
    val animatedTiltDeg by animateFloatAsState(
        targetValue = targetTiltDeg,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "head_tilt"
    )
    val bounceDp = when (deviceState) {
        DeviceState.SPEAKING -> speakBounceDp
        DeviceState.LISTENING -> -1.5f * listenPulse
        else -> 0f
    }
    val emojiScale = when (deviceState) {
        DeviceState.SPEAKING -> 1.0f + 0.03f * speakRhythm
        DeviceState.LISTENING -> 1.0f + 0.02f * listenPulse
        else -> idleBreath
    }
    val liveScaleX = when (deviceState) {
        DeviceState.SPEAKING -> 1.0f + 0.015f * speakRhythm
        DeviceState.LISTENING -> 1.0f + 0.015f * listenPulse
        else -> idleBreath
    }
    val liveScaleY = when (deviceState) {
        DeviceState.SPEAKING -> 1.0f + 0.032f * speakRhythm
        DeviceState.LISTENING -> 1.0f + 0.02f * listenPulse
        else -> idleBreath
    }
    // 自然眨眼微节拍（每 3-4 秒轻颤一次，不频繁重载 WebP 防闪烁）
    var blinkPulse by remember { mutableStateOf(false) }
    LaunchedEffect(deviceState) {
        if (deviceState != DeviceState.IDLE) {
            blinkPulse = false
            return@LaunchedEffect
        }
        while (true) {
            delay((3200L..4200L).random())
            blinkPulse = true
            delay(130L)
            blinkPulse = false
        }
    }
    val blinkScaleY by animateFloatAsState(
        targetValue = if (blinkPulse) 0.985f else 1f,
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "blink_squash"
    )
    val stageDensity = LocalDensity.current

    var petEmotion by remember { mutableStateOf<String?>(null) }
    var petHint by remember { mutableStateOf<String?>(null) }
    var petPulseKey by remember { mutableStateOf(0) }

    LaunchedEffect(petPulseKey) {
        if (petPulseKey > 0) {
            delay(2400)
            petEmotion = null
            petHint = null
        }
    }

    val petReactions = remember(externalPack?.id) {
        val all = listOf(
            "happy" to "摸摸头好开心！",
            "loving" to "贴贴~ 最喜欢你啦",
            "winking" to "给你抛个媚眼！",
            "embarrassed" to "嘿嘿，别戳脸呀~",
            "delicious" to "有好吃的吗？",
            "sparkle" to "哇，眼睛亮晶晶✨",
            "laughing" to "哈哈好痒呀！"
        )
        if (externalPack != null && externalPack.emotions.isNotEmpty()) {
            all.filter { it.first in externalPack.emotions }.ifEmpty {
                externalPack.emotions.map { it to "戳一戳好开心！" }
            }
        } else all
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (isCompactWidth) 0.dp else 264.dp,
                end = if (isCompactWidth) 0.dp else 68.dp,
                top = 4.dp, bottom = 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 顶部时钟（横屏已移左栏，竖屏保留顶部）
        if (isCompactWidth) Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 12.dp else 22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.clickable(onClick = onTapClock)
            ) {
                Text(
                    text = clockText,
                    fontSize = if (isCompactWidth) 46.sp else 44.sp,
                    fontWeight = FontWeight.Light,
                    color = deskTheme.textPrimary
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = deskTheme.textSecondary
                )
            }
            // 方案 A 大号天气卡片：实时温度 + 最高/最低温 + 湿度 + 城市定位
            val wEmoji = when (weatherSnap?.scene) {
                "snow" -> "❄️"
                "rain" -> "🌧️"
                "sunny" -> "☀️"
                else -> "☁️"
            }
            val zhLabel = weatherSnap?.let { SceneAutoDetector.localizeWeatherLabel(0, it.label, it.scene) } ?: ""
            val zhArea = weatherSnap?.let { SceneAutoDetector.localizeAreaName(it.area) } ?: ""
            Box(
                modifier = Modifier
                    .frostedGlass(deskTheme, RoundedCornerShape(24.dp))
                    .clickable(onClick = onTapWeather)
            ) {
                if (weatherSnap != null) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isCompactWidth) 14.dp else 20.dp, vertical = if (isCompactWidth) 10.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(text = wEmoji, fontSize = 36.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (weatherSnap.tempC.isNotBlank()) "${weatherSnap.tempC}°" else "--°",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = deskTheme.textPrimary
                                )
                                Text(
                                    text = zhLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = deskTheme.textPrimary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                if (zhArea.isNotBlank()) {
                                    Text(
                                        text = "📍$zhArea ›",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = deskTheme.textSecondary,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                            }
                            val rangeText = if (weatherSnap.maxTempC.isNotBlank() && weatherSnap.minTempC.isNotBlank()) {
                                "↑${weatherSnap.maxTempC}° / ↓${weatherSnap.minTempC}°"
                            } else ""
                            val humidityText = if (weatherSnap.humidity.isNotBlank()) "💧${weatherSnap.humidity}%" else ""
                            val detailText = listOf(rangeText, humidityText).filter { it.isNotBlank() }.joinToString("  ·  ")
                            if (detailText.isNotBlank()) {
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = deskTheme.textSecondary
                                )
                            } else {
                                Text(
                                    text = "点击刷新最高/最低温与湿度 ›",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = deskTheme.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "🌤", fontSize = 28.sp)
                        Text(
                            text = "点击设置天气定位 ›",
                            style = MaterialTheme.typography.titleMedium,
                            color = deskTheme.textPrimary
                        )
                    }
                }
            }
            if (timerState != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timerState.isFinished) Color(0xFFD9534F) else deskTheme.accent.copy(alpha = 0.25f),
                    modifier = Modifier.clickable { TimerManager.dismiss() }
                ) {
                    Text(
                        text = if (timerState.isFinished) "⏰ ${timerState.label}时间到！（点此关闭）"
                        else "⏱️ ${timerState.formattedRemaining()} · ${timerState.label}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timerState.isFinished) Color.White else deskTheme.eyeColor
                    )
                }
            }
        }

        portraitTaskSlot?.invoke()

        // 中央动态表情区域（轻点脸蛋戳一戳卖萌；对话请点底部大按钮）
        var useIdleLoop by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = if (externalPack != null) 920.dp else 720.dp)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var totalX = 0f
                    var totalY = 0f
                    detectDragGestures(
                        onDragStart = { totalX = 0f; totalY = 0f },
                        onDragEnd = {
                            val threshold = 90f
                            when {
                                totalX < -threshold && kotlin.math.abs(totalX) > kotlin.math.abs(totalY) -> onSwipeLeft()
                                totalX > threshold && kotlin.math.abs(totalX) > kotlin.math.abs(totalY) -> onSwipeRight()
                                totalY < -threshold -> onSwipeUp()
                                totalY > threshold -> onSwipeDown()
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        totalX += dragAmount.x
                        totalY += dragAmount.y
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onDoubleTapFace() },
                        onTap = {
                            if (faceMode != "EMOJI") {
                                val (emo, tip) = petReactions.random()
                                petEmotion = emo
                                petHint = tip
                                petPulseKey++
                            } else {
                                onTapEmoji()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // 将人物、声纹音波弧、耳部发光与音符整体下移，给上方气泡留出充足空间
            val stageShiftY = if (isCompactWidth) 40.dp else 88.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = stageShiftY),
                contentAlignment = Alignment.Center
            ) {
            // 02 说话音波声纹弧 + 音符 / 03 倾听耳部发光与接收波纹
            if (deviceState == DeviceState.SPEAKING || deviceState == DeviceState.LISTENING) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = if (isCompactWidth) 320.dp else 410.dp, height = if (isCompactWidth) 260.dp else 310.dp)
                ) {
                    val cx = size.width * 0.72f
                    val cy = if (deviceState == DeviceState.LISTENING) size.height * 0.38f else size.height * 0.34f
                    if (deviceState == DeviceState.SPEAKING) {
                        val arcColors = listOf(Color(0xFFFF8DB3), Color(0xFF7EC8FF), Color(0xFFB594FF))
                        arcColors.forEachIndexed { idx, col ->
                            val wave = (speakWavePhase + idx * 0.33f) % 1f
                            val radius = (32f + wave * 68f) * density
                            val alpha = (1f - wave).coerceIn(0f, 1f) * 0.72f
                            drawArc(
                                color = col.copy(alpha = alpha),
                                startAngle = -42f,
                                sweepAngle = 84f,
                                useCenter = false,
                                topLeft = Offset(cx - radius, cy - radius),
                                size = Size(radius * 2f, radius * 2f),
                                style = Stroke(width = (3.5f - idx * 0.6f) * density, cap = StrokeCap.Round)
                            )
                        }
                    } else {
                        // 倾听：耳朵处温暖发光晕 + 接收同心波纹
                        val haloR = (26f + listenPulse * 14f) * density
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    Color(0xFFFFE59E).copy(alpha = 0.55f + 0.25f * listenPulse),
                                    Color(0xFFF6A8C8).copy(alpha = 0.22f * (1f - listenPulse * 0.3f)),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = haloR
                            ),
                            radius = haloR,
                            center = Offset(cx, cy)
                        )
                        listOf(0f, 0.5f).forEach { shift ->
                            val ripple = (speakWavePhase * 0.65f + shift) % 1f
                            val r = (18f + ripple * 48f) * density
                            drawArc(
                                color = Color(0xFFB594FF).copy(alpha = (1f - ripple) * 0.55f),
                                startAngle = -55f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(cx - r, cy - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 2.5f * density, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                if (deviceState == DeviceState.SPEAKING) {
                    Text(
                        text = "♪",
                        fontSize = 18.sp,
                        color = Color(0xFFFF8DB3).copy(alpha = 0.55f + 0.45f * speakRhythm),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = if (isCompactWidth) 26.dp else 54.dp, top = 26.dp)
                            .offset(y = (-10f * speakRhythm).dp)
                    )
                    Text(
                        text = "♫",
                        fontSize = 14.sp,
                        color = Color(0xFF7EC8FF).copy(alpha = 0.45f + 0.45f * (1f - speakRhythm)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = if (isCompactWidth) 12.dp else 30.dp)
                            .offset(y = (-18f - 8f * speakWavePhase).dp)
                    )
                }
            }
            when {
                externalPack != null -> {
                    val activeScene = if (petEmotion != null) null else scene
                    val extFile = externalPack.resolveFile(
                        emotion = petEmotion ?: emotion,
                        deviceState = deviceState,
                        scene = activeScene,
                        useLoop = useIdleLoop && petEmotion == null
                    )
                    PaofuFace(
                        modifier = Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0.90f)
                            rotationZ = animatedTiltDeg
                            scaleX = 1.45f * liveScaleX
                            scaleY = 1.45f * liveScaleY * blinkScaleY
                            translationY = with(stageDensity) { bounceDp.dp.toPx() }
                        },
                        emotion = emotion,
                        deviceState = deviceState,
                        externalFile = extFile,
                        petEmotion = petEmotion,
                        petPulseKey = petPulseKey,
                        scene = activeScene,
                        onIdleChanged = { useIdleLoop = it }
                    )
                }
                faceMode == "ROBOT" || faceMode.startsWith("EXT:") -> {
                    RobotFace(
                        modifier = Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0.88f)
                            rotationZ = animatedTiltDeg
                            scaleX = liveScaleX
                            scaleY = liveScaleY * blinkScaleY
                            translationY = with(stageDensity) { bounceDp.dp.toPx() }
                        },
                        emotion = emotion,
                        deviceState = deviceState,
                        theme = deskTheme,
                        petEmotion = petEmotion,
                        petPulseKey = petPulseKey
                    )
                }
                else -> {
                    when (deviceState) {
                        DeviceState.CONNECTING, DeviceState.STARTING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(120.dp),
                                strokeWidth = 8.dp,
                                color = deskTheme.accent
                            )
                        }
                        else -> {
                            Text(
                                text = emotionEmojiMap[emotion.lowercase()] ?: "😐",
                                modifier = Modifier.scale(emojiScale),
                                style = TextStyle(fontSize = 120.sp, lineHeight = 132.sp)
                            )
                        }
                    }
                }
            }
            }
        }

        // 标语（已去掉角色大号名称，给上方气泡留更多空间）
        Text(
            "今天也一起加油吧~",
            fontSize = 13.sp, color = deskTheme.textSecondary
        )
        // 状态 + 情绪/场景胶囊
        val isWebpMode = externalPack != null
        val displayEmotion = petEmotion ?: emotion
        val tagLabel = if (isWebpMode && petEmotion == null && scene != null) {
            val sLabel = sceneLabelMap[scene] ?: scene
            if (!sceneReason.isNullOrBlank() && sceneReason != "手动" && sceneReason != sLabel) {
                "$sceneReason · $sLabel"
            } else {
                "场景·$sLabel"
            }
        } else {
            emotionLabelMap[displayEmotion.lowercase()] ?: displayEmotion
        }
        val displayStatus = petHint ?: statusHint
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isDisconnected && petHint == null) deskTheme.accent.copy(alpha = 0.24f) else deskTheme.surface.copy(alpha = 0.45f),
            modifier = if (isDisconnected && petHint == null) {
                Modifier
                    .border(1.dp, deskTheme.accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .clickable(onClick = onTapReconnect)
            } else {
                Modifier
            }
        ) {
            Text(
                text = if (isDisconnected && petHint == null) "🔄 $displayStatus" else "$displayStatus · $tagLabel",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (isDisconnected && petHint == null) deskTheme.textPrimary else deskTheme.textSecondary
            )
        }

        // 实时字幕区（电影字幕风）
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!nowPlayingTitle.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.accent.copy(alpha = if (isMusicPlaying) 0.14f else 0.08f),
                    modifier = Modifier.clickable(onClick = onOpenMusic)
                ) {
                    Text(
                        text = "♪ ${if (isMusicPlaying) "正在播放" else "已暂停"}：$nowPlayingTitle",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = deskTheme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deskTheme.surface.copy(alpha = 0.5f),
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.18f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = if (lastUserText.isNotBlank()) "你：$lastUserText" else "你：点说话，跟我聊聊吧",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            fontSize = 15.sp,
                            color = deskTheme.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
            if (lastAssistantText.isNotBlank()) {
                AnimatedContent(
                    targetState = lastAssistantText,
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                    label = "subtitle"
                ) { text ->
                    Surface(
                        shape = RoundedCornerShape(32.dp),
                        color = deskTheme.surface.copy(alpha = 0.62f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.22f), RoundedCornerShape(32.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = if (isCompactWidth) 18.dp else 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(deskTheme.accent, CircleShape)
                                )
                                Text(
                                    text = "小智",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = deskTheme.accent
                                )
                            }
                            Text(
                                text = text,
                                fontSize = if (isCompactWidth) 25.sp else 20.sp,
                                lineHeight = if (isCompactWidth) 35.sp else 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = deskTheme.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Text(
                "查看全部对话 ›",
                fontSize = 13.sp,
                color = deskTheme.accent,
                modifier = Modifier.clickable(onClick = onExpandDialogue).padding(vertical = 2.dp)
            )
            if (false) {
                Text(
                    text = "试试说：“打开B站”、“打开投屏”、“现在几点电量多少”",
                    style = MaterialTheme.typography.bodySmall,
                    color = deskTheme.textSecondary.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ChatMessageItem(message: Message, deskTheme: DeskTheme = DeskTheme.CYBER_CYAN) {
    val isUser = message.sender == "user"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .wrapContentWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser)
                    deskTheme.accent.copy(alpha = 0.24f)
                else
                    deskTheme.surface.copy(alpha = 0.92f)
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = deskTheme.textPrimary
                )
                Text(
                    text = message.nowInString,
                    style = MaterialTheme.typography.labelSmall,
                    color = deskTheme.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private fun Modifier.frostedGlass(
    deskTheme: DeskTheme,
    shape: RoundedCornerShape
): Modifier {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val fillBrush = if (isLight) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.58f),
                Color(0xFFFFEEF4).copy(alpha = 0.34f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color(0xFF221E26).copy(alpha = 0.52f)
            )
        )
    }
    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (isLight) 0.90f else 0.32f),
            deskTheme.textSecondary.copy(alpha = 0.22f)
        )
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

private fun formatLunarDateText(): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return ""
    return runCatching {
        val lunar = ChineseCalendar()
        val isLeap = lunar.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        val monthIdx = lunar.get(ChineseCalendar.MONTH) // 0..11
        val day = lunar.get(ChineseCalendar.DAY_OF_MONTH) // 1..30
        val months = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊")
        val nums = arrayOf("一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
        val dayStr = when {
            day == 10 -> "初十"
            day == 20 -> "二十"
            day == 30 -> "三十"
            day < 10 -> "初${nums[day - 1]}"
            day < 20 -> "十${nums[day - 11]}"
            else -> "廿${nums[day - 21]}"
        }
        val mStr = months.getOrElse(monthIdx) { "" }
        "农历${if (isLeap) "闰" else ""}${mStr}月$dayStr"
    }.getOrDefault("")
}

@Composable
private fun HomeWeatherAndClockCard(
    deskTheme: DeskTheme,
    clockText: String,
    dateText: String,
    weatherSnap: WeatherSnapshot?,
    onTapClock: () -> Unit,
    onTapWeather: () -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val shape = RoundedCornerShape(26.dp)
    val lunarText = remember(dateText) { formatLunarDateText() }
    val ws = weatherSnap
    val zhLabel = remember(ws?.label, ws?.scene) {
        ws?.let { SceneAutoDetector.localizeWeatherLabel(0, it.label, it.scene) }.orEmpty()
    }
    val zhArea = remember(ws?.area) {
        ws?.let { SceneAutoDetector.localizeAreaName(it.area) }.orEmpty()
    }
    val wEmoji = when (ws?.scene) {
        "snow" -> "❄️"
        "rain" -> "🌧️"
        "sunny" -> "☀️"
        "haze" -> "🌫️"
        else -> "☁️"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(deskTheme, shape)
    ) {
        // 底部淡蓝山峦插画点缀（对齐慕思 UI 稿右下角远山层次）
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val hill1 = Path().apply {
                moveTo(w * 0.42f, h)
                cubicTo(w * 0.56f, h * 0.35f, w * 0.72f, h * 0.25f, w * 0.88f, h * 0.62f)
                lineTo(w, h * 0.48f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = hill1,
                color = if (isLight) Color(0xFF9AC8F5).copy(alpha = 0.26f)
                else Color(0xFF4FB3E8).copy(alpha = 0.14f)
            )
            val hill2 = Path().apply {
                moveTo(w * 0.58f, h)
                cubicTo(w * 0.70f, h * 0.52f, w * 0.84f, h * 0.45f, w, h * 0.72f)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = hill2,
                color = if (isLight) Color(0xFFB5D8FA).copy(alpha = 0.28f)
                else Color(0xFF7EC8FF).copy(alpha = 0.12f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onTapClock)
                    .padding(vertical = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = clockText,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    lineHeight = 50.sp,
                    color = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = dateText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isLight) Color(0xFF4B5873) else deskTheme.textPrimary.copy(alpha = 0.85f)
                )
                if (lunarText.isNotBlank()) {
                    Text(
                        text = "· $lunarText ·",
                        fontSize = 11.sp,
                        color = deskTheme.textSecondary.copy(alpha = 0.85f),
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }

            // 精致爱心分割线：——— ♡ ———
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, deskTheme.accent.copy(alpha = 0.45f))
                            )
                        )
                )
                Text(
                    text = "♥",
                    fontSize = 10.sp,
                    color = if (isLight) Color(0xFFF28CB1) else deskTheme.accent
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(deskTheme.accent.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )
            }

            // 天气区域整块可点击，直接打开天气定位/设置面板
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onTapWeather)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ws != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(wEmoji, fontSize = 34.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = if (ws.tempC.isNotBlank()) "${ws.tempC}°" else "--°",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 32.sp,
                                color = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
                            )
                            Text(
                                text = zhLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = deskTheme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            val rangeText = if (ws.maxTempC.isNotBlank() && ws.minTempC.isNotBlank()) {
                                "↑${ws.maxTempC}° ↓${ws.minTempC}°"
                            } else "点击刷新温度"
                            Text(
                                text = rangeText,
                                fontSize = 11.sp,
                                color = deskTheme.textSecondary
                            )
                            if (ws.humidity.isNotBlank()) {
                                Text(
                                    text = "湿度 ${ws.humidity}%",
                                    fontSize = 11.sp,
                                    color = deskTheme.textSecondary.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isLight) Color.White.copy(alpha = 0.80f)
                                    else deskTheme.accent.copy(alpha = 0.22f)
                                )
                                .border(
                                    1.dp,
                                    deskTheme.accent.copy(alpha = if (isLight) 0.28f else 0.4f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = "天气定位",
                                tint = if (isLight) Color(0xFF4B9CE2) else deskTheme.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (zhArea.isNotBlank()) zhArea else "设置定位",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isLight) Color(0xFF2D4B73) else deskTheme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("🌤", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "点击设置天气定位 ›",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isLight) Color(0xFF3E6396) else deskTheme.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDailyTasksCard(
    deskTheme: DeskTheme,
    tasks: List<DailyTask>,
    todayKey: String,
    doneCount: Int,
    totalCount: Int,
    onToggleTask: (DailyTask) -> Unit,
    onOpenAll: () -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val shape = RoundedCornerShape(26.dp)
    val progress = if (totalCount > 0) (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val badgeBg = if (isLight) Color(0xFFFFE1EC) else deskTheme.accent.copy(alpha = 0.24f)
    val badgeFg = if (isLight) Color(0xFFD95A85) else deskTheme.accent
    val checkColor = if (isLight) Color(0xFFF27EA3) else deskTheme.accent
    val barBrush = if (isLight) {
        Brush.horizontalGradient(listOf(Color(0xFFFF8DB3), Color(0xFF7EC8FF)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF4FB3E8), Color(0xFFA08CFF)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(deskTheme, shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 顶部标题栏：小图标 + 今日任务 + 进度胶囊
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                Brush.verticalGradient(
                                    if (isLight) listOf(Color(0xFFFFE4ED), Color(0xFFE7F2FF))
                                    else listOf(Color(0xFF1F3B5C), Color(0xFF283E5C))
                                ),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (isLight) Color.White.copy(alpha = 0.85f) else deskTheme.accent.copy(alpha = 0.3f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("♥", fontSize = 11.sp, color = checkColor)
                    }
                    Text(
                        text = "今日任务",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .background(badgeBg, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$doneCount/$totalCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg
                    )
                }
            }

            // 粉→蓝渐变进度条 + 进度端点爱心滑块
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val trackW = maxWidth
                val thumbSize = 14.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(deskTheme.textSecondary.copy(alpha = if (isLight) 0.14f else 0.24f))
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(barBrush, RoundedCornerShape(50))
                        )
                    }
                }
                val thumbOffset = ((trackW - thumbSize) * progress).coerceAtLeast(0.dp)
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(thumbSize)
                        .background(Color.White.copy(alpha = 0.95f), CircleShape)
                        .border(1.dp, checkColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♥", fontSize = 8.sp, color = checkColor, lineHeight = 8.sp)
                }
            }

            // 最多展示 5 条任务，点击圆圈可直接打勾/取消
            val displayTasks = tasks.take(5)
            if (displayTasks.isEmpty()) {
                Text(
                    text = "暂无任务，点击下方新建 ›",
                    fontSize = 12.sp,
                    color = deskTheme.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAll)
                        .padding(vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    displayTasks.forEach { task ->
                        val done = task.isDoneToday(todayKey)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleTask(task) }
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(
                                        if (done) checkColor else Color.Transparent,
                                        CircleShape
                                    )
                                    .border(
                                        width = if (done) 0.dp else 1.5.dp,
                                        color = if (done) Color.Transparent
                                        else deskTheme.textSecondary.copy(alpha = 0.42f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Text(
                                        text = "✓",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        lineHeight = 11.sp
                                    )
                                }
                            }
                            Text(
                                text = task.name,
                                fontSize = 13.sp,
                                fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
                                color = if (done) deskTheme.textSecondary.copy(alpha = 0.72f)
                                else if (isLight) Color(0xFF2B3852) else deskTheme.textPrimary,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${task.minutes}分",
                                fontSize = 11.sp,
                                color = deskTheme.textSecondary.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(deskTheme.textSecondary.copy(alpha = 0.14f))
            )

            Text(
                text = "查看全部任务 ›",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isLight) Color(0xFF4B5C78) else deskTheme.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAll)
                    .padding(vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun RoleSwitcherTab(
    modifier: Modifier = Modifier,
    deskTheme: DeskTheme,
    roleName: String,
    rolePack: ExternalThemePack?,
    onClick: () -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val shape = RoundedCornerShape(22.dp)
    val avatarBmp = remember(rolePack?.id) {
        rolePack?.let {
            runCatching {
                val f = it.resolveFile("happy", DeviceState.IDLE, null, false)
                BitmapFactory.decodeFile(f.absolutePath)
            }.getOrNull()
        }
    }
    Column(
        modifier = modifier
            .frostedGlass(deskTheme, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(deskTheme.accent.copy(alpha = 0.22f), CircleShape)
                .border(1.5.dp, deskTheme.accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBmp != null) {
                Image(
                    bitmap = avatarBmp.asImageBitmap(),
                    contentDescription = roleName,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = roleName.take(1),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = deskTheme.textPrimary
                )
            }
        }
        Text(
            text = "‹ 角色",
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (isLight) Color(0xFF3E4E6B) else deskTheme.textSecondary
        )
    }
}

@Composable
private fun RoleSwitcherPanel(
    deskTheme: DeskTheme,
    roles: List<Triple<String, String, String>>,
    externalPacks: List<ExternalThemePack>,
    faceMode: String,
    onSelectPack: (ExternalThemePack) -> Unit,
    onClose: () -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .width(214.dp)
            .frostedGlass(deskTheme, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("✨", fontSize = 13.sp)
                    Text(
                        text = "切换角色",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${roles.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = deskTheme.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "收起角色列表",
                            tint = deskTheme.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            roles.forEach { (name, mood, _) ->
                val pack = externalPacks.firstOrNull { it.label.contains(name) || it.id.contains(name, ignoreCase = true) }
                    ?: if (name == "泡芙") externalPacks.firstOrNull() else null
                val selected = pack != null && faceMode == "EXT:${pack.id}"
                val activeBorder = if (isLight) Color(0xFF6BB2F5) else deskTheme.accent
                val rowBg = when {
                    selected && isLight -> Brush.horizontalGradient(listOf(Color(0xFFE5F2FF), Color(0xFFF3F8FF)))
                    selected -> Brush.horizontalGradient(listOf(deskTheme.accent.copy(alpha = 0.28f), deskTheme.accent.copy(alpha = 0.14f)))
                    isLight -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.45f)))
                    else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                }
                val rowShape = RoundedCornerShape(18.dp)
                val avatarBmp = remember(pack?.id) {
                    pack?.let {
                        runCatching {
                            val f = it.resolveFile("happy", DeviceState.IDLE, null, false)
                            BitmapFactory.decodeFile(f.absolutePath)
                        }.getOrNull()
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(rowBg, rowShape)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) activeBorder else deskTheme.textSecondary.copy(alpha = 0.14f),
                            shape = rowShape
                        )
                        .clickable(enabled = pack != null) {
                            if (pack != null) onSelectPack(pack)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (pack != null) Color.White.copy(alpha = if (isLight) 0.85f else 0.15f)
                                else deskTheme.surface.copy(alpha = 0.35f),
                                CircleShape
                            )
                            .border(
                                1.dp,
                                if (selected) activeBorder.copy(alpha = 0.7f)
                                else deskTheme.textSecondary.copy(alpha = 0.18f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp.asImageBitmap(),
                                contentDescription = name,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = name.take(1),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pack != null) deskTheme.textPrimary
                                else deskTheme.textSecondary.copy(alpha = 0.45f)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                pack != null && isLight -> Color(0xFF23304A)
                                pack != null -> deskTheme.textPrimary
                                else -> deskTheme.textSecondary.copy(alpha = 0.45f)
                            }
                        )
                        Text(
                            text = if (pack != null) mood else "未导入",
                            fontSize = 11.sp,
                            color = if (pack != null) deskTheme.textSecondary
                            else deskTheme.textSecondary.copy(alpha = 0.40f)
                        )
                    }

                    if (selected) {
                        Box(
                            modifier = Modifier
                                .background(
                                    if (isLight) Color(0xFF67AEF5) else deskTheme.accent,
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "当前",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLight) Color.White else Color(0xFF0A1B2E)
                            )
                        }
                    } else if (pack != null) {
                        Text(
                            text = "›",
                            fontSize = 16.sp,
                            color = deskTheme.textSecondary.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTaskFloatingCard(
    modifier: Modifier = Modifier,
    deskTheme: DeskTheme,
    doneCount: Int,
    totalCount: Int,
    streakDays: Int,
    activeTask: DailyTask?,
    timerState: TimerState?,
    onOpenPanel: () -> Unit,
    onStart: (DailyTask) -> Unit,
    onComplete: (DailyTask) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentText = if (deskTheme == DeskTheme.SAKURA_FRESH) Color.White else Color(0xFF1A1A20)
    Box(
        modifier = modifier
            .width(220.dp)
            .frostedGlass(deskTheme, RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenPanel)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "今日任务 $doneCount/$totalCount",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = deskTheme.textPrimary
                    )
                    if (streakDays > 0) {
                        Text(
                            text = "🔥${streakDays}天",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = deskTheme.accent
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "隐藏任务卡",
                        tint = deskTheme.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            when {
                totalCount == 0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("暂无今日任务", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = deskTheme.textPrimary)
                        Text("点此新建 ›", fontSize = 12.sp, color = deskTheme.textSecondary)
                    }
                }
                activeTask == null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("🎆 今日全部完成", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = deskTheme.textPrimary)
                        Text("点击查看 ›", fontSize = 12.sp, color = deskTheme.textSecondary)
                    }
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = activeTask.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = deskTheme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (timerState != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⏱ ${timerState.formattedRemaining()}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = deskTheme.accent
                                )
                                Text("进行中", fontSize = 12.sp, color = deskTheme.textSecondary)
                            }
                            val progress = if (timerState.totalSeconds > 0) {
                                1f - timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
                            } else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .background(deskTheme.textSecondary.copy(alpha = 0.18f), RoundedCornerShape(50))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .background(deskTheme.accent, RoundedCornerShape(50))
                                )
                            }
                        } else {
                            Text(
                                text = "${activeTask.category} · ${activeTask.minutes} 分钟",
                                fontSize = 12.sp,
                                color = deskTheme.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (timerState != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                                    .clickable(onClick = onCancelTimer)
                            ) {
                                Text(
                                    "取消",
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = deskTheme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = deskTheme.accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onComplete(activeTask) }
                            ) {
                                Text(
                                    "✓ 完成",
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = deskTheme.accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onStart(activeTask) }
                            ) {
                                Text(
                                    "▶ 开始",
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentText,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                                    .clickable { onComplete(activeTask) }
                            ) {
                                Text(
                                    "✓",
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = deskTheme.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTaskCompactBar(
    deskTheme: DeskTheme,
    doneCount: Int,
    totalCount: Int,
    streakDays: Int,
    activeTask: DailyTask?,
    timerState: TimerState?,
    onOpenPanel: () -> Unit,
    onStart: (DailyTask) -> Unit,
    onComplete: (DailyTask) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentText = if (deskTheme == DeskTheme.SAKURA_FRESH) Color.White else Color(0xFF1A1A20)
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    Box(
        modifier = Modifier
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .frostedGlass(deskTheme, RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    dragX += dragAmount.x
                    dragY += dragAmount.y
                }
            }
            .clickable(onClick = onOpenPanel)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "今日任务 $doneCount/$totalCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = deskTheme.textSecondary
                        )
                        if (streakDays > 0) {
                            Text(
                                text = "🔥${streakDays}天",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = deskTheme.accent
                            )
                        }
                        if (timerState != null) {
                            Text(
                                text = "⏱ ${timerState.formattedRemaining()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = deskTheme.accent
                            )
                        }
                    }
                    Text(
                        text = when {
                            totalCount == 0 -> "点此添加今日任务"
                            activeTask == null -> "🎆 今日全部完成"
                            else -> activeTask.name
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = deskTheme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeTask != null) {
                    if (timerState != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier
                                .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .clickable(onClick = onCancelTimer)
                        ) {
                            Text(
                                "取消",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 13.sp,
                                color = deskTheme.textSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = deskTheme.accent,
                            modifier = Modifier.clickable { onComplete(activeTask) }
                        ) {
                            Text(
                                "✓ 完成",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentText
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = deskTheme.accent,
                            modifier = Modifier.clickable { onStart(activeTask) }
                        ) {
                            Text(
                                "▶ 开始",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier
                                .border(1.dp, deskTheme.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .clickable { onComplete(activeTask) }
                        ) {
                            Text(
                                "✓",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = deskTheme.textPrimary
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "隐藏任务卡",
                        tint = deskTheme.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (timerState != null) {
                val progress = if (timerState.totalSeconds > 0) {
                    1f - timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
                } else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(deskTheme.textSecondary.copy(alpha = 0.18f), RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(deskTheme.accent, RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalMemoryPanel(
    deskTheme: DeskTheme,
    entries: List<DailyMemory>,
    tasksOnly: Boolean,
    autoNight: Boolean,
    storagePath: String,
    isCompactWidth: Boolean,
    onClose: () -> Unit,
    onToggleTasksOnly: (Boolean) -> Unit,
    onToggleAutoNight: (Boolean) -> Unit,
    onClearAll: () -> Unit,
    onDistillToday: () -> Unit,
    onAddNote: (String, String) -> Unit,
    onSpeakEntry: (DailyMemory) -> Unit
) {
    val isLight = deskTheme == DeskTheme.SAKURA_FRESH
    val textStrong = if (isLight) Color(0xFF23304A) else deskTheme.textPrimary
    val badgeBg = if (isLight) Color(0xFFFFE3EE) else deskTheme.accent.copy(alpha = 0.22f)
    val badgeFg = if (isLight) Color(0xFFCF4F7B) else deskTheme.accent
    val subCardBg = if (isLight) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.06f)
    val softBorder = deskTheme.textSecondary.copy(alpha = 0.16f)

    var selectedDate by remember(entries.map { it.date }) {
        mutableStateOf(entries.firstOrNull()?.date.orEmpty())
    }
    var showPrivacy by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }
    val panelContext = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            LocalMemoryManager.exportBackupToUri(panelContext, uri).fold(
                onSuccess = { count ->
                    Toast.makeText(panelContext, "已导出备份（$count 条记忆）", Toast.LENGTH_SHORT).show()
                },
                onFailure = { e ->
                    Toast.makeText(panelContext, "导出失败：${e.message}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            LocalMemoryManager.importBackupFromUri(panelContext, uri).fold(
                onSuccess = { count ->
                    Toast.makeText(panelContext, "已恢复/合并 $count 条记忆", Toast.LENGTH_SHORT).show()
                },
                onFailure = { e ->
                    Toast.makeText(panelContext, "恢复失败：${e.message}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    val selected = entries.firstOrNull { it.date == selectedDate } ?: entries.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isLight) 0.18f else 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isCompactWidth) 0.96f else 0.90f)
                .widthIn(max = 980.dp)
                .fillMaxHeight(if (isCompactWidth) 0.88f else 0.86f)
                .frostedGlass(deskTheme, RoundedCornerShape(30.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 顶部标题栏
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(badgeBg, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text("📖", fontSize = 18.sp) }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("本地记忆", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                Box(
                                    modifier = Modifier
                                        .background(badgeBg, RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("全存本地 · 不上传", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = badgeFg)
                                }
                            }
                            Text(
                                "按日期自动汇总任务 / 听歌 / 识字与一句话记忆",
                                fontSize = 11.sp,
                                color = deskTheme.textSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (showPrivacy) badgeBg else subCardBg)
                                .border(1.dp, if (showPrivacy) badgeFg.copy(alpha = 0.5f) else softBorder, RoundedCornerShape(50))
                                .clickable { showPrivacy = !showPrivacy; confirmClear = false }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("🔒", fontSize = 12.sp)
                            Text("隐私设置", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (showPrivacy) badgeFg else textStrong)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(subCardBg)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "关闭本地记忆", tint = deskTheme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // 展开式隐私设置条
                AnimatedVisibility(visible = showPrivacy) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(subCardBg)
                            .border(1.dp, softBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "存储路径：${storagePath.ifBlank { "正在检测外置 SD 卡…" }}",
                            fontSize = 11.sp,
                            color = deskTheme.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("只记任务，不记对话", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textStrong)
                                    Text("开启后清空并停止保存对话原话", fontSize = 11.sp, color = deskTheme.textSecondary)
                                }
                                Switch(
                                    checked = tasksOnly,
                                    onCheckedChange = onToggleTasksOnly,
                                    colors = SwitchDefaults.colors(checkedTrackColor = deskTheme.accent)
                                )
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("息屏前自动汇总", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textStrong)
                                    Text("进入夜间息屏时生成当日小结", fontSize = 11.sp, color = deskTheme.textSecondary)
                                }
                                Switch(
                                    checked = autoNight,
                                    onCheckedChange = onToggleAutoNight,
                                    colors = SwitchDefaults.colors(checkedTrackColor = deskTheme.accent)
                                )
                            }
                        }
                        // 备份与分享（可通过系统选择器直存外置 SD 卡顶层，卸载重装也能无痛恢复）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(badgeBg)
                                    .clickable {
                                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                        exportLauncher.launch("XiaozhiMemory_backup_$stamp.json")
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📤 导出备份", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = badgeFg)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(subCardBg)
                                    .border(1.dp, softBorder, RoundedCornerShape(14.dp))
                                    .clickable { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📥 恢复备份", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textStrong)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(subCardBg)
                                    .border(1.dp, softBorder, RoundedCornerShape(14.dp))
                                    .clickable {
                                        val shareText = LocalMemoryManager.buildShareText(panelContext)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "小智本地记忆备份")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching {
                                            panelContext.startActivity(Intent.createChooser(intent, "分享本地记忆"))
                                        }.onFailure {
                                            Toast.makeText(panelContext, "没有可用的分享应用", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🔗 分享", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textStrong)
                            }
                        }
                        if (!confirmClear) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFD9534F).copy(alpha = 0.14f))
                                    .clickable { confirmClear = true }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("一键清空本地记忆", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD9534F))
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("确定清空所有本地记忆？", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD9534F), modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(subCardBg)
                                        .clickable { confirmClear = false }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) { Text("取消", fontSize = 12.sp, color = deskTheme.textSecondary) }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFD9534F))
                                        .clickable { confirmClear = false; onClearAll() }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) { Text("确认清空", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                            }
                        }
                    }
                }

                // 内容主体
                if (selected == null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("🫧", fontSize = 42.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("还没有本地记忆", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textStrong)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("点击下方按钮立刻为今天生成一条记忆小结", fontSize = 12.sp, color = deskTheme.textSecondary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(deskTheme.accent)
                                .clickable(onClick = onDistillToday)
                                .padding(horizontal = 20.dp, vertical = 9.dp)
                        ) {
                            Text("立即生成今日记忆", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 左栏：日期时间轴
                        if (!isCompactWidth) {
                            Column(
                                modifier = Modifier
                                    .width(214.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(subCardBg)
                                    .border(1.dp, softBorder, RoundedCornerShape(22.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("日期时间轴", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                    Text("${entries.size} 条", fontSize = 11.sp, color = badgeFg, fontWeight = FontWeight.SemiBold)
                                }
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(entries) { entry ->
                                        val active = entry.date == selected.date
                                        val activeBorder = if (isLight) Color(0xFF6BB2F5) else deskTheme.accent
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (active) {
                                                        if (isLight) Color(0xFFE9F4FF) else deskTheme.accent.copy(alpha = 0.24f)
                                                    } else Color.Transparent
                                                )
                                                .border(
                                                    if (active) 1.5.dp else 1.dp,
                                                    if (active) activeBorder else softBorder,
                                                    RoundedCornerShape(16.dp)
                                                )
                                                .clickable { selectedDate = entry.date }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.date, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                                Text(
                                                    "${entry.role}${if (entry.scene.isNotBlank()) " · ${entry.scene}" else ""}",
                                                    fontSize = 10.sp,
                                                    color = deskTheme.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(badgeBg, RoundedCornerShape(50))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text("${entry.tasksDone}/${entry.tasksTotal}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeFg)
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("记录模式", fontSize = 10.sp, color = deskTheme.textSecondary)
                                    Text(if (tasksOnly) "仅任务" else "任务+对话", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeFg)
                                }
                            }
                        }

                        // 右栏：当天第一人称记忆卡片
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 顶部角色场景头
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            if (isLight) listOf(Color(0xFFFFEAF2), Color(0xFFE8F3FF))
                                            else listOf(Color(0xFF1A3A5C), Color(0xFF282B54))
                                        )
                                    )
                                    .border(1.dp, softBorder, RoundedCornerShape(20.dp))
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(selected.date, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                        if (selected.scene.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .background(badgeBg, RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(selected.scene, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = badgeFg)
                                            }
                                        }
                                    }
                                    Text(
                                        listOfNotNull(
                                            selected.lunar.takeIf { it.isNotBlank() },
                                            selected.weather.takeIf { it.isNotBlank() },
                                            "${selected.role}记录"
                                        ).joinToString(" · "),
                                        fontSize = 11.sp,
                                        color = deskTheme.textSecondary
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (isLight) Color.White.copy(alpha = 0.85f) else deskTheme.accent.copy(alpha = 0.25f))
                                        .border(1.dp, deskTheme.accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                        .clickable { onSpeakEntry(selected) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("🔊", fontSize = 13.sp)
                                    Text("念给我听", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                }
                            }

                            // 竖屏日期快捷切换
                            if (isCompactWidth && entries.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    entries.take(4).forEach { entry ->
                                        val active = entry.date == selected.date
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (active) deskTheme.accent else subCardBg)
                                                .clickable { selectedDate = entry.date }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(entry.date.takeLast(5), fontSize = 11.sp, color = if (active) Color.White else deskTheme.textSecondary)
                                        }
                                    }
                                }
                            }

                            // 第一人称正文
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(subCardBg)
                                    .border(1.dp, softBorder, RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("✨ 第一人称本地记忆", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = deskTheme.textSecondary)
                                    Text("心情：${selected.mood}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = badgeFg)
                                }
                                Text(
                                    text = selected.summary.ifBlank { LocalMemoryManager.distillSummary(selected, tasksOnly) },
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textStrong
                                )
                            }

                            // 4 项统计卡片
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "✅ 任务" to "${selected.tasksDone}/${selected.tasksTotal}",
                                    "🎵 听歌" to if (selected.totalMusicPlays > 0) "${selected.totalMusicPlays} 首" else "0 首",
                                    "📚 识字" to "${selected.literacyChars.size} 字",
                                    "💬 对话" to if (tasksOnly) "已关闭" else "${selected.chatCount} 句"
                                ).forEach { (label, value) ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(subCardBg)
                                            .border(1.dp, softBorder, RoundedCornerShape(16.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Text(label, fontSize = 10.sp, color = deskTheme.textSecondary)
                                        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = textStrong)
                                    }
                                }
                            }

                            // 今日摘录（隐私模式开启时隐藏）
                            if (!tasksOnly && selected.highlightQuote.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(badgeBg.copy(alpha = if (isLight) 0.55f else 0.35f))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("💬", fontSize = 13.sp)
                                    Text(
                                        "今日摘录：「${selected.highlightQuote}」",
                                        fontSize = 12.sp,
                                        color = textStrong,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // 补记一句 + 立即汇总
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = noteInput,
                                    onValueChange = { noteInput = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("补写一句今天的记忆…", fontSize = 12.sp, color = deskTheme.textSecondary.copy(alpha = 0.7f)) },
                                    shape = RoundedCornerShape(50),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = textStrong,
                                        unfocusedTextColor = textStrong,
                                        focusedBorderColor = deskTheme.accent,
                                        unfocusedBorderColor = softBorder
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(deskTheme.accent)
                                        .clickable {
                                            val v = noteInput.trim()
                                            if (v.isNotEmpty()) {
                                                onAddNote(selected.date, v)
                                                noteInput = ""
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) { Text("补记", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(subCardBg)
                                        .border(1.dp, softBorder, RoundedCornerShape(50))
                                        .clickable(onClick = onDistillToday)
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                ) { Text("汇总", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textStrong) }
                            }
                        }
                    }
                }
            }
        }
    }
}
