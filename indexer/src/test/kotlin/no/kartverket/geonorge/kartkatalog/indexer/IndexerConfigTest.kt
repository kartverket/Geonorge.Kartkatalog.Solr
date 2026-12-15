package no.kartverket.geonorge.kartkatalog.indexer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IndexerConfigTest {
    private val required =
        mapOf(
            "SOLR_URL" to "http://solr",
            "GEONETWORK_URL" to "http://geonetwork",
        )

    @Test
    fun `bruker port 8080 når PORT ikke er satt`() {
        assertEquals(8080, IndexerConfig.fromEnvironment(required).port)
    }

    @Test
    fun `leser PORT når den er satt`() {
        assertEquals(8081, IndexerConfig.fromEnvironment(required + ("PORT" to "8081")).port)
    }

    @Test
    fun `stopper når SOLR_URL mangler`() {
        assertFailsWith<IllegalStateException> {
            IndexerConfig.fromEnvironment(required - "SOLR_URL")
        }
    }
}
