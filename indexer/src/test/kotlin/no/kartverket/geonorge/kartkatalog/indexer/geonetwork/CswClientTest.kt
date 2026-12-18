package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CswClientTest {
    @Test
    fun `henter én post`() =
        runTest {
            val client = cswClient { respondXml(getRecordByIdResponse("aaa")) }

            val record = client.getRecord("aaa")

            assertEquals("aaa", record?.uuid)
            assertTrue("<gmd:MD_Metadata" in record!!.xml)
        }

    @Test
    fun `gir null når posten ikke finnes`() =
        runTest {
            val client = cswClient { respondXml(getRecordByIdResponse()) }

            assertNull(client.getRecord("finnes-ikke"))
        }

    @Test
    fun `henter alle poster side for side`() =
        runTest {
            val requests = mutableListOf<String>()
            val client =
                cswClient(pageSize = 2) { request ->
                    val body = request.body.toByteArray().decodeToString()
                    requests += body
                    if ("startPosition=\"3\"" in body) {
                        respondXml(getRecordsResponse(nextRecord = 0, "ccc"))
                    } else {
                        respondXml(getRecordsResponse(nextRecord = 3, "aaa", "bbb"))
                    }
                }

            val records = client.getAllRecords().toList()

            assertEquals(listOf("aaa", "bbb", "ccc"), records.map { it.uuid })
            assertEquals(2, requests.size)
            assertTrue("startPosition=\"1\"" in requests[0])
        }

    @Test
    fun `fortsetter forbi en side uten tolkbare poster`() =
        runTest {
            val client =
                cswClient(pageSize = 2) { request ->
                    val body = request.body.toByteArray().decodeToString()
                    if ("startPosition=\"3\"" in body) {
                        respondXml(getRecordsResponse(nextRecord = 0, "ccc"))
                    } else {
                        respondXml(getRecordsResponse(nextRecord = 3))
                    }
                }

            assertEquals(listOf("ccc"), client.getAllRecords().toList().map { it.uuid })
        }

    @Test
    fun `stopper når nextRecord ikke går framover`() =
        runTest {
            var requests = 0
            val client =
                cswClient(pageSize = 2) {
                    requests++
                    respondXml(getRecordsResponse(nextRecord = 1, "aaa"))
                }

            assertEquals(listOf("aaa"), client.getAllRecords().toList().map { it.uuid })
            assertEquals(1, requests)
        }

    @Test
    fun `kaster feil når CSW svarer med en ExceptionReport`() =
        runTest {
            val client = cswClient { respondXml("""<ows:ExceptionReport xmlns:ows="http://www.opengis.net/ows"/>""") }

            assertFailsWith<IllegalStateException> { client.getRecord("aaa") }
        }

    @Test
    fun `kaster feil når GeoNetwork svarer med feil`() =
        runTest {
            val client = cswClient { respond("feil", HttpStatusCode.InternalServerError) }

            assertFailsWith<ServerResponseException> { client.getRecord("aaa") }
        }

    private fun cswClient(
        pageSize: Int = 100,
        handler: MockRequestHandler,
    ): CswClient {
        val httpClient = HttpClient(MockEngine(handler)) { expectSuccess = true }
        return CswClient(httpClient, "https://geonetwork.test/geonetwork", pageSize)
    }
}

/** En ISO 19139-post med bare uuid (fileIdentifier), slik CSW leverer den. */
private fun isoRecord(uuid: String): String =
    """
    <gmd:MD_Metadata xmlns:gmd="http://www.isotc211.org/2005/gmd" xmlns:gco="http://www.isotc211.org/2005/gco">
        <gmd:fileIdentifier><gco:CharacterString>$uuid</gco:CharacterString></gmd:fileIdentifier>
    </gmd:MD_Metadata>
    """.trimIndent()

private fun getRecordByIdResponse(vararg uuids: String): String =
    """<csw:GetRecordByIdResponse xmlns:csw="http://www.opengis.net/cat/csw/2.0.2">""" +
        uuids.joinToString("") { isoRecord(it) } + "</csw:GetRecordByIdResponse>"

private fun getRecordsResponse(
    nextRecord: Int,
    vararg uuids: String,
): String =
    """<csw:GetRecordsResponse xmlns:csw="http://www.opengis.net/cat/csw/2.0.2">""" +
        """<csw:SearchResults nextRecord="$nextRecord">""" +
        uuids.joinToString("") { isoRecord(it) } + "</csw:SearchResults></csw:GetRecordsResponse>"

private fun MockRequestHandleScope.respondXml(body: String) =
    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/xml"))
