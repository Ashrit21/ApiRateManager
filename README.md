# ApiRateManager

A Java Spring Boot application for comparing API rate limiting algorithms through a REST API, an interactive browser demonstration, and a reproducible boundary-burst experiment.

## Overview

Unrestricted API traffic can exhaust shared server resources. ApiRateManager demonstrates how independent per-client quotas can control request admission and how different algorithms behave under burst traffic.

## Live demo

Hosted on Render: https://apiratemanager-huka.onrender.com

The app runs on Render's free tier, so it sleeps after about 15 minutes of inactivity. The first request after a break can take 50 seconds or more while it wakes up.

Example API call:

```
https://apiratemanager-huka.onrender.com/demo/request?apiKey=demo-user&algorithm=token-bucket
```

## Features

- Fixed Window Counter, Sliding Window Counter and Token Bucket implementations.
- Independent rate limiting state for each API key and algorithm.
- REST endpoint with admission decisions, remaining quota and retry information.
- Browser-based live demonstration with request visualization and boundary-burst comparison.
- Standalone benchmark using deterministic timestamps.
- Java tests and reusable automated Postman collection.
- Dockerised and deployed to Render.

## Technology stack

Java 21, Spring Boot 4.2.0, Maven Wrapper, HTML/CSS/JavaScript, JUnit, Postman, Docker and Render.

## Architecture

```mermaid
flowchart TD
    A[Browser live demo / Postman] --> B[REST controller]
    B --> C[API key validation and algorithm selection]
    C --> D[RateLimiter interface]
    D --> E[Fixed Window]
    D --> F[Sliding Window Counter]
    D --> G[Token Bucket]
    E --> H[RateLimitResult]
    F --> H
    G --> H
    H --> B
```

The frontend is served by Spring Boot from `src/main/resources/static/index.html`. All three implementations share the `RateLimiter` interface and return a `RateLimitResult` containing `allowed`, `remaining` and `retryAfterMs`.

## Algorithms

| Algorithm | Configuration | Behaviour | Trade-off |
|---|---|---|---|
| Fixed Window | 5 requests / 10 seconds | Resets the counter at fixed time boundaries | Can admit bursts across adjacent windows |
| Sliding Window Counter | 5 requests / 10 seconds | Estimates recent usage using weighted window counts | Approximate rather than an exact rolling log |
| Token Bucket | Capacity 5; refill 0.5 tokens/sec | Allows bursts up to available tokens and replenishes gradually | Allows controlled bursts rather than a strict rolling quota |

## Getting started

### Prerequisites

- JDK 21 (ensure `JAVA_HOME` points to it)
- Git
- Internet access for the initial Maven dependency download
- Postman (optional, for API testing)

```bash
git clone https://github.com/Ashrit21/ApiRateManager.git
cd ApiRateManager
```

On Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

Open http://localhost:8080 in a browser to access TicketNest, a simulated concert ticket booking platform. Users can book tickets, view booking history, observe real-time rate limiting, and compare the three algorithms through the Analytics & Benchmark section. No separate frontend server is required.

## Deployment

The app is containerised with a multi-stage `Dockerfile` (Maven build on `eclipse-temurin:21-jdk`, runtime on `eclipse-temurin:21-jre`) and deployed to Render as a Docker web service.

The server port is read from the `PORT` environment variable, defaulting to 8080 locally:

```properties
server.port=${PORT:8080}
```

To deploy your own copy:

1. Fork or clone the repository.
2. On Render, choose **New +** → **Web Service** and select the repository (or use the **Public Git Repository** tab).
3. Set the language to **Docker**, the branch to `main`, and the instance type to **Free**.
4. Click **Deploy web service**. No environment variables are required.

Render builds the image on its own servers, so Docker does not need to be installed locally. If the repository is not under your own GitHub account, auto-deploy is unavailable; use **Manual Deploy** → **Deploy latest commit** after pushing changes.

## REST API

### Send a request

`GET /demo/request`

| Parameter | Required | Description |
|---|---|---|
| `apiKey` | Yes | Nonblank client identifier |
| `algorithm` | No | `fixed-window`, `sliding-window` or `token-bucket` (default) |

### Send a request using Postman

1. Open Postman and create a new HTTP request.
2. Select `GET` and enter `http://localhost:8080/demo/request` (or `https://apiratemanager-huka.onrender.com/demo/request` for the hosted version).
3. In the **Params** tab, set `apiKey` to `demo-user` and `algorithm` to `fixed-window`.
4. Click **Send** and inspect the HTTP status and JSON response.
5. Repeat requests rapidly to observe rate limiting. Use a fresh API key to start with unused quota.

