package com.c1benk.muse.ui.components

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.fill.Fire
import com.c1benk.muse.data.StreakLogic
import com.c1benk.muse.ui.theme.Ink
import com.c1benk.muse.ui.theme.InkDim
import com.c1benk.muse.ui.theme.lightPage
import com.c1benk.muse.ui.theme.softShadow
import java.time.LocalDate

/**
 * The days listened in a row, as the home page's opening number.
 *
 * The flame is the one warm colour on the page, and it is earned rather than
 * decorative: everything else stays in the ink so that a streak of any length
 * reads as the same quiet card, and the fire is what the number is about. A
 * run that is still alive but unattended says so before the day it ends in —
 * the whole point of counting is the evening it saves.
 *
 * Hidden until there is anything to say: a card that counts from zero at a
 * stranger teaches them to look past cards.
 */
@Composable
fun StreakCard(days: List<LocalDate>, modifier: Modifier = Modifier) {
    if (days.isEmpty()) return
    val today = remember { LocalDate.now() }
    val current = remember(days) { StreakLogic.runLength(days, today) }
    val best = remember(days) { StreakLogic.best(days) }
    val listenedToday = remember(days) { days.firstOrNull() == today }

    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (lightPage()) Color.White else Ink.copy(alpha = 0.07f))
            .border(1.dp, Ink.copy(alpha = if (lightPage()) 0.07f else 0.09f), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The ember the number counts: warm whatever the theme, because
            // fire is not a shade decision. Lifted off the card the way the
            // app's own glyph is, so it is a badge rather than a sticker.
            Box(
                Modifier
                    .size(46.dp)
                    .softShadow(CircleShape, elevation = 8.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFFFA94D), Color(0xFFE8590C))),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PhosphorIcons.Fill.Fire,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$current",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "hari beruntun",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDim,
                        modifier = Modifier
                            .padding(start = 6.dp, bottom = 3.dp),
                    )
                }
                Text(
                    when {
                        // Said while the day is still won: the reward of a run
                        // is the run, and tomorrow is offered rather than
                        // demanded.
                        listenedToday && current >= 1 ->
                            "Hari ini sudah aman. Besok jadi hari ke-${current + 1}."
                        // Alive but unattended: the one line the card exists
                        // for, on the evening it matters.
                        current >= 1 -> "Dengar satu lagu hari ini sebelum api padam."
                        // Broken: not a scolding, a door. The best run is
                        // named so starting over is starting from something.
                        else -> "Runtun terakhir putus. Mulai hari pertama yang baru."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink.copy(alpha = 0.66f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The week the run lives in, oldest first and ending on today.
            // Filled is a day listened; today keeps a ring so the eye finds
            // the day it has a say in.
            WeekStrip(days, today, Modifier.weight(1f))
            if (best > 1) {
                Text(
                    "Rekor: $best hari",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkDim,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

/** The last seven days as dots; see [StreakCard]. */
@Composable
private fun WeekStrip(days: List<LocalDate>, today: LocalDate, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        (6 downTo 0).forEach { back ->
            val day = today.minusDays(back.toLong())
            val listened = days.contains(day)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (listened) Ink else Ink.copy(alpha = 0.14f))
                        .border(
                            width = if (day == today) 1.5.dp else 0.dp,
                            color = Ink.copy(alpha = if (day == today) 0.55f else 0f),
                            shape = CircleShape,
                        ),
                )
                Text(
                    DAY_INITIALS[day.dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelMedium,
                    color = InkDim,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

/** Indonesian day initials, Monday first; see [WeekStrip]. */
private val DAY_INITIALS = arrayOf("Sn", "Sl", "Rb", "Km", "Jm", "Sb", "Mg")
