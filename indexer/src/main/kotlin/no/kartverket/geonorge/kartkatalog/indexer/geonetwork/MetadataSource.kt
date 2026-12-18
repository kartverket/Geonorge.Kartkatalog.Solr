package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import kotlinx.coroutines.flow.Flow

/** Henter metadataposter. Resten av indekseren bruker bare dette, ikke GeoNetwork direkte. */
interface MetadataSource {
    /** Én post, eller null hvis den ikke finnes. Brukes når GeoNetwork sier fra om en endret post. */
    suspend fun getRecord(uuid: String): GeonetworkRecord?

    /** Alle poster, levert etter hvert som de hentes. Brukes ved full reindeksering. */
    fun getAllRecords(): Flow<GeonetworkRecord>
}
