package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.w3c.dom.Element
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

private const val CSW_NS = "http://www.opengis.net/cat/csw/2.0.2"
private const val GMD_NS = "http://www.isotc211.org/2005/gmd"
private const val GCO_NS = "http://www.isotc211.org/2005/gco"

/**
 * Henter poster med CSW 2.0.2, OGC-standarden for metadatakataloger. Svaret er ISO 19139-XML,
 * så indekseringen virker mot alle CSW-kataloger, ikke bare GeoNetwork.
 */
class CswClient(
    private val httpClient: HttpClient,
    geonetworkUrl: String,
    private val pageSize: Int = 100,
) : MetadataSource {
    init {
        require(pageSize > 0) { "pageSize må være større enn 0" }
    }

    private val cswUrl = "${geonetworkUrl.trimEnd('/')}/srv/nor/csw"

    override suspend fun getRecord(uuid: String): GeonetworkRecord? =
        parse(post(getRecordByIdRequest(uuid))).records.firstOrNull()

    /**
     * Henter én side om gangen, sortert på uuid. Fortsetter så lenge CSW peker framover (nextRecord),
     * og stopper når den svarer 0 – eller ikke kommer videre, så en feil i serveren ikke gir evig løkke.
     */
    override fun getAllRecords(): Flow<GeonetworkRecord> =
        flow {
            var startPosition = 1
            do {
                val page = parse(post(getRecordsRequest(startPosition)))
                page.records.forEach { emit(it) }
                val previousPosition = startPosition
                startPosition = page.nextRecord
            } while (startPosition > previousPosition)
        }

    private suspend fun post(requestXml: String): String =
        httpClient
            .post(cswUrl) {
                contentType(ContentType.Application.Xml)
                accept(ContentType.Application.Xml)
                setBody(requestXml)
            }.bodyAsText()

    private fun getRecordByIdRequest(uuid: String): String =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <csw:GetRecordById xmlns:csw="$CSW_NS" service="CSW" version="2.0.2" outputSchema="$GMD_NS">
            <csw:Id>${uuid.escapeXml()}</csw:Id>
            <csw:ElementSetName>full</csw:ElementSetName>
        </csw:GetRecordById>
        """.trimIndent()

    private fun getRecordsRequest(startPosition: Int): String =
        """
        <?xml version="1.0" encoding="UTF-8"?>
        <csw:GetRecords xmlns:csw="$CSW_NS" xmlns:ogc="http://www.opengis.net/ogc" xmlns:apiso="http://www.opengis.net/cat/csw/apiso/1.0" service="CSW" version="2.0.2"
            resultType="results" startPosition="$startPosition" maxRecords="$pageSize" outputSchema="$GMD_NS">
            <csw:Query typeNames="csw:Record">
                <csw:ElementSetName>full</csw:ElementSetName>
                <ogc:SortBy>
                    <ogc:SortProperty>
                        <ogc:PropertyName>apiso:Identifier</ogc:PropertyName>
                        <ogc:SortOrder>ASC</ogc:SortOrder>
                    </ogc:SortProperty>
                </ogc:SortBy>
            </csw:Query>
        </csw:GetRecords>
        """.trimIndent()
}

private class CswPage(
    val records: List<GeonetworkRecord>,
    val nextRecord: Int,
)

/** Tolker et CSW-svar: plukker ut hver ISO-post og nextRecord (0 når det ikke er flere). */
private fun parse(responseXml: String): CswPage {
    val document = documentBuilderFactory.newDocumentBuilder().parse(responseXml.byteInputStream())
    val root = document.documentElement
    if (root.localName == "ExceptionReport") {
        throw IllegalStateException("CSW svarte med feil: ${root.textContent.trim()}")
    }
    val metadataElements = root.getElementsByTagNameNS(GMD_NS, "MD_Metadata")
    val records =
        (0 until metadataElements.length).mapNotNull { index ->
            val element = metadataElements.item(index) as Element
            element.fileIdentifier()?.let { uuid -> GeonetworkRecord(uuid, element.toXml()) }
        }
    val searchResults = root.getElementsByTagNameNS(CSW_NS, "SearchResults").item(0) as Element?
    val nextRecord = searchResults?.getAttribute("nextRecord")?.toIntOrNull() ?: 0
    return CswPage(records, nextRecord)
}

private fun Element.fileIdentifier(): String? {
    val identifier = getElementsByTagNameNS(GMD_NS, "fileIdentifier").item(0) as Element? ?: return null
    return identifier
        .getElementsByTagNameNS(GCO_NS, "CharacterString")
        .item(0)
        ?.textContent
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

private fun Element.toXml(): String {
    val transformer = transformerFactory.newTransformer()
    transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes")
    return StringWriter().also { transformer.transform(DOMSource(this), StreamResult(it)) }.toString()
}

private fun String.escapeXml(): String =
    replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

/** Skrur av DTD-er og eksterne entiteter, så XML fra nettet ikke kan lese filer eller gjøre kall (XXE). */
private val documentBuilderFactory: DocumentBuilderFactory =
    DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        isXIncludeAware = false
        isExpandEntityReferences = false
    }

private val transformerFactory: TransformerFactory =
    TransformerFactory.newInstance().apply {
        setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "")
        setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "")
    }
