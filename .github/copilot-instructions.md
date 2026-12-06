# Repository guidance

## Repository shape

This repository contains two independent Spring Boot Maven applications:

- `bistro/` is the main reservation application and modular monolith.
- `notifications-service/` is a separate notification consumer that sends email.

There is no root Maven project. Run each application's Maven commands from its
own directory and use the Maven Wrapper checked into that directory. Both
applications target Java 25 and Spring Boot 4.2.0.

## Build, run, and test

From `bistro/`:

```bash
docker compose up -d
./mvnw verify
./mvnw spring-boot:run
./mvnw -Dtest=CreateReservationHttpTest test
./mvnw -Dtest=CreateReservationHttpTest#resolvesAndStoresBothResultsWithDifferentCodes test
```

The main application's development profile uses H2 and listens on port 8080.
The production profile uses PostgreSQL, Flyway, and the Compose database:

```bash
cd bistro
export SPRING_PROFILES_ACTIVE=prod
export POSTGRES_URL=jdbc:postgresql://localhost:55432/bistro
export POSTGRES_USER=bistro
export POSTGRES_PASSWORD=local_bistro
./mvnw spring-boot:run
```

The integration and migration tests use Testcontainers unless
`BISTRO_TEST_DATABASE_URL`, `BISTRO_TEST_DATABASE_USERNAME`, and
`BISTRO_TEST_DATABASE_PASSWORD` point to an external database. Docker must be
available for the default Testcontainers path. Useful targeted tests include
`./mvnw -Dtest=ReservationMigrationTest test` and
`./mvnw -Dtest=ModularityTests#verifiesModuleBoundaries test`.

From `notifications-service/`:

```bash
./mvnw verify
./mvnw -Dtest=NotificationsServiceApplicationTests test
./mvnw spring-boot:run
```

The notification service uses the `dev` profile by default, listens on port
8081, connects to Kafka at `localhost:9092`, and sends mail through Mailpit at
`localhost:1025`. No separate lint tool or lint Maven goal is configured.

`bistro/docker-compose.yml` provides PostgreSQL on `localhost:55432`, Kafka on
`localhost:9092`, Kafka UI on `localhost:8081`, pgAdmin on `localhost:8082`,
and Mailpit SMTP/UI on ports `1025`/`8025`.

## Architecture and event flow

`bistro` is a Spring Modulith modular monolith deployed as one executable JAR.
Its main modules are:

- `com.bistro.reservations`: HTTP controllers/DTOs, reservation persistence,
  status transitions, and orchestration.
- `com.bistro.tables`: dining-table catalog, pessimistic locking, and assignment.
- `com.bistro.shared`: cross-cutting infrastructure such as Kafka topic setup and
  failed-event handling.

Creating a reservation through `POST /api/v1/reservations` persists a pending
reservation and publishes an application event. The tables module consumes it,
selects and locks a suitable table, then emits either `TableAssigned` or
`TableUnavailable`. Reservation listeners persist the final status and emit
confirmation, rejection, or cancellation events. Spring Modulith handles the
in-process module event flow and the configured event/Kafka infrastructure
externalizes the notification events.

`notifications-service` is not part of the modular monolith. It consumes the
Kafka topics `reservation-confirmed-v2`, `reservation-rejected`, and
`reservation-cancelled`, maps the event payloads to its local event records, and
uses `JavaMailSender` to send email. Its listener includes error handling for
retryable and permanently rejected mail.

## Code conventions and invariants

- Within each `bistro` module, keep package responsibilities exactly in
  `controller`, `service`, `repository`, and `model`. Do not add alternate
  `domain`, `application`, `api`, or `infrastructure` layers.
- Keep HTTP contracts under `/api/v1/`, use request/response DTO records, and
  never expose JPA entities directly. Use MapStruct for entity/DTO mapping.
- Put Bean Validation constraints on request DTOs and activate them with
  `@Valid`. API errors are handled centrally by `com.bistro.ApiExceptionHandler`
  with RFC 7807 `ProblemDetail`; client-facing messages are Spanish.
- Code identifiers are English. Comments, logs, exception messages, validation
  messages, and client-facing text are Spanish.
- For volatile cross-module dependencies, publish an interface from the
  provider's `service` package and keep its implementation package-private.
  `com.bistro.tables.service.TableCatalog` and
  `DatabaseTableCatalog` are the reference pattern.
- Table assignment is transaction-sensitive: candidates are ordered by
  capacity, rows are locked with JPA/Spring Data pessimistic locking, and
  availability must be checked again after locking. Preserve `READ_COMMITTED`
  behavior and idempotent processed-event handling.
- Reservation times are local `LocalDateTime` values at exact minute precision
  (`YYYY-MM-DDTHH:mm`) with no offset. `partySize` is an integer from 1 through
  12. The custom JSON configuration intentionally rejects seconds, offsets,
  trailing JSON, and incompatible JSON types.
- Schema changes go in a new Flyway migration under
  `bistro/src/main/resources/db/migration`; do not edit existing migrations.
  When upgrading an existing database through V4, set
  `BISTRO_LEGACY_RESERVATION_ZONE` to the restaurant's actual historical zone
  before startup. The default is `America/Bogota`.
- Kafka topics and serializers are configured in
  `bistro/src/main/java/com/bistro/shared/config/KafkaTopicConfig.java` and
  `application.yaml`. Add the corresponding topic configuration when adding a
  new externally published event.
- Read the feature documents under
  `bistro/specs/001-reservation-lifecycle/` for reservation behavior and
  `bistro/.specify/memory/constitution.md` for governing design rules.
- Commit subjects follow `clase-NN-slug`, where `NN` is a two-digit class
  number. Update `bistro/README.md` whenever local startup requirements or
  commands change.

