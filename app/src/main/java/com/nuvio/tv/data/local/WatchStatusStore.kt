package com.nuvio.tv.data.local

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.google.gson.Gson
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.core.tracking.TrackingHistoryItem
import com.nuvio.tv.domain.model.WatchStatusRecord
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** A watched mark a tracking service did not accept yet. */
data class PendingHistoryWrite(
    val providerId: String = "",
    val mediaKey: String = "",
    val item: TrackingHistoryItem? = null,
    val attempts: Int = 0
)

/** Per-profile library sections and the watched marks waiting to be sent again. */
@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
class WatchStatusStore @Inject constructor(
    private val factory: ProfileDataStoreFactory,
    private val profileManager: ProfileManager
) {
    private val gson = Gson()
    private val recordsKey = stringSetPreferencesKey("records")
    private val historyKey = stringSetPreferencesKey("pending_history")

    private fun store(profileId: Int) = factory.get(profileId, FEATURE)

    val records: Flow<Map<String, WatchStatusRecord>> = profileManager.activeProfileId
        .flatMapLatest { profileId -> store(profileId).data.map { it.records() } }
        .distinctUntilChanged()

    suspend fun records(profileId: Int): Map<String, WatchStatusRecord> =
        store(profileId).data.first().records()

    /** Replaces the record under [key] with what [transform] returns; null removes it. */
    suspend fun update(
        profileId: Int,
        key: String,
        transform: (WatchStatusRecord?) -> WatchStatusRecord?
    ): WatchStatusRecord? {
        var result: WatchStatusRecord? = null
        store(profileId).edit { preferences ->
            val current = preferences.records().toMutableMap()
            result = transform(current[key])
            val next = result
            if (next == null) current.remove(key) else current[key] = next
            preferences[recordsKey] = current.values.map(gson::toJson).toSet()
        }
        return result
    }

    suspend fun pendingHistory(profileId: Int): List<PendingHistoryWrite> =
        store(profileId).data.first().history()

    suspend fun updatePendingHistory(
        profileId: Int,
        transform: (List<PendingHistoryWrite>) -> List<PendingHistoryWrite>
    ) {
        store(profileId).edit { preferences ->
            preferences[historyKey] = transform(preferences.history())
                .takeLast(MAX_PENDING_HISTORY)
                .map(gson::toJson)
                .toSet()
        }
    }

    private fun Preferences.records(): Map<String, WatchStatusRecord> = this[recordsKey].orEmpty()
        .mapNotNull { json -> runCatching { gson.fromJson(json, WatchStatusRecord::class.java) }.getOrNull() }
        .associateBy { it.key }

    private fun Preferences.history(): List<PendingHistoryWrite> = this[historyKey].orEmpty()
        .mapNotNull { json -> runCatching { gson.fromJson(json, PendingHistoryWrite::class.java) }.getOrNull() }
        .filter { it.item != null }
        .sortedBy { it.item?.watchedAtEpochMs ?: 0L }

    private companion object {
        const val FEATURE = "watch_status"
        const val MAX_PENDING_HISTORY = 500
    }
}
