package com.nuvio.tv.core.tracking

import android.util.Log
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.local.PendingHistoryWrite
import com.nuvio.tv.data.local.WatchStatusStore
import com.nuvio.tv.data.local.WatchedSeriesStateHolder
import com.nuvio.tv.data.mdblist.MDBLIST_WATCHLIST_KEY
import com.nuvio.tv.data.mediaserver.ServerItemRef
import com.nuvio.tv.data.repository.TraktDroppedShows
import com.nuvio.tv.data.repository.TraktLibraryService
import com.nuvio.tv.data.simkl.simklLibraryStatusDefinition
import com.nuvio.tv.data.simkl.simklLibraryStatusDefinitions
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.domain.model.LibraryEntryInput
import com.nuvio.tv.domain.model.ListMembershipChanges
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.domain.model.WatchStatus
import com.nuvio.tv.domain.model.WatchStatusRecord
import com.nuvio.tv.domain.model.statusAfterWatch
import com.nuvio.tv.domain.model.watchStatusKey
import com.nuvio.tv.domain.model.watchStatusType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun WatchStatus.toTrackingListStatus(): TrackingListStatus = when (this) {
    WatchStatus.PLANNING -> TrackingListStatus.PLAN_TO_WATCH
    WatchStatus.WATCHING -> TrackingListStatus.WATCHING
    WatchStatus.COMPLETED -> TrackingListStatus.COMPLETED
    WatchStatus.ON_HOLD -> TrackingListStatus.ON_HOLD
    WatchStatus.DROPPED -> TrackingListStatus.DROPPED
}

/** The section a Simkl list key stands for, when one of [listKeys] is a Simkl status. */
fun simklWatchStatus(listKeys: Set<String>): WatchStatus? {
    val status = listKeys.firstNotNullOfOrNull { simklLibraryStatusDefinition(it)?.trackingStatus }
    return WatchStatus.entries.firstOrNull { it.toTrackingListStatus() == status }
}

/** Whether Simkl has this status for this kind of title: it has no On Hold or Watching for films. */
fun simklCanHold(status: WatchStatus, contentType: String): Boolean =
    simklLibraryStatusDefinition(status.toTrackingListStatus())
        ?.supportedContentTypes?.contains(watchStatusType(contentType)) == true

/**
 * Keeps library sections in step with what gets watched and with the connected tracking services.
 *
 * Every change is stored on the device first and then sent to each service in the way that service
 * allows. What a service does not accept is kept and sent again later.
 */
