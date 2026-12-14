package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.domain.model.TvAppearance

/**
 * "S1: E2 “Pilot”, E5 · S2: E1". Titles are included only while the list is short enough to stay
 * readable. [seasonLabel] names a season that is credited as a whole.
 */
internal fun formatTvAppearance(
    appearance: TvAppearance,
    seasonLabel: (Int) -> String
): String {
    val withTitles = appearance.episodes.size <= MAX_TITLED_EPISODES
    val bySeason = appearance.episodes.groupBy { it.season }
    return (bySeason.keys + appearance.seasons).sorted().joinToString(" · ") { season ->
        val episodes = bySeason[season]
        if (episodes == null) {
            seasonLabel(season)
        } else {
            "S$season: " + if (withTitles) {
                episodes.joinToString(", ") { episode ->
                    if (episode.title != null) "E${episode.episode} “${episode.title}”" else "E${episode.episode}"
                }
            } else {
                episodeRanges(episodes.map { it.episode })
            }
        }
    }
}

/** "E1–E4, E7" for an ascending list of episode numbers. */
private fun episodeRanges(numbers: List<Int>): String {
    val runs = mutableListOf<IntRange>()
    for (number in numbers) {
        val last = runs.lastOrNull()
        if (last != null && number == last.last + 1) {
            runs[runs.lastIndex] = last.first..number
        } else {
            runs.add(number..number)
        }
    }
    return runs.joinToString(", ") { run ->
        when (run.last - run.first) {
            0 -> "E${run.first}"
            1 -> "E${run.first}, E${run.last}"
            else -> "E${run.first}–E${run.last}"
        }
    }
}

private const val MAX_TITLED_EPISODES = 4
