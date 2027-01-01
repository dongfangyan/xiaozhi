package info.dourok.voicebot.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import info.dourok.voicebot.ui.DeviceState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class DeskTheme(
    val label: String,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val eyeColor: Color,
    val eyeGlow: Color,
    val accent: Color,
    val cheekColor: Color,
    val textPrimary: Color,
    val textSecondary: Color
) {
    CYBER_CYAN(
        label = "科技蓝",
        bgTop = Color(0xFF0A0F18),
        bgBottom = Color(0xFF101B2D),
        surface = Color(0xFF18253A),
        eyeColor = Color(0xFF56ECFF),
        eyeGlow = Color(0xFF16A6C8),
        accent = Color(0xFF56ECFF),
        cheekColor = Color(0xFF3FD5FF),
        textPrimary = Color(0xFFEAF7FF),
        textSecondary = Color(0xFF8FB0C9)
    ),
    WARM_CUTE(
        label = "暖萌",
        bgTop = Color(0xFF1F1814),
        bgBottom = Color(0xFF2B201A),
        surface = Color(0xFF3A2B23),
        eyeColor = Color(0xFFFFE7AD),
        eyeGlow = Color(0xFFE8A24D),
        accent = Color(0xFFFFC978),
        cheekColor = Color(0xFFFF8FA6),
        textPrimary = Color(0xFFFFF4E4),
        textSecondary = Color(0xFFD1B399)
    ),
    NEON_SAKURA(
        label = "粉紫",
        bgTop = Color(0xFF150D1E),
        bgBottom = Color(0xFF241436),
        surface = Color(0xFF311D47),
        eyeColor = Color(0xFFFF8CE0),
        eyeGlow = Color(0xFFC84BE8),
        accent = Color(0xFFFF8CE0),
        cheekColor = Color(0xFFFF78B4),
        textPrimary = Color(0xFFFFF0FA),
        textSecondary = Color(0xFFC8A6D4)
    ),
    PAOFU_COZY(
        label = "泡芙暖红",
        bgTop = Color(0xFF231517),
        bgBottom = Color(0xFF3B1F21),
        surface = Color(0xFF47292A),
        eyeColor = Color(0xFFFFEBD2),
        eyeGlow = Color(0xFFFF8178),
        accent = Color(0xFFF25C54),
        cheekColor = Color(0xFFFFA09C),
        textPrimary = Color(0xFFFFF6EC),
        textSecondary = Color(0xFFE0BFAE)
    ),
    MUSI_MIST(
        label = "慕思雾蓝",
        bgTop = Color(0xFF141D28),
        bgBottom = Color(0xFF223346),
        surface = Color(0xFF2B3E52),
        eyeColor = Color(0xFFF7EFE2),
        eyeGlow = Color(0xFF8DB8DE),
        accent = Color(0xFF7EAAD4),
        cheekColor = Color(0xFFF6A6B5),
        textPrimary = Color(0xFFF5F2EC),
        textSecondary = Color(0xFFB4C7DA)
    ),
    SAKURA_FRESH(
        label = "少女清新",
        bgTop = Color(0xFFFFFAF7),
        bgBottom = Color(0xFFFFF0F4),
        surface = Color(0xB3FFFFFF),
        eyeColor = Color(0xFF4A3E48),
        eyeGlow = Color(0xFF7FD8BE),
        accent = Color(0xFFFF8FA3),
        cheekColor = Color(0xFFFFA6B3),
        textPrimary = Color(0xFF4A3E48),
        textSecondary = Color(0xFF96828C)
    ),
    BLACK_GOLD(
        label = "黑金",
        bgTop = Color(0xFF1A1A20),
        bgBottom = Color(0xFF141418),
        surface = Color(0xFF221E26),
        eyeColor = Color(0xFFF5F1EA),
        eyeGlow = Color(0xFFD8C9B2),
        accent = Color(0xFFD8C9B2),
        cheekColor = Color(0xFFFFA6B3),
        textPrimary = Color(0xFFF5F1EA),
        textSecondary = Color(0xFFA8A29B)
    )
}

