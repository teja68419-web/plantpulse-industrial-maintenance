# PlantPulse — Smart Industrial Equipment Monitoring & Predictive Maintenance System

A local, interview-ready academic prototype for monitoring industrial assets. The simulated fleet comprises a drive motor, cooling pump, air compressor and conveyor drive. No real equipment is connected. The application is not designed for production industrial control or safety decisions.

## 1. Run in IntelliJ IDEA on Windows (recommended)

Requirements: JDK 21 or compatible newer JDK (the Maven build targets Java 21), IntelliJ IDEA, internet for first-time Maven dependency downloads. Python 3.10+ is recommended for the separate prediction service. MySQL is optional at first.

1. Extract the ZIP. Open the **industrial-maintenance** folder itself in IntelliJ IDEA (the folder containing `pom.xml`). Do not open only `src`.
2. If prompted, select **Open as Project**, **Trust Project** and **Load Maven Changes**. Set Project SDK under File > Project Structure > Project to your JDK. JDK 21 is the baseline; if you use JDK 25, ensure the IDE supports it. Wait for dependency import to complete.
3. Double-click `start-python.bat` (or open a terminal in the project folder and run `py -3 python/risk_service.py`). Leave that terminal running. Python is optional: without it the Java engine calculates the same risk score automatically, and the dashboard labels the engine accurately.
4. Open `src/main/java/com/industrial/monitor/EquipmentMonitorApplication.java` and click the green Run triangle beside `main`. No Maven installation in Windows PATH is needed when IntelliJ uses its bundled Maven. The default database profile is `h2`; no additional configuration is needed.
5. When the log says `Started EquipmentMonitorApplication`, open **http://localhost:8080** in your browser. If localhost resolves incorrectly, use **http://127.0.0.1:8080**. Four assets and 60 initial simulated readings per asset are seeded on first launch. The dashboard updates every 5 seconds. Stop the server using IntelliJ's Stop button and Python with Ctrl+C.

Alternative (Maven installed in PATH): run `run-backend.bat` or `mvn spring-boot:run`. Use `mvn test` for the Spring Boot and JUnit tests. To package a JAR, run `mvn clean package`, then `java -jar target/equipment-monitor-2.0.0.jar` from the project folder.

## 2. Use MySQL for the interview

Start MySQL Server 8.x and execute the following in MySQL Workbench using an administrative account. Replace the example password with your own. Do not commit real credentials.

```sql
CREATE DATABASE IF NOT EXISTS equipment_monitor CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'plantpulse'@'localhost' IDENTIFIED BY 'replace-with-your-password';
GRANT ALL PRIVILEGES ON equipment_monitor.* TO 'plantpulse'@'localhost';
```

In IntelliJ, open Run > Edit Configurations and select EquipmentMonitorApplication. Set environment variables (in the environment variable editor):

- `SPRING_PROFILES_ACTIVE=mysql`
- `DB_URL=jdbc:mysql://localhost:3306/equipment_monitor`
- `DB_USER=plantpulse`
- `DB_PASSWORD=` your chosen password

Restart the Java application. Hibernate creates or updates the demo tables: `equipment_assets`, `sensor_readings`, and `equipment_alerts`. The dashboard is identical to the H2 version. H2 and MySQL are separate data stores. To inspect the MySQL data:

```sql
USE equipment_monitor;
SELECT * FROM equipment_assets;
SELECT * FROM sensor_readings ORDER BY recorded_at DESC LIMIT 10;
SELECT * FROM equipment_alerts ORDER BY opened_at DESC LIMIT 10;
```

The H2 default stores data in `data/equipment-monitor.mv.db` relative to the working directory, preserving data between runs. If you need a fresh H2 demo, stop the application before deleting the `data` folder (this deletes the stored demo history).

## 3. Five-minute interview demonstration

1. Show the four equipment cards, their latest temperature, voltage and vibration, and the summary counts. Select any machine and switch the metric dropdown. The charts use Chart.js when the CDN is reachable and a local canvas chart renderer otherwise.
2. In **Fault simulation lab**, select High vibration and click Inject fault. The selected machine should change to CRITICAL and the Alert center should show excessive vibration. The fault lasts for the next five scheduled readings (approximately 25 seconds, plus one initial immediate reading); normal operation usually resumes on the next reading. Rare automatic simulated faults can also occur.
3. Click Acknowledge while the fault is active. Acknowledgement does not clear the fault. The alert resolves automatically when the next reading is within normal limits. Click Show history to see its final state.
4. Show Maintenance risk and its dominant sensor driver. The risk changes according to recent readings. When Python is running, the dashboard should display Python engine. Risk is a heuristic score from 0–100, not a probability of failure. It can lag an immediate alert because it uses historical data.
5. Export a CSV. Show the database records and one REST API in Postman. Pause simulation if you want deterministic manual data ingestion.

## 4. Architecture

```text
Browser (HTML/CSS/JS, Chart.js or offline canvas)
            | REST / JSON (polling every 5 seconds)
            v
Spring Boot REST controller --> MonitorService --> Spring Data JPA
                                |                    |
       Scheduled simulator ---->+              H2 or MySQL
                                |
                                +--> Threshold evaluator + alert lifecycle
RiskService --> history from MonitorService --> Python HTTP risk scorer
                                           \--> Java fallback if unavailable
```

