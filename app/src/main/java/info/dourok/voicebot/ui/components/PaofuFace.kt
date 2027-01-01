package info.dourok.voicebot.ui.components

import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import info.dourok.voicebot.ui.DeviceState
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 通用外置 SD 卡主题包动态 WebP 形象组件（支持泡芙 / 慕思 / 任意扩展角色）
 * 素材统一从外置 SD 卡 XiaozhiThemes/<packId>/ 读取，APK 零素材体积！
 * 待机随机扭扭 / 伸懒腰 / 弹跳 / 歪头；说话时轻轻左右扭，戳一下 Q 弹。
 */
@Composable
fun PaofuFace(
    emotion: String,
    deviceState: DeviceState,
    externalFile: File,
    modifier: Modifier = Modifier,
    petEmotion: String? = null,
    petPulseKey: Int = 0,
    scene: String? = null,
    onIdleChanged: (Boolean) -> Unit = {}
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
            onIdleChanged(false)
            return@LaunchedEffect
        }
        val motions = listOf("dance", "stretch", "wave", "clap", "sway", "bounce", "tilt", "sleepy", "dance", "stretch")
        while (true) {
            delay((3800L..7000L).random())
            val pick = motions.random()
            idleMotion = pick
            onIdleChanged(true)
            delay(when (pick) { "stretch" -> 3400L; "dance" -> 4200L; "sleepy" -> 3800L; else -> 3000L })
            idleMotion = null
            onIdleChanged(false)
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

    val rotation = 0f
    val scaleX = pokeScale
    val scaleY = pokeScale
    val translationX = 0f
    val translationY = 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.35f),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 紧贴脚底的柔和羽化接触阴影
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
            val mediaKey = externalFile.absolutePath
            AndroidView(
                factory = {
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        tag = mediaKey
                        applyAnimatedWebpFile(this, externalFile)
                    }
                },
                update = { view ->
                    if (view.tag != mediaKey) {
                        (view.drawable as? AnimatedImageDrawable)?.stop()
                        view.tag = mediaKey
                        applyAnimatedWebpFile(view, externalFile)
                    }
                },
                onRelease = { view ->
                    (view.drawable as? AnimatedImageDrawable)?.stop()
                },
                modifier = faceModifier
            )
        } else {
            val bmp = remember(externalFile.absolutePath) {
                runCatching { BitmapFactory.decodeFile(externalFile.absolutePath) }.getOrNull()
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "主题形象",
                    contentScale = ContentScale.Fit,
                    modifier = faceModifier
                )
            }
        }
    }
}

private fun applyAnimatedWebpFile(view: ImageView, file: File) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
        val source = ImageDecoder.createSource(file)
        val drawable = ImageDecoder.decodeDrawable(source)
        view.setImageDrawable(drawable)
        (drawable as? AnimatedImageDrawable)?.apply {
            repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            start()
        }
    }
}
