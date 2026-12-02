# Aircraft Turn Performance – backend

A Spring Boot 4 / Java 21 service that ingests turn events, projects them into turns scored against each airport's SLA, and serves the three endpoints in the dashboard's `docs/api-contract.md`.

## Run

Run from this `backend/` directory:

```bash
./mvnw spring-boot:run
```

The service listens on `http://localhost:8080`. On startup it seeds the five airport SLAs from `application.yml`, then ingests the turn events from `turn-performance.events.location`, which defaults to `file:../data/turn-events.json` (the repository's supplied export, resolved from the working directory). To read a different file:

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
- **`IncrementalProjectionIntegrationTest`**: feeds events in later batches, as a stream would. A turn without its departure stays in progress and hidden; the batch carrying the departure completes it. Replaying a batch does not duplicate turns.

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

Calls flow one way: **controller → business → service → dal**. Commands may also call mappers. Only `service/` touches the data store or the event source, and it is the place to add error handling and retries for them.

```
controller/      REST endpoints + RestExceptionHandler
business/        Command<P,R> interface
  api/           parameter and result value objects for the commands
  impl/
    ingestion/   write side: ingest events, project them into turns
    performance/ read side: query projected turns, summarise, map to responses
dal/             the mimicked database
  api/           repository interfaces (the Spring Data-shaped contract)
  impl/          in-memory implementations, the stand-in for JPA
  entity/        rows stored in the repositories
service/
  api/ impl/     AirportSlaService, TurnEventService, TurnService over the repositories
                 (DataStoreService wraps any failure in DataStoreException); TurnEventSource
mapper/          MapStruct interfaces (api/) -> generated implementations (impl/)
model/           request, response and service data holders (Lombok + Jackson + Jakarta validation)
config/          CORS, SLA seeding and the ingestion runner; props/ holds @ConfigurationProperties
exception/       domain exceptions mapped to HTTP statuses
util/            Constants and shared log message templates
```

`ingestion` and `performance` never import each other. They share only `business/api`, the mappers and the services, so ingestion could move into its own service writing to the same tables.

### Commands

A command exists for each sequence of business steps that an entry point (an endpoint or the ingestion runner) runs to completion. Inside a command, each step is a private function. A command calls another only when that sequence is shared.

| Command | Invoked by | Story |
| --- | --- | --- |
| `IngestTurnEventsCommand` | ingestion runner (the stream consumer) | fetch events → discard duplicates → save rows → project turns |
| `ProjectTurnsCommand` | `IngestTurnEventsCommand` | group new events by airport + flight → skip airports without an SLA → for each flight, load events within the window → rebuild turns → evaluate completed ones against the SLA → replace the flight's turns in the window |
| `GetAirportSlasCommand` | `GET /slas` | find all SLAs → map to responses |
| `GetNetworkPerformanceCommand` | `GET /performance` | find evaluated turns → summarise each airport → map |
| `GetAirportPerformanceCommand` | `GET /{airport}/performance` | require known airport → find its evaluated turns → summarise → map |
| `FindEvaluatedTurnsCommand` | both performance commands | require chronological range → find completed turns (whole network or one airport) → map |
| `SummarisePerformanceCommand` | both performance commands | calculate statistics → summarise each arrival date |

### Data store

| Table | Key | Index | Written by |
| --- | --- | --- | --- |
| airport SLAs | airport code | – | seeded from `application.yml` before ingestion (`@Order`) |
| turn events | `eventId` | (airport, flight) → event time | ingestion |
| turns | airport + flight + arrival | arrival date | projection |

Each index is a `TreeMap`, standing in for a B-tree index, so range queries read only the matching slice. Repository methods are `synchronized`, standing in for transactions. Saving a row with an existing key replaces it.

### Projection

Turns are a read model, built when events arrive rather than on every request. For each airport + flight in a batch, `ProjectTurnsCommand`:
1. loads that flight's events from *earliest − lookback* to *latest + lookahead*;
2. rebuilds the turns in that window;
3. replaces the flight's stored turns arriving from *earliest − lookback* to *latest*.

So a late event, such as a departure that arrives after the rest of its turn, re-projects the turns around it. The window is set in `application.yml`:

```yaml
turn-performance:
  projection:
    lookback: 24h
    lookahead: 24h
```

A single turn must fit inside the window. Events for one turn arriving more than the lookback apart would be projected as separate fragments.

A turn with an arrival but no departure yet is stored as `IN_PROGRESS`, with the SLA target in force. The API returns only `COMPLETED` turns. The SLA verdict is fixed when the turn completes, so a later change to the SLA does not rewrite history.

### Key decisions

- **No database, but shaped like one.** Moving to JPA only means replacing `dal/impl` with Spring Data repositories. Moving to Kafka or an HTTP feed only means adding a new `TurnEventSource` (or a listener calling `IngestTurnEventsCommand`).
- **Turn identity is airport + flight number + arrival.** Flight numbers are reused every day, so events are grouped by airport and flight and sorted chronologically. A new turn opens at each `aircraftArrival` and closes at its `aircraftDeparture`. Events that follow a departure without a new arrival cannot be attributed to a turn, and are dropped with a debug log. A turn that crosses midnight stays one turn and belongs to its arrival date.
- **Defensive reading of the legacy export.** Events arrive out of order and include 15 exact duplicates. Duplicates are dropped by `eventId` during ingestion. Flights at airports without an SLA are skipped with a warning. An operation missing its `STARTED` or `COMPLETED` event is omitted, but the turn is kept.
- **Precision.** Minutes are measured to the second (`seconds / 60`) so the SLA verdict is never distorted by truncation. Averages and percentages are calculated unrounded and rounded half-up to one decimal place only in the response mappers.
- **`metSla`** is `totalTurnMinutes <= slaTargetMinutes`. A turn that takes exactly the target time counts as met.
