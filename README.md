# Bistro - ejemplo multirepo

Workspace con dos aplicaciones Spring Boot independientes que implementan el
flujo de reservas de un restaurante:

- **`bistro/`**: API principal de reservas y catálogo de mesas. Es un monolito
  modular empaquetado como un único JAR.
- **`notifications-service/`**: consumidor Kafka independiente que envía por
  email las confirmaciones, rechazos y cancelaciones de reservas.

Ambos proyectos usan Java 25, Spring Boot 4.2.0 y Maven Wrapper. No existe un
proyecto Maven agregado en la raíz; los comandos deben ejecutarse dentro del
proyecto correspondiente.

## Arquitectura

La API `bistro` expone los casos de uso HTTP bajo `/api/v1/`:

- `POST /api/v1/reservations`: crea una reserva.
- `GET /api/v1/reservations/{reservationCode}`: consulta su estado.
- `POST /api/v1/reservations/{reservationId}/cancel`: cancela una reserva.

La creación publica un evento de solicitud de mesa. El módulo `tables` busca y
bloquea una mesa disponible, y el módulo `reservations` persiste el resultado
como `CONFIRMED` o `REJECTED`. Los eventos finales se publican en Kafka para que
`notifications-service` envíe el correo correspondiente.

Los módulos principales de `bistro` son:

- `reservations`: HTTP, reservas, estados y orquestación.
- `tables`: catálogo, selección y bloqueo pesimista de mesas.
- `shared`: configuración Kafka e infraestructura compartida.

`notifications-service` consume los topics:

- `reservation-confirmed-v2`
- `reservation-rejected`
- `reservation-cancelled`

Los errores de consumo se gestionan mediante Dead Letter Topics y existen
endpoints/servicios para reprocesar mensajes fallidos.

## Requisitos

- JDK 25
- Docker y Docker Compose
- PostgreSQL 17 para el perfil de producción y las migraciones
- Maven no es necesario: cada proyecto incluye su propio Maven Wrapper

## Arranque local completo

Desde la raíz:

```bash
cd bistro
docker compose up -d
```

Compose inicia:

| Servicio | Dirección |
| --- | --- |
| PostgreSQL | `localhost:55432` |
| Kafka | `localhost:9092` |
| Kafka UI | <http://localhost:8081> |
| pgAdmin | <http://localhost:8082> |
| Mailpit | <http://localhost:8025> |
| SMTP de Mailpit | `localhost:1025` |

### API de reservas en desarrollo

El perfil `dev` usa H2 en memoria, por lo que puede iniciarse sin configurar
PostgreSQL:

```bash
cd bistro
./mvnw spring-boot:run
```

La API queda disponible en <http://localhost:8080>.

Para ejecutar contra PostgreSQL y aplicar las migraciones Flyway:

```bash
cd bistro
export SPRING_PROFILES_ACTIVE=prod
export POSTGRES_URL=jdbc:postgresql://localhost:55432/bistro
export POSTGRES_USER=bistro
export POSTGRES_PASSWORD=local_bistro
./mvnw spring-boot:run
```

Al actualizar una base existente desde la migración V3, configura
`BISTRO_LEGACY_RESERVATION_ZONE` con la zona IANA histórica correcta antes de
arrancar la aplicación. Si no se define, se usa `America/Bogota`.

### Servicio de notificaciones

Con Kafka y Mailpit activos:

```bash
cd notifications-service
./mvnw spring-boot:run
```

El servicio escucha en el puerto `8081`, consume Kafka en
`localhost:9092` y envía el correo SMTP a `localhost:1025`.

## Pruebas y compilación

### `bistro`

```bash
cd bistro
./mvnw verify
./mvnw -Dtest=CreateReservationHttpTest test
./mvnw -Dtest=CreateReservationHttpTest#resolvesAndStoresBothResultsWithDifferentCodes test
./mvnw -Dtest=ReservationMigrationTest test
./mvnw -Dtest=ModularityTests#verifiesModuleBoundaries test
```

Las pruebas de integración usan Testcontainers por defecto y requieren Docker.
También pueden usar una base externa mediante
`BISTRO_TEST_DATABASE_URL`, `BISTRO_TEST_DATABASE_USERNAME` y
`BISTRO_TEST_DATABASE_PASSWORD`.

### `notifications-service`

```bash
cd notifications-service
./mvnw verify
./mvnw -Dtest=NotificationsServiceApplicationTests test
```

No hay un comando de lint separado configurado en ninguno de los dos
proyectos.

## Contrato de reservas

Las solicitudes de creación deben incluir:

```json
{
  "customerName": "Ana",
  "customerEmail": "ana@example.com",
  "reservationTime": "2030-06-12T19:00",
  "partySize": 4
}
```

`reservationTime` representa la hora local del restaurante con precisión de
minuto y no acepta segundos, fracciones ni desplazamientos horarios.
`partySize` debe ser un entero entre 1 y 12. Los mensajes de error de la API
están en español y usan `ProblemDetail`.

## Persistencia y cambios de esquema

Las migraciones Flyway de `bistro` se encuentran en:

```text
bistro/src/main/resources/db/migration/
```

Los cambios de esquema deben añadirse como nuevas migraciones; no se deben
editar las migraciones ya aplicadas.

## Documentación adicional

- Guía de arranque específica de la API: [`bistro/README.md`](bistro/README.md)
- Especificación de la funcionalidad: [`bistro/specs/001-reservation-lifecycle/spec.md`](bistro/specs/001-reservation-lifecycle/spec.md)
- Contrato OpenAPI: [`bistro/specs/001-reservation-lifecycle/contracts/openapi.yaml`](bistro/specs/001-reservation-lifecycle/contracts/openapi.yaml)
- Reglas de diseño: [`bistro/.specify/memory/constitution.md`](bistro/.specify/memory/constitution.md)
- Instrucciones para Copilot: [`.github/copilot-instructions.md`](.github/copilot-instructions.md)

