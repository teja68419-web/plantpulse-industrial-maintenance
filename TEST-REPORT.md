# Verification report

| Check | Result |
|---|---|
| Python risk scoring unit tests (4) | PASS |
| Python HTTP health and prediction requests | PASS (local service) |
| Java 21 standalone risk model compilation and smoke tests | PASS |
| Frontend JavaScript syntax (`node --check`) | PASS |
| Maven POM XML parsing | PASS |
| Full Spring Boot compile, JUnit and H2 integration tests | NOT RUN — Maven and dependencies unavailable in the build environment |
| MySQL integration | NOT RUN — no MySQL server available |
| Browser interaction tests | NOT RUN — browser navigation blocked in the build environment |
| Chart.js online renderer | NOT RUN — external network unavailable |

Run `mvn test` using IntelliJ Maven before the interview, then follow the five-minute demonstration in README.md. The project is a source-code deliverable, not a precompiled executable or a verified production system.
