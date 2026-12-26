package com.c1benk.muse.update

import android.content.Context
import com.c1benk.muse.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The lock put on this copy once a newer release has been seen.
 *
 * Kept on disk so that restarting the app, or going offline, does not lift it.
 * It lifts by itself when the installed version catches up.
 */
object ForcedUpdate {

    private const val FILE = "forced_update"

    private val _required = MutableStateFlow<Updater.State.Available?>(null)
    val required: StateFlow<Updater.State.Available?> = _required.asStateFlow()

    val locked: Boolean get() = _required.value != null

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val version = prefs.getString("version", null) ?: return
        val url = prefs.getString("url", null) ?: return
        if (!Updater.isNewer(version, BuildConfig.VERSION_NAME)) {
            prefs.edit().clear().apply()
            return
        }
        _required.value = Updater.State.Available(
            version,
            url,
            prefs.getLong("bytes", 0L),
            prefs.getString("notes", "").orEmpty(),
        )
    }

    fun require(context: Context, update: Updater.State.Available) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("version", update.version)
            .putString("url", update.url)
            .putLong("bytes", update.bytes)
            .putString("notes", update.notes)
            .apply()
        _required.value = update
    }
}
