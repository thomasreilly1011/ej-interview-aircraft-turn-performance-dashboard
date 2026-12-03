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
./mvnw verify                         # everything (101 tests)
./mvnw test -Dgroups=unit             # unit tests only (78)
./mvnw test -Dgroups=integration      # integration tests only (23)
```

### Integration tests

All run the full Spring context and call the API through MockMvc.

- **`BoundaryIntegrationTest`** (19 tests) runs against `src/test/resources/fixtures/boundary-turn-events.json`. The fixture is hand-built and shuffled, and includes a duplicate event, so every scenario also proves that ordering and de-duplication work.
- **`SuppliedDataIntegrationTest`** (2 tests) checks the real `turn-events.json` against figures computed independently of the backend.
- **`IncrementalProjectionIntegrationTest`** (2 tests) feeds events in separate batches after startup, as a stream would.

| Rule from ASSIGNMENT.md | Scenarios covered |
| --- | --- |
| Return the five SLA definitions | `GET /slas` returns all five configured targets |
| `from`/`to` are an inclusive local-date range | turns on `from` and `to` are included; turns the day before or after are excluded; `from == to` returns that day only |
| A turn belongs to its arrival date | a turn crossing midnight keeps its arrival date and is measured across the date change |
| `metSla` is `total <= target` | a turn equal to its target is met; one minute over is missed |
| Flight numbers are reused daily | the same flight on two days gives two turns |
| Legacy data, used as is | shuffled events and a duplicate `eventId` give the same results; a turn that never departed is left out |
| Operation durations | operations come back in lifecycle order; partial minutes are kept |
| Network vs airport detail | the network view lists only airports with turns in range; airport detail lists every turn in arrival order with target, verdict and operations |
| Empty results, not invented data | a valid range with no turns returns 200 with `airports: []`; a known airport with no turns returns 200 with zero counts and empty lists |
| Conventional error statuses | unknown airport → 404; lowercase code → 404; `from` after `to` → 400 on both endpoints; missing parameter → 400; invalid date → 400; unsupported method → 405; unknown path → 404 |
| The dashboard can call the API | the configured frontend origin passes CORS |
| Real data | 28 turns per airport across the week, with compliance and averages matching the independent figures; LGW detail has all four operations per turn |
| Representative of a remote stream | a turn without its departure stays in progress and hidden until a later batch completes it; replaying a batch does not duplicate turns |

### Unit tests

There are 78 unit tests, tagged `unit`, written with JUnit 5 and Mockito. Every collaborator is a mock, and each test checks its mocks with `verify` and `verifyNoMoreInteractions`.

| Layer | Tests |
| --- | --- |
| business (commands) | 24 |
| controller (including the exception handler) | 9 |
| service | 14 |
| dal | 14 |
| mapper (generated implementations) | 15 |
| exception messages | 2 |

`ProjectTurnsCommandTest` holds the edge cases of turn building:
- the window maths
- a late departure completing a stored turn
- in-progress turns
- events after a departure being dropped
- a reused flight number
- the same flight at two airports
- an airport with no SLA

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

### Architecture

Calls flow one way: **controller → business → service → dal**. Each layer only calls the layer below it.

```mermaid
flowchart TB
    client(["React dashboard"])
    runner(["Startup runners<br/>1. seed SLAs  2. ingest events"])

    subgraph backend["Spring Boot backend"]
        direction TB
        controller["<b>controller</b><br/>REST endpoints and request validation<br/>maps exceptions to HTTP statuses"]
        business["<b>business</b><br/>commands: one story of business steps per entry point<br/>ingestion/ = write side, performance/ = read side"]
        service["<b>service</b><br/>gateway to the data store and the event source<br/>wraps failures in DataStoreException, the home for retries"]
        dal["<b>dal</b><br/>api/ repository contracts, impl/ in-memory stand-in for JPA<br/>entity/ table rows"]
        controller --> business --> service --> dal
    end

    subgraph shared["Supporting packages"]
        direction TB
        mapper["<b>mapper</b><br/>MapStruct conversions, called only by commands"]
        model["<b>model</b><br/>request, response and event data holders"]
        config["<b>config</b><br/>CORS, startup runners, typed properties"]
    end

    source[("turn-events.json<br/>stand-in for the event stream")]

    client -- HTTP --> controller
    runner --> business
    business -.-> mapper
    service --> source
