# audit-service

Append-only, hash-chained audit log with verify, CSV export and counts. Part of the self service portal. Runs on port 8084.

The UI never calls this service directly: every call comes through the BFF
(`self-service-portal`). Entries arrive as events on the Kafka topic `portal.audit` (from every service and the BFF); redelivered
events are dropped by `eventId`. The request service reads `GET /internal/audit?requestId=` through the BFF.
Needs Kafka: `KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`).

## Build and run

Needs Java 21 and Maven, and the shared library installed first:

```
(cd ../portal-common && mvn install)
mvn spring-boot:run
```

Docker image (needs `../portal-common` as a build context):

```
docker build --build-context portal-common=../portal-common -t ssp-audit-service .
```

To run the whole portal locally, use `docker compose up --build -d` in `../self-service-portal`.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_USER` / `DB_PASSWORD` | `portal` | PostgreSQL credentials |
| `DEMO_DATA_ENABLED` | `false` | Seed sample request lifecycle audit entries when the database is empty |
