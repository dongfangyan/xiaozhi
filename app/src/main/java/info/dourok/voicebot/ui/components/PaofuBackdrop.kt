package info.dourok.voicebot.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BackdropParticle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float,
    val drift: Float,
    val alpha: Float,
    val phaseOffset: Float,
    val colorIdx: Int
)

private data class ScenePalette(
    val top: Color,
    val bottom: Color,
    val halo: Color,
    val floorGlow: Color,
    val secondary: Color
)

private fun paletteForScene(scene: String?, theme: DeskTheme): ScenePalette = when (scene?.lowercase()) {
    "snow" -> ScenePalette(
        top = Color(0xFF132234),
        bottom = Color(0xFF213B56),
        halo = Color(0xFFB7E3FF),
        floorGlow = Color(0xFFD8F0FF),
        secondary = Color(0xFF8EC5E8)
    )
    "rain" -> ScenePalette(
        top = Color(0xFF101D29),
        bottom = Color(0xFF1D3342),
        halo = Color(0xFF72B5D1),
        floorGlow = Color(0xFF5FA3BF),
        secondary = Color(0xFF9AC9DE)
    )
    "newyear" -> ScenePalette(
        top = Color(0xFF340D10),
        bottom = Color(0xFF571718),
        halo = Color(0xFFFFC15E),
        floorGlow = Color(0xFFE8483D),
        secondary = Color(0xFFFFDC87)
    )
    "sunny" -> ScenePalette(
        top = Color(0xFF332215),
        bottom = Color(0xFF4D311B),
        halo = Color(0xFFFFCF70),
        floorGlow = Color(0xFFFFA94D),
        secondary = Color(0xFFFFE59E)
    )
    "night" -> ScenePalette(
        top = Color(0xFF0C1024),
        bottom = Color(0xFF1C2142),
        halo = Color(0xFF9AAEFF),
        floorGlow = Color(0xFF6B7FD4),
        secondary = Color(0xFFFFEAA0)
    )
    "birthday" -> ScenePalette(
        top = Color(0xFF2E1726),
        bottom = Color(0xFF4B2235),
        halo = Color(0xFFFFB2C6),
        floorGlow = Color(0xFFFFD07B),
        secondary = Color(0xFFFFE39C)
    )
    "music" -> ScenePalette(
        top = Color(0xFF21122E),
        bottom = Color(0xFF3D1A3B),
        halo = Color(0xFFFF7AA8),
        floorGlow = Color(0xFF9A6CFF),
        secondary = Color(0xFF7CE8FF)
    )
    "study" -> ScenePalette(
        top = Color(0xFF1D1E1A),
        bottom = Color(0xFF312E24),
        halo = Color(0xFFFFD68A),
        floorGlow = Color(0xFFA9B87E),
        secondary = Color(0xFFFFEAC0)
    )
    "office" -> ScenePalette(
        top = Color(0xFF151E26),
        bottom = Color(0xFF24313C),
        halo = Color(0xFFA6D2E6),
        floorGlow = Color(0xFFD9B182),
        secondary = Color(0xFFFFE2B8)
    )
    "cooking" -> ScenePalette(
        top = Color(0xFF2A1812),
        bottom = Color(0xFF46271C),
        halo = Color(0xFFFFB673),
        floorGlow = Color(0xFFFF7E5F),
        secondary = Color(0xFFFFDFC2)
    )
    "sport" -> ScenePalette(
        top = Color(0xFF2A1618),
        bottom = Color(0xFF472024),
        halo = Color(0xFFFF8870),
        floorGlow = Color(0xFFFFB86C),
        secondary = Color(0xFFFFD6B0)
    )
    "travel" -> ScenePalette(
        top = Color(0xFF13252C),
        bottom = Color(0xFF203D45),
        halo = Color(0xFF8CE0D4),
        floorGlow = Color(0xFFFFCC78),
        secondary = Color(0xFFFFE4A8)
    )
    else -> ScenePalette(
        top = theme.bgTop,
        bottom = theme.bgBottom,
        halo = theme.eyeGlow,
        floorGlow = theme.accent,
        secondary = theme.eyeColor
    )
}