```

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

### Implementation 1: correct, rebuilt on every request

The first pass (branch `backend-first-pass-implmentation`) aimed for correctness and structure. At startup it stored only the raw events.

```mermaid
flowchart LR
    yml["application.yml<br/>5 SLA targets"] --> slaTable[("SLA table")]
    file["turn-events.json"] --> source["JsonFileTurnEventSource"]
    source --> ingest["IngestTurnEventsCommand<br/>discard duplicate eventIds"]
    ingest --> eventTable[("event table<br/>key: eventId, no index")]
```

Every request then rebuilt every turn from every event:

```mermaid
sequenceDiagram
    autonumber
    participant UI as Dashboard
    participant C as Controller
    participant G as Get*PerformanceCommand
    participant F as FindEvaluatedTurnsCommand
    participant R as Repositories
    participant S as SummarisePerformanceCommand

    UI->>C: GET /performance?from=…&to=…
    C->>G: execute(range)
    G->>F: execute(range)
    F->>R: turnEventRepository.findAll()
    R-->>F: every event ever stored
    F->>R: airportSlaRepository.findAll()
    Note over F: sort all events, group by airport + flight,<br/>split at each arrival, keep turns arriving in range,<br/>evaluate each against its SLA
    F-->>G: evaluated turns
    G->>S: summarise each airport
    G-->>C: response (via PerformanceResponseMapper)
    C-->>UI: 200 JSON
```

**Cost:** every request reads, sorts and rebuilds the whole event history, whatever range was asked for. That is fine for 1,400 events. Against a real event stream, it grows without limit.

### Implementation 2: turns projected at ingestion

Turns are now a read model, built when events arrive rather than on every request.

#### Data store

| Table | Key | Index | Written by |
| --- | --- | --- | --- |
| airport SLAs | airport code | – | seeded from `application.yml` before ingestion (`@Order`) |
| turn events | `eventId` | (airport, flight) → event time | ingestion |
| turns | airport + flight + arrival | arrival date | projection |

Each index is a `TreeMap`, standing in for a B-tree index, so range queries read only the matching slice. Repository methods are `synchronized`, standing in for transactions. Saving a row with an existing key replaces it.

#### Ingestion

```mermaid
sequenceDiagram
    autonumber
    participant Run as IngestionConfig runner
    participant I as IngestTurnEventsCommand
    participant Src as TurnEventSource
    participant P as ProjectTurnsCommand
    participant ES as TurnEventService
    participant SS as AirportSlaService
    participant TS as TurnService

    Run->>I: execute()
    I->>Src: fetchEvents()
    Src-->>I: received events
    Note over I: discard duplicate eventIds
    I->>ES: saveAll(new rows)
    Note right of ES: upsert by eventId and index<br/>by (airport, flight) → time
    I->>P: execute(new rows)
    P->>SS: findAll()
    SS-->>P: SLA target per airport
    loop each airport + flight in the batch (skipped with a warning if the airport has no SLA)
        Note over P: window = earliest − lookback … latest + lookahead
        P->>ES: findFlightEventsBetween(airport, flight, window)
        ES-->>P: events from one index slice
        Note over P: sort, open a turn at each arrival, close it at its departure<br/>no departure yet → IN_PROGRESS<br/>departed → evaluate against the SLA → COMPLETED
        P->>TS: replaceFlightTurnsArrivingBetween(airport, flight, earliest − lookback, latest, turns)
        Note right of TS: delete and insert<br/>index by arrival date
    end
    P-->>I: turns projected
    Note over I: log events ingested, duplicates discarded, turns projected
