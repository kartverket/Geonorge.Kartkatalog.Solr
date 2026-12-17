package no.kartverket.geonorge.kartkatalog.indexer.geonetwork

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

/** HTTP-klient som kaster feil på svar som ikke er 2xx. */
fun createHttpClient(): HttpClient =
    HttpClient(CIO) {
        expectSuccess = true
    }
