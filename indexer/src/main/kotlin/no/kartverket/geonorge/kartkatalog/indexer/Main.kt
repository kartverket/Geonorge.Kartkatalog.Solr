package no.kartverket.geonorge.kartkatalog.indexer

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun main() {
    val config = IndexerConfig.fromEnvironment()

    embeddedServer(Netty, port = config.port) {
        module()
    }.start(wait = true)
}

fun Application.module() {
    install(CallLogging)

    routing {
        get("/health") {
            call.respondText("OK")
        }
    }
}
