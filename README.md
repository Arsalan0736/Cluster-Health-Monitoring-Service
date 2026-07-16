# Cluster Health Monitoring Service

A robust, containerized distributed backend platform designed to continuously monitor the health of multiple microservice nodes. It collects performance metrics, triggers alerts based on configurable per-node thresholds, tracks heartbeat signals, stores historical health checks, and exposes comprehensive dashboard APIs.

Think of it as a simplified, developer-friendly version of **Prometheus**, **Grafana**, and **Spring Boot Actuator** combined.

---

## Architecture Overview

```text
                        +----------------------+
                        |    REST Client /     |
                        |      Dashboard       |
                        +----------+-----------+
                                   |
                             Monitoring APIs
                                   |
                    +--------------v--------------+
                    |      Spring Boot API        |
                    |    (monitoring-service)     |
                    +--------------+--------------+
                                   |
         +-------------------------+-------------------------+
         |                         |                         |
         |                         |                         |
  Monitoring Engine         Metrics Engine            Alert Engine
(CompletableFuture Polling) (Uptime & Trend Stats)   (Heartbeats & Rules)
         |                         |                         |
         +-------------------------+-------------------------+
                                   |
                          Scheduled Poller
                      (Concurrently every 10s)
                                   |
        ------------------------------------------------------------
        |             |              |             |               |
        v             v              v             v               v
     Node-1        Node-2         Node-3       Node-4         Node-5
   localhost     localhost      localhost    localhost      localhost
   :8081         :8082          :8083        :8084          :8085
```

### Components

1. **`monitoring-service` (Port `8089` on host, `8080` in container)**:
   - **Concurrency Engine**: Uses `CompletableFuture` combined with a custom `ThreadPoolTaskExecutor` to execute health checks in parallel.
   - **Metrics Engine**: Aggregates latency statistics, uptime percentages, and failure rates.
   - **Alert Engine**: Evaluates node performance against configurable thresholds (Latency warning, consecutive failures, heartbeat timeout) and resolves active alerts upon node recovery.
   - **Database**: Stores nodes, health check histories, and alerts. Uses **PostgreSQL** in production (Docker Compose) and falls back to an in-memory **H2 Database** for local development.

2. **`demo-node-service` (Ports `8081`, `8082`, `8083`)**:
   - Represents microservices within the cluster.
   - Automatically registers itself with the `monitoring-service` on startup.
   - Regularly dispatches heartbeats (`POST /heartbeat`) every 15 seconds.
   - Exposes dynamic simulated hooks (`POST /control`) to modify its latency, cpu, memory, disk, or toggle heartbeats, letting developers test the warning, critical, and recovery alert paths.

---

## Detailed Setup Guide

### Option 1: Running with Docker Compose (Recommended)

