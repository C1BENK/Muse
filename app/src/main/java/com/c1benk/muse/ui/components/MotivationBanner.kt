package com.c1benk.muse.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Quotes
import com.c1benk.muse.ui.theme.Ink
import com.c1benk.muse.ui.theme.lightPage
import kotlinx.coroutines.delay

/**
 * The card under the home page's header: a few words about music — and about
 * living with what it costs — sliding on their own.
 *
 * It stands where the sign-in suggestion used to, and does the one thing that
 * card never could — belong there whoever is listening. Signed in or a guest,
 * the page opens on the same line, and every few seconds it becomes another.
 *
 * Drawn like an unlit filter chip, a shade off the ground with a hairline, so
 * it reads as part of the page in either theme; see SignInHint, which is the
 * card this replaces and where the look came from.
 */
@Composable
fun MotivationBanner(modifier: Modifier = Modifier) {
    var page by remember { mutableIntStateOf(0) }

    // The slide nobody has to ask for: each line stays long enough to be read
    // and no longer, and the row loops. Remembered rather than derived so the
    // count can change without the arithmetic caring.
    LaunchedEffect(LINES.size) {
        while (true) {
            delay(DWELL_MS)
            page = (page + 1) % LINES.size
        }
    }

    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (lightPage()) Color.White else Ink.copy(alpha = 0.07f))
            .border(1.dp, Ink.copy(alpha = if (lightPage()) 0.07f else 0.09f), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Ink.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PhosphorIcons.Regular.Quotes,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(18.dp),
                )
            }
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    // Up and through: a card that says one thing and then
                    // another, rather than a pager to be dragged.
                    (fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 })
                        .togetherWith(fadeOut(tween(240)))
                },
                label = "motivation",
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) { current ->
                val (line, rest) = LINES[current % LINES.size]
                Column {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Ink.copy(alpha = 0.8f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        rest,
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = Ink.copy(alpha = 0.45f),
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }

        // Where the words are in the loop, as the dots under them.
        Row(
            Modifier
                .padding(top = 12.dp)
                .align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            LINES.forEachIndexed { index, _ ->
                Box(
                    Modifier
                        .height(5.dp)
                        .width(if (index == page % LINES.size) 16.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == page % LINES.size) Ink else Ink.copy(alpha = 0.2f),
                        ),
                )
            }
        }
    }
}

/** How long each line stays before the next one slides in. */
private const val DWELL_MS = 6_500L

/**
 * What the banner has to say: words about living, losing, and being left —
 * the things music is kept around for. Each is a line and its quiet second
 * half; none is credited, because none is a quotation.
 */
private val LINES = listOf(
    "Ada lagu yang tak pernah selesai; ia hanya berhenti di kenangan." to
        "Kita meneruskannya dalam diam.",
    "Orang yang pergi tidak pernah benar-benar pergi —" to
        "mereka pindah ke dalam lagu-lagu yang mereka tinggalkan.",
    "Kehilangan mengajarkan bahwa yang berharga" to
        "tidak pernah benar-benar menjadi milik kita.",
    "Ada wajah yang hanya bisa ditemui lagi lewat lagu," to
        "sebab kenangan punya melodi kesukaannya sendiri.",
    "Waktu tidak menyembuhkan; waktu hanya mengajarkan" to
        "cara bersenandung di tengah luka.",
    "Yang ditinggal orang tersayang belajar satu hal:" to
        "diam pun punya iramanya.",
    "Hidup bukan tentang menunggu badai berlalu," to
        "melainkan belajar bernyanyi di tengah hujan.",
    "Setiap perpisahan hanyalah koma, bukan titik —" to
        "lagu ini masih panjang, dan kita masih di dalamnya.",
)
