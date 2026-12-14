package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.domain.model.EpisodeAppearance
import com.nuvio.tv.domain.model.TvAppearance
import org.junit.Assert.assertEquals
import org.junit.Test

class TvAppearanceSummaryTest {
    private fun format(appearance: TvAppearance) = formatTvAppearance(appearance) { "Season $it" }

    @Test
    fun `lists a few episodes with their titles, grouped by season`() {
        val appearance = TvAppearance(
            episodes = listOf(
                EpisodeAppearance(1, 2, "Why"),
                EpisodeAppearance(1, 5, null),
                EpisodeAppearance(3, 1, "Back")
            ),
            seasons = listOf(2),
            characters = emptyList()
        )
        assertEquals("S1: E2 “Why”, E5 · Season 2 · S3: E1 “Back”", format(appearance))
    }

    @Test
    fun `drops titles and joins runs in a long list`() {
        val appearance = TvAppearance(
            episodes = listOf(1, 2, 3, 5, 6, 9).map { EpisodeAppearance(1, it, "Title $it") },
            seasons = emptyList(),
            characters = emptyList()
        )
        assertEquals("S1: E1–E3, E5, E6, E9", format(appearance))
    }
}
