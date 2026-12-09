# P04–P12c Java Portfolio

This repository contains the Java project archive for practices P04 through P12c.

## Download the project

The repository stores the verified archive in small text segments under `.github/portfolio-archive/`. The CI workflow joins the segments, checks the archive SHA-256, extracts it, and publishes the reconstructed source as a GitHub Actions artifact named **P04-P12c-Java-Portfolio**.

Open **Actions → P04-P12c Java portfolio CI → latest run → Artifacts** and download the artifact after the workflow has completed. The artifact includes the source folder and the original `.tar.xz` archive.

## Included practices

- P04: SOLID refactoring, interfaces, characterization tests.
- P05: Rooms, Reservations, Payments and Notifications contexts.
- P06: Modular monolith, module contracts and architecture tests.
- P07: Spring Boot REST API and PostgreSQL.
- P08: Redis cache-aside and invalidation experiment.
- P09: Database concurrency protection and overlap constraint.
- P10: Bounded notification queue and backpressure.
- P11: Transactional idempotency keys and bounded retries.
- P12: PostgreSQL read replica and read-your-writes routing.
- P12b: Two-phase commit across hotel and payments databases.
- P12c: Transactional outbox, saga compensation and version vectors.

## Build and test

From the extracted `hotel-booking-P04-P12c-Java` folder:

```powershell
mvn -f P04/pom.xml test
mvn test
docker compose config --quiet
docker compose up -d db replica payments redis
```

The main API is configured for `http://localhost:5080`.

## Verification status

The initial CI run failed before any Maven test started because Maven caching was configured before the archive was extracted. The updated workflow restores and verifies the archive before running `setup-java`. Full Maven/JUnit and Docker-backed integration results must be read from the latest Actions run; they are not claimed as passing until GitHub reports success.
