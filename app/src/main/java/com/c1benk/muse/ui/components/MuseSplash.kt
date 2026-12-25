package com.c1benk.muse.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.c1benk.muse.ui.theme.Ink
import com.c1benk.muse.ui.theme.InkDim
import com.c1benk.muse.ui.theme.softShadow
import kotlinx.coroutines.delay

/**
 * The opening moment of the app: the mark arriving on screen before anything is
 * asked of whoever opened it.
 *
 * Drawn over the whole app from [com.c1benk.muse.ui.MainActivity] on a cold
 * start only — a process that is still alive and comes back to the foreground
 * goes straight to where it was, because the person already knows which app
 * this is. While it shows, the app underneath is doing its first, heaviest
 * composition, so the splash is also what that wait looks like.
 *
 * The hero mirrors the login page's on purpose — the same card, glyph and
 * wordmark — so the app opens the way it continues: one mark, one name, said
 * once and then got out of the way.
 */
@Composable
fun MuseSplash(onFinished: () -> Unit) {
    // The mark lands rather than appears: a spring gives it a little weight,
    // the way a physical object settling on a surface has.
    val glyphScale = remember { Animatable(0.55f) }
    val glyphAlpha = remember { Animatable(0f) }
    // The name rises to meet it, slightly late — the two arriving together
    // reads as one sticker rather than a mark and its caption.
    val markAlpha = remember { Animatable(0f) }
    val markRise = remember { Animatable(14f) }
    // Said last and quietest, in the order the eye is meant to travel.
    val lineAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        glyphAlpha.animateTo(1f, tween(320))
    }
    // The scale runs alongside the alpha rather than after it, and neither
    // waits for the other: both describe the same arrival.
    LaunchedEffect(Unit) {
        glyphScale.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
    }
    LaunchedEffect(Unit) {
        delay(300)
        markAlpha.animateTo(1f, tween(420))
    }
    LaunchedEffect(Unit) {
        delay(300)
        markRise.animateTo(0f, tween(420))
    }
    LaunchedEffect(Unit) {
        delay(620)
        lineAlpha.animateTo(1f, tween(480))
    }
    LaunchedEffect(Unit) {
        // How long the whole thing holds once it has landed: enough to read,
        // short of enough to wait for. The fade that removes it is the
        // caller's, so the app is revealed rather than the splash swapped.
        delay(1650)
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(96.dp)
                    .scale(glyphScale.value)
                    .alpha(glyphAlpha.value)
                    .softShadow(RoundedCornerShape(30.dp), elevation = 12.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(30.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AppGlyph(48.dp)
            }
            Spacer(Modifier.height(22.dp))
            MuseWordmark(
                height = 30.dp,
                color = Ink,
                modifier = Modifier
                    .graphicsLayer { translationY = markRise.value.dp.toPx() }
                    .alpha(markAlpha.value),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                SPLASH_LINE,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = InkDim,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(lineAlpha.value)
                    // The line is a whisper, not a banner: held in from the
                    // edges so it wraps as two balanced words rather than one
                    // long line.
                    .padding(horizontal = 40.dp),
            )
        }
    }
}

/** One line, in the language the rest of the app now speaks. */
private const val SPLASH_LINE = "Mendengarkan musik, cara sendiri."
