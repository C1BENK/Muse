package com.c1benk.muse.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private data class Snowflake(
    val x: Float,
    val phase: Float,
    val fall: Float,
    val sway: Float,
    val swaySpeed: Float,
    val radius: Float,
    val alpha: Float,
    val depth: Float,
)

private data class SnowPuff(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val lifeMs: Int,
    val born: Long,
)

/**
 * Drifts snowflakes over the background layer. Drawn above the page ground
 * and below the app's content, so glass and text keep their contrast.
 */
@Composable
fun ThemeSnowfall(modifier: Modifier = Modifier) {
    val snowfall = LocalMuseTheme.current?.effects?.snowfall ?: return
    val light = LocalLightTheme.current
    val count = snowfall.flakes.coerceIn(8, 90)
    val flakes = remember(count) {
        val rng = Random(20261225)
        List(count) {
            Snowflake(
                x = rng.nextFloat(),
                phase = rng.nextFloat(),
                fall = 0.045f + rng.nextFloat() * 0.075f,
                sway = 0.012f + rng.nextFloat() * 0.03f,
                swaySpeed = 0.35f + rng.nextFloat() * 0.9f,
                radius = 0.8f + rng.nextFloat() * 1.8f,
                alpha = 0.35f + rng.nextFloat() * 0.5f,
                depth = 0.55f + rng.nextFloat() * 0.65f,
            )
        }
    }
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { time.longValue = it }
        }
    }

    val speed = snowfall.speed.coerceIn(0.2f, 3f)
    val wind = snowfall.wind.coerceIn(-1f, 1f)
    val opacity = snowfall.opacity.coerceIn(0.05f, 1f)
    val snowColor = if (light) Color(0xFF9FB6CF) else Color.White

    Canvas(modifier) {
        // Read the clock in the draw phase so only drawing invalidates.
        val seconds = time.longValue / 1_000_000_000f
        val w = size.width
        val h = size.height
        flakes.forEach { flake ->
            val life = (flake.x + seconds * flake.fall * speed) % 1f
            val y = life * (h + 40f) - 20f
            val drift = sin(
                (seconds * flake.swaySpeed + flake.phase) * 2f * PI.toFloat(),
            ) * flake.sway * w
            val rawX = flake.x * w + drift + seconds * wind * 34f * flake.depth
            val x = ((rawX % w) + w) % w
            drawCircle(
                color = snowColor.copy(alpha = flake.alpha * opacity),
                radius = flake.radius.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

/**
 * Orang-orangan salju kecil di header Beranda: ketuk supaya kepala dan topinya
 * melompat, geser ke samping lalu ia memantul kembali.
 */
@Composable
fun InteractiveSnowPile(modifier: Modifier = Modifier) {
    val light = LocalLightTheme.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val rng = remember { Random(1225) }
    val drag = remember { Animatable(0f) }
    val bump = remember { Animatable(0f) }
    val puffs = remember { mutableStateListOf<SnowPuff>() }
    val frame = remember { mutableLongStateOf(0L) }
    var puffId by remember { mutableIntStateOf(0) }

    fun spawn(amount: Int, strength: Float = 1f) {
        val now = System.nanoTime()
        repeat(amount) {
            puffs += SnowPuff(
                id = puffId++,
                x = 0.16f + rng.nextFloat() * 0.68f,
                y = 0.5f + rng.nextFloat() * 0.3f,
                vx = (rng.nextFloat() - 0.5f) * 0.9f * strength,
                vy = -(0.25f + rng.nextFloat() * 0.85f) * strength,
                radius = 1.2f + rng.nextFloat() * 2.4f,
                lifeMs = 520 + rng.nextInt(480),
                born = now,
            )
        }
        if (puffs.size > 48) {
            puffs.removeAll(puffs.take(puffs.size - 48))
        }
    }

    fun touch(strength: Float = 1f) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        spawn((7 * strength).toInt().coerceAtLeast(5), strength)
        scope.launch {
            bump.snapTo(1f)
            bump.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    val active = puffs.isNotEmpty()
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        while (puffs.isNotEmpty()) {
            withFrameNanos {
                val wall = System.nanoTime()
                frame.longValue = wall
                val iterator = puffs.iterator()
                while (iterator.hasNext()) {
                    val puff = iterator.next()
                    if ((wall - puff.born) / 1_000_000L >= puff.lifeMs) iterator.remove()
                }
            }
        }
    }

    val snowWhite = if (light) Color(0xFFF9FCFF) else Color.White
    val snowShade = if (light) Color(0xFFB8D2EA) else Color(0xFFA9C9EA)

    Canvas(
        modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        spawn(5, 0.8f)
                        scope.launch {
                            bump.snapTo(1f)
                            bump.animateTo(
                                0f,
                                spring(
                                    dampingRatio = 0.36f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val limit = size.width * 0.35f
                        scope.launch {
                            drag.snapTo((drag.value + dragAmount.x).coerceIn(-limit, limit))
                        }
                        if (abs(dragAmount.x) > 0.6f && rng.nextFloat() > 0.55f) {
                            spawn(1, 0.8f)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            drag.animateTo(
                                0f,
                                spring(
                                    dampingRatio = 0.36f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            drag.animateTo(
                                0f,
                                spring(
                                    dampingRatio = 0.36f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { touch(1f) })
            },
    ) {
        // Read the frame clock in the draw phase so falling puffs redraw while
        // they are alive without recomposing the whole header.
        val now = frame.longValue
        val w = size.width
        val h = size.height
        val squash = bump.value
        val baseY = h * 0.96f
        val cx = w * 0.5f + drag.value
        val ink = Color(0xFF1B2530)
        val red = Color(0xFFD7263D)

        fun ball(x: Float, y: Float, r: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(snowWhite, snowShade),
                    center = Offset(x - r * 0.35f, y - r * 0.4f),
                    radius = r * 1.8f,
                ),
                radius = r,
                center = Offset(x, y),
            )
            drawCircle(snowShade, r, Offset(x, y), style = Stroke(1.dp.toPx()))
        }

        drawOval(
            color = Color.Black.copy(alpha = if (light) 0.10f else 0.25f),
            topLeft = Offset(cx - w * 0.34f, baseY - h * 0.04f),
            size = Size(w * 0.68f, h * 0.08f),
        )

        // Badan gepeng sedikit saat disentuh.
        val bodyR = h * 0.25f
        val bodyY = baseY - bodyR * (1f - squash * 0.12f)
        // Tangan ranting, terangkat saat disentuh.
        for (side in listOf(-1f, 1f)) {
            val start = Offset(cx + side * bodyR * 0.7f, bodyY - bodyR * 0.35f)
            val end = Offset(cx + side * bodyR * 1.75f, bodyY - bodyR * (0.7f + squash * 0.8f))
            drawLine(Color(0xFF7A4A24), start, end, 2.dp.toPx(), StrokeCap.Round)
            drawLine(
                Color(0xFF7A4A24),
                Offset((start.x + end.x * 2f) / 3f, (start.y + end.y * 2f) / 3f),
                Offset(end.x - side * bodyR * 0.05f, end.y - bodyR * 0.35f),
                1.4.dp.toPx(),
                StrokeCap.Round,
            )
        }
        ball(cx, bodyY, bodyR)
        for (i in 0..1) {
            drawCircle(ink, 1.4.dp.toPx(), Offset(cx, bodyY - bodyR * (0.2f - i * 0.45f)))
        }

        // Kepala melompat saat diketuk dan tertinggal saat digeser.
        val headR = h * 0.18f
        val headX = cx - drag.value * 0.35f
        val headY = bodyY - bodyR - headR * 0.7f - squash * h * 0.08f
        ball(headX, headY, headR)

        // Syal
        drawRoundRect(
            red,
            Offset(headX - headR * 0.95f, headY + headR * 0.62f),
            Size(headR * 1.9f, headR * 0.42f),
            CornerRadius(headR * 0.2f),
        )
        drawRoundRect(
            red,
            Offset(headX + headR * 0.3f, headY + headR * 0.8f),
            Size(headR * 0.38f, headR * (0.85f + squash * 0.3f)),
            CornerRadius(headR * 0.15f),
        )

        // Mata dan hidung wortel
        for (side in listOf(-1f, 1f)) {
            drawCircle(ink, 1.5.dp.toPx(), Offset(headX + side * headR * 0.36f, headY - headR * 0.18f))
        }
        drawPath(
            Path().apply {
                moveTo(headX, headY)
                lineTo(headX + headR * 0.95f, headY + headR * 0.18f)
                lineTo(headX, headY + headR * 0.3f)
                close()
            },
            Color(0xFFF28C28),
        )

        // Topi Santa, ikut terlempar lebih tinggi dari kepala.
        val hatY = headY - headR * 0.72f - squash * h * 0.07f
        drawPath(
            Path().apply {
                moveTo(headX - headR * 0.8f, hatY)
                quadraticTo(headX - headR * 0.2f, hatY - headR * 1.5f, headX + headR * 1.15f, hatY - headR * 0.55f)
                lineTo(headX + headR * 0.8f, hatY)
                close()
            },
            red,
        )
        drawRoundRect(
            Color.White,
            Offset(headX - headR * 0.9f, hatY - headR * 0.12f),
            Size(headR * 1.8f, headR * 0.32f),
            CornerRadius(headR * 0.16f),
        )
        drawCircle(Color.White, headR * 0.24f, Offset(headX + headR * 1.15f, hatY - headR * 0.55f))

        // Falling puffs from touches and drags.
        puffs.forEach { puff ->
            val ageMs = ((now - puff.born) / 1_000_000L).toInt()
            if (ageMs in 0..puff.lifeMs) {
                val t = ageMs / puff.lifeMs.toFloat()
                val tSec = ageMs / 1000f
                val x = cx + (puff.x - 0.5f) * w * 0.8f + puff.vx * w * tSec
                val y = baseY - h * 0.35f + puff.vy * h * tSec + 0.9f * h * tSec * tSec
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawCircle(
                    color = (if (light) snowShade else snowWhite).copy(alpha = alpha * 0.92f),
                    radius = puff.radius.dp.toPx() * (1f - t * 0.45f),
                    center = Offset(x, y),
                )
            }
        }
    }
}
