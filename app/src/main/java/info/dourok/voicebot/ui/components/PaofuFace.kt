package info.dourok.voicebot.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import info.dourok.voicebot.R
import info.dourok.voicebot.ui.DeviceState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 泡芙形象桌搭：红帽衫 + 黑耳机毛绒小人。
 * 支持 24 种动态表情（含 listening / speaking）、待机循环舞动（paofu_loop）及 12 种场景动画。
 * 说话时轻轻左右扭，听的时候微微前倾，戳一下 Q 弹。
 */
@Composable
fun PaofuFace(
    emotion: String,
    deviceState: DeviceState,
    modifier: Modifier = Modifier,
    petEmotion: String? = null,
    petPulseKey: Int = 0,
    // 场景主题：snow / rain / newyear / office / sunny / study /
    // birthday / night / sport / cooking / travel / music，null=按表情/状态
    scene: String? = null
) {
    val infinite = rememberInfiniteTransition(label = "paofu")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    var idleMotion by remember { mutableStateOf<String?>(null) }
    val allowIdle = scene == null &&
        (deviceState == DeviceState.IDLE || deviceState == DeviceState.LISTENING) &&
        emotion.lowercase() == "neutral" && petEmotion == null

    LaunchedEffect(allowIdle) {
        if (!allowIdle) {
            idleMotion = null
            return@LaunchedEffect
        }
        val motions = listOf("dance", "stretch", "wave", "clap", "sway", "bounce", "tilt", "sleepy", "dance", "stretch")
        while (true) {
            delay((3800L..7000L).random())
            val pick = motions.random()
            idleMotion = pick
            delay(when (pick) { "stretch" -> 3400L; "dance" -> 4200L; "sleepy" -> 3800L; else -> 3000L })
            idleMotion = null
        }
    }

    val motionAmount by animateFloatAsState(
        targetValue = if (idleMotion != null) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "motion_amount"
    )

    var pokeActive by remember { mutableStateOf(false) }
    LaunchedEffect(petPulseKey) {
        if (petPulseKey > 0) {
            pokeActive = true
            delay(180)
            pokeActive = false
        }
    }
    val pokeScale by animateFloatAsState(
        targetValue = if (pokeActive) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "poke_scale"
    )

    val active = (petEmotion ?: emotion).lowercase()
    val swayWave = sin(phase * 3f)
    val stretchPulse = 0.55f + 0.45f * sin(phase * 2f)

    val rotation = when {
        idleMotion == "sway" -> swayWave * 5.5f * motionAmount
        idleMotion == "tilt" -> sin(phase) * 7f * motionAmount
        idleMotion == "stretch" -> sin(phase) * 2.5f * motionAmount
        idleMotion == "wave" -> sin(phase * 4f) * 4f * motionAmount
        idleMotion == "dance" -> sin(phase * 3f) * 3f * motionAmount
        idleMotion == "clap" -> sin(phase * 4f) * 2f * motionAmount
        deviceState == DeviceState.SPEAKING -> sin(phase * 2f) * 2.2f
        active == "happy" || active == "laughing" -> swayWave * 3.5f
        active == "sleepy" -> sin(phase) * 3f
        else -> sin(phase) * 0.9f
    }
    val scaleX = pokeScale * when {
        idleMotion == "stretch" -> 1f - 0.06f * stretchPulse * motionAmount
        idleMotion == "bounce" -> 1f + abs(sin(phase * 3f)) * 0.05f * motionAmount
        idleMotion == "sway" -> 1f + swayWave * 0.02f * motionAmount
        else -> 1f
    }
    val scaleY = pokeScale * when {
        idleMotion == "stretch" -> 1f + 0.13f * stretchPulse * motionAmount
        idleMotion == "bounce" -> 1f - abs(sin(phase * 3f)) * 0.06f * motionAmount
        idleMotion == "sway" -> 1f + abs(swayWave) * 0.03f * motionAmount
        deviceState == DeviceState.SPEAKING -> 1f + abs(sin(phase * 4f)) * 0.02f
        else -> 1f + sin(phase * 2f) * 0.008f
    }
    val translationX = when (idleMotion) {
        "sway" -> swayWave * 18f * motionAmount
        "bounce" -> sin(phase * 3f) * 7f * motionAmount
        else -> 0f
    }
    val translationY = when {
        idleMotion == "stretch" -> -14f * stretchPulse * motionAmount
        idleMotion == "bounce" -> -abs(sin(phase * 3f)) * 16f * motionAmount
        else -> sin(phase * 2f) * 4f
    }

    val emotionRes = when (active) {
        "happy" -> R.drawable.paofu_happy
        "laughing" -> R.drawable.paofu_laughing
        "funny" -> R.drawable.paofu_funny
        "sad" -> R.drawable.paofu_sad
        "crying" -> R.drawable.paofu_crying
        "angry" -> R.drawable.paofu_angry
        "loving" -> R.drawable.paofu_loving
        "embarrassed" -> R.drawable.paofu_embarrassed
        "surprised" -> R.drawable.paofu_surprised
        "shocked" -> R.drawable.paofu_shocked
        "thinking" -> R.drawable.paofu_thinking
        "winking" -> R.drawable.paofu_winking
        "cool" -> R.drawable.paofu_cool
        "relaxed" -> R.drawable.paofu_relaxed
        "delicious" -> R.drawable.paofu_delicious
        "kissy" -> R.drawable.paofu_kissy
        "confident" -> R.drawable.paofu_confident
        "sleepy" -> R.drawable.paofu_sleepy
        "silly" -> R.drawable.paofu_silly
        "confused" -> R.drawable.paofu_confused
        "sparkle" -> R.drawable.paofu_sparkle
        else -> R.drawable.paofu_neutral
    }

    // 泡芙主题版：22 种表情 + listening / speaking + 12 种场景
    val animRes = when {
        scene != null -> when (scene.lowercase()) {
            "snow" -> R.drawable.paofu_scene_snow
            "rain" -> R.drawable.paofu_scene_rain
            "newyear" -> R.drawable.paofu_scene_newyear
            "office" -> R.drawable.paofu_scene_office
            "sunny" -> R.drawable.paofu_scene_sunny
            "study" -> R.drawable.paofu_scene_study
            "birthday" -> R.drawable.paofu_scene_birthday
            "night" -> R.drawable.paofu_scene_night
            "sport" -> R.drawable.paofu_scene_sport
            "cooking" -> R.drawable.paofu_scene_cooking
            "travel" -> R.drawable.paofu_scene_travel
            "music" -> R.drawable.paofu_scene_music
            else -> R.drawable.paofu_neutral
        }
        petEmotion != null -> emotionRes
        deviceState == DeviceState.SPEAKING -> R.drawable.paofu_speaking
        deviceState == DeviceState.LISTENING && active == "neutral" -> R.drawable.paofu_listening
        idleMotion != null -> R.drawable.paofu_loop
        else -> emotionRes
    }

    val staticFallbackRes = if (animRes == R.drawable.paofu_loop) R.drawable.paofu_neutral else animRes

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.35f),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 紧贴泡芙脚底的柔和羽化接触阴影（横竖屏都精准对齐，随弹跳微微缩放）
        val shadowScale = (1f - (translationY.coerceAtMost(0f) / -80f)).coerceIn(0.72f, 1.05f)
        val shadowX = translationX
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.32f * shadowScale)
                .height(22.dp)
                .graphicsLayer {
                    this.translationX = shadowX
                    this.translationY = -20.dp.toPx()
                    alpha = 0.34f * shadowScale
                }
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.5f),
                    radius = size.width * 0.52f
                )
            )
        }
        val faceModifier = Modifier
            .fillMaxHeight(0.98f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.96f)
                rotationZ = rotation
                this.scaleX = scaleX
                this.scaleY = scaleY
                this.translationX = translationX
                this.translationY = translationY
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val context = LocalContext.current
            AndroidView(
                factory = {
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        tag = animRes
                        applyAnimatedWebp(this, animRes)
                    }
                },
                update = { view ->
                    if (view.tag != animRes) {
                        (view.drawable as? AnimatedImageDrawable)?.stop()
                        view.tag = animRes
                        applyAnimatedWebp(view, animRes)
                    }
                },
                onRelease = { view ->
                    (view.drawable as? AnimatedImageDrawable)?.stop()
                },
                modifier = faceModifier
            )
        } else {
            Image(
                painter = painterResource(id = staticFallbackRes),
                contentDescription = "泡芙",
                contentScale = ContentScale.Fit,
                modifier = faceModifier
            )
        }
    }
}

private fun applyAnimatedWebp(view: ImageView, resId: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
        val source = ImageDecoder.createSource(view.resources, resId)
        val drawable = ImageDecoder.decodeDrawable(source)
        view.setImageDrawable(drawable)
        (drawable as? AnimatedImageDrawable)?.apply {
            repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            start()
        }
    }
}
