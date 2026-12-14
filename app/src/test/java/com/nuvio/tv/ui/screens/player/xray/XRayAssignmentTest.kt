package com.nuvio.tv.ui.screens.player.xray

import org.junit.Assert.assertEquals
import org.junit.Test

class XRayAssignmentTest {
    @Test
    fun `names each face with its closest actor`() {
        val scores = listOf(floatArrayOf(0.1f, 0.7f), floatArrayOf(0.6f, 0.2f))
        assertEquals(listOf(1, 0), assignFacesToCast(scores))
    }

    @Test
    fun `leaves weak and ambiguous faces unnamed`() {
        val scores = listOf(floatArrayOf(0.2f, 0.3f), floatArrayOf(0.50f, 0.49f))
        assertEquals(listOf(null, null), assignFacesToCast(scores))
    }

    @Test
    fun `gives an actor to the stronger of two faces`() {
        val scores = listOf(floatArrayOf(0.5f, 0.0f), floatArrayOf(0.8f, 0.0f))
        assertEquals(listOf(null, 0), assignFacesToCast(scores))
    }

    @Test
    fun `has nothing to assign without actors`() {
        assertEquals(listOf<Int?>(null), assignFacesToCast(listOf(floatArrayOf())))
    }
}
