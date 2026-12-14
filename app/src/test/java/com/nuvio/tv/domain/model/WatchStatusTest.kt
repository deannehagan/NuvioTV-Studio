package com.nuvio.tv.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchStatusTest {

    @Test
    fun `a finished film is completed wherever it was before`() {
        (WatchStatus.entries + null).forEach { current ->
            assertEquals(WatchStatus.COMPLETED, statusAfterWatch(current, isEpisode = false, seriesFullyWatched = false))
        }
    }

    @Test
    fun `an episode moves a planned series to watching until every episode is seen`() {
        assertEquals(
            WatchStatus.WATCHING,
            statusAfterWatch(WatchStatus.PLANNING, isEpisode = true, seriesFullyWatched = false)
        )
        assertEquals(
            WatchStatus.COMPLETED,
            statusAfterWatch(WatchStatus.WATCHING, isEpisode = true, seriesFullyWatched = true)
        )
        assertEquals(
            WatchStatus.COMPLETED,
            statusAfterWatch(WatchStatus.COMPLETED, isEpisode = true, seriesFullyWatched = false)
        )
    }

    @Test
    fun `without a record the section follows the service and then what was watched`() {
        assertEquals(WatchStatus.ON_HOLD, resolve(provider = WatchStatus.ON_HOLD, watched = true))
        assertEquals(WatchStatus.COMPLETED, resolve(watched = true))
        assertEquals(WatchStatus.WATCHING, resolve(started = true))
        assertEquals(WatchStatus.PLANNING, resolve())
    }

    @Test
    fun `a change made on the service wins once nothing is waiting to be sent`() {
        assertEquals(
            WatchStatus.DROPPED,
            resolve(record = WatchStatus.WATCHING, provider = WatchStatus.DROPPED, canHold = true)
        )
        assertEquals(
            WatchStatus.WATCHING,
            resolve(record = WatchStatus.WATCHING, pending = true, provider = WatchStatus.DROPPED, canHold = true)
        )
    }

    @Test
    fun `a status the service has no list for stays`() {
        assertEquals(
            WatchStatus.ON_HOLD,
            resolve(record = WatchStatus.ON_HOLD, provider = WatchStatus.PLANNING, canHold = false)
        )
    }

    @Test
    fun `series spellings share one record`() {
        assertEquals(watchStatusKey("tt1", "series"), watchStatusKey("tt1", "TV"))
        assertEquals(watchStatusKey("tt1", "series"), watchStatusKey("tt1", "anime"))
    }

    private fun resolve(
        record: WatchStatus? = null,
        pending: Boolean = false,
        provider: WatchStatus? = null,
        canHold: Boolean = false,
        watched: Boolean = false,
        started: Boolean = false
    ) = resolveWatchStatus(record, pending, provider, canHold, watched, started)
}
