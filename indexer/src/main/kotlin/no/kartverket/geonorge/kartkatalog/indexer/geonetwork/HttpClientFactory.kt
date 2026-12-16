package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

/** HTTP-klient som tolker JSON og kaster feil på svar som ikke er 2xx. */
fun createHttpClient(): HttpClient =
    HttpClient(CIO) {
        expectSuccess = true
        install(ContentNegotiation) {
            json()
        }
    }
