package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

/**
 * Én metadatapost som ISO 19139-XML, standardformatet alle CSW-kataloger leverer.
 * Mapping-oppgaven tolker XML-en og bestemmer hvilke felt Solr-dokumentet skal ha.
 */
data class GeonetworkRecord(
    val uuid: String,
    val xml: String,
)
