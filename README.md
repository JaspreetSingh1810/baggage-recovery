# Baggage recovery

When a checked bag misses its connecting flight, an AI agent proposes a recovery plan (next valid flight,
delivery option, passenger message). A duty manager approves or rejects it; only then is the bag rebooked.

```
scanners ──► bag-scans ─┐                       ┌──────────────── recovery-service :8082 ────────────────┐
flight ops ► flight-events ─► tracking-service :8081 ─► bag-misconnected ─► open case ─► agent (Ollama) ─► plan
                         │  flights, bags, scans                            │   tools call tracking over REST   │
                         └◄────────── POST /bags/{tag}/rebook ◄──────────── approve (duty manager) ◄──────────┘
```

| Service | Owns | Talks to |
| --- | --- | --- |
| tracking-service | flights, passengers, bags, legs, scans (database `tracking`) | consumes bag-scans and flight-events, publishes bag-misconnected |
| recovery-service | cases, plans, notifications outbox, agent audit log (database `recovery`) | consumes bag-misconnected, calls tracking-service REST and Ollama |

Each service has its own database, so neither can read the other's tables. The passenger's address
never leaves tracking-service: recovery-service only learns `hasHomeAddress`.

## What it shows

- Two Spring Boot microservices with a database per service, Kafka events and a REST call between them
- JPA entities with `@Version` optimistic locking: two managers approving at once get a 409, not a double rebook
- An idempotent rebook endpoint, so the approve call can be retried safely
- Resilience4j retry and circuit breaker around tracking-service and Ollama (retry only on connect errors,
  never on a slow model reply)
- Flyway migrations; demo data loaded only in the `demo` profile
- Actuator liveness and readiness probes, Prometheus metrics, trace ids carried across Kafka and REST
- Kubernetes manifests for kind with probes, resource limits, ConfigMap and Secret

## Run it locally

```powershell
docker compose up -d
```

```powershell
ollama pull qwen3:8b
```

Run `TrackingApplication` and `RecoveryApplication` from IntelliJ, or in two terminals:

```powershell
.\mvnw.cmd -pl tracking-service spring-boot:run
```

```powershell
.\mvnw.cmd -pl recovery-service spring-boot:run
```

Make flight EK201 depart. Bag 0176123456 never got a LOADED scan, so it misconnects:

```powershell
curl.exe -X POST http://localhost:8081/simulate/flights/EK201/depart
```

The agent runs in recovery-service (a few minutes on a CPU). Then:

```powershell
curl.exe http://localhost:8082/cases
```

```powershell
curl.exe http://localhost:8082/cases/1
```

```powershell
curl.exe -X POST http://localhost:8082/cases/1/approve -H "Content-Type: application/json" -d '{\"by\":\"duty.manager\",\"note\":\"ok\"}'
```

```powershell
curl.exe http://localhost:8081/bags/0176123456
```

A good plan picks EK205: EK203 leaves too soon for the 45-minute transfer, AI101 is cancelled.
`GET /agent-runs/{id}` on 8082 shows every tool call the agent made.

## Monitoring

- Prometheus: http://localhost:9090 (scrapes both services)
- Grafana: http://localhost:3000, dashboard **Portfolio > Services overview**
- Circuit breaker state: http://localhost:8082/actuator/circuitbreakers
- Each log line shows `[service,traceId,spanId]`; the same trace id appears in both services for one bag.
  With the `k8s` profile, logs are JSON (ECS format).

## Tests

```powershell
.\mvnw.cmd verify
```

- `RecoveryRulesTest`, `OllamaRetryPredicateTest`: plain unit tests
- `MisconnectFlowIT`, `BagApiIT`: tracking-service against real Postgres and Kafka (Testcontainers)
- `CaseFlowIT`: the whole recovery flow with tracking-service and the model stubbed, including a
  duplicate Kafka event and two concurrent approvals
- `RecoveryAgentLiveTest` (tag `live`, skipped by default) uses the real model:

```powershell
.\mvnw.cmd -pl recovery-service test -DexcludedGroups= -Dtest=RecoveryAgentLiveTest
```

## Kubernetes (kind)

```powershell
kind create cluster --name portfolio --config k8s/kind-cluster.yaml
```

```powershell
.\mvnw.cmd package -DskipTests
```

```powershell
docker build -t tracking-service:1.0.0 tracking-service
```

```powershell
docker build -t recovery-service:1.0.0 recovery-service
```

```powershell
kind load docker-image tracking-service:1.0.0 recovery-service:1.0.0 --name portfolio
```

```powershell
kubectl apply -k k8s
```

```powershell
kubectl get pods -n baggage -w
```

The services are then on localhost:8081 and 8082 as before. Ollama stays on your machine; see the
note in `k8s/config.yaml` if pods can't reach it.
