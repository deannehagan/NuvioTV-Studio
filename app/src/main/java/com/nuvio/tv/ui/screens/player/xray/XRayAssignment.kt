package com.nuvio.tv.ui.screens.player.xray

/** SFace's published cosine similarity threshold for "same person". */
internal const val XRAY_MATCH_THRESHOLD = 0.363f

/** How far the best actor must be ahead of the runner-up before a face is named. */
internal const val XRAY_MATCH_MARGIN = 0.04f

/**
 * Pairs faces with actors. [scores] holds one array per face, with that face's similarity to each
 * actor. Returns the actor index for each face, or null where no confident match exists. An actor
 * is named for at most one face, the strongest pairs first.
 */
internal fun assignFacesToCast(
    scores: List<FloatArray>,
    threshold: Float = XRAY_MATCH_THRESHOLD,
    margin: Float = XRAY_MATCH_MARGIN
): List<Int?> {
    val result = MutableList<Int?>(scores.size) { null }
    val takenActors = mutableSetOf<Int>()
    val candidates = scores.mapIndexedNotNull { face, row ->
        val best = row.indices.maxByOrNull { row[it] } ?: return@mapIndexedNotNull null
        val runnerUp = row.indices.filter { it != best }.maxOfOrNull { row[it] }
        val confident = row[best] >= threshold && (runnerUp == null || row[best] - runnerUp >= margin)
        if (confident) Triple(face, best, row[best]) else null
    }
    for ((face, actor, _) in candidates.sortedByDescending { it.third }) {
        if (takenActors.add(actor)) result[face] = actor
    }
    return result
}