/**
 * 泡芙专属氛围动态背景（纯矢量低开销绘制，按场景自动切换光晕与粒子）
 */
@Composable
fun PaofuBackdrop(
    theme: DeskTheme,
    scene: String?,
    modifier: Modifier = Modifier
) {
    val pal = remember(scene, theme) { paletteForScene(scene, theme) }
    val particles = remember(scene) {
        val rng = Random(scene?.hashCode() ?: 2027)
        List(22) { idx ->
            BackdropParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radius = 0.4f + rng.nextFloat() * 1.1f,
                speed = 0.5f + rng.nextFloat() * 1.0f,
                drift = (rng.nextFloat() - 0.5f) * 2f,
                alpha = 0.16f + rng.nextFloat() * 0.42f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                colorIdx = idx % 3
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "paofu_backdrop")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_progress"
    )

    val normScene = scene?.lowercase()

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.48f
        val angle = progress * 2f * PI.toFloat()

        // 1. 专属主背景渐变
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(pal.top, pal.bottom)
            )
        )

        // 2. 顶部柔和环境光（晴天/夜晚/新年/默认暖光）
        val topLightCenter = when (normScene) {
            "sunny" -> Offset(w * 0.84f, h * 0.10f)
            "night" -> Offset(w * 0.80f, h * 0.16f)
            else -> Offset(w * 0.5f, h * 0.04f)
        }
        val topLightAlpha = when (normScene) {
            "sunny" -> 0.34f
            "newyear" -> 0.24f
            "night" -> 0.22f
            else -> 0.16f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.secondary.copy(alpha = topLightAlpha), Color.Transparent),
                center = topLightCenter,
                radius = maxOf(w, h) * 0.46f
            ),
            center = topLightCenter,
            radius = maxOf(w, h) * 0.46f
        )

        // 3. 泡芙身后的柔和舞台背光（随呼吸微微律动）
        val pulse = 1f + sin(angle * (if (normScene == "music") 6f else 2f)) * 0.06f
        val haloRadius = minOf(w, h) * 0.48f * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    pal.halo.copy(alpha = 0.24f),
                    pal.floorGlow.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            center = Offset(cx, cy),
            radius = haloRadius
        )

        // 4. 柔和舞台环境底光（扩大渐变半径消除边缘接缝）
        val floorW = minOf(w * 0.60f, h * 0.78f)
        val floorY = h * 0.64f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.floorGlow.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, floorY),
                radius = floorW * 0.70f
            ),
            center = Offset(cx, floorY),
            radius = floorW * 0.70f
        )

        // 5. 场景专属动态粒子
        val confettiColors = listOf(
            Color(0xFFFF8DA8),
            Color(0xFFFFDC7A),
            Color(0xFF9EE6FF)
        )

        particles.forEach { p ->
            when (normScene) {
                "snow" -> {
                    val py = ((p.y + progress * p.speed) % 1f) * h
                    val px = ((p.x + sin(angle * 2f + p.phaseOffset) * 0.025f * p.drift + 1f) % 1f) * w
                    drawCircle(
                        color = Color(0xFFEAF7FF).copy(alpha = p.alpha * 1.25f),
                        radius = (3f + p.radius * 5.5f),
                        center = Offset(px, py)
                    )
                }
                "rain" -> {
                    val speedMul = (1.6f + p.speed * 1.8f).toInt().toFloat()
                    val py = ((p.y + progress * speedMul) % 1f) * h
                    val px = ((p.x - progress * speedMul * 0.18f + 4f) % 1f) * w
                    val len = 26f + p.radius * 34f
                    drawLine(
                        color = Color(0xFFAADDF5).copy(alpha = p.alpha * 0.9f),
                        start = Offset(px, py),
                        end = Offset(px - len * 0.18f, py + len),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }
                "night" -> {
                    val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(angle * 3f + p.phaseOffset))
                    drawCircle(
                        color = Color(0xFFFFF4C8).copy(alpha = p.alpha * twinkle * 1.35f),
                        radius = 2f + p.radius * 3.2f,
                        center = Offset(p.x * w, p.y * h * 0.68f)
                    )
                }
                "newyear" -> {
                    val py = ((p.y - progress * p.speed * 0.8f + 2f) % 1f) * h
                    val px = ((p.x + sin(angle * 2f + p.phaseOffset) * 0.02f + 1f) % 1f) * w
                    val r = 4f + p.radius * 9f
                    drawCircle(
                        color = pal.secondary.copy(alpha = p.alpha * 0.55f),
                        radius = r * 1.7f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color(0xFFFFE9A8).copy(alpha = p.alpha * 0.95f),
                        radius = r * 0.65f,
                        center = Offset(px, py)
                    )
                }
                "birthday" -> {
                    val py = ((p.y + progress * p.speed * 0.7f) % 1f) * h
                    val px = ((p.x + sin(angle * 2f + p.phaseOffset) * 0.028f + 1f) % 1f) * w
                    val c = confettiColors[p.colorIdx]
                    drawCircle(
                        color = c.copy(alpha = p.alpha * 0.95f),
                        radius = 4f + p.radius * 6f,
                        center = Offset(px, py)
                    )
                }
                "music" -> {
                    val beat = 0.5f + 0.5f * sin(angle * 6f + p.phaseOffset)
                    val px = p.x * w
                    val py = ((p.y - progress * 0.45f * p.speed + 2f) % 1f) * h
                    val c = if (p.colorIdx == 0) pal.halo else if (p.colorIdx == 1) pal.secondary else pal.floorGlow
                    drawCircle(
                        color = c.copy(alpha = p.alpha * (0.4f + 0.6f * beat)),
                        radius = 5f + p.radius * 12f * (0.85f + 0.25f * beat),
                        center = Offset(px, py)
                    )
                }
                "cooking" -> {
                    // 温暖柔和上升的蒸汽光圈
                    val py = ((p.y - progress * 0.6f * p.speed + 2f) % 1f) * h
                    val px = ((p.x + sin(angle * 2f + p.phaseOffset) * 0.03f + 1f) % 1f) * w
                    drawCircle(
                        color = pal.secondary.copy(alpha = p.alpha * 0.34f),
                        radius = 14f + p.radius * 26f,
                        center = Offset(px, py)
                    )
                }
                else -> {
                    // 默认泡芙暖红奶油光斑（轻柔缓慢漂浮，营造 Cozy 桌面摆件感）
                    val dx = sin(angle + p.phaseOffset) * (w * 0.022f)
                    val dy = cos(angle + p.phaseOffset * 1.3f) * (h * 0.024f)
                    val c = when (p.colorIdx) {
                        0 -> pal.secondary
                        1 -> pal.halo
                        else -> pal.floorGlow
                    }
                    val r = 10f + p.radius * 26f
                    drawCircle(
                        color = c.copy(alpha = p.alpha * 0.22f),
                        radius = r,
                        center = Offset(p.x * w + dx, p.y * h + dy)
                    )
                }
            }
        }

        // 6. 雨天底部轻盈涟漪环
        if (normScene == "rain") {
            for (i in 0..2) {
                val t = (progress * 3f + i * 0.33f) % 1f
                val rx = w * (0.22f + i * 0.28f)
                val ry = h * 0.72f
                drawOval(
                    color = pal.secondary.copy(alpha = (1f - t) * 0.28f),
                    topLeft = Offset(rx - t * 65f, ry - t * 14f),
                    size = Size(t * 130f, t * 28f),
                    style = Stroke(width = 2.2f)
                )
            }
        }

        // 7. 柔和暖角暗角（聚焦中央泡芙）
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.72f
            )
        )
    }
}
