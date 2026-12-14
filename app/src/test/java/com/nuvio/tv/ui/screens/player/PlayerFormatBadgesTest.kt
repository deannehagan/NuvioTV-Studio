package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerFormatBadgesTest {

    @Test
    fun widescreenFourKWithDolbyVisionAndAtmos() {
        assertEquals(
            listOf("4K", "Dolby Vision", "Dolby Atmos"),
            mediaFormatBadges(3840, 1600, true, 6, "E-AC-3-JOC", "5.1")
        )
    }

    @Test
    fun hdrWithoutDolbyVision() {
        assertEquals(
            listOf("1080p", "HDR", "TrueHD 7.1"),
            mediaFormatBadges(1920, 1080, false, 6, "TrueHD", "7.1")
        )
    }

    @Test
    fun unknownDetailsAreLeftOut() {
        assertEquals(emptyList<String>(), mediaFormatBadges(null, null, false, null, null, null))
        assertEquals(listOf("720p"), mediaFormatBadges(1280, 720, false, 3, "", null))
    }
}
