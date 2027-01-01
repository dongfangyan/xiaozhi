package info.dourok.voicebot.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
    val mcpOverrideScene by SceneAutoDetector.mcpOverrideSceneFlow.collectAsState()
    val deskThemeName by viewModel.deskThemeNameFlow.collectAsState()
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

    // 智能场景优先级：
    //   语音/MCP指令 > 本地/系统音乐播放(非说话时) > 对话识别场景 > 手动选择 > 节日 > 天气(雨雪/晴) > 夜晚
    val anyMusicPlaying = playbackState.isPlaying || isSystemMusicActive
    val resolvedSceneInfo: AutoSceneInfo? = remember(
        selectedScene, mcpOverrideScene, anyMusicPlaying, playbackState.isPlaying,
        deviceState, textSceneInfo, festivalInfo, weatherSnap, timeSceneInfo,
        isWebpCharacter, activeExternalPack
    ) {
        fun allowed(s: String?): Boolean {
            if (s == null) return false
            return activeExternalPack == null || s in activeExternalPack.scenes
        }
        when {
            !isWebpCharacter -> null
            mcpOverrideScene != null && allowed(mcpOverrideScene!!.scene) -> mcpOverrideScene
            anyMusicPlaying && deviceState != DeviceState.SPEAKING && allowed("music") -> {
                AutoSceneInfo("music", if (playbackState.isPlaying) "播放中" else "听歌")
            }
            textSceneInfo != null && allowed(textSceneInfo!!.scene) -> textSceneInfo
            selectedScene != null && allowed(selectedScene) -> AutoSceneInfo(selectedScene, "手动")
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
        DeskTheme.entries.firstOrNull { it.name == deskThemeName } ?: DeskTheme.CYBER_CYAN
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
            delay(15000)
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = deskTheme.surface.copy(alpha = 0.72f),
        labelColor = deskTheme.textSecondary,
        iconColor = deskTheme.textSecondary,
        selectedContainerColor = deskTheme.accent.copy(alpha = 0.22f),
        selectedLabelColor = deskTheme.eyeColor,
        selectedLeadingIconColor = deskTheme.eyeColor
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(deskTheme.bgTop, deskTheme.bgBottom)))
    ) {
        if (deskMode && (isWebpCharacter || deskTheme == DeskTheme.PAOFU_COZY || deskTheme == DeskTheme.MUSI_MIST)) {
            PaofuBackdrop(
                theme = deskTheme,
                scene = if (isWebpCharacter) effectiveScene else null
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部功能胶囊栏（支持横向滚动，横竖屏都不拥挤）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = deskMode,
                        onClick = { viewModel.toggleDeskMode() },
                        colors = chipColors,
                        border = null,
                        label = { Text(if (deskMode) "桌搭" else "列表") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    if (deskMode) {
                        val faceLabel = when {
                            activeExternalPack != null -> activeExternalPack.label
                            faceMode == "ROBOT" || faceMode.startsWith("EXT:") -> "大眼"
                            else -> "Emoji"
                        }
                        FilterChip(
                            selected = faceMode != "EMOJI",
                            onClick = { viewModel.toggleFaceMode() },
                            colors = chipColors,
                            border = null,
                            label = { Text(faceLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (faceMode == "EMOJI") Icons.Default.Face else Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (deskMode && faceMode != "EMOJI") {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.previewNextEmotion() },
                            colors = chipColors,
                            border = null,
                            label = { Text("换表情") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (deskMode && isWebpCharacter) {
                        val sceneText = when {
                            selectedScene != null -> sceneLabelMap[selectedScene] ?: selectedScene!!
                            effectiveScene != null -> "自动·${sceneLabelMap[effectiveScene] ?: effectiveScene}"
                            else -> "自动"
                        }
                        FilterChip(
                            selected = selectedScene != null || effectiveScene != null,
                            onClick = { viewModel.cycleScene() },
                            colors = chipColors,
                            border = null,
                            label = { Text("场景·$sceneText") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.toggleDeskTheme() },
                        colors = chipColors,
                        border = null,
                        label = { Text(deskTheme.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = showLiteracy,
                        onClick = { LiteracyState.openFlow.value = true },
                        colors = chipColors,
                        border = null,
                        label = { Text("识字") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = playbackState.isPlaying,
                        onClick = onOpenMusic,
                        colors = chipColors,
                        border = null,
                        label = { Text("音乐") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = false,
                        onClick = onOpenIrRemote,
                        colors = chipColors,
                        border = null,
                        label = { Text("遥控") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.SettingsRemote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://xiaozhi.me/console/agents"))
                                context.startActivity(intent)
                            }.onFailure {
                                Toast.makeText(context, "请在浏览器打开 xiaozhi.me/console/agents 更换音色", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = chipColors,
                        border = null,
                        label = { Text("音色") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = keepScreenOn,
                        onClick = { viewModel.toggleKeepScreenOn() },
                        colors = chipColors,
                        border = null,
                        label = { Text(if (keepScreenOn) "常亮" else "息屏") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "设置",
                        tint = deskTheme.textSecondary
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
                    onTapClock = { viewModel.announceTimeLocally() },
                    onTapEmoji = { viewModel.toggleChatState() }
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

            // 底部控制栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = { showTextInput = !showTextInput },
                    modifier = Modifier
                        .size(52.dp)
                        .background(deskTheme.surface, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Keyboard,
                        contentDescription = "文字输入",
                        tint = deskTheme.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(20.dp))
                val btnLabel = when (deviceState) {
                    DeviceState.LISTENING -> "暂停聆听"
                    DeviceState.SPEAKING -> "打断说话"
                    DeviceState.CONNECTING, DeviceState.STARTING -> "连接中..."
                    else -> "开始对话"
                }
                val btnIcon = when (deviceState) {
                    DeviceState.LISTENING -> Icons.Default.Mic
                    DeviceState.SPEAKING -> Icons.Default.Stop
                    else -> Icons.Default.MicOff
                }
                val btnBg = when (deviceState) {
                    DeviceState.SPEAKING -> Color(0xFFD9534F)
                    DeviceState.LISTENING -> deskTheme.accent
                    else -> deskTheme.surface
                }
                val btnFg = when {
                    deviceState == DeviceState.LISTENING && deskTheme == DeskTheme.PAOFU_COZY -> Color(0xFFFFF8F2)
                    deviceState == DeviceState.LISTENING -> Color(0xFF0A1420)
                    else -> deskTheme.textPrimary
                }
                Button(
                    onClick = { viewModel.toggleChatState() },
                    colors = ButtonDefaults.buttonColors(containerColor = btnBg, contentColor = btnFg),
                    shape = RoundedCornerShape(32.dp),
                    contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp)
                ) {
                    Icon(btnIcon, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = btnLabel, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        if (showLiteracy) {
            LiteracyOverlay(onClose = { LiteracyState.openFlow.value = false })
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
    onTapClock: () -> Unit = {},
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
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // 顶部时钟（轻点本地报时） + 实时天气小卡片 + 倒计时胶囊
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = clockText,
                modifier = Modifier.clickable(onClick = onTapClock),
                fontSize = 48.sp,
                fontWeight = FontWeight.Light,
                color = deskTheme.textPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = deskTheme.textSecondary
                )
                if (weatherSnap != null) {
                    val wEmoji = when (weatherSnap.scene) {
                        "snow" -> "❄️"
                        "rain" -> "🌧️"
                        "sunny" -> "☀️"
                        else -> "☁️"
                    }
                    val zhLabel = SceneAutoDetector.localizeWeatherLabel(0, weatherSnap.label, weatherSnap.scene)
                    val zhArea = SceneAutoDetector.localizeAreaName(weatherSnap.area)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = deskTheme.surface.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "$wEmoji ${if (weatherSnap.tempC.isNotBlank()) "${weatherSnap.tempC}°C · " else ""}$zhLabel${if (zhArea.isNotBlank()) " · $zhArea" else ""}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = deskTheme.eyeColor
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
                                style = TextStyle(fontSize = 148.sp, lineHeight = 160.sp)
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
            color = deskTheme.surface.copy(alpha = 0.85f)
        ) {
            Text(
                text = "$displayStatus · $tagLabel",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp),
                style = MaterialTheme.typography.titleSmall,
                color = deskTheme.textPrimary
            )
        }

        // 实时字幕区
        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!nowPlayingTitle.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = deskTheme.accent.copy(alpha = if (isMusicPlaying) 0.24f else 0.14f),
                    modifier = Modifier.clickable(onClick = onOpenMusic)
                ) {
                    Text(
                        text = "♪ ${if (isMusicPlaying) "正在播放" else "已暂停"}：$nowPlayingTitle",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = deskTheme.eyeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (lastUserText.isNotBlank()) {
                Text(
                    text = "你：$lastUserText",
                    style = MaterialTheme.typography.bodyLarge,
                    color = deskTheme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (lastAssistantText.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = deskTheme.surface.copy(alpha = 0.78f)
                    )
                ) {
                    Text(
                        text = lastAssistantText,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        color = deskTheme.textPrimary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            } else if (lastUserText.isBlank()) {
                Text(
                    text = "试试说：“打开B站”、“打开投屏”、“现在几点电量多少”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = deskTheme.textSecondary.copy(alpha = 0.85f),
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
