package com.c1benk.muse.data

import android.content.Context
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The streak math, free of storage and of the clock on the wall.
 *
 * Every calculation works on plain days and instants, so it can be reasoned
 * about — and tested on a plain JVM — without a device or a preferences file.
 * The conventions are the store's: days are newest first, a run walks
 * backwards one day at a time, and a streak survives through the day after
 * its last listen before it breaks.
 */
object StreakLogic {

    /**
     * The calendar day [instant] falls on in [zone]: where the listener is,
     * not where the server is.
     */
    fun dayOf(instant: Instant, zone: ZoneId): LocalDate = LocalDate.ofInstant(instant, zone)

    /**
     * The run of consecutive days ending on [today] or the day before it;
     * zero when neither was listened, however long the run once was. The
     * [days] are newest first, as the store keeps them, and repeated days
     * are counted once.
     */
    fun runLength(days: List<LocalDate>, today: LocalDate): Int {
        val all = days.distinct()
        val last = all.firstOrNull() ?: return 0
        if (last != today && last != today.minusDays(1)) return 0
        var run = 1
        for (index in 1 until all.size) {
            if (all[index] == all[index - 1].minusDays(1)) run++ else break
        }
        return run
    }

    /**
     * The longest run of consecutive days ever kept, walking the [days]
     * oldest first; never smaller than the current run, and zero when
     * nothing was ever listened. Repeated days are counted once.
     */
    fun best(days: List<LocalDate>): Int {
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in days.distinct().reversed()) {
            run = if (previous != null && day == previous.plusDays(1)) run + 1 else 1
            if (run > longest) longest = run
            previous = day
        }
        return longest
    }

    /**
     * How many whole days the streak has left before it breaks, counted
     * from [now] in [zone]: one means tomorrow is still free. Zero means
     * the run has already ended — [lastDay] was the day before yesterday
     * at the latest, or the history is empty.
     */
    fun daysLeft(now: Instant, lastDay: LocalDate?, zone: ZoneId): Int {
        val last = lastDay ?: return 0
        val today = dayOf(now, zone)
        return when (last) {
            today -> daysUntilEndOfDay(now, zone)
            today.minusDays(1) -> daysUntilEndOfDay(now, zone) + 1
            else -> 0
        }
    }

    private fun daysUntilEndOfDay(now: Instant, zone: ZoneId): Int {
        val end = dayOf(now, zone).plusDays(1)
            .atStartOfDay(zone).toInstant()
        return ((end.toEpochMilli() - now.toEpochMilli()) / 86_400_000L).toInt() + 1
    }
}

/**
 * The days the listener came back, in a row.
 *
 * A streak in the Duolingo sense: today counts while anything is playing, and
 * yesterday has to have counted too or the run starts over. What "listening"
 * means is deliberately narrow — the same bar the listening history applies
 * before a play is worth keeping, so a skipped song never keeps a streak alive
 * and a minute of real listening does.
 *
 * The days are kept rather than the count, and the count is derived: a number
 * in storage answers "how long" but never "which days", and it is the days
 * that decide whether today extends the run or starts one. Importing a past
 * history back-fills them all at once, which a count could not do.
 */
class StreakStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** The days listened, newest first; empty until the first listen. */
    fun days(): List<LocalDate> = prefs.getString(KEY_DAYS, null)
        ?.split('\n')
        ?.mapNotNull { it.toLongOrNull()?.let(java.time.Instant::ofEpochMilli) }
        ?.map { StreakLogic.dayOf(it, zone()) }
        ?.distinct()
        ?.sortedDescending()
        .orEmpty()

    /**
     * Records that [day] was listened on, if it was not already.
     *
     * The caller has already decided the listening was real; this only keeps
     * the day once.
     */
    fun mark(day: LocalDate = LocalDate.now(zone())) {
        if (days().any { it == day }) return
        // Newest first, and capped: a streak is a recent habit, and the file
        // has no use for a fourth year of days nobody will read again.
        prefs.edit().putString(
            KEY_DAYS,
            (listOf(day) + days()).take(MAX_DAYS)
                .joinToString("\n") { it.atStartOfDay(zone()).toInstant().toEpochMilli().toString() },
        ).apply()
    }

    /** The run of days ending today or yesterday; zero when neither listened. */
    fun current(): Int = StreakLogic.runLength(days(), LocalDate.now(zone()))

    /** The longest run ever kept; never smaller than [current]. */
    fun best(): Int = StreakLogic.best(days())

    /**
     * How many whole days the streak has left before it breaks, counted from
     * [now]: one means tomorrow is still free. Zero means the run has already
     * ended — today was not listened and yesterday was the last day.
     */
    fun hoursLeft(now: Instant = Instant.now()): Int =
        StreakLogic.daysLeft(now, days().firstOrNull(), zone())

    /** The day zones matter in: where the listener is, not where the server is. */
    private fun zone(): ZoneId = ZoneId.systemDefault()

    companion object {
        private const val FILE_NAME = "square_streak"
        private const val KEY_DAYS = "days"
        private const val MAX_DAYS = 400
    }
}
