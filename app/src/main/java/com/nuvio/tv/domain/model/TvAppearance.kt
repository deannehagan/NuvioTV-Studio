package com.nuvio.tv.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class EpisodeAppearance(
    val season: Int,
    val episode: Int,
    val title: String?
)

/** Where a person appears in one series. */
@Immutable
data class TvAppearance(
    /** Episodes TMDB credits one by one. */
    val episodes: List<EpisodeAppearance>,
    /** Seasons credited as a whole, typically for main cast. */
    val seasons: List<Int>,
    val characters: List<String>
)