```

For each airport + flight in a batch, `ProjectTurnsCommand`:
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

#### Retrieval

`GET /api/airports/slas`

```mermaid
sequenceDiagram
    participant C as Controller
    participant G as GetAirportSlasCommand
    participant SS as AirportSlaService
    participant R as AirportSlaRepository
    C->>G: execute()
    G->>SS: findAll()
    SS->>R: findAll()
    R-->>G: SLA rows
    Note over G: AirportSlaResponseMapper
    G-->>C: list of SLA responses
```

`GET /api/airports/performance?from&to`

```mermaid
sequenceDiagram
    participant C as Controller
    participant G as GetNetworkPerformanceCommand
    participant F as FindEvaluatedTurnsCommand
    participant TS as TurnService
    participant R as TurnRepository
    participant S as SummarisePerformanceCommand
    C->>G: execute(range)
    G->>F: execute(no airport, range)
    Note over F: reject from after to (400)
    F->>TS: findByStatusArrivingBetween(COMPLETED, from, to)
    TS->>R: arrival-date index slice from…to
    R-->>F: completed turn rows, already evaluated
    Note over F: TurnEntityMapper → evaluated turns
    F-->>G: evaluated turns
    Note over G: group by airport (alphabetical)
    G->>S: summarise each airport
    Note over G: PerformanceResponseMapper (rounds to 1 dp)
    G-->>C: network response
```

`GET /api/airports/{airportCode}/performance?from&to`

```mermaid
sequenceDiagram
    participant C as Controller
    participant G as GetAirportPerformanceCommand
    participant SS as AirportSlaService
    participant F as FindEvaluatedTurnsCommand
    participant TS as TurnService
    participant S as SummarisePerformanceCommand
    C->>G: execute(airport, range)
    G->>SS: findByAirportCode(airport)
    Note over G: unknown airport → 404
    G->>F: execute(airport, range)
    F->>TS: findByStatusAtAirportArrivingBetween(COMPLETED, airport, from, to)
    TS-->>F: the airport's completed turn rows
    F-->>G: evaluated turns
    G->>S: summarise the airport
    Note over G: PerformanceResponseMapper (summary + every turn + operations)
    G-->>C: airport response
```

#### What changed

| | Implementation 1 | Implementation 2 |
| --- | --- | --- |
| Work per request | read, sort and rebuild every stored event | read only turns arriving in the range (an index slice), already evaluated |
| Work per ingest batch | store the rows | store the rows, then rebuild each touched flight's window |
| SLA evaluated | on every request | once, when the turn completes |
| Late or out-of-order events | handled, since everything is rebuilt each time | handled by re-projecting the window around them |
| Unfinished turns | dropped | stored as `IN_PROGRESS`, hidden from the API |

### Key decisions

- **No database, but shaped like one.** Moving to JPA only means replacing `dal/impl` with Spring Data repositories. Moving to Kafka or an HTTP feed only means adding a new `TurnEventSource` (or a listener calling `IngestTurnEventsCommand`).
- **Turn identity is airport + flight number + arrival.** Flight numbers are reused every day, so events are grouped by airport and flight and sorted chronologically. A new turn opens at each `aircraftArrival` and closes at its `aircraftDeparture`. Events that follow a departure without a new arrival cannot be attributed to a turn, and are dropped with a debug log. A turn that crosses midnight stays one turn and belongs to its arrival date.
- **Defensive reading of the legacy export.** Events arrive out of order and include 15 exact duplicates. Duplicates are dropped by `eventId` during ingestion. Flights at airports without an SLA are skipped with a warning. An operation missing its `STARTED` or `COMPLETED` event is omitted, but the turn is kept.
- **Local times are left local.** Each timestamp is already in its airport's local time and users expect to see it that way, so nothing is converted and dates are taken as they are.
- **Precision.** Minutes are measured to the second (`seconds / 60`) so the SLA verdict is never distorted by truncation. Averages and percentages are calculated unrounded and rounded half-up to one decimal place only in the response mappers.
- **`metSla`** is `totalTurnMinutes <= slaTargetMinutes`. A turn that takes exactly the target time counts as met.
