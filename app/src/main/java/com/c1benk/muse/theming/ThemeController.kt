package com.c1benk.muse.theming

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ThemeEndpoints {
    /**
     * Published manifest in the public theme repo. Checked on launch and
     * hourly; relative asset URLs in the manifest resolve against this path.
     */
    const val MANIFEST_URL =
        "https://cdn.jsdelivr.net/gh/C1BENK/muse-themes@main/manifest.json"
}

/**
 * Owns the active theme and the launch popup.
 *
 * The last valid manifest is kept on disk so a cold start with no network
 * still draws the seasonal theme; a failed refresh never clears it. Preview
 * loads live in memory only and is dropped when the app process dies.
 */
class ThemeController(context: Context, private val client: OkHttpClient) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val cacheFile = File(app.filesDir, "theme/active_manifest.json")
    private val cacheJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val manifestJson = Json { ignoreUnknownKeys = true }

    private var persisted: ThemePayload? = loadCache()
    private var preview: ThemePayload? = null

    private val _manifest = MutableStateFlow<ThemePayload?>(null)
    val manifest: StateFlow<ThemePayload?> = _manifest.asStateFlow()

    private val _activeTheme = MutableStateFlow<ThemeSpec?>(null)
    val activeTheme: StateFlow<ThemeSpec?> = _activeTheme.asStateFlow()

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, true))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _previewing = MutableStateFlow(false)
    val previewing: StateFlow<Boolean> = _previewing.asStateFlow()

    init {
        applyState()
    }

    fun setEnabled(value: Boolean) {
        if (_enabled.value == value) return
        _enabled.value = value
        prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        applyState()
    }

    /** Fetches the published, signed manifest. Keeps the cached one on failure. */
    suspend fun refresh(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = ThemeEndpoints.MANIFEST_URL
            val text = get(cacheBusted(url))
            val payload = ThemeManifestParser.parse(
                text = text,
                manifestUrl = baseOf(url),
                requireSignature = true,
            )
            if (payload != persisted) {
                persisted = payload
                saveCache(payload)
                applyState()
            }
        }
    }

    /**
     * Loads a draft or signed manifest into the live UI without saving it.
     * Raw (unsigned) payloads are accepted here because drafts are not
     * published; the published refresh path always requires a signature.
     */
    suspend fun preview(url: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = url.trim()
            val scheme = runCatching { java.net.URI(trimmed).scheme?.lowercase() }.getOrNull()
            if (scheme != "http" && scheme != "https") {
                throw IllegalArgumentException("URL harus http atau https")
            }
            val text = get(trimmed)
            val payload = ThemeManifestParser.parse(
                text = text,
                manifestUrl = baseOf(trimmed),
                requireSignature = false,
            )
            preview = payload
            applyState()
        }
    }

    fun stopPreview() {
        if (preview == null) return
        preview = null
        applyState()
    }

    /**
     * Returns the popup once per local calendar day, or null when there is no
     * eligible popup. Marking the day happens here so a rotation or a second
     * composition cannot show the same popup twice.
     */
    fun claimPopup(): ThemePopup? {
        if (!_enabled.value) return null
        if (preview != null) return null
        val popup = persisted?.popup ?: return null
        if (!popup.enabled) return null
        val now = System.currentTimeMillis()
        if (popup.startAt != null && now < popup.startAt) return null
        if (popup.endAt != null && now > popup.endAt) return null
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        if (prefs.getString(KEY_LAST_POPUP_DAY, null) == today) return null
        prefs.edit().putString(KEY_LAST_POPUP_DAY, today).apply()
        return popup
    }

    private fun applyState() {
        val active = preview ?: persisted
        _previewing.value = preview != null
        _manifest.value = active
        _activeTheme.value = if (_enabled.value) active?.theme else null
    }

    private fun loadCache(): ThemePayload? = runCatching {
        if (!cacheFile.isFile) return@runCatching null
        manifestJson.decodeFromString(ThemePayload.serializer(), cacheFile.readText())
    }.getOrNull()

    private fun saveCache(payload: ThemePayload) {
        runCatching {
            cacheFile.parentFile?.mkdirs()
            val tmp = File(cacheFile.parentFile, "active_manifest.json.tmp")
            tmp.writeText(cacheJson.encodeToString(ThemePayload.serializer(), payload))
            if (!tmp.renameTo(cacheFile)) {
                cacheFile.delete()
                if (!tmp.renameTo(cacheFile)) {
                    cacheFile.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
    }

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            val body = response.body ?: throw IllegalStateException("Respons kosong")
            val bytes = body.bytes()
            if (bytes.size > MAX_MANIFEST_BYTES) {
                throw IllegalStateException("Manifest terlalu besar")
            }
            return bytes.toString(Charsets.UTF_8)
        }
    }

    private fun baseOf(url: String): String = url.substringBefore('#').substringBefore('?')

    /** jsDelivr caches branch files; a five-minute bucket keeps launches fresh. */
    private fun cacheBusted(url: String): String {
        val bucket = System.currentTimeMillis() / 300_000L
        return url + (if ('?' in url) "&" else "?") + "t=$bucket"
    }

    companion object {
        private const val PREFS = "muse_theme"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_LAST_POPUP_DAY = "last_popup_day"
        private const val MAX_MANIFEST_BYTES = 512 * 1024
    }
}
