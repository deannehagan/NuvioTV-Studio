package com.nuvio.tv.data.repository

import com.nuvio.tv.data.remote.api.TraktApi
import com.nuvio.tv.data.remote.dto.trakt.TraktIdsDto
import com.nuvio.tv.data.remote.dto.trakt.TraktListItemsMutationRequestDto
import com.nuvio.tv.data.remote.dto.trakt.TraktListShowRequestItemDto
import com.nuvio.tv.domain.model.WatchStatusRecord
import javax.inject.Inject
import javax.inject.Singleton

/** Trakt has no "Dropped" list; a dropped show is one hidden from its watched progress. */
@Singleton
class TraktDroppedShows @Inject constructor(
    private val traktApi: TraktApi,
    private val traktAuthService: TraktAuthService
) {
    suspend fun set(record: WatchStatusRecord, dropped: Boolean) {
        val parsed = parseContentIds(record.contentId)
        val ids = TraktIdsDto(
            trakt = record.traktId ?: parsed.trakt,
            imdb = record.imdbId ?: parsed.imdb,
            tmdb = record.tmdbId ?: parsed.tmdb
        )
        if (ids.trakt == null && ids.imdb == null && ids.tmdb == null) return
        val body = TraktListItemsMutationRequestDto(
            shows = listOf(TraktListShowRequestItemDto(title = record.name, ids = ids))
        )
        val response = traktAuthService.executeAuthorizedWriteRequest { authorization ->
            if (dropped) traktApi.hideFromProgress(authorization, body)
            else traktApi.unhideFromProgress(authorization, body)
        }
        check(response?.isSuccessful == true) { "Trakt did not update the dropped show (${response?.code()})" }
    }
}
