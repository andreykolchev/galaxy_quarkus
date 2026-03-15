# Galaxy Quarkus

Galaxy Quarkus is a small Star Wars-themed Quarkus modular monolith that demonstrates a request/response saga inside one JVM.

The application exposes one HTTP endpoint, starts an in-memory saga, uses MicroProfile Reactive Messaging channels to coordinate module work, and returns the final access decision to the caller. Quarkus CDI provides module wiring, and request/message handlers run on virtual threads where annotated.

## Current Architecture

```text
galaxy
├── app        Quarkus runtime module and application configuration
├── core       Shared records, Synchronizer, and utility classes
├── joda       REST controller and saga orchestrator
├── jedi       Jedi rank lookup module
└── holocron   Holocron access-level lookup module
```

### Modules

| Module | Responsibility |
| --- | --- |
| `app` | Assembles the Quarkus application, depends on all feature modules, configures container image metadata, and logs a startup banner. |
| `core` | Contains shared message records in `Messages`, the blocking request/async event bridge `Synchronizer`, and date/wait utilities. |
| `joda` | Owns `POST /joda/access`, starts sagas, sends commands, receives responses, and emits the final `ForceAccessDecisionEvent`. |
| `jedi` | Consumes `jedi-commands` and returns Jedi ranks on `jedi-responses`. |
| `holocron` | Consumes `holocron-commands` and returns allowed rank sets on `holocron-responses`. |

## Runtime Flow

1. `JodaController` receives `POST /joda/access`.
2. The controller creates a `sagaId` and calls `JodaSagaOrchestrator.startSaga`.
3. `JodaSagaOrchestrator` sends `CheckJediRankCommand` to `jedi-commands`.
4. `JediService` looks up the rank and emits `JediRankEvent` to `jedi-responses`.
5. `JodaSagaOrchestrator` receives the rank, then sends `CheckHolocronAccessLevelCommand` to `holocron-commands`.
6. `HolocronService` looks up allowed ranks and emits `HolocronAccessLevelEvent` to `holocron-responses`.
7. `JodaSagaOrchestrator` checks whether the Jedi rank is allowed, emits `ForceAccessDecisionEvent` to `joda-decisions`, and removes the saga state.
8. `JodaController` receives the decision and completes the waiting HTTP response through `Synchronizer`.

All messaging channels are in-memory by default. There is no external broker configuration in the current implementation.

## Requirements

- JDK 23
- Maven 3.9 or newer
- Docker, only if building container images

The Maven parent currently uses Quarkus `3.32.3`, Lombok `1.18.36`, JUnit Jupiter `5.10.2`, and Mockito `5.20.0`.

## Run Locally

From the repository root:

```bash
mvn quarkus:dev -pl app -am
```

The service starts on the default Quarkus port:

```text
http://localhost:8080
```

## API

### Check Holocron Access

```http
POST /joda/access
Content-Type: application/json
```

Request body:

```json
{
  "jediId": "obiwan",
  "holocronId": "sith_artifacts"
}
```

Example curl:

```bash
curl -X POST "http://localhost:8080/joda/access" \
  -H "Content-Type: application/json" \
  -d '{"jediId":"obiwan","holocronId":"sith_artifacts"}'
```

Example response:

```json
{
  "sagaId": "2f97ec71-0cae-42c4-9a42-70e0f0fa9f9a",
  "jediId": "obiwan",
  "holocronId": "sith_artifacts",
  "rank": "MASTER",
  "accessLevels": [
    "MASTER"
  ],
  "granted": true
}
```

## Seed Data

Jedi ranks are hard-coded in `JediService`:

| `jediId` | Rank |
| --- | --- |
| `anakin` | `KNIGHT` |
| `obiwan` | `MASTER` |
| `ahsoka` | `PADAWAN` |
| anything else | `YOUNGLING` |

Holocron access rules are hard-coded in `HolocronService`:

| `holocronId` | Allowed ranks |
| --- | --- |
| `sith_artifacts` | `MASTER` |
| `jedi_archives` | `PADAWAN`, `KNIGHT`, `MASTER` |
| `youngling_lessons` | `YOUNGLING`, `PADAWAN` |
| anything else | none |

## Build and Test

Run tests:

```bash
mvn test
```

Package the application:

```bash
mvn clean package
```

Run the packaged application:

```bash
java -jar app/target/quarkus-app/quarkus-run.jar
```

## Container Image

Container image metadata is configured in `app/src/main/resources/application.properties`:

```properties
quarkus.container-image.group=galaxy
quarkus.container-image.name=starwars-galaxy
quarkus.container-image.tag=1.0.0
```

To build the image during packaging, enable Quarkus container image build:

```bash
mvn clean package -Dquarkus.container-image.build=true
```

## Developer Notes

- `Synchronizer` bridges the asynchronous saga decision back to the synchronous HTTP response and has a default timeout of 30 seconds.
- `@RunOnVirtualThread` is used on the REST handler and message handlers that can block.
- `_doc/test.http` and `_doc/test.sh` contain ready-to-run request examples.
- `LoadTester` is an optional local utility that ramps requests from 100 to 1000 RPS against `http://localhost:8080/joda/access` and attaches to the packaged app JVM for CPU and heap metrics.
