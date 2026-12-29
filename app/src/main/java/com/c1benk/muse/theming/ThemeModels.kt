package com.c1benk.muse.theming

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.net.URI

/**
 * What a theme pack can change: the accent and ornaments, plus the launch
 * popup. Nothing here touches layout or the artwork-derived page colours.
 */
@Serializable
data class ThemePayload(
    val schema: Int = 1,
    val version: Int = 0,
    val theme: ThemeSpec? = null,
    val popup: ThemePopup? = null,
)

/** Procedural seasonal touches that do not need image assets. */
@Serializable
data class ThemeEffects(
    val snowfall: SnowfallEffect? = null,
    /** Adds a small interactive snow pile on the Home header in the app. */
    val snowPile: Boolean = false,
)

@Serializable
data class SnowfallEffect(
    val flakes: Int = 36,
    val speed: Float = 1f,
    val opacity: Float = 0.7f,
    val wind: Float = 0.35f,
)

@Serializable
data class ThemeSpec(
    val id: String,
    val name: String,
    val accentDark: String,
    /** Falls back to [accentDark] when the publisher only gives one accent. */
    val accentLight: String? = null,
    val ornaments: List<ThemeOrnament> = emptyList(),
    val effects: ThemeEffects? = null,
)

@Serializable
data class ThemeOrnament(
    /** One of [ThemeSlots]. */
    val slot: String,
    val url: String,
    val opacity: Float = 1f,
    /** fit, crop, fill or inside. Defaults depend on the slot. */
    val fit: String? = null,
    /** Width / height for the header slot. */
    val aspectRatio: Float? = null,
)

@Serializable
data class ThemePopup(
    val id: String,
    val title: String = "",
    val body: String = "",
    val imageUrl: String? = null,
    val buttonText: String? = null,
    val buttonUrl: String? = null,
    /** Epoch milliseconds; null means always inside that bound. */
    val startAt: Long? = null,
    val endAt: Long? = null,
    val enabled: Boolean = true,
)

object ThemeSlots {
    const val BACKGROUND = "background"
    const val HEADER = "header"
    const val COVER = "cover"

    val all = setOf(BACKGROUND, HEADER, COVER)
}

@Serializable
private data class ThemeEnvelope(val payload: String, val signature: String)

/**
 * Parses a raw payload (preview only) or a signed manifest (published).
 *
 * Relative asset URLs are resolved against the manifest URL so the same pack
 * can move between the draft branch and main without rewriting its assets.
 */
object ThemeManifestParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }
    private val colorPattern = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")

    fun parse(text: String, manifestUrl: String, requireSignature: Boolean): ThemePayload {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: throw IllegalArgumentException("Manifest bukan JSON objek yang valid")

        val payloadText = if (root.containsKey("payload")) {
            val envelope = runCatching {
                json.decodeFromString(ThemeEnvelope.serializer(), root.toString())
            }.getOrElse { throw IllegalArgumentException("Envelope manifest tidak valid") }
            if (requireSignature && !ThemeSignature.verify(envelope.payload, envelope.signature)) {
                throw IllegalArgumentException("Tanda tangan manifest tidak valid")
            }
            envelope.payload
        } else {
            if (requireSignature) throw IllegalArgumentException("Manifest belum ditandatangani")
            text
        }

        val payload = runCatching {
            json.decodeFromString(ThemePayload.serializer(), payloadText)
        }.getOrElse { throw IllegalArgumentException("Isi manifest tidak valid: ${it.message}") }
        validate(payload)
        return resolveUrls(payload, manifestUrl)
    }

    private fun validate(payload: ThemePayload) {
        if (payload.schema != 1) {
            throw IllegalArgumentException("Schema tema ${payload.schema} tidak didukung")
        }
        payload.theme?.let { theme ->
            if (theme.id.isBlank()) throw IllegalArgumentException("id tema kosong")
            if (!colorPattern.matches(theme.accentDark)) {
                throw IllegalArgumentException("accentDark harus #RRGGBB atau #AARRGGBB")
            }
            theme.accentLight?.let {
                if (!colorPattern.matches(it)) {
                    throw IllegalArgumentException("accentLight harus #RRGGBB atau #AARRGGBB")
                }
            }
            theme.ornaments.forEach { ornament ->
                if (ornament.slot !in ThemeSlots.all) {
                    throw IllegalArgumentException("Slot ornamen tidak dikenal: ${ornament.slot}")
                }
                if (ornament.url.isBlank()) throw IllegalArgumentException("URL ornamen kosong")
            }
            theme.effects?.snowfall?.let { snowfall ->
                if (!snowfall.speed.isFinite() || !snowfall.opacity.isFinite() || !snowfall.wind.isFinite()) {
                    throw IllegalArgumentException("Nilai efek salju tidak valid")
                }
            }
        }
        payload.popup?.let { popup ->
            if (popup.id.isBlank()) throw IllegalArgumentException("id popup kosong")
            if (popup.startAt != null && popup.endAt != null && popup.startAt > popup.endAt) {
                throw IllegalArgumentException("startAt popup melebihi endAt")
            }
        }
    }

    private fun resolveUrls(payload: ThemePayload, manifestUrl: String): ThemePayload {
        fun absolute(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val resolved = runCatching { URI(manifestUrl).resolve(raw.trim()).toString() }.getOrNull()
                ?: throw IllegalArgumentException("URL tidak valid: $raw")
            val scheme = runCatching { URI(resolved).scheme?.lowercase() }.getOrNull()
            if (scheme != "http" && scheme != "https") {
                throw IllegalArgumentException("URL harus http atau https: $raw")
            }
            return resolved
        }

        val theme = payload.theme?.let { spec ->
            spec.copy(
                ornaments = spec.ornaments.map { it.copy(url = absolute(it.url)!!) },
            )
        }
        val popup = payload.popup?.let {
            it.copy(imageUrl = absolute(it.imageUrl), buttonUrl = absolute(it.buttonUrl))
        }
        return payload.copy(theme = theme, popup = popup)
    }
}
