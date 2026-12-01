# cars

Rental car inventory for TripForge: car offers, cars free per day, and car holds placed by `booking`.
Owned by the Shopping team. Java 21, Spring Boot 3.3.

## How it works

- **Catalog** (DocumentDB, database `cars`, collection `car_offers`): offers of a car category (`ECONOMY`,
  `COMPACT`, `MIDSIZE`, `SUV`, `VAN`, `PREMIUM`) from a rental company at a city, with `units` cars per day and
  a base `fare` per car per day in the city's currency.
- **Holds** (PostgreSQL, Flyway schema in `src/main/resources/db/migration`): a hold reserves cars for every day
  of a rental, `[pickupDate, dropoffDate)`. `inventory_days` keeps cars reserved per offer and day; those rows
  are locked while a hold is placed or freed. Cars free for a rental = `units` − the busiest day's reservations.
- A hold lasts `holds.ttl` (15 min) unless confirmed; a job every `holds.sweep-interval` expires stale holds.
- `booking.cancelled` (Kafka, consumer group `cars`): every active hold of the cancelled booking (matched on
  the event's `bookingId`) is released.
- Test data: on first start, when the collection is empty, the catalog is generated from `catalog.seed.*`
  (deterministic; offers spread evenly over the first `cities` cities).

## API

| Method | Path | Description |
|---|---|---|
| `GET` | `/items?city=NYC&pickupDate=2027-03-12&dropoffDate=2027-03-19[&category=SUV]&limit=50` | Offers with a car free every day of the rental (1–30 days), cheapest first |
| `GET` | `/items/{id}[?pickupDate=&dropoffDate=]` | One offer; with dates, its cars free for that rental |
| `POST` | `/holds` | `{"bookingId":"b-1","itemId":"CR00012","pickupDate":"2027-03-12","dropoffDate":"2027-03-19","cars":1}` (`cars` defaults to 1) → `201` hold; `409` if no car is free |
| `POST` | `/holds/{id}/confirm` | `HELD` → `CONFIRMED`; `409` if expired or released |
| `DELETE` | `/holds/{id}` | Releases the hold (idempotent) |

A car item: `id`, `company`, `city`, `category`, `model`, `passengers`, `fare` (per day), `currency`, and with
dates `pickupDate`, `dropoffDate`, `days`, `carsAvailable`. Errors are RFC 7807 problem details.

## Configuration

| Env / property | Meaning |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL for holds |
| `DB_USERNAME`, `DB_PASSWORD` | secret `tripforge/perf/cars/db` |
| `MONGO_URI` | DocumentDB URI without credentials (`tls=true&retryWrites=false`) |
| `MONGO_USERNAME`, `MONGO_PASSWORD` | secret `tripforge/perf/cars/mongo` (auth source `admin`) |
| `MONGO_TLS_CA_FILE` | the AWS CA bundle (`/certs/rds-ca.pem`) |
| `KAFKA_BOOTSTRAP` | set by the platform |
| `holds.ttl`, `holds.sweep-interval`, `holds.sweep-batch` | hold lifetime and expiry job |
| `catalog.seed.enabled`, `.cities`, `.offers`, `.random-seed` | test catalog (defaults 10 cities / 100 offers; perf 50 / 1,500) |

Actuator (port 8080): `health` (liveness/readiness), `info` (git commit), `env`, `prometheus`.
Logs are JSON on stdout with the trace ID from the OpenTelemetry agent.

## Build

```
mvn -B -ntp verify     # target/app.jar
```
Deployed with the platform's `tripforge-service` chart and `deploy/values.yaml` + `deploy/values-perf.yaml`.
