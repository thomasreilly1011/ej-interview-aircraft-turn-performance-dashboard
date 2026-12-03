# Aircraft Turn Performance – backend

A Spring Boot 4 / Java 21 service that rebuilds aircraft turns from the legacy event export, scores each turn against its airport's SLA and serves the three endpoints in the dashboard's `docs/api-contract.md`.

## Run

Run from this `backend/` directory:

```bash
./mvnw spring-boot:run
```

The service listens on `http://localhost:8080`. On startup it seeds the five airport SLAs from `application.yml` and loads the turn events from `turn-performance.events.location`, which defaults to `file:../data/turn-events.json` (the repository's supplied export, resolved from the working directory). To read a different file:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--turn-performance.events.location=file:/path/to/turn-events.json
```

If the file is missing or malformed, startup fails with a clear error rather than serving empty results.

To point the dashboard at this backend, set `VITE_USE_MOCK_API=false` and `VITE_API_BASE_URL=http://localhost:8080` in the dashboard's `.env.local`. CORS allows `http://localhost:5173` by default (`turn-performance.cors.allowed-origins`).

## Test

```bash
./mvnw verify                         # everything
./mvnw test -Dgroups=unit             # unit tests only
./mvnw test -Dgroups=integration      # integration tests only
```

- **Unit tests** (`@Tag("unit")`): JUnit 5 + Mockito. Every collaborator is a mock, checked with `verify` and `verifyNoMoreInteractions`.
- **`BoundaryIntegrationTest`**: full Spring context and MockMvc against `src/test/resources/fixtures/boundary-turn-events.json`, a shuffled, hand-built fixture with a duplicate event. It covers inclusive range edges, SLA equality, reused flight numbers, a turn crossing midnight, an incomplete turn, empty results and every error status.
- **`SuppliedDataIntegrationTest`**: checks the real export against figures computed independently of the backend.

## Endpoints

| Method | Path | Notes |
| --- | --- | --- |
| GET | `/api/airports/slas` | All configured SLA targets |
| GET | `/api/airports/performance?from=YYYY-MM-DD&to=YYYY-MM-DD` | One summary per airport that has turns in the range |
| GET | `/api/airports/{airportCode}/performance?from=…&to=…` | Summary plus every turn and its operations |

Errors are returned as `{status, error, message, path}`:
- 400: missing or malformed `from`/`to`, or `from` after `to`
- 404: unknown airport (codes are case-sensitive) or unknown path
- 405: unsupported method
- 500: unexpected failure, with details logged only

## Design

```
controller/   REST endpoints + RestExceptionHandler
business/     Command<P,R> interface
  api/        parameter and result value objects for the commands
  impl/       commands, each one story of private functions (no I/O of its own)
dal/          the mimicked database
  api/        repository interfaces and their in-memory implementations
  entity/     row data holders stored in the repositories
mapper/       MapStruct interfaces (api/) -> generated implementations (impl/)
model/        request, response and service data holders (Lombok + Jackson + Jakarta validation)
service/      the event source: the stand-in for the remote event stream
config/       CORS and startup data loading; props/ holds @ConfigurationProperties
exception/    domain exceptions mapped to HTTP statuses
util/         Constants and shared log message templates
```

### Commands

A command exists for each sequence of business steps that an entry point (an endpoint or the startup ingestion) runs to completion. Inside a command, each step is a private function. A command calls another only when that sequence is shared.

| Command | Invoked by | Story |
| --- | --- | --- |
| `GetAirportSlasCommand` | `GET /slas` | find all SLAs → map to responses |
| `GetNetworkPerformanceCommand` | `GET /performance` | find evaluated turns → summarise each airport → map |
| `GetAirportPerformanceCommand` | `GET /{airport}/performance` | require known airport → find its evaluated turns → summarise → map |
| `FindEvaluatedTurnsCommand` | both performance commands | require chronological range → reconstruct turns from events → keep turns arriving within the range → evaluate against SLA |
| `SummarisePerformanceCommand` | both performance commands | calculate statistics → summarise each arrival date |
| `IngestTurnEventsCommand` | startup runner (the stream consumer) | fetch events → discard duplicates → store as rows |

### Key decisions

- **No database, but shaped like one.** `dal/api` holds repository interfaces with in-memory implementations that store `dal/entity` rows. Both tables have a primary key (airport code; `eventId`), and saving a row with an existing key replaces it. SLA rows are seeded from `application.yml`, and event rows are ingested from the event source at startup. Moving to JPA only means swapping the repository implementations; moving to Kafka or an HTTP feed only means adding a new `service/impl` source.
- **Turn identity is airport + flight number + arrival.** Flight numbers are reused every day, so events are grouped by airport and flight, sorted chronologically, and split into a new turn at each `aircraftArrival`. A turn that crosses midnight therefore stays one turn and belongs to its arrival date.
- **Defensive reading of the legacy export.** Events arrive out of order and include 15 exact duplicates. Duplicates are dropped by `eventId` during ingestion. Turns without a completed arrival or departure are left out with a warning. An operation missing its `STARTED` or `COMPLETED` event is omitted, but the turn is kept.
- **Precision.** Minutes are measured to the second (`seconds / 60`) so the SLA verdict is never distorted by truncation. Averages and percentages are calculated unrounded and rounded half-up to one decimal place only in the response mappers.
- **`metSla`** is `totalTurnMinutes <= slaTargetMinutes`. A turn that takes exactly the target time counts as met.