@Composable
fun RobotFace(
    emotion: String,
    deviceState: DeviceState,
    theme: DeskTheme,
    modifier: Modifier = Modifier,
    petEmotion: String? = null,
    petPulseKey: Int = 0
) {
    val infinite = rememberInfiniteTransition(label = "robot_face")

    // 连续相位（呼吸、飘浮、特效循环）
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    // 说话嘴型 / 声波节奏
    val talkPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talk_pulse"
    )

    // 墨镜扫光进度
    val sheenProgress by infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen"
    )

    // 待机自主微表情（让桌搭静止放桌上也像小宠物）
    var idleOverrideEmotion by remember { mutableStateOf<String?>(null) }
    var targetGazeX by remember { mutableFloatStateOf(0f) }
    var targetGazeY by remember { mutableFloatStateOf(0f) }

    val baseNormalized = emotion.lowercase()
    val allowIdlePet = (deviceState == DeviceState.IDLE || deviceState == DeviceState.LISTENING) &&
        baseNormalized == "neutral" && petEmotion == null

    LaunchedEffect(allowIdlePet) {
        if (!allowIdlePet) {
            idleOverrideEmotion = null
            targetGazeX = 0f
            targetGazeY = 0f
            return@LaunchedEffect
        }
        val behaviors = listOf(
            "look_left", "look_right", "look_up",
            "winking", "sparkle", "happy", "sleepy", "thinking"
        )
        while (true) {
            delay((4500L..8500L).random())
            when (val pick = behaviors.random()) {
                "look_left" -> {
                    targetGazeX = -1f; targetGazeY = 0.1f
                    delay((2200L..3200L).random())
                    targetGazeX = 0f; targetGazeY = 0f
                }
                "look_right" -> {
                    targetGazeX = 1f; targetGazeY = -0.1f
                    delay((2200L..3200L).random())
                    targetGazeX = 0f; targetGazeY = 0f
                }
                "look_up" -> {
                    targetGazeX = 0.2f; targetGazeY = -1f
                    delay((2000L..3000L).random())
                    targetGazeX = 0f; targetGazeY = 0f
                }
                else -> {
                    idleOverrideEmotion = pick
                    delay((2200L..3500L).random())
                    idleOverrideEmotion = null
                }
            }
        }
    }

    // 自然眨眼控制（含偶发双连快速眨眼）
    var blinkAmount by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(emotion, deviceState) {
        while (true) {
            delay((2600L..4400L).random())
            val doubleBlink = (0..3).random() == 0
            repeat(if (doubleBlink) 2 else 1) { rep ->
                for (step in 1..4) {
                    blinkAmount = step / 4f
                    delay(20)
                }
                delay(48)
                for (step in 3 downTo 0) {
                    blinkAmount = step / 4f
                    delay(20)
                }
                if (doubleBlink && rep == 0) delay(110)
            }
        }
    }

    // 戳脸 Q 弹缩放反馈
    var bounceActive by remember { mutableStateOf(false) }
    LaunchedEffect(petPulseKey) {
        if (petPulseKey > 0) {
            bounceActive = true
            delay(180)
            bounceActive = false
        }
    }
    val petScale by animateFloatAsState(
        targetValue = if (bounceActive) 1.09f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pet_scale"
    )

    val smoothGazeX by animateFloatAsState(
        targetValue = targetGazeX,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "gaze_x"
    )
    val smoothGazeY by animateFloatAsState(
        targetValue = targetGazeY,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "gaze_y"
    )

    val activeEmotion = (petEmotion ?: idleOverrideEmotion ?: emotion).lowercase()

    val eyeColor = when (activeEmotion) {
        "angry" -> Color(0xFFFF6868)
        "loving", "kissy" -> Color(0xFFFF7EB3)
        "sparkle" -> if (theme == DeskTheme.CYBER_CYAN) Color(0xFF7BF6FF) else Color(0xFFFFEC9E)
        "sleepy" -> theme.eyeColor.copy(alpha = 0.80f)
        else -> theme.eyeColor
    }
    val glowColor = when (activeEmotion) {
        "angry" -> Color(0xFFE03434)
        "loving", "kissy" -> Color(0xFFE04C8B)
        "sparkle" -> Color(0xFFFFD86B)
        else -> theme.eyeGlow
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.9f)
    ) {
        val w = size.width * petScale
        val h = size.height * petScale
        val cx = size.width / 2f
        val cy = size.height * 0.46f

        val isListening = deviceState == DeviceState.LISTENING
        val isSpeaking = deviceState == DeviceState.SPEAKING
        val isConnecting = deviceState == DeviceState.CONNECTING || deviceState == DeviceState.STARTING

        // 情绪专属身体微动作（漂浮 / 抖动 / 爆笑弹跳）
        val floatY = when (activeEmotion) {
            "laughing" -> -abs(sin(phase * 4.5f)) * (h * 0.036f)
            "happy", "delicious" -> sin(phase * 2.2f) * (h * 0.022f)
            "sleepy" -> sin(phase * 0.8f) * (h * 0.015f)
            else -> sin(phase) * (h * 0.018f)
        }
        val shakeX = when (activeEmotion) {
            "angry" -> sin(phase * 14f) * (w * 0.008f)
            "shocked" -> sin(phase * 18f) * (w * 0.010f)
            else -> 0f
        }

        val gazeX = when {
            activeEmotion == "thinking" -> w * 0.038f
            activeEmotion == "confused" -> -w * 0.020f
            isListening || isSpeaking -> 0f
            else -> smoothGazeX * (w * 0.055f) + sin(phase * 0.5f) * (w * 0.012f)
        }
        val gazeY = when {
            activeEmotion == "thinking" -> -h * 0.042f
            activeEmotion == "sad" || activeEmotion == "crying" -> h * 0.032f
            else -> smoothGazeY * (h * 0.045f)
        }

        val eyeSpacing = w * 0.21f
        val baseEyeW = w * 0.165f
        val baseEyeH = h * (if (isListening) 0.44f else 0.40f)
        val leftCenter = Offset(cx - eyeSpacing + gazeX + shakeX, cy + floatY + gazeY)
        val rightCenter = Offset(cx + eyeSpacing + gazeX + shakeX, cy + floatY + gazeY)

        // 柔和背光晕染
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx + shakeX, cy + floatY),
                radius = w * 0.46f
            ),
            center = Offset(cx + shakeX, cy + floatY),
            radius = w * 0.46f
        )

        // 腮红（暖萌/粉紫常驻淡腮红，害羞/爱心/开心/馋了加重）
        val showCheeks = theme != DeskTheme.CYBER_CYAN || activeEmotion in setOf(
            "happy", "laughing", "loving", "embarrassed", "kissy", "delicious", "winking", "sparkle"
        )
        if (showCheeks) {
            val cheekAlpha = when (activeEmotion) {
                "embarrassed", "loving", "kissy" -> 0.52f
                "happy", "laughing", "delicious", "sparkle" -> 0.34f
                else -> 0.22f
            }
            val cheekR = w * 0.056f
            val cheekY = cy + baseEyeH * 0.48f + floatY - cheekR * 0.55f
            drawOval(
                color = theme.cheekColor.copy(alpha = cheekAlpha),
                topLeft = Offset(cx - eyeSpacing * 1.48f - cheekR + shakeX, cheekY),
                size = Size(cheekR * 2f, cheekR * 1.1f)
            )
            drawOval(
                color = theme.cheekColor.copy(alpha = cheekAlpha),
                topLeft = Offset(cx + eyeSpacing * 1.48f - cheekR + shakeX, cheekY),
                size = Size(cheekR * 2f, cheekR * 1.1f)
            )
        }

        val strokeW = (w * 0.022f).coerceAtLeast(6f)
        val effectiveOpen = (1f - blinkAmount).coerceIn(0.08f, 1f)

        if (isConnecting) {
            val scanX = sin(phase * 2.2f) * (w * 0.045f)
            drawGlowRoundedEye(Offset(leftCenter.x + scanX, leftCenter.y), baseEyeW * 0.72f, baseEyeH * 0.34f, eyeColor, glowColor)
            drawGlowRoundedEye(Offset(rightCenter.x + scanX, rightCenter.y), baseEyeW * 0.72f, baseEyeH * 0.34f, eyeColor, glowColor)
        } else {
            when (activeEmotion) {
                "happy", "delicious" -> {
                    drawHappyArcEye(leftCenter, baseEyeW * 0.96f, baseEyeH * 0.48f, eyeColor, glowColor, strokeW)
                    drawHappyArcEye(rightCenter, baseEyeW * 0.96f, baseEyeH * 0.48f, eyeColor, glowColor, strokeW)
                }

                "laughing" -> {
                    // >< 爆笑眯眼
                    drawChevronEye(leftCenter, baseEyeW * 0.92f, baseEyeH * 0.42f, eyeColor, glowColor, strokeW, pointRight = true)
                    drawChevronEye(rightCenter, baseEyeW * 0.92f, baseEyeH * 0.42f, eyeColor, glowColor, strokeW, pointRight = false)
                }

                "relaxed" -> {
                    // 柔和月牙闭眼
                    drawRelaxedArcEye(leftCenter, baseEyeW * 0.92f, baseEyeH * 0.28f, eyeColor, glowColor, strokeW * 0.9f)
                    drawRelaxedArcEye(rightCenter, baseEyeW * 0.92f, baseEyeH * 0.28f, eyeColor, glowColor, strokeW * 0.9f)
                }

                "winking" -> {
                    drawGlowRoundedEye(leftCenter, baseEyeW, baseEyeH * effectiveOpen, eyeColor, glowColor)
                    drawHappyArcEye(rightCenter, baseEyeW * 0.96f, baseEyeH * 0.44f, eyeColor, glowColor, strokeW)
                }

                "kissy" -> {
                    drawGlowRoundedEye(leftCenter, baseEyeW, baseEyeH * effectiveOpen, eyeColor, glowColor)
                    drawHappyArcEye(rightCenter, baseEyeW * 0.95f, baseEyeH * 0.42f, eyeColor, glowColor, strokeW)
                    // 飞出小爱心
                    val fly = (phase / (2f * PI.toFloat()))
                    val heartCenter = Offset(
                        cx + w * 0.14f + fly * w * 0.14f,
                        cy + baseEyeH * 0.65f - fly * h * 0.42f + sin(phase * 3f) * h * 0.02f
                    )
                    drawHeartEye(heartCenter, w * (0.042f + 0.015f * fly), Color(0xFFFF7EB3).copy(alpha = (1f - fly * 0.7f)), Color(0xFFE04C8B).copy(alpha = 0.25f))
                }

                "loving" -> {
                    val heartScale = 1f + sin(phase * 2.8f) * 0.08f
                    drawHeartEye(leftCenter, baseEyeW * 0.95f * heartScale, eyeColor, glowColor)
                    drawHeartEye(rightCenter, baseEyeW * 0.95f * heartScale, eyeColor, glowColor)
                    // 两侧飘升小爱心
                    val rise = (phase / (2f * PI.toFloat()))
                    val leftMini = Offset(leftCenter.x - baseEyeW * 0.9f, leftCenter.y - baseEyeH * 0.25f - rise * h * 0.28f)
                    val rightMini = Offset(rightCenter.x + baseEyeW * 0.9f, rightCenter.y - baseEyeH * 0.1f - ((rise + 0.5f) % 1f) * h * 0.28f)
                    drawHeartEye(leftMini, w * 0.032f, Color(0xFFFF9EC4).copy(alpha = 1f - rise * 0.75f), Color.Transparent)
                    drawHeartEye(rightMini, w * 0.028f, Color(0xFFFF9EC4).copy(alpha = 1f - ((rise + 0.5f) % 1f) * 0.75f), Color.Transparent)
                }

                "sparkle" -> {
                    drawGlowRoundedEye(leftCenter, baseEyeW * 1.04f, baseEyeH * 1.02f * effectiveOpen, eyeColor, glowColor)
                    drawGlowRoundedEye(rightCenter, baseEyeW * 1.04f, baseEyeH * 1.02f * effectiveOpen, eyeColor, glowColor)
                    if (effectiveOpen > 0.45f) {
                        val twinkle = 0.85f + sin(phase * 4f) * 0.18f
                        drawFourPointStar(leftCenter, baseEyeW * 0.34f * twinkle, Color.White)
                        drawFourPointStar(rightCenter, baseEyeW * 0.34f * twinkle, Color.White)
                    }
                    // 眼旁闪烁小星
                    val st = 0.65f + cos(phase * 3.5f) * 0.35f
                    drawFourPointStar(Offset(leftCenter.x - baseEyeW * 0.88f, leftCenter.y - baseEyeH * 0.42f), w * 0.036f * st, Color(0xFFFFF099))
                    drawFourPointStar(Offset(rightCenter.x + baseEyeW * 0.86f, rightCenter.y - baseEyeH * 0.34f), w * 0.028f * (1.25f - st * 0.4f), Color(0xFFFFF099))
                }

                "embarrassed" -> {
                    drawRoundedTiltedEye(leftCenter, baseEyeW * 0.86f, baseEyeH * 0.72f * effectiveOpen, eyeColor, glowColor, tilt = -0.55f)
                    drawRoundedTiltedEye(rightCenter, baseEyeW * 0.86f, baseEyeH * 0.72f * effectiveOpen, eyeColor, glowColor, tilt = 0.55f)
                    // 右上角滑落小汗滴
                    val dropProgress = (phase / (2f * PI.toFloat()))
                    val dropCenter = Offset(rightCenter.x + baseEyeW * 0.76f, rightCenter.y - baseEyeH * 0.32f + dropProgress * h * 0.18f)
                    drawSweatDrop(dropCenter, w * 0.024f, Color(0xFF7AD8FF).copy(alpha = 0.9f))
                }

                "sad", "crying" -> {
                    drawRoundedTiltedEye(leftCenter, baseEyeW * 0.95f, baseEyeH * 0.62f * effectiveOpen, eyeColor, glowColor, tilt = -1.0f)
                    drawRoundedTiltedEye(rightCenter, baseEyeW * 0.95f, baseEyeH * 0.62f * effectiveOpen, eyeColor, glowColor, tilt = 1.0f)
                    if (activeEmotion == "crying") {
                        val dropY = (phase / (2f * PI.toFloat())) * (h * 0.24f)
                        drawSweatDrop(Offset(leftCenter.x - baseEyeW * 0.22f, leftCenter.y + baseEyeH * 0.34f + dropY), w * 0.022f, Color(0xFF63D0FF).copy(alpha = 0.92f))
                        drawSweatDrop(Offset(rightCenter.x + baseEyeW * 0.22f, rightCenter.y + baseEyeH * 0.34f + ((dropY + h * 0.12f) % (h * 0.24f))), w * 0.022f, Color(0xFF63D0FF).copy(alpha = 0.92f))
                    }
                }

                "angry" -> {
                    drawRoundedTiltedEye(leftCenter, baseEyeW * 1.02f, baseEyeH * 0.54f * effectiveOpen, eyeColor, glowColor, tilt = 1.25f)
                    drawRoundedTiltedEye(rightCenter, baseEyeW * 1.02f, baseEyeH * 0.54f * effectiveOpen, eyeColor, glowColor, tilt = -1.25f)
                    // 额角跳动青筋 💢
                    val veinScale = 0.85f + abs(sin(phase * 3.8f)) * 0.28f
                    drawAngerVein(
                        center = Offset(rightCenter.x + baseEyeW * 0.85f, rightCenter.y - baseEyeH * 0.56f),
                        sizePx = w * 0.045f * veinScale,
                        color = Color(0xFFFF5A5A),
                        strokeW = strokeW * 0.55f
                    )
                }

                "surprised" -> {
                    drawCircle(glowColor.copy(alpha = 0.26f), radius = baseEyeW * 0.68f, center = leftCenter)
                    drawCircle(eyeColor, radius = baseEyeW * 0.54f, center = leftCenter)
                    drawCircle(glowColor.copy(alpha = 0.26f), radius = baseEyeW * 0.68f, center = rightCenter)
                    drawCircle(eyeColor, radius = baseEyeW * 0.54f, center = rightCenter)
                    drawCircle(Color.White.copy(alpha = 0.68f), radius = baseEyeW * 0.15f, center = Offset(leftCenter.x - baseEyeW * 0.16f, leftCenter.y - baseEyeW * 0.18f))
                    drawCircle(Color.White.copy(alpha = 0.68f), radius = baseEyeW * 0.15f, center = Offset(rightCenter.x - baseEyeW * 0.16f, rightCenter.y - baseEyeW * 0.18f))
                }

                "shocked" -> {
                    // 超大震惊圆眼 + 微抖瞳孔
                    drawCircle(glowColor.copy(alpha = 0.30f), radius = baseEyeW * 0.78f, center = leftCenter)
                    drawCircle(eyeColor, radius = baseEyeW * 0.62f, center = leftCenter)
                    drawCircle(glowColor.copy(alpha = 0.30f), radius = baseEyeW * 0.78f, center = rightCenter)
                    drawCircle(eyeColor, radius = baseEyeW * 0.62f, center = rightCenter)
                    val pJitter = sin(phase * 12f) * (baseEyeW * 0.04f)
                    drawCircle(theme.bgTop, radius = baseEyeW * 0.18f, center = Offset(leftCenter.x + pJitter, leftCenter.y))
                    drawCircle(theme.bgTop, radius = baseEyeW * 0.18f, center = Offset(rightCenter.x - pJitter, rightCenter.y))
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = baseEyeW * 0.08f, center = Offset(leftCenter.x - baseEyeW * 0.18f, leftCenter.y - baseEyeW * 0.22f))
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = baseEyeW * 0.08f, center = Offset(rightCenter.x - baseEyeW * 0.18f, rightCenter.y - baseEyeW * 0.22f))
                }

                "thinking" -> {
                    drawGlowRoundedEye(Offset(leftCenter.x, leftCenter.y + h * 0.025f), baseEyeW * 0.92f, baseEyeH * 0.56f * effectiveOpen, eyeColor, glowColor)
                    drawGlowRoundedEye(Offset(rightCenter.x, rightCenter.y - h * 0.03f), baseEyeW * 1.04f, baseEyeH * 0.96f * effectiveOpen, eyeColor, glowColor)
                    // 3 个错落浮动思考泡泡
                    val b1 = sin(phase * 1.6f) * (h * 0.014f)
                    val b2 = sin(phase * 1.6f + 1.1f) * (h * 0.018f)
                    val b3 = sin(phase * 1.6f + 2.2f) * (h * 0.020f)
                    drawCircle(eyeColor.copy(alpha = 0.58f), radius = w * 0.012f, center = Offset(rightCenter.x + baseEyeW * 0.72f, rightCenter.y - baseEyeH * 0.20f + b1))
                    drawCircle(eyeColor.copy(alpha = 0.78f), radius = w * 0.019f, center = Offset(rightCenter.x + baseEyeW * 0.94f, rightCenter.y - baseEyeH * 0.36f + b2))
                    drawCircle(eyeColor.copy(alpha = 0.95f), radius = w * 0.028f, center = Offset(rightCenter.x + baseEyeW * 1.18f, rightCenter.y - baseEyeH * 0.56f + b3))
                }

                "confused" -> {
                    drawGlowRoundedEye(Offset(leftCenter.x, leftCenter.y + h * 0.02f), baseEyeW * 0.76f, baseEyeH * 0.64f * effectiveOpen, eyeColor, glowColor)
                    drawGlowRoundedEye(Offset(rightCenter.x, rightCenter.y - h * 0.02f), baseEyeW * 1.08f, baseEyeH * 1.02f * effectiveOpen, eyeColor, glowColor)
                    // 右侧浮动问号矢量轮廓
                    val qY = sin(phase * 1.8f) * (h * 0.025f)
                    drawQuestionMark(Offset(rightCenter.x + baseEyeW * 0.98f, rightCenter.y - baseEyeH * 0.32f + qY), h * 0.28f, eyeColor, strokeW * 0.65f)
                }

                "silly", "funny" -> {
                    // 搞怪螺旋左眼 + 超大右眼
                    drawSpiralEye(leftCenter, baseEyeW * 0.50f, eyeColor, strokeW * 0.52f, phase)
                    drawCircle(glowColor.copy(alpha = 0.25f), radius = baseEyeW * 0.66f, center = rightCenter)
                    drawCircle(eyeColor, radius = baseEyeW * 0.54f, center = rightCenter)
                    drawCircle(theme.bgTop, radius = baseEyeW * 0.16f, center = Offset(rightCenter.x - baseEyeW * 0.12f, rightCenter.y + baseEyeW * 0.10f))
                }

                "sleepy" -> {
                    val sleepyH = baseEyeH * 0.20f
                    drawGlowRoundedEye(Offset(leftCenter.x, leftCenter.y + h * 0.045f), baseEyeW * 0.95f, sleepyH, eyeColor, glowColor)
                    drawGlowRoundedEye(Offset(rightCenter.x, rightCenter.y + h * 0.045f), baseEyeW * 0.95f, sleepyH, eyeColor, glowColor)
                    // 3 个依次飘起的 Z 字
                    for (i in 0..2) {
                        val t = ((phase / (2f * PI.toFloat())) + i * 0.33f) % 1f
                        val zCenter = Offset(
                            rightCenter.x + baseEyeW * 0.72f + t * w * 0.11f,
                            rightCenter.y - baseEyeH * 0.05f - t * h * 0.50f
                        )
                        val zSize = w * (0.024f + 0.026f * t)
                        drawZLetter(zCenter, zSize, eyeColor.copy(alpha = (1f - t) * 0.9f), strokeW * 0.45f)
                    }
                }

                "cool" -> {
                    val lensH = baseEyeH * 0.56f
                    val lensW = baseEyeW * 1.24f
                    val lCenter = Offset(leftCenter.x + w * 0.01f, leftCenter.y - h * 0.01f)
                    val rCenter = Offset(rightCenter.x - w * 0.01f, rightCenter.y - h * 0.01f)
                    drawCoolLensWithSheen(lCenter, lensW, lensH, eyeColor, glowColor, sheenProgress)
                    drawCoolLensWithSheen(rCenter, lensW, lensH, eyeColor, glowColor, sheenProgress)
                    drawLine(
                        color = eyeColor,
                        start = Offset(cx - w * 0.055f + shakeX, leftCenter.y - h * 0.04f),
                        end = Offset(cx + w * 0.055f + shakeX, leftCenter.y - h * 0.04f),
                        strokeWidth = strokeW * 0.85f,
                        cap = StrokeCap.Round
                    )
                }

                "confident" -> {
                    // 半眯自信酷眼
                    drawGlowRoundedEye(Offset(leftCenter.x, leftCenter.y + h * 0.015f), baseEyeW * 1.02f, baseEyeH * 0.52f * effectiveOpen, eyeColor, glowColor)
                    drawGlowRoundedEye(Offset(rightCenter.x, rightCenter.y + h * 0.015f), baseEyeW * 1.02f, baseEyeH * 0.52f * effectiveOpen, eyeColor, glowColor)
                }

                else -> {
                    drawGlowRoundedEye(leftCenter, baseEyeW, baseEyeH * effectiveOpen, eyeColor, glowColor)
                    drawGlowRoundedEye(rightCenter, baseEyeW, baseEyeH * effectiveOpen, eyeColor, glowColor)
                    if (theme != DeskTheme.CYBER_CYAN && effectiveOpen > 0.45f) {
                        drawCircle(Color.White.copy(alpha = 0.62f), radius = baseEyeW * 0.14f, center = Offset(leftCenter.x - baseEyeW * 0.18f, leftCenter.y - baseEyeH * 0.16f))
                        drawCircle(Color.White.copy(alpha = 0.62f), radius = baseEyeW * 0.14f, center = Offset(rightCenter.x - baseEyeW * 0.18f, rightCenter.y - baseEyeH * 0.16f))
                    }
                }
            }
        }

        // 底部嘴巴 / 状态声波
        val mouthX = cx + shakeX
        val mouthY = cy + baseEyeH * 0.72f + floatY
        when {
            isSpeaking -> {
                val bars = 7
                val barGap = w * 0.036f
                val barW = w * 0.018f
                val startX = mouthX - (bars - 1) * barGap / 2f
                for (i in 0 until bars) {
                    val wave = sin(phase * 4.5f + i * 0.9f) * 0.5f + 0.5f
                    val centerWeight = 1f - abs(i - (bars - 1) / 2f) / 3.8f
                    val barH = (h * 0.035f) + (h * 0.135f * centerWeight * (0.35f + 0.65f * talkPulse * wave))
                    drawRoundRect(
                        color = eyeColor,
                        topLeft = Offset(startX + i * barGap - barW / 2f, mouthY - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            isListening -> {
                val dots = 5
                val dotGap = w * 0.042f
                val startX = mouthX - (dots - 1) * dotGap / 2f
                for (i in 0 until dots) {
                    val bounce = sin(phase * 2.8f - i * 0.6f) * (h * 0.025f)
                    drawCircle(
                        color = eyeColor.copy(alpha = 0.85f),
                        radius = w * 0.014f,
                        center = Offset(startX + i * dotGap, mouthY + bounce)
                    )
                }
            }

            activeEmotion == "laughing" -> {
                // 开心半圆大笑嘴
                val laughPath = Path().apply {
                    moveTo(mouthX - w * 0.075f, mouthY - h * 0.015f)
                    lineTo(mouthX + w * 0.075f, mouthY - h * 0.015f)
                    quadraticTo(mouthX, mouthY + h * 0.16f, mouthX - w * 0.075f, mouthY - h * 0.015f)
                    close()
                }
                drawPath(laughPath, eyeColor)
            }

            activeEmotion == "delicious" || activeEmotion == "silly" || activeEmotion == "funny" -> {
                val smile = Path().apply {
                    moveTo(mouthX - w * 0.06f, mouthY - h * 0.015f)
                    quadraticTo(mouthX, mouthY + h * 0.065f, mouthX + w * 0.06f, mouthY - h * 0.015f)
                }
                drawPath(smile, eyeColor, style = Stroke(strokeW * 0.62f, cap = StrokeCap.Round))
                // 探出小粉舌头
                val tongueX = if (activeEmotion == "delicious") mouthX + w * 0.028f else mouthX
                drawOval(
                    color = Color(0xFFFF85A8),
                    topLeft = Offset(tongueX - w * 0.022f, mouthY + h * 0.015f),
                    size = Size(w * 0.044f, h * 0.062f)
                )
            }

            activeEmotion == "kissy" -> {
                // 嘟嘟嘴 3 弧
                val kiss = Path().apply {
                    moveTo(mouthX - w * 0.022f, mouthY - h * 0.02f)
                    quadraticTo(mouthX + w * 0.022f, mouthY - h * 0.005f, mouthX - w * 0.006f, mouthY + h * 0.018f)
                    quadraticTo(mouthX + w * 0.026f, mouthY + h * 0.036f, mouthX - w * 0.022f, mouthY + h * 0.056f)
                }
                drawPath(kiss, eyeColor, style = Stroke(strokeW * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            activeEmotion == "embarrassed" -> {
                // 害羞 w 小波浪嘴
                drawWaveMouth(mouthX, mouthY, w * 0.065f, h * 0.028f, eyeColor, strokeW * 0.52f)
            }

            activeEmotion == "angry" -> {
                // 锯齿咬牙嘴
                drawZigZagMouth(mouthX, mouthY + h * 0.01f, w * 0.075f, h * 0.032f, eyeColor, strokeW * 0.55f)
            }

            activeEmotion == "shocked" -> {
                drawWaveMouth(mouthX, mouthY + h * 0.01f, w * 0.08f, h * 0.035f, eyeColor, strokeW * 0.55f)
            }

            activeEmotion == "confused" -> {
                // 歪斜困惑小嘴
                drawLine(
                    color = eyeColor.copy(alpha = 0.85f),
                    start = Offset(mouthX - w * 0.045f, mouthY + h * 0.018f),
                    end = Offset(mouthX + w * 0.045f, mouthY - h * 0.018f),
                    strokeWidth = strokeW * 0.58f,
                    cap = StrokeCap.Round
                )
            }

            activeEmotion == "confident" || activeEmotion == "winking" -> {
                // 单侧上扬得意笑
                val smirk = Path().apply {
                    moveTo(mouthX - w * 0.052f, mouthY + h * 0.012f)
                    quadraticTo(mouthX + w * 0.01f, mouthY + h * 0.03f, mouthX + w * 0.06f, mouthY - h * 0.032f)
                }
                drawPath(smirk, eyeColor, style = Stroke(strokeW * 0.6f, cap = StrokeCap.Round))
            }

            activeEmotion == "sleepy" -> {
                // 缓慢打哈欠小圆嘴
                val yawnH = h * (0.026f + abs(sin(phase * 0.8f)) * 0.048f)
                drawOval(
                    color = eyeColor.copy(alpha = 0.78f),
                    topLeft = Offset(mouthX - w * 0.028f, mouthY - yawnH / 2f),
                    size = Size(w * 0.056f, yawnH),
                    style = Stroke(strokeW * 0.52f)
                )
            }

            activeEmotion in setOf("happy", "loving", "relaxed", "sparkle") -> {
                val smile = Path().apply {
                    moveTo(mouthX - w * 0.06f, mouthY - h * 0.015f)
                    quadraticTo(mouthX, mouthY + h * 0.07f, mouthX + w * 0.06f, mouthY - h * 0.015f)
                }
                drawPath(smile, eyeColor, style = Stroke(strokeW * 0.65f, cap = StrokeCap.Round))
            }

            activeEmotion in setOf("sad", "crying") -> {
                val frown = Path().apply {
                    moveTo(mouthX - w * 0.055f, mouthY + h * 0.03f)
                    quadraticTo(mouthX, mouthY - h * 0.04f, mouthX + w * 0.055f, mouthY + h * 0.03f)
                }
                drawPath(frown, eyeColor.copy(alpha = 0.88f), style = Stroke(strokeW * 0.6f, cap = StrokeCap.Round))
            }

            activeEmotion == "surprised" -> {
                drawCircle(eyeColor.copy(alpha = 0.9f), radius = w * 0.024f, center = Offset(mouthX, mouthY + h * 0.01f), style = Stroke(strokeW * 0.55f))
            }

            else -> {
                drawLine(
                    color = eyeColor.copy(alpha = 0.55f),
                    start = Offset(mouthX - w * 0.04f, mouthY),
                    end = Offset(mouthX + w * 0.04f, mouthY),
                    strokeWidth = strokeW * 0.55f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawGlowRoundedEye(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color
) {
    val corner = (minOf(width, height) * 0.45f).coerceAtLeast(8f)
    drawRoundRect(
        color = glow.copy(alpha = 0.28f),
        topLeft = Offset(center.x - width * 0.57f, center.y - height * 0.57f),
        size = Size(width * 1.14f, height * 1.14f),
        cornerRadius = CornerRadius(corner * 1.2f, corner * 1.2f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width / 2f, center.y - height / 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(corner, corner)
    )
}

private fun DrawScope.drawCoolLensWithSheen(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color,
    sheenProgress: Float
) {
    val corner = (minOf(width, height) * 0.36f).coerceAtLeast(8f)
    drawRoundRect(
        color = glow.copy(alpha = 0.28f),
        topLeft = Offset(center.x - width * 0.56f, center.y - height * 0.56f),
        size = Size(width * 1.12f, height * 1.12f),
        cornerRadius = CornerRadius(corner * 1.2f, corner * 1.2f)
    )
    val lensPath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = center.x - width / 2f,
                top = center.y - height / 2f,
                right = center.x + width / 2f,
                bottom = center.y + height / 2f,
                cornerRadius = CornerRadius(corner, corner)
            )
        )
    }
    drawPath(lensPath, color)
    clipPath(lensPath) {
        val sx = center.x - width / 2f + width * sheenProgress
        val sheen = Path().apply {
            moveTo(sx - width * 0.14f, center.y + height * 0.6f)
            lineTo(sx + width * 0.04f, center.y - height * 0.6f)
            lineTo(sx + width * 0.18f, center.y - height * 0.6f)
            lineTo(sx, center.y + height * 0.6f)
            close()
        }
        drawPath(sheen, Color.White.copy(alpha = 0.48f))
    }
}

private fun DrawScope.drawHappyArcEye(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color,
    strokeW: Float
) {
    val path = Path().apply {
        moveTo(center.x - width / 2f, center.y + height * 0.35f)
        quadraticTo(center.x, center.y - height * 0.9f, center.x + width / 2f, center.y + height * 0.35f)
    }
    drawPath(path, glow.copy(alpha = 0.28f), style = Stroke(strokeW * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawRelaxedArcEye(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color,
    strokeW: Float
) {
    val path = Path().apply {
        moveTo(center.x - width / 2f, center.y - height * 0.25f)
        quadraticTo(center.x, center.y + height * 0.9f, center.x + width / 2f, center.y - height * 0.25f)
    }
    drawPath(path, glow.copy(alpha = 0.24f), style = Stroke(strokeW * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawChevronEye(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color,
    strokeW: Float,
    pointRight: Boolean
) {
    val hw = width * 0.42f
    val hh = height * 0.55f
    val dir = if (pointRight) 1f else -1f
    val path = Path().apply {
        moveTo(center.x - dir * hw, center.y - hh)
        lineTo(center.x + dir * hw, center.y)
        lineTo(center.x - dir * hw, center.y + hh)
    }
    drawPath(path, glow.copy(alpha = 0.28f), style = Stroke(strokeW * 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawHeartEye(
    center: Offset,
    sizePx: Float,
    color: Color,
    glow: Color
) {
    val path = Path().apply {
        val topY = center.y - sizePx * 0.22f
        moveTo(center.x, center.y + sizePx * 0.48f)
        cubicTo(
            center.x - sizePx * 0.72f, center.y + sizePx * 0.02f,
            center.x - sizePx * 0.55f, center.y - sizePx * 0.62f,
            center.x, topY
        )
        cubicTo(
            center.x + sizePx * 0.55f, center.y - sizePx * 0.62f,
            center.x + sizePx * 0.72f, center.y + sizePx * 0.02f,
            center.x, center.y + sizePx * 0.48f
        )
        close()
    }
    if (glow.alpha > 0f) {
        drawPath(path, glow.copy(alpha = 0.30f), style = Stroke(sizePx * 0.14f, join = StrokeJoin.Round))
    }
    drawPath(path, color)
}

private fun DrawScope.drawRoundedTiltedEye(
    center: Offset,
    width: Float,
    height: Float,
    color: Color,
    glow: Color,
    tilt: Float
) {
    val path = Path().apply {
        val hw = width / 2f
        val hh = height / 2f
        val drop = tilt * height * 0.28f
        moveTo(center.x - hw, center.y - hh + drop)
        lineTo(center.x + hw, center.y - hh - drop)
        lineTo(center.x + hw, center.y + hh)
        lineTo(center.x - hw, center.y + hh)
        close()
    }
    drawPath(path, glow.copy(alpha = 0.26f), style = Stroke(width * 0.14f, join = StrokeJoin.Round))
    drawPath(path, color)
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawSweatDrop(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius * 1.4f)
        cubicTo(
            center.x + radius * 1.1f, center.y - radius * 0.1f,
            center.x + radius * 1.0f, center.y + radius * 1.2f,
            center.x, center.y + radius * 1.2f
        )
        cubicTo(
            center.x - radius * 1.0f, center.y + radius * 1.2f,
            center.x - radius * 1.1f, center.y - radius * 0.1f,
            center.x, center.y - radius * 1.4f
        )
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawAngerVein(center: Offset, sizePx: Float, color: Color, strokeW: Float) {
    val g = sizePx * 0.28f
    val s = sizePx
    val paths = listOf(
        Path().apply { moveTo(center.x - s, center.y - g); quadraticTo(center.x - g, center.y - g, center.x - g, center.y - s) },
        Path().apply { moveTo(center.x + g, center.y - s); quadraticTo(center.x + g, center.y - g, center.x + s, center.y - g) },
        Path().apply { moveTo(center.x + s, center.y + g); quadraticTo(center.x + g, center.y + g, center.x + g, center.y + s) },
        Path().apply { moveTo(center.x - g, center.y + s); quadraticTo(center.x - g, center.y + g, center.x - s, center.y + g) }
    )
    paths.forEach { drawPath(it, color, style = Stroke(strokeW, cap = StrokeCap.Round)) }
}

private fun DrawScope.drawQuestionMark(center: Offset, height: Float, color: Color, strokeW: Float) {
    val r = height * 0.22f
    val path = Path().apply {
        moveTo(center.x - r, center.y - height * 0.26f)
        cubicTo(
            center.x - r, center.y - height * 0.56f,
            center.x + r * 1.2f, center.y - height * 0.56f,
            center.x + r, center.y - height * 0.22f
        )
        quadraticTo(center.x + r * 0.8f, center.y - height * 0.04f, center.x, center.y + height * 0.08f)
    }
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, radius = strokeW * 0.58f, center = Offset(center.x, center.y + height * 0.28f))
}

private fun DrawScope.drawZLetter(center: Offset, sizePx: Float, color: Color, strokeW: Float) {
    val hs = sizePx / 2f
    val path = Path().apply {
        moveTo(center.x - hs, center.y - hs)
        lineTo(center.x + hs, center.y - hs)
        lineTo(center.x - hs, center.y + hs)
        lineTo(center.x + hs, center.y + hs)
    }
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawSpiralEye(center: Offset, maxR: Float, color: Color, strokeW: Float, phase: Float) {
    val path = Path()
    val turns = 2.6f
    val steps = 42
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val angle = t * turns * 2f * PI.toFloat() + phase * 2f
        val r = t * maxR
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round))
}

private fun DrawScope.drawWaveMouth(cx: Float, cy: Float, halfW: Float, amp: Float, color: Color, strokeW: Float) {
    val path = Path().apply {
        moveTo(cx - halfW, cy)
        quadraticTo(cx - halfW * 0.5f, cy + amp, cx, cy)
        quadraticTo(cx + halfW * 0.5f, cy + amp, cx + halfW, cy)
    }
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round))
}

private fun DrawScope.drawZigZagMouth(cx: Float, cy: Float, halfW: Float, amp: Float, color: Color, strokeW: Float) {
    val seg = 4
    val stepX = (halfW * 2f) / seg
    val path = Path().apply {
        moveTo(cx - halfW, cy + amp * 0.5f)
        for (i in 1..seg) {
            val x = cx - halfW + i * stepX
            val y = if (i % 2 == 1) cy - amp * 0.5f else cy + amp * 0.5f
            lineTo(x, y)
        }
    }
    drawPath(path, color, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
