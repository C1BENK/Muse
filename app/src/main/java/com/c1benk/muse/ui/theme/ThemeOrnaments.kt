package com.c1benk.muse.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.c1benk.muse.theming.ThemeOrnament
import com.c1benk.muse.theming.ThemeSlots
import com.c1benk.muse.theming.ThemeSpec

/** The seasonal theme currently applied, or null for the app's own look. */
val LocalMuseTheme = staticCompositionLocalOf<ThemeSpec?> { null }

/**
 * Full-screen ornament layer behind the page content. The artwork backdrop and
 * the page's own ground stay underneath; this only adds the seasonal overlay.
 */
@Composable
fun ThemeBackgroundOrnament(modifier: Modifier = Modifier) {
    val ornaments = LocalMuseTheme.current?.ornaments
        ?.filter { it.slot == ThemeSlots.BACKGROUND }
        .orEmpty()
    if (ornaments.isEmpty()) return
    Box(modifier) {
        ornaments.forEach { ornament ->
            OrnamentImage(ornament, ContentScale.Crop, Modifier.fillMaxSize())
        }
    }
}

/** Decorative strip at the top of the screen, drawn behind the page content. */
@Composable
fun ThemeHeaderOrnament(modifier: Modifier = Modifier) {
    val ornaments = LocalMuseTheme.current?.ornaments
        ?.filter { it.slot == ThemeSlots.HEADER }
        .orEmpty()
    if (ornaments.isEmpty()) return
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ornaments.forEach { ornament ->
            val ratio = (ornament.aspectRatio ?: 3.2f).coerceIn(0.25f, 12f)
            OrnamentImage(
                ornament = ornament,
                fallbackScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio),
            )
        }
    }
}

/** Overlay drawn on top of the full player's album cover. */
@Composable
fun ThemeCoverOrnament(modifier: Modifier = Modifier) {
    val ornaments = LocalMuseTheme.current?.ornaments
        ?.filter { it.slot == ThemeSlots.COVER }
        .orEmpty()
    if (ornaments.isEmpty()) return
    Box(modifier) {
        ornaments.forEach { ornament ->
            OrnamentImage(ornament, ContentScale.Fit, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun OrnamentImage(
    ornament: ThemeOrnament,
    fallbackScale: ContentScale,
    modifier: Modifier,
) {
    AsyncImage(
        model = ornament.url,
        contentDescription = null,
        contentScale = scaleFor(ornament, fallbackScale),
        modifier = modifier.graphicsLayer { alpha = ornament.opacity.coerceIn(0f, 1f) },
    )
}

private fun scaleFor(ornament: ThemeOrnament, fallback: ContentScale): ContentScale =
    when (ornament.fit?.lowercase()) {
        "crop" -> ContentScale.Crop
        "fill" -> ContentScale.FillBounds
        "fit" -> ContentScale.Fit
        "inside" -> ContentScale.Inside
        else -> fallback
    }
