# P04–P12c Java Portfolio

This repository now includes the complete source archive for the Advanced Software Design & Architecture practices P04–P12c.

## Download and extract

Download **P04-P12c-Java.tar.xz** from the repository root. On Windows PowerShell or a terminal with bsdtar/7-Zip available:

```powershell
tar -xf .\P04-P12c-Java.tar.xz
```

This extracts the `hotel-booking-P04-P12c-Java/` project folder.

## Included practices

- P04: SOLID refactoring, interfaces, 8 characterization tests.
- P05: Rooms, Reservations, Payments and Notifications contexts.
- P06: Modular monolith, module contracts and ArchUnit boundary tests.
- P07: Spring Boot REST API and PostgreSQL.
- P08: Redis cache-aside and invalidation experiment.
- P09: Database concurrency protection and overlap constraint.
- P10: Bounded notification queue and backpressure.
- P11: Transactional idempotency keys and bounded retries.
- P12: PostgreSQL read replica and read-your-writes routing.
- P12b: Two-phase commit across hotel and payments databases.
- P12c: Transactional outbox, saga compensation and version vectors.

## Build and test

Inside the extracted folder:

```powershell
mvn -f P04/pom.xml test
mvn test
docker compose config --quiet
docker compose up -d db replica payments redis
```

The main application listens on `http://localhost:5080`.

**Verification boundary:** P04 production Java sources and its normal/race demo were compiled and run with Java 21. The full Maven/JUnit suite and Docker-backed PostgreSQL/Redis integration were not run in the assembly environment because Maven and Docker were unavailable there. The GitHub Actions workflow in `.github/workflows/portfolio-ci.yml` runs the available build/test checks after this push.
