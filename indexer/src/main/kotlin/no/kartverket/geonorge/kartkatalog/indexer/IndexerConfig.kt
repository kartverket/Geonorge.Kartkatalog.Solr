package no.kartverket.geonorge.kartkatalog.indexer

/** Innstillinger fra miljøvariabler. Mangler en påkrevd variabel, stopper appen ved oppstart. */
data class IndexerConfig(
    val port: Int,
    val solrUrl: String,
    val geonetworkUrl: String,
) {
    companion object {
        fun fromEnvironment(env: Map<String, String> = System.getenv()): IndexerConfig =
            IndexerConfig(
                port = env["PORT"]?.toInt() ?: 8080,
                solrUrl = env.required("SOLR_URL"),
                geonetworkUrl = env.required("GEONETWORK_URL"),
            )
    }
}

private fun Map<String, String>.required(name: String): String =
    this[name]?.takeIf { it.isNotBlank() } ?: error("Mangler miljøvariabelen $name")
