# GeoIntel Ingestor – Architecture

`geointel-ingestor` is a background worker. On a fixed schedule it checks GDELT 2.0 for a new
event export, normalizes and filters the rows, and upserts them into PostgreSQL.

- **Stack:** Java 25, Spring Boot 4.2, Spring Data JDBC (`JdbcTemplate`), PostgreSQL, Actuator
- **Root package:** `com.geopolitical_dude.be_service`
- **Style:** ports and adapters (hexagonal). Dependencies point inward, toward `domain`.

## 1. Package layout

```
com.geopolitical_dude.be_service
├── GeoIntelIngestorApplication      @SpringBootApplication, @EnableScheduling, @ConfigurationPropertiesScan
├── domain                           pure Java, no Spring/JDBC
│   ├── GeoEvent                     record: the normalized event
│   ├── Region                       enum: EEUR, MENA, SSA, INDO-PAC, AMER, CSA + FIPS lookup
│   ├── Severity                     enum: CRITICAL, HIGH, ELEVATED, LOW
│   └── SeverityPolicy               classification rules
├── ingestion                        use case + ports (owns the abstractions)
│   ├── IngestionScheduler           @Scheduled trigger
│   ├── IngestionService             orchestrates one run, @Transactional
│   ├── ExportFeed        (port)     latest() / read(export, sink)
│   ├── EventStore        (port)     upsertAll(events)
│   ├── ProcessedExports  (port)     contains(name) / add(name)
│   ├── ExportRef                    record: export name + location
│   └── ExportFeedException          failure signal from any feed
├── gdelt                            adapter: implements ExportFeed
│   ├── GdeltExportFeed              HttpClient calls, wires the pieces below
│   ├── LastUpdateParser             parses lastupdate.txt
│   ├── ZipRowReader                 ZipInputStream + BufferedReader, size-limited
│   ├── GdeltEventNormalizer         row -> GeoEvent, filtering, per-file dedup
│   ├── GdeltFields                  null-safe, exception-free column parsing
│   ├── GdeltProperties              @ConfigurationProperties("geointel.gdelt")
│   └── GdeltConfiguration           HttpClient bean
└── persistence                      adapter: implements EventStore, ProcessedExports
    ├── JdbcEventStore               batchUpdate (chunks of 500), INSERT ... ON CONFLICT DO UPDATE
    └── JdbcProcessedExports         processed_exports table access
```

## 2. Dependencies

```mermaid
flowchart LR
    subgraph core["Core"]
        domain["domain"]
        ingestion["ingestion<br/>(use case + ports)"]
    end
    gdelt["gdelt<br/>(adapter)"]
    persistence["persistence<br/>(adapter)"]

    ingestion --> domain
    gdelt --> ingestion
    gdelt --> domain
    persistence --> ingestion
    persistence --> domain
```

- `domain` depends on nothing.
- `ingestion` depends only on `domain`. It declares the interfaces it needs.
- `gdelt` and `persistence` are replaceable adapters. Neither knows about the other.
- Nothing depends on an adapter, so `IngestionService` is tested with in-memory fakes.

## 3. Runtime flow

```mermaid
sequenceDiagram
    participant S as IngestionScheduler
    participant I as IngestionService
    participant F as ExportFeed (GdeltExportFeed)
    participant P as ProcessedExports
    participant E as EventStore
    participant G as GDELT
    participant DB as PostgreSQL

    S->>I: ingestLatest() every geointel.poll-interval-ms
    I->>F: latest()
    F->>G: GET lastupdate.txt
    G-->>F: listing
    F-->>I: ExportRef (newest .export.CSV.zip)
    I->>P: contains(name)?
    P->>DB: SELECT EXISTS
    alt already processed
        I-->>S: return (skip)
    else new export
        I->>F: read(export, sink)
        F->>G: GET export zip (streamed)
        loop each tab-delimited row
            F->>F: normalize, filter, dedup
            F-->>I: GeoEvent (sink)
        end
        I->>E: upsertAll(events)
        E->>DB: batchUpdate, 500 per batch
        I->>P: add(name)
        P->>DB: INSERT processed_exports
    end
```

Steps:

1. **Trigger.** `IngestionScheduler.poll()` runs with `@Scheduled(fixedDelayString = "${geointel.poll-interval-ms:900000}")`. The default is 15 minutes. It catches `RuntimeException` and logs it, so one failed run never stops the schedule.
2. **Discover.** `LastUpdateParser` picks the `.export.CSV.zip` line from `lastupdate.txt`.
   - The host must match the configured feed host.
   - The scheme is upgraded from `http` to `https`.
   - Userinfo and query strings are rejected.
3. **Skip.** If the export name is already in `processed_exports`, the run ends.
4. **Stream.** The pipeline is `HttpClient` body, `ZipInputStream`, `BufferedReader`, then `line.split("\t", -1)`. A per-entry byte limit guards against zip bombs.
5. **Normalize and filter.** See section 4.
6. **Persist.** `JdbcEventStore.upsertAll` calls `jdbcTemplate.batchUpdate(sql, events, 500, ...)`.
7. **Mark.** The export name is inserted into `processed_exports`.

## 4. Normalization and filtering (`gdelt`)

`GdeltEventNormalizer` turns one row into an `Optional<GeoEvent>`. It never throws on bad input. A row is dropped when:

| Condition | Handled by |
|---|---|
| fewer than 61 columns | normalizer |
| event id missing, not numeric, or not positive | `GdeltFields.positiveLong` |
| invalid `SQLDATE` (strict `yyyyMMdd`) | `GdeltFields.date` |
| CAMEO code not 3-4 digits, or root outside 01-20 | `GdeltFields.cameoCode` |
| no valid 2-letter FIPS country | `GdeltFields.firstFips` |
| country not mapped to any `Region` | `Region.fromFips` |
| event id already seen in this file | handler returned by `rowHandler(...)` |

Normalization rules:

- **CAMEO codes:** non-digits are removed and a lost leading zero is restored (`43` becomes `043`).
- **FIPS codes:** trimmed and upper-cased. The country is taken from the action location, then actor 1, then actor 2.
- **Numbers:** `goldstein`, `tone` and the coordinates must be finite and within range, otherwise they become `null`. Latitude and longitude are kept only as a pair.
- **Text:** trimmed and truncated to 255 characters (2048 for URLs). Blank text becomes `null`.
- **Deduplication:** each `rowHandler(sink)` call creates a new id set, so the scope is one file.

### Region mapping (`domain.Region`)

Each region owns a list of FIPS 10-4 country codes. The static initializer builds the lookup with `Collectors.toUnmodifiableMap`, so a code listed under two regions fails at class load. Countries not listed, such as Western Europe, are out of scope and filtered out.

### Severity (`domain.SeverityPolicy`)

| Severity | Rule |
|---|---|
| `CRITICAL` | CAMEO root `20`, or root `19` with 5+ sources |
| `HIGH` | root `19` with fewer than 5 sources, or root `18` |
| `ELEVATED` | roots `13`-`17`, or Goldstein scale <= -5 |
| `LOW` | everything else |

## 5. Persistence

```mermaid
erDiagram
    geo_events {
        BIGINT id PK
        DATE event_date
        VARCHAR event_code
        CHAR country_code
        VARCHAR region_code "CHECK in 6 regions"
        VARCHAR severity "CHECK in 4 levels"
        VARCHAR actor1_name
        VARCHAR actor2_name
        DOUBLE goldstein_scale
        INTEGER num_sources
        DOUBLE avg_tone
        DOUBLE latitude
        DOUBLE longitude
        VARCHAR location_name
        VARCHAR source_url
    }
    processed_exports {
        VARCHAR name PK
        TIMESTAMPTZ processed_at
    }
```

- DDL is in [`schema.sql`](src/main/resources/schema.sql). It uses `IF NOT EXISTS` and is applied at startup (`spring.sql.init.mode=always`).
- **Upsert:** `INSERT INTO geo_events (...) VALUES (...) ON CONFLICT (id) DO UPDATE SET ...` (see `JdbcEventStore.UPSERT_SQL`).
- **Transaction:** `IngestionService.ingestLatest()` is `@Transactional`. The event upserts and the `processed_exports` insert commit together. If any step fails, nothing is committed and the next poll retries the same export.

## 6. Configuration

| Property | Default | Purpose |
|---|---|---|
| `geointel.poll-interval-ms` | `900000` | delay between runs (read by `@Scheduled`) |
| `geointel.gdelt.last-update-url` | `https://data.gdeltproject.org/gdeltv2/lastupdate.txt` | feed listing |
| `geointel.gdelt.connect-timeout` | `10s` | HTTP connect timeout |
| `geointel.gdelt.request-timeout` | `120s` | HTTP request timeout |
| `geointel.gdelt.max-uncompressed-bytes` | `536870912` | per-entry zip size limit |
| `GEOINTEL_DB_URL` | `jdbc:postgresql://localhost:5432/geointel` | JDBC URL |
| `GEOINTEL_DB_USER`, `GEOINTEL_DB_PASSWORD` | none (required) | credentials, environment only |

## 7. Operational and security notes

- **Binding:** `server.address=127.0.0.1`. Actuator exposes only `health`.
- **Secrets:** database credentials come only from environment variables.
- **TLS and timeouts:** all GDELT calls use HTTPS with certificate validation on, and every request has a timeout.
- **Redirects:** `HttpClient.Redirect.NORMAL` never follows an https to http redirect.
- **SQL:** every statement is parameterized.
- **Errors:** failures are logged server-side with structured key/values and are not exposed to clients.

## 8. Testing

All tests are unit tests with no database or network:

| Test | Covers |
|---|---|
| `SeverityPolicyTests`, `RegionTests` | domain rules and mappings |
| `GdeltFieldsTests` | safe parsing |
| `GdeltEventNormalizerTests` | row mapping, filtering, per-file dedup |
| `LastUpdateParserTests` | listing parsing, host check, https upgrade |
| `ZipRowReaderTests` | streaming, empty fields, size limit |
| `GdeltPropertiesTests` | defaults and overrides |
| `IngestionServiceTests` | use case with in-memory fakes (skip, store, failure) |

Not covered yet: `JdbcEventStore`, `JdbcProcessedExports` and `GdeltExportFeed` against a real PostgreSQL or HTTP server.

## 9. Known trade-offs

- `IngestionService` collects the filtered events of one file in memory before upserting. This is small, because only in-scope rows are kept. Batching into chunks of 500 is done by `JdbcTemplate.batchUpdate`.
- The transaction is open while the file downloads, so it holds one database connection for the length of a run. If downloads become slow, move the `read` call outside the transaction and keep only the store and mark steps inside.
- Deduplication is per file. Cross-file duplicates are handled by the upsert on `id`.
- Only the newest export in `lastupdate.txt` is ingested. If the worker is down for more than one 15-minute window, the files published in between are not backfilled.
