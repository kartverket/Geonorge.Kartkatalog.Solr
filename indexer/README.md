# Geonorge Kartkatalog Indexer

Kotlin service that will index metadata from GeoNetwork into Solr for the new
Kartkatalog. It is meant to replace the indexing in the old .NET Kartkatalog.

The service currently only exposes a health check. Fetching from GeoNetwork,
mapping to Solr documents and writing to Solr are added in later tasks.

## Requirements

- Java 25 (Gradle downloads it automatically through the toolchain)

## Configuration

| Variable | Required | Description |
| --- | --- | --- |
| `SOLR_URL` | yes | Base URL to Solr, e.g. `http://localhost:8983/solr` |
| `GEONETWORK_URL` | yes | Base URL to GeoNetwork |
| `PORT` | no | HTTP port, defaults to `8080` |

The service stops at startup if a required variable is missing.

## Run locally

From `indexer/`:

```sh
SOLR_URL=http://localhost:8983/solr \
GEONETWORK_URL=https://www.geonorge.no/geonetwork \
PORT=8081 \
./gradlew run
```

Check that it is up: `curl http://localhost:8081/health` returns `OK`.

With Docker, from the repository root: `docker compose up indexer`
(available on port 8081, with Solr on 8983).

## Build and test

```sh
./gradlew build        # compile, ktlint and tests
./gradlew test         # tests only
./gradlew ktlintFormat # fix formatting
```

Pull requests that change `indexer/` are built and tested by
`.github/workflows/indexer-build-PR.yaml`, which runs lint and tests inside the
Docker build.

## Endpoints

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/health` | Returns `OK` when the service is running |