- **Controller:** routes REST requests and returns JSON.
- **Service:** simulates readings, validates manual input, computes severity, opens/updates/resolves alerts and coordinates database transactions. Synchronized write methods serialize local writes through transaction commit.
- **Repository:** JPA data access, indexed machine/time queries and bounded history.
- **Database:** stores four equipment records, time-series readings and alert state. The demo equipment registry is seeded from fixed machine definitions. Historical readings and resolved alerts older than seven days are pruned hourly.
- **Risk service:** sends the latest 30 samples to a local Python service using HTTP. A Java implementation gives the same deterministic result if Python is unavailable. At least 10 samples are required. No external AI API or paid service is used.
- **UI:** responsive dashboard, equipment selection, status counters, metric charts, fault injection, active/history alerts, acknowledgement and CSV export.

## 5. API reference (base http://localhost:8080/api)

| Method | Path | Description |
|---|---|---|
| GET | `/dashboard` | Current status of fleet and active alerts |
| GET | `/equipment/MTR-01/history?limit=60` | Oldest-to-newest readings, maximum 720 |
| GET | `/equipment/MTR-01/risk` | Historical risk score and engine |
| GET | `/alerts?limit=100` | Alert history, maximum 500 |
| POST | `/simulation?running=false` | Pause simulation (true resumes) |
| POST | `/equipment/MTR-01/fault?metric=VIBRATION` | Temporary fault while simulation runs |
| POST | `/equipment/MTR-01/readings` | Manually ingest validated JSON while paused |
| POST | `/alerts/{id}/acknowledge` | Acknowledge an open alert |

Other equipment codes: `PMP-02`, `CMP-03`, `CNV-04`. Fault metric values: `TEMPERATURE`, `VOLTAGE`, `VIBRATION`. Unknown codes return HTTP 404. Invalid data returns 400. Invalid operations (such as manual ingestion while the simulator is running) return 409. Python health endpoint: http://127.0.0.1:8001/health.

Example Windows PowerShell commands (paste each separately):

```powershell
Invoke-RestMethod http://localhost:8080/api/dashboard
Invoke-RestMethod -Method Post 'http://localhost:8080/api/simulation?running=false'
Invoke-RestMethod -Method Post http://localhost:8080/api/equipment/MTR-01/readings -ContentType 'application/json' -Body '{"temperature":92,"voltage":400,"vibration":8}'
Invoke-RestMethod http://localhost:8080/api/equipment/MTR-01/risk
Invoke-RestMethod -Method Post http://localhost:8080/api/equipment/MTR-01/readings -ContentType 'application/json' -Body '{"temperature":49,"voltage":400,"vibration":2}'
Invoke-RestMethod -Method Post 'http://localhost:8080/api/simulation?running=true'
```

## 6. Demo thresholds and risk scoring

| Metric | Warning | Critical |
|---|---|---|
| Temperature | ≥ 70 °C | ≥ 85 °C |
| Vibration | ≥ 4.5 mm/s | ≥ 7 mm/s |
| Voltage | ≥ 10% from nominal | ≥ 15% from nominal |

These are illustrative, not manufacturer-approved limits. Highest sensor severity determines machine status. One open alert per machine and metric is maintained in a single application instance; an escalation resets acknowledgement. A new alert is created after a resolved condition recurs.

Risk algorithm: normalize each metric by its warning threshold (voltage uses absolute percentage deviation). For each of the three metrics, calculate `30 × mean(normalized values) + 30 × mean(last 5 values) + 25 × max(0, last 5 mean - first 5 mean) + 15 × fraction at or above warning`. Use the maximum of the three scores, clamp to 0–100 and round. LOW < 50, MEDIUM 50–74, HIGH ≥ 75. This is an explainable trend-based screening heuristic, not a trained ML model, remaining useful life model or certified predictive system.

## 7. Verification and limitations

- Python unit tests: `cd python` then `python -m unittest -v`.
- Java risk model: standalone JDK 21 smoke checks passed for stable, rising and insufficient history.
- JavaScript: `node --check src/main/resources/static/app.js` passed.
- Included Spring Boot integration and threshold tests: run `mvn test` on your computer. Maven and Spring Boot dependencies were unavailable in the creation environment, so the complete backend build, browser-to-backend integration and MySQL execution were not verified there. Do not claim a fully tested production system until you run the checks locally.
- The application is bound to loopback only, with no login or access control; do not expose it publicly. Notifications are in-app alerts, not email/SMS. Chart.js is loaded from a pinned CDN URL; offline fallback is native canvas. No actual sensor hardware or trained model is included.

## 8. Troubleshooting

- **pom.xml not found:** open the extracted `industrial-maintenance` folder directly; verify `pom.xml` is visible. Do not run inside `src`.
- **Maven not recognized:** use IntelliJ's bundled Maven. In Settings > Build, Execution, Deployment > Build Tools > Maven, select bundled Maven; reload project.
- **Java version error:** check `java -version` and IntelliJ's Project SDK and Maven runner JDK. Use JDK 21 as the baseline. Maven must be able to download dependencies on the first run.
- **Port 8080 occupied:** add `SERVER_PORT=8081` to your run configuration and use http://localhost:8081. The UI uses relative API paths.
- **Python engine says Java fallback:** start Python; open http://127.0.0.1:8001/health, then wait for the next dashboard poll. If another process is using port 8001, stop it or change both the Python port and `RISK_URL`.
- **MySQL access denied:** verify username/password, privileges and active profile. Use H2 for the initial demo if necessary.
- **Chart.js blocked:** local canvas rendering automatically remains available.

See `INTERVIEW.md` for technical questions and a truthful resume entry.
## 9. Live Demo

[Open PlantPulse Live Dashboard](https://plantpulse-industrial-maintenance-production.up.railway.app)

- Cloud Platform: Railway
- Backend: Java Spring Boot
- Risk Engine: Python
- Database: MySQL
- Deployment: Docker
- Public Access: Read-only

Note: Uses simulated sensor data. Availability depends on hosting credits.
