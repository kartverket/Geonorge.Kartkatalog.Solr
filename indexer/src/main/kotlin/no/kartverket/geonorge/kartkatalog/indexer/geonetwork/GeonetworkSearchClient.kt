package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Henter poster fra GeoNetworks søke-API (Elasticsearch), som gir ferdig JSON. */
class GeonetworkSearchClient(
    private val httpClient: HttpClient,
    geonetworkUrl: String,
    private val pageSize: Int = 100,
) : MetadataSource {
    private val searchUrl = "${geonetworkUrl.trimEnd('/')}/srv/api/search/records/_search"

    override suspend fun getRecord(uuid: String): GeonetworkRecord? {
        val query =
            buildJsonObject {
                put("size", 1)
                metadataRecordsOnly(uuid)
            }
        return search(query).firstOrNull()?.toRecord()
    }

    /**
     * Henter én side om gangen, sortert på uuid. Neste side starter etter siste uuid på forrige
     * side (search_after), så det virker uansett hvor mange poster det er.
     */
    override fun getAllRecords(): Flow<GeonetworkRecord> =
        flow {
            var searchAfter: JsonArray? = null
            do {
                val hits = search(pageQuery(searchAfter))
                hits.forEach { hit -> hit.toRecord()?.let { emit(it) } }
                searchAfter = hits.lastOrNull()?.get("sort")?.jsonArray
            } while (hits.size == pageSize)
        }

    private fun pageQuery(searchAfter: JsonArray?): JsonObject =
        buildJsonObject {
            put("size", pageSize)
            putJsonArray("sort") { addJsonObject { put("uuid", "asc") } }
            metadataRecordsOnly()
            if (searchAfter != null) put("search_after", searchAfter)
        }

    private suspend fun search(query: JsonObject): List<JsonObject> {
        val response: JsonObject =
            httpClient
                .post(searchUrl) {
                    contentType(ContentType.Application.Json)
                    accept(ContentType.Application.Json)
                    setBody(query)
                }.body()
        return response["hits"]
            ?.jsonObject
            ?.get("hits")
            ?.jsonArray
            ?.map { it.jsonObject }
            .orEmpty()
    }
}

/** Bare ekte metadataposter, ikke maler (isTemplate = n). Med uuid: bare den ene posten. */
private fun JsonObjectBuilder.metadataRecordsOnly(uuid: String? = null) {
    putJsonObject("query") {
        putJsonObject("bool") {
            putJsonArray("filter") {
                addJsonObject { putJsonObject("term") { put("isTemplate", "n") } }
                if (uuid != null) addJsonObject { putJsonObject("term") { put("uuid", uuid) } }
            }
        }
    }
}

private fun JsonObject.toRecord(): GeonetworkRecord? {
    val source = this["_source"]?.jsonObject ?: return null
    val uuid = source["uuid"]?.jsonPrimitive?.contentOrNull ?: return null
    return GeonetworkRecord(uuid, source)
}