Make sure you have [Docker](https://docs.docker.com/) and [Docker Compose](https://docs.docker.com/compose/) installed on your machine.

1. **Clone or Navigate to the Directory**:
   ```bash
   cd "/media/arsalan/50EEBAD1EEBAAE9A1/Projects/Cluster Health Monitoring Service"
   ```

2. **Spin Up the Cluster**:
   Execute the following command to compile, package, and build the Docker images for all services and spin them up alongside PostgreSQL:
   ```bash
   docker compose up --build
   ```

3. **Verify the Startup**:
   - **Core Monitor API**: `http://localhost:8089`
   - **Payment Service**: `http://localhost:8081/health`
   - **User Service**: `http://localhost:8082/health`
   - **Order Service**: `http://localhost:8083/health`

4. **Shutdown the Cluster**:
   ```bash
   docker compose down -v
   ```

---

### Option 2: Running Locally (Without Docker)

You will need **Java 21** installed. The project has Maven wrapper configuration and automatically spins up an H2 Database in development mode.

1. **Compile and Test the Parent Project**:
   ```bash
   mvn clean install
   ```

2. **Start the Core Monitoring Service**:
   ```bash
   cd monitoring-service
   mvn spring-boot:run
   ```
   *(Running locally defaults to the H2 database, which you can access at `http://localhost:8080/h2-console` using username `sa` and password `password`.)*

3. **Start the Demo Nodes**:
   Open separate terminal windows and run the following commands, passing different ports and names:
   
   - **Start Demo Node 1 (Payment Service)**:
     ```bash
     cd demo-node-service
     NODE_NAME="Payment Service" PORT=8081 NODE_URL=http://localhost:8081 mvn spring-boot:run
     ```
     
   - **Start Demo Node 2 (User Service)**:
     ```bash
     cd demo-node-service
     NODE_NAME="User Service" PORT=8082 NODE_URL=http://localhost:8082 mvn spring-boot:run
     ```

---

## API Documentation

### Node Management

#### Register Node
* **Endpoint**: `POST /nodes`
* **Request Body**:
```json
{
  "name": "Inventory API",
  "url": "http://localhost:8084",
  "environment": "production",
  "location": "US-West",
  "serviceGroup": "Transactions",
  "latencyThresholdMs": 1000,
  "consecutiveFailuresLimit": 3,
  "heartbeatTimeoutSeconds": 30
}
```

#### Get All Nodes
* **Endpoint**: `GET /nodes`
* **Query Parameters (Optional)**: 
  - `status` (UP, DOWN, WARNING, UNKNOWN)
  - `group` (e.g. Transactions, Security)
* **Response**: A JSON array containing all registered node objects.

#### Get Single Node
* **Endpoint**: `GET /nodes/{id}`

#### Remove Node
* **Endpoint**: `DELETE /nodes/{id}`

#### Toggle Maintenance Mode
* **Endpoint**: `POST /nodes/{id}/maintenance?enable=true`
* **Description**: When enabled, the poller continues checking the node, but no alerts are raised and the status returns to `UNKNOWN`.

---

### Monitoring & Analytics

#### Get Node Health Summary
* **Endpoint**: `GET /nodes/{id}/health`
* **Response**:
```json
{
  "status": "UP",
  "responseTime": 12,
  "uptime": 99.85
}
```

#### Get Cluster Summary
* **Endpoint**: `GET /cluster/health`
* **Response**:
```json
{
  "totalNodes": 3,
  "healthyNodes": 3,
  "failedNodes": 0,
  "warningNodes": 0,
  "averageLatency": 14,
  "activeAlerts": 0
}
```

#### Get Historical Latency
* **Endpoint**: `GET /nodes/{id}/history?limit=10`
* **Description**: Returns the last N response times in chronological order for charting.
* **Response**:
```json
[12, 14, 11, 28, 15, 12, 19, 10, 11, 14]
```

#### Get Slowest Nodes
* **Endpoint**: `GET /reports/slow`
* **Description**: Returns all responsive nodes sorted by latency (descending).

#### Get Failure Trends
* **Endpoint**: `GET /reports/trends`
* **Response**:
```json
{
  "failuresLastHour": 2,
  "failuresLast24Hours": 5,
  "totalChecksLastHour": 360,
  "totalChecksLast24Hours": 8640
}
```

---

### Alerts

#### Get Alerts
* **Endpoint**: `GET /alerts`
* **Query Parameters (Optional)**: `resolved` (true/false)
* **Response**: A list of system alerts.

---

### Heartbeats

#### Send Heartbeat Pulse
* **Endpoint**: `POST /heartbeat`
* **Request Body**:
```json
{
  "url": "http://localhost:8081"
}
```

---

## Simulating Failures & Alerts (Testing Guide)

You can trigger different alert rules by interacting with the control endpoints of the `demo-node-service` instances.

### Scenario 1: Latency Warning Alert (`latency > 1000ms`)
Make the Payment Service (port 8081) respond with a `1200ms` delay:
```bash
curl -X POST "http://localhost:8081/control?latency=1200"
```
* **Result**:
  1. The next scheduled poller check will measure a latency of > 1000ms.
  2. The Payment Service status changes to `WARNING`.
  3. A `HIGH_LATENCY` alert is generated. Check: `curl http://localhost:8089/alerts?resolved=false`.

Restore the latency back to normal:
```bash
curl -X POST "http://localhost:8081/control?latency=0"
```
* **Result**:
  1. The latency drops back below 1000ms.
  2. The Payment Service status returns to `UP`.
  3. The `HIGH_LATENCY` alert is resolved, and an `INFO` recovery event is logged.

---

### Scenario 2: Node Crash Critical Alert (`consecutiveFailures >= 3`)
Force the User Service (port 8082) to report a `DOWN` state (returning HTTP 500 error):
```bash
curl -X POST "http://localhost:8082/control?status=DOWN"
```
* **Result**:
  1. The next three poller checks will fail.
  2. Once the threshold of 3 consecutive failures is hit, the User Service status transitions to `DOWN`.
  3. A `NODE_DOWN` Critical alert is created.

Restore the User Service:
```bash
curl -X POST "http://localhost:8082/control?status=UP"
```
* **Result**:
  1. The node responds with HTTP 200.
  2. The status returns to `UP`.
  3. The alert is resolved, and a recovery notification is generated.

---

### Scenario 3: Heartbeat Missing Critical Alert
Stop the Order Service (port 8083) from emitting heartbeats:
```bash
curl -X POST "http://localhost:8083/control?heartbeat=false"
```
* **Result**:
  1. The Order Service ceases sending heartbeats.
  2. After 30 seconds (exceeding `heartbeatTimeoutSeconds`), the heartbeat poller detects the timeout.
  3. The Order Service status changes to `DOWN`.
  4. A `HEARTBEAT_TIMEOUT` Critical alert is generated.

Re-enable heartbeats:
```bash
curl -X POST "http://localhost:8083/control?heartbeat=true"
```
* **Result**:
  1. The Order Service resumes heartbeats.
  2. The alert engine detects the heartbeat, resolves the `HEARTBEAT_TIMEOUT` alert, and marks the service status back as `UP`.
