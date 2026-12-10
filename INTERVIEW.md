# Interview preparation — PlantPulse

## 60-second explanation

PlantPulse is an industrial equipment monitoring prototype that simulates temperature, voltage and vibration for four machines. Java Spring Boot generates readings every five seconds, stores them through Spring Data JPA, and checks threshold rules to identify abnormal conditions. The browser dashboard polls REST endpoints for current status, charts and alerts. I also implemented an explainable predictive maintenance score using recent sensor history, which is calculated by a Python service with a Java fallback. Operators can inject a simulated fault, acknowledge the resulting alert, and review historical readings. The project demonstrates how backend software, databases and real-time dashboards work together in an industrial monitoring application.

Use the first-person explanation only after you run and understand the project. Do not claim real sensor hardware, trained ML, production deployment, or verified performance metrics.

## Likely technical questions

| Question | Answer to understand |
|---|---|
| Why Spring Boot? | Auto-configuration, embedded HTTP server, dependency injection and straightforward REST API development. |
| How does the application receive sensor readings? | A scheduled Java component generates simulated samples; a separate POST endpoint accepts manual JSON while simulation is paused. |
| Is this WebSocket real time? | No. It uses near-real-time HTTP polling and a five-second sampling interval. Polling is sufficient for a small demo but WebSockets/SSE could improve push latency at scale. |
| How are alerts created? | The threshold evaluator returns warning/critical breaches for each metric. The service maintains active alerts and resolves them when values normalize. |
| Difference between acknowledge and resolve? | Acknowledge records operator review. Resolve records that the abnormal condition has ended. |
| Why MySQL and H2? | MySQL is the intended relational database for the demo; H2 provides zero-setup local persistence using the same JPA entities. |
| Why an index on machine and time? | The dashboard frequently retrieves the latest and recent historical readings by machine. The composite index supports those query patterns. |
| What is predictive maintenance? | Identifying potential maintenance needs from condition trends. Here it is a simple heuristic, not a trained failure prediction model. |
| What is the difference between fault detection and risk scoring? | Fault detection evaluates a current sample; risk scoring uses a historical window with mean, recent mean, trend and warning frequency. |
| Why Python if Java can do the same calculation? | To demonstrate a separate analytics service and language interoperability. The Java fallback maintains local availability if Python is down. |
| How do you avoid duplicate open alerts? | Serialize local write operations through the transaction commit and update the existing machine/metric alert. In a multi-instance production system, enforce uniqueness and concurrency control in the database. |
| What if the database fails? | Requests can fail; the UI shows a connection error and retries. Production would need health checks, telemetry, retry/backoff and durable queues. |
| How would you connect actual sensors? | An authenticated ingestion gateway could accept readings from a protocol such as MQTT, validate and timestamp them, and persist them. Actual hardware integration is outside this project. |
| How would you scale it? | Use message ingestion, batch persistence, streaming/push notifications, a time-series database or partitioned tables, proper auth and observability. |
| How did you test it? | Python unit tests, Java risk smoke checks and JS syntax validation were executed. Spring integration tests are included; run them locally before describing their results. |

## Resume entry (after completing local verification)

**Smart Industrial Equipment Monitoring & Predictive Maintenance System**  
*Java, Spring Boot, Python, MySQL, HTML, CSS, JavaScript, Chart.js*

- Developed a full-stack industrial monitoring prototype for four simulated assets, capturing temperature, voltage and vibration readings through Spring Boot REST APIs and scheduled data generation.
- Implemented relational data persistence and historical telemetry queries using Spring Data JPA and MySQL, with an embedded H2 development profile.
- Built a responsive dashboard with interactive sensor charts, threshold-based fault alerts, acknowledgement, alert history and CSV export.
- Implemented an explainable historical trend-based maintenance risk score in Python, with a Java fallback for analytics service unavailability.

Only list MySQL after configuring and testing it; only list Chart.js after verifying the Chart.js renderer works in your browser. Mention simulated readings and heuristic scoring in interviews.
