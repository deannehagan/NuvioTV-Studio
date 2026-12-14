package com.nuvio.tv.domain.model

import androidx.compose.runtime.Immutable

/** The library section a title sits in. */
enum class WatchStatus(val key: String) {
    PLANNING("planning"),
    WATCHING("watching"),
    COMPLETED("completed"),
    ON_HOLD("on_hold"),
    DROPPED("dropped");

    companion object {
        fun fromKey(key: String?): WatchStatus? = entries.firstOrNull { it.key == key }
    }
}

/**
 * A title's section as this device knows it, with enough of the title to draw it in the library even
 * after it has left the saved list. [pendingProviders] are the tracking services still to be told.
 */
@Immutable
data class WatchStatusRecord(
    val contentId: String = "",
    val contentType: String = "",
    val name: String = "",
    val poster: String? = null,
    val releaseInfo: String? = null,
    val imdbRating: Float? = null,
    val addonBaseUrl: String? = null,
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    val traktId: Int? = null,
    val simklId: Long? = null,
    val statusKey: String = "",
    val previousStatusKey: String? = null,
    /** Chosen by the user in the library, as opposed to following from what was watched. */
    val manual: Boolean = false,
    val updatedAt: Long = 0L,
    val pendingProviders: Set<String> = emptySet()
) {
    val status: WatchStatus get() = WatchStatus.fromKey(statusKey) ?: WatchStatus.PLANNING
    val key: String get() = watchStatusKey(contentId, contentType)

    fun toLibraryEntryInput(): LibraryEntryInput = LibraryEntryInput(
        itemId = contentId,
        itemType = contentType,
        title = name,
        year = releaseInfo?.take(4)?.toIntOrNull(),
        traktId = traktId,
        simklId = simklId,
        imdbId = imdbId,
        tmdbId = tmdbId,
        poster = poster,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating,
        addonBaseUrl = addonBaseUrl
    )

    fun toLibraryEntry(): LibraryEntry = LibraryEntry(
        id = contentId,
        type = contentType,
        name = name.ifBlank { contentId },
        poster = poster,
        background = null,
        logo = null,
        description = null,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating,
        genres = emptyList(),
        addonBaseUrl = addonBaseUrl,
        listedAt = updatedAt,
        imdbId = imdbId,
        tmdbId = tmdbId,
        traktId = traktId,
        simklId = simklId,
        rawPosterUrl = poster
    )
}

fun watchStatusType(contentType: String): String = when (contentType.trim().lowercase()) {
    "tv", "show", "anime", "series" -> "series"
    else -> contentType.trim().lowercase()
}

fun watchStatusKey(contentId: String, contentType: String): String =
    "${watchStatusType(contentType)}|$contentId"

/** Where a title goes when something of it has just been watched to the end. */
fun statusAfterWatch(current: WatchStatus?, isEpisode: Boolean, seriesFullyWatched: Boolean): WatchStatus =
    when {
        !isEpisode || seriesFullyWatched -> WatchStatus.COMPLETED
        current == WatchStatus.COMPLETED -> WatchStatus.COMPLETED
        else -> WatchStatus.WATCHING
    }

/**
 * The section to show a title in.
 *
 * A tracking service that keeps statuses ([provider]) wins over this device, so a change made on its
 * website shows up here, unless this device still has a change to send or the service cannot hold the
 * status chosen here (On Hold on a film, for instance).
 */
fun resolveWatchStatus(
    record: WatchStatus?,
    recordPending: Boolean,
    provider: WatchStatus?,
    providerCanHoldRecord: Boolean,
    watched: Boolean,
    started: Boolean
): WatchStatus = when {
    record == null -> provider ?: when {
        watched -> WatchStatus.COMPLETED
        started -> WatchStatus.WATCHING
        else -> WatchStatus.PLANNING
    }
    provider != null && !recordPending && providerCanHoldRecord -> provider
    else -> record
}
