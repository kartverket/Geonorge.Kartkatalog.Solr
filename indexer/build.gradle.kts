plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(ktorLibs.plugins.ktor)
}

group = "no.kartverket.geonorge.kartkatalog"
version = "1.0.0-SNAPSHOT"

application {
    mainClass = "no.kartverket.geonorge.kartkatalog.indexer.MainKt"
}

kotlin {
    jvmToolchain(25)
}

ktor {
    fatJar {
        archiveFileName.set("application.jar")
    }
}

tasks.test {
    testLogging {
        events("passed", "skipped", "failed")
    }
}

dependencies {
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(ktorLibs.server.callLogging)
    implementation(libs.logback.classic)
    implementation(ktorLibs.client.core)
    implementation(ktorLibs.client.cio)
    implementation(ktorLibs.client.contentNegotiation)
    implementation(ktorLibs.serialization.kotlinx.json)

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
    testImplementation(ktorLibs.client.mock)
}