To compare algorithms, change the `algorithm` parameter to `sliding-window` or `token-bucket`.

Example accepted response (`200 OK`):

```json
{"allowed": true, "remaining": 4, "retryAfterMs": 0}
```

Example rejected response (`429 Too Many Requests`):

```json
{"allowed": false, "remaining": 0, "retryAfterMs": 1500}
```

The retry duration is illustrative and depends on the algorithm and request timing.

| HTTP status | Meaning |
|---|---|
| 200 | Request admitted |
| 429 | Rate limit exceeded |
| 400 | Missing or blank API key, or unknown algorithm |

## Boundary-burst benchmark

The standalone `BoundaryBurstBenchmark` replays 50 requests per algorithm for a single API key: 25 at 9,999 ms and 25 at 10,000 ms. The reference quota is five requests per 10 seconds; Token Bucket uses capacity five and refill rate 0.5 tokens/sec.

### Reproduce the experiment

Windows:

```powershell
.\mvnw.cmd compile
java -cp target/classes com.apiratemanager.BoundaryBurstBenchmark
```

Linux/macOS:

```bash
./mvnw compile
java -cp target/classes com.apiratemanager.BoundaryBurstBenchmark
```

### Observed results

| Algorithm | Admitted | Rejected | Excess over reference quota |
|---|---:|---:|---:|
| Fixed Window | 10 | 40 | 5 (100%) |
| Sliding Window | 5 | 45 | 0 (0%) |
| Token Bucket | 5 | 45 | 0 (0%) |

Fixed Window admits five requests on each side of the boundary. Sliding Window Counter and Token Bucket admit only five in this particular experiment. These are deterministic admission-behaviour results, not latency or throughput measurements, and do not establish universal quota guarantees.

## Testing

Run the Java test suite:

```powershell
.\mvnw.cmd test
```

On Linux/macOS use `./mvnw test`.

| Java test suite | Passed |
|---|---:|
| Application context | 1/1 |
| Fixed Window | 9/9 |
| Sliding Window Counter | 6/6 |
| Token Bucket | 6/6 |
| **Total** | **22/22** |

### Automated API testing with Postman

1. Start the Spring Boot application.
2. Import [`postman/ApiRateManager.postman_collection.json`](postman/ApiRateManager.postman_collection.json) into Postman.
3. Run the collection against `http://localhost:8080` using one iteration and no added request delay.

To test the hosted version, set the base URL to `https://apiratemanager-huka.onrender.com` instead of `http://localhost:8080`.

The recorded local run passed **60/60 assertions**. The collection covers request admission, rejection, client isolation, recovery and input validation. Timing-sensitive boundary-burst and gradual-refill behaviour were also examined manually.

### Frontend verification

TicketNest integrates a simulated concert ticket booking system with the existing rate-limiting backend. The interface includes:

- Concert seat selection and simulated ticket booking.
- Booking history stored locally in the browser.
- Real-time rate-limiting visualization with accepted and rejected requests.
- Interactive demonstrations of all three rate-limiting algorithms.
- Benchmark comparison and live boundary-burst demonstration.

The frontend communicates with the Spring Boot backend and displays actual HTTP 200 and 429 responses. Ticket bookings are simulated; no real payments or ticket reservations are processed.

## Project structure

```text
ApiRateManager/
├── Dockerfile
├── pom.xml
├── mvnw / mvnw.cmd
├── postman/
│   └── ApiRateManager.postman_collection.json
└── src/
    ├── main/
    │   ├── java/com/apiratemanager/
    │   │   ├── ApiRateManagerApplication.java
    │   │   ├── RateLimitDemoController.java
    │   │   ├── BoundaryBurstBenchmark.java
    │   │   └── limiter/
    │   │       ├── RateLimiter.java
    │   │       ├── RateLimitResult.java
    │   │       ├── FixedWindowRateLimiter.java
    │   │       ├── SlidingWindowCounterLimiter.java
    │   │       └── TokenBucketRateLimiter.java
    │   └── resources/
    │       ├── application.properties
    │       └── static/index.html
    └── test/java/
```

## Limitations and future improvements

- In-memory limiter state is lost on restart and is not shared across server instances.
- The hosted demo runs on a free instance with cold starts, and limiter state resets whenever the service sleeps or restarts.
- API keys identify clients for demonstration purposes; they are not authentication credentials.
- Distributed rate limiting, state eviction, configurable quotas and production authentication are potential extensions.
- Load testing for throughput, latency and concurrent traffic is outside the scope of the current boundary-burst benchmark.

## Contributors

Developed collaboratively by the project team, with contributions across algorithm implementations, Java tests, benchmarking, frontend integration, API testing and documentation. See the repository's commit and pull request history for individual contributions.
