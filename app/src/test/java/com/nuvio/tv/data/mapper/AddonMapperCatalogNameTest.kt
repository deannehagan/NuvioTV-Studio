package com.nuvio.tv.data.mapper

import com.nuvio.tv.data.remote.dto.AddonManifestDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Test

class AddonMapperCatalogNameTest {
    @Test
    fun `accepts a manifest with an unnamed catalog`() {
        val json = """
            {"id":"a","name":"A","version":"1.0.0","catalogs":[
              {"type":"movie","id":"top","name":"Top"},
              {"type":"movie","id":"unnamed"}
            ]}
        """.trimIndent()
        val adapter = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            .adapter(AddonManifestDto::class.java)

        val addon = requireNotNull(adapter.fromJson(json)).toDomain("https://example.com")

        assertEquals(listOf("Top", "unnamed"), addon.catalogs.map { it.name })
    }
}
