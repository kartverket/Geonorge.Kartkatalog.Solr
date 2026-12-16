package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeonetworkSearchClientTest {
    @Test
    fun `henter én post`() =
        runTest {
            val client = searchClient { respondJson(hits("aaa")) }

            val record = client.getRecord("aaa")

            assertEquals("aaa", record?.uuid)
            assertEquals(JsonPrimitive("Tittel aaa"), record?.content?.get("title"))
        }

    @Test
    fun `gir null når posten ikke finnes`() =
        runTest {
            val client = searchClient { respondJson(hits()) }

            assertNull(client.getRecord("finnes-ikke"))
        }

    @Test
    fun `henter alle poster side for side`() =
        runTest {
            val requests = mutableListOf<String>()
            val client =
                searchClient(pageSize = 2) { request ->
                    val body = request.body.toByteArray().decodeToString()
                    requests += body
                    if ("search_after" in body) respondJson(hits("ccc")) else respondJson(hits("aaa", "bbb"))
                }

            val records = client.getAllRecords().toList()

            assertEquals(listOf("aaa", "bbb", "ccc"), records.map { it.uuid })
            assertEquals(2, requests.size)
            assertTrue("\"search_after\":[\"bbb\"]" in requests[1])
        }

    @Test
    fun `kaster feil når GeoNetwork svarer med feil`() =
        runTest {
            val client = searchClient { respond("feil", HttpStatusCode.InternalServerError) }

            assertFailsWith<ServerResponseException> { client.getRecord("aaa") }
        }

    private fun searchClient(
        pageSize: Int = 100,
        handler: MockRequestHandler,
    ): GeonetworkSearchClient {
        val httpClient =
            HttpClient(MockEngine(handler)) {
                expectSuccess = true
                install(ContentNegotiation) { json() }
            }
        return GeonetworkSearchClient(httpClient, "https://geonetwork.test/geonetwork", pageSize)
    }
}

/** Et søkesvar slik GeoNetwork lager det, med ett treff per uuid. */
private fun hits(vararg uuids: String): String =
    uuids.joinToString(prefix = """{"hits":{"hits":[""", postfix = "]}}") { uuid ->
        """{"_source":{"uuid":"$uuid","title":"Tittel $uuid"},"sort":["$uuid"]}"""
    }

private fun MockRequestHandleScope.respondJson(body: String) =
    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
