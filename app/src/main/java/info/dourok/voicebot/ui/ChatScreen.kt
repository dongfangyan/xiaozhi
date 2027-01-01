package info.dourok.voicebot.ui

import android.app.Activity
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import info.dourok.voicebot.device.DevicePowerController
import info.dourok.voicebot.device.TimerManager
import info.dourok.voicebot.device.TimerState
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.ui.components.DeskTheme
import info.dourok.voicebot.ui.components.ExternalThemePack
import info.dourok.voicebot.ui.components.PaofuBackdrop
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
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("M月d日 EEEE", Locale.CHINESE)
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            festivalInfo = SceneAutoDetector.detectFestivalScene()
            timeSceneInfo = SceneAutoDetector.detectTimeScene()
            if (weatherSnap != null && (weatherSnap!!.maxTempC.isBlank() || weatherSnap!!.humidity.isBlank())) {
                viewModel.refreshWeatherNow()
            }
            delay(15000)
        }
    }

    var showMore by remember { mutableStateOf(false) }
    var showWeather by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(deskTheme.bgTop, deskTheme.bgBottom)))
            // 侧边条（更多/天气）打开时，点条外空白处关闭；表情区/Dock 等可点击子元素优先响应，不被挡住
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = showMore || showWeather
            ) { showMore = false; showWeather = false }
    ) {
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
                horizontalArrangement = Arrangement.End
            ) {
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
                    onTapWeather = { showMore = false; showWeather = true },
                    onTapClock = { viewModel.announceTimeLocally() },
                    onTapEmoji = { viewModel.toggleChatState() },
                    isDisconnected = isDisconnected,
                    onTapReconnect = { viewModel.reconnectNow() }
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
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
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
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = deskTheme.surface.copy(alpha = 0.72f),
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // 说话主按钮
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { viewModel.toggleChatState() },
                            modifier = Modifier.size(56.dp).background(
                                if (deviceState == DeviceState.SPEAKING) Color(0xFFD9534F) else deskTheme.accent,
                                CircleShape
                            )
                        ) {
                            Icon(btnIcon, contentDescription = btnLabel, tint = Color.White)
                        }
                        Text(btnLabel, fontSize = 12.sp, color = deskTheme.textSecondary)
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
                            onClick = { showWeather = false; showMore = !showMore },
                            modifier = Modifier.size(48.dp).background(
                                deskTheme.accent.copy(alpha = if (showMore) 1f else 0.85f),
                                CircleShape
                            )
                        ) {
                            Icon(
                                Icons.Default.MoreHoriz,
                                contentDescription = "更多",
                                tint = if (deskTheme == DeskTheme.SAKURA_FRESH || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.NEON_SAKURA) Color.White else Color(0xFF1A1A20),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text("更多", fontSize = 12.sp, color = if (showMore) deskTheme.accent else deskTheme.textSecondary)
                    }
                }
            }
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
                    MoreRow("音色", "去控制台", deskTheme) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://xiaozhi.me/console/agents")))
                        }.onFailure {
                            Toast.makeText(context, "请在浏览器打开 xiaozhi.me/console/agents 更换音色", Toast.LENGTH_SHORT).show()
                        }
                    }
                    MoreRow("屏幕", if (keepScreenOn) "常亮" else "息屏", deskTheme) { viewModel.toggleKeepScreenOn() }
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

        if (showLiteracy) {
            LiteracyOverlay(onClose = { LiteracyState.openFlow.value = false })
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) deskTheme.accent else deskTheme.textPrimary, modifier = Modifier.size(26.dp))
        Text(label, fontSize = 12.sp, color = if (selected) deskTheme.accent else deskTheme.textSecondary)
    }
}

@Composable
private fun MoreRow(title: String, value: String, deskTheme: DeskTheme, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = deskTheme.textPrimary)
        Text(value, fontSize = 15.sp, color = deskTheme.textSecondary)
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
                "换城市后场景背景与桌面小组件会同步更新；自动定位按当前网络位置。",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = deskTheme.textSecondary.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(8.dp))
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
    onTapEmoji: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emoji_pulse")
    val pulseTarget = when (deviceState) {
        DeviceState.SPEAKING -> 1.10f
        DeviceState.LISTENING -> 1.05f
        else -> 1.02f
    }
    val pulseDuration = when (deviceState) {
        DeviceState.SPEAKING -> 480
        DeviceState.LISTENING -> 900
        else -> 2200
    }
    val emojiScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = pulseTarget,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_scale"
    )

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
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 顶部时钟（轻点本地报时） + 方案 A 放大毛玻璃天气卡片 + 倒计时胶囊
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.clickable(onClick = onTapClock)
            ) {
                Text(
                    text = clockText,
                    fontSize = 58.sp,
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
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = deskTheme.surface.copy(alpha = 0.78f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = deskTheme.textSecondary.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onTapWeather)
            ) {
                if (weatherSnap != null) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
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

        // 中央动态表情区域（轻点脸蛋戳一戳卖萌；对话请点底部大按钮）
        var useIdleLoop by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = if (externalPack != null) 620.dp else 560.dp)
                .fillMaxWidth()
                .clickable {
                    if (faceMode != "EMOJI") {
                        val (emo, tip) = petReactions.random()
                        petEmotion = emo
                        petHint = tip
                        petPulseKey++
                    } else {
                        onTapEmoji()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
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
            if (lastUserText.isNotBlank()) {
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
                            text = "你：$lastUserText",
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
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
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
                                fontSize = 25.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                                color = deskTheme.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (lastUserText.isBlank()) {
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
