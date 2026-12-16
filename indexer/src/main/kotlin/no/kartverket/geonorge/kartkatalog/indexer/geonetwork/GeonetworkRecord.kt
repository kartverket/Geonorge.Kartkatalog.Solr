package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import kotlinx.serialization.json.JsonObject

/**
 * Én metadatapost slik GeoNetwork leverer den. Vi tar vare på hele innholdet som JSON,
 * så mapping-oppgaven kan bestemme hvilke felt Solr-dokumentet skal ha.
 */
data class GeonetworkRecord(
    val uuid: String,
    val content: JsonObject,
)
