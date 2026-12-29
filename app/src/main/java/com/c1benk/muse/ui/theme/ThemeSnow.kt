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
 * A small frosted snow mound for the Home header.
 *
 * It sits over the app lockup without changing its layout: tap for a puff of
 * snow, drag it sideways and it springs back, with a little squash on each
 * touch. Kept in cool translucent whites so it reads as part of the glass
 * material rather than as a sticker.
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
                        val limit = size.width * 0.16f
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
        val scaleX = 1f + squash * 0.10f
        val scaleY = 1f - squash * 0.16f
        val baseY = h * 0.88f + h * 0.025f * squash
        val cx = w * 0.5f + drag.value
        val half = w * 0.48f * scaleX
        val moundHeight = h * 0.72f * scaleY

        fun fx(t: Float): Float = cx + (t - 0.5f) * 2f * half
        fun fy(t: Float): Float = baseY - (1f - t) * moundHeight

        // Soft contact shadow on the glass; kept faint so it does not smudge.
        drawOval(
            color = Color.Black.copy(alpha = if (light) 0.06f else 0.16f),
            topLeft = Offset(cx - half * 0.88f, baseY - h * 0.02f),
            size = Size(half * 1.76f, h * 0.16f),
        )

        val mound = Path().apply {
            moveTo(fx(0.02f), baseY)
            cubicTo(fx(0.02f), fy(0.62f), fx(0.16f), fy(0.14f), fx(0.34f), fy(0.20f))
            cubicTo(fx(0.42f), fy(-0.12f), fx(0.68f), fy(-0.12f), fx(0.74f), fy(0.26f))
            cubicTo(fx(0.88f), fy(0.12f), fx(0.98f), fy(0.52f), fx(0.98f), baseY)
            quadraticTo(cx, baseY + h * 0.07f, fx(0.02f), baseY)
            close()
        }

        // Frosted fill: bright on top, cool shade at the base. Kept translucent
        // so the glass and the wordmark underneath still show through.
        drawPath(
            path = mound,
            brush = Brush.verticalGradient(
                colors = listOf(
                    snowWhite.copy(alpha = if (light) 0.96f else 0.80f),
                    snowShade.copy(alpha = if (light) 0.90f else 0.58f),
                ),
                startY = baseY - moundHeight,
                endY = baseY,
            ),
        )
        // A glassy highlight across the top contour.
        drawPath(
            path = mound,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (light) 0.52f else 0.44f),
                    Color.Transparent,
                ),
                startY = baseY - moundHeight,
                endY = baseY - moundHeight * 0.25f,
            ),
        )
        // Rim light, the same trick the round glass buttons use.
        drawPath(
            path = mound,
            color = snowShade.copy(alpha = if (light) 0.78f else 0.52f),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            path = mound,
            color = Color.White.copy(alpha = if (light) 0.86f else 0.72f),
            style = Stroke(width = 0.7.dp.toPx(), cap = StrokeCap.Round),
        )

        // Tiny glints that make the mound read as snow rather than a white blob.
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 1.15.dp.toPx(),
            center = Offset(fx(0.33f), fy(0.56f)),
        )
        drawCircle(
            color = Color.White.copy(alpha = if (light) 0.9f else 0.7f),
            radius = 0.85.dp.toPx(),
            center = Offset(fx(0.63f), fy(0.36f)),
        )
        drawCircle(
            color = snowShade.copy(alpha = 0.65f),
            radius = 0.9.dp.toPx(),
            center = Offset(fx(0.80f), fy(0.70f)),
        )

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