@Singleton
class WatchStatusCoordinator @Inject constructor(
    private val store: WatchStatusStore,
    private val libraryProviders: TrackingLibraryProviderRegistry,
    private val historyWriters: TrackingHistoryWriterRegistry,
    private val traktDroppedShows: TraktDroppedShows,
    private val watchedSeries: WatchedSeriesStateHolder,
    private val profileManager: ProfileManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sendLock = Mutex()

    val records: Flow<Map<String, WatchStatusRecord>> get() = store.records

    init {
        scope.launch {
            var seen: Pair<Int, Set<String>>? = null
            watchedSeries.fullyWatchedSeriesIds.collect { ids ->
                val profileId = profileManager.activeProfileId.value
                val before = seen?.takeIf { it.first == profileId }?.second
                seen = profileId to ids
                guarded { completeSeries(profileId, ids, before) }
            }
        }
        scope.launch {
            delay(FIRST_RETRY_DELAY_MS)
            while (true) {
                retryPending()
                delay(RETRY_INTERVAL_MS)
            }
        }
    }

    /** A choice made by the user in the library. */
    suspend fun move(item: LibraryEntryInput, status: WatchStatus) {
        val profileId = profileManager.activeProfileId.value
        put(profileId, item, status, manual = true)
        scope.launch { retryPending() }
    }

    /** The user's own "move", for a title already shown in the library. */
    suspend fun move(entry: LibraryEntry, status: WatchStatus) = move(entry.toInput(), status)

    /** Something was watched to the end. Safe to call again for the same playback. */
    fun onWatched(profileId: Int, watched: List<WatchProgress>) {
        if (watched.isEmpty()) return
        launchGuarded {
            watched.distinctBy { it.contentId }.forEach { progress ->
                if (ServerItemRef.isServerId(progress.contentId)) return@forEach
                val isEpisode = progress.season != null || progress.episode != null
                val current = store.records(profileId)[watchStatusKey(progress.contentId, progress.contentType)]
                val next = statusAfterWatch(
                    current = current?.status,
                    isEpisode = isEpisode,
                    seriesFullyWatched = isEpisode && progress.contentId in watchedSeries.fullyWatchedSeriesIds.value
                )
                if (current?.status == next) return@forEach
                put(
                    profileId,
                    LibraryEntryInput(
                        itemId = progress.contentId,
                        itemType = progress.contentType,
                        title = progress.name,
                        poster = progress.poster
                    ),
                    next,
                    manual = false
                )
            }
            retryPending()
        }
    }

    /** A watched mark was taken back: a section that followed from it no longer holds. */
    fun onUnwatched(profileId: Int, contentId: String, media: Collection<TrackingMediaReference>) {
        launchGuarded {
            val mediaKeys = media.mapTo(HashSet()) { it.historyKey() }
            store.updatePendingHistory(profileId) { pending -> pending.filterNot { it.mediaKey in mediaKeys } }
            store.records(profileId).values
                .filter { it.contentId == contentId && it.status == WatchStatus.COMPLETED }
                .forEach { record -> store.update(profileId, record.key) { null } }
        }
    }

    /** The title left the library, or was saved afresh: its section starts over. */
    suspend fun forget(itemId: String, itemType: String) {
        store.update(profileManager.activeProfileId.value, watchStatusKey(itemId, itemType)) { null }
    }

    /** A service did not take these watched marks; send them again later. */
    suspend fun queueHistory(
        profileId: Int,
        providerId: TrackingProviderId,
        items: Collection<TrackingHistoryItem>
    ) {
        val writes = items.map { PendingHistoryWrite(providerId.storageId, it.media.historyKey(), it) }
        store.updatePendingHistory(profileId) { pending ->
            val replaced = writes.mapTo(HashSet()) { it.providerId to it.mediaKey }
            pending.filterNot { (it.providerId to it.mediaKey) in replaced } + writes
        }
    }

    suspend fun retryPending() = sendLock.withLock {
        guarded {
            val profileId = profileManager.activeProfileId.value
            sendStatuses(profileId)
            sendHistory(profileId)
        }
    }

    private fun launchGuarded(block: suspend () -> Unit) {
        scope.launch { guarded(block) }
    }

    /** Sections are secondary to playback: a failure here is logged and never takes the app down. */
    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Could not update library sections", error)
        }
    }

    /** One watched mark: the title, and the episode when it has one. */
    private fun TrackingMediaReference.historyKey() = "$stableKey|${episode?.season}|${episode?.number}"

    /**
     * Moves series that have just become fully watched to Completed. A series the user moved back to
     * Watching by hand, say to see it again, stays there: it was already fully watched.
     */
    private suspend fun completeSeries(profileId: Int, fullyWatched: Set<String>, before: Set<String>?) {
        if (fullyWatched.isEmpty()) return
        val finished = store.records(profileId).values.filter { record ->
            record.status == WatchStatus.WATCHING && record.contentType == "series" &&
                record.contentId in fullyWatched &&
                if (before == null) !record.manual else record.contentId !in before
        }
        finished.forEach { record ->
            put(profileId, record.toLibraryEntryInput(), WatchStatus.COMPLETED, manual = false)
        }
        if (finished.isNotEmpty()) retryPending()
    }

    private suspend fun put(profileId: Int, item: LibraryEntryInput, status: WatchStatus, manual: Boolean) {
        if (ServerItemRef.isServerId(item.itemId)) return
        val connected = libraryProviders.providers()
            .filter { it.isAuthenticated.first() }
            .mapTo(mutableSetOf()) { it.providerId.storageId }
        store.update(profileId, watchStatusKey(item.itemId, item.itemType)) { old ->
            WatchStatusRecord(
                contentId = item.itemId,
                contentType = watchStatusType(item.itemType),
                name = item.title.ifBlank { old?.name.orEmpty() },
                poster = item.poster ?: old?.poster,
                releaseInfo = item.releaseInfo ?: old?.releaseInfo,
                imdbRating = item.imdbRating ?: old?.imdbRating,
                addonBaseUrl = item.addonBaseUrl ?: old?.addonBaseUrl,
                imdbId = item.imdbId ?: old?.imdbId,
                tmdbId = item.tmdbId ?: old?.tmdbId,
                traktId = item.traktId ?: old?.traktId,
                simklId = item.simklId ?: old?.simklId,
                statusKey = status.key,
                previousStatusKey = old?.statusKey,
                manual = manual,
                updatedAt = System.currentTimeMillis(),
                pendingProviders = connected
            )
        }
    }

    private suspend fun sendStatuses(profileId: Int) {
        store.records(profileId).values.filter { it.pendingProviders.isNotEmpty() }.forEach { record ->
            record.pendingProviders.forEach { storageId ->
                if (profileManager.activeProfileId.value != profileId) return
                val provider = libraryProviders.providers().firstOrNull { it.providerId.storageId == storageId }
                val done = when {
                    provider == null || !provider.isAuthenticated.first() -> true
                    else -> try {
                        send(provider, record)
                        true
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.w(TAG, "$storageId did not take ${record.status} for ${record.contentId}", error)
                        false
                    }
                }
                if (done) {
                    store.update(profileId, record.key) { latest ->
                        // A newer choice made while this one was on its way still has to be sent.
                        if (latest == null || latest.updatedAt != record.updatedAt) latest
                        else latest.copy(pendingProviders = latest.pendingProviders - storageId)
                    }
                }
            }
        }
    }

    private suspend fun send(provider: TrackingLibraryProvider, record: WatchStatusRecord) {
        val item = record.toLibraryEntryInput()
        if (provider.providerId == TrackingProviderId.SIMKL) {
            // Simkl keeps statuses itself. One it has no list for stays on this device.
            if (!simklCanHold(record.status, record.contentType)) return
            val target = simklLibraryStatusDefinition(record.status.toTrackingListStatus())?.key
            provider.applyMembershipChanges(
                item,
                ListMembershipChanges(simklLibraryStatusDefinitions.associate { it.key to (it.key == target) })
            )
            return
        }

        // Trakt and MDBList have a watchlist and watch history, but no statuses.
        val watchlist = when (provider.providerId) {
            TrackingProviderId.TRAKT -> TraktLibraryService.WATCHLIST_KEY
            TrackingProviderId.MDBLIST -> MDBLIST_WATCHLIST_KEY
            else -> return
        }
        val planned = record.status == WatchStatus.PLANNING
        // Watching something is not a reason to take it off a watchlist on the user's behalf.
        val leaveWatchlist = !record.manual && record.status == WatchStatus.WATCHING
        if (!leaveWatchlist) {
            val membership = provider.getMembershipSnapshot(item).listMembership
            if ((membership[watchlist] == true) != planned) {
                provider.applyMembershipChanges(item, ListMembershipChanges(membership + (watchlist to planned)))
            }
        }
        if (provider.providerId == TrackingProviderId.TRAKT && record.contentType == "series") {
            val dropped = record.status == WatchStatus.DROPPED
            if (dropped || record.previousStatusKey == WatchStatus.DROPPED.key) {
                traktDroppedShows.set(record, dropped)
            }
        }
    }

    private suspend fun sendHistory(profileId: Int) {
        store.pendingHistory(profileId).forEach { write ->
            if (profileManager.activeProfileId.value != profileId) return
            val item = write.item ?: return@forEach
            val writer = historyWriters.writers().firstOrNull { it.providerId.storageId == write.providerId }
            val sent = writer != null && try {
                writer.addToHistory(profileId, listOf(item))
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w(TAG, "${write.providerId} still not taking a watched mark", error)
                false
            }
            store.updatePendingHistory(profileId) { pending ->
                pending.mapNotNull { other ->
                    if (other.providerId != write.providerId || other.mediaKey != write.mediaKey) other
                    else if (sent || other.attempts + 1 >= MAX_ATTEMPTS) null
                    else other.copy(attempts = other.attempts + 1)
                }
            }
        }
    }

    private fun LibraryEntry.toInput() = LibraryEntryInput(
        itemId = id,
        itemType = type,
        title = name,
        year = releaseInfo?.take(4)?.toIntOrNull(),
        traktId = traktId,
        simklId = simklId,
        imdbId = imdbId,
        tmdbId = tmdbId,
        poster = rawPosterUrl ?: poster,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating,
        addonBaseUrl = addonBaseUrl
    )

    private companion object {
        const val TAG = "WatchStatus"
        const val FIRST_RETRY_DELAY_MS = 20_000L
        const val RETRY_INTERVAL_MS = 5 * 60_000L
        const val MAX_ATTEMPTS = 50
    }
}
