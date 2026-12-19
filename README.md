# ApiRateManager – TicketNest

A Java Spring Boot API rate-limiting application demonstrated through **TicketNest**, a simulated concert ticket booking platform.

The project implements and compares three API rate-limiting algorithms — Fixed Window Counter, Sliding Window Counter and Token Bucket — through a REST API, interactive browser demonstration and reproducible boundary-burst experiment.

---

## Live Demo

**Hosted on Render:** https://apiratemanager-huka.onrender.com

TicketNest provides a simulated concert ticket booking experience integrated with the API rate-limiting backend.

**Note:** The application runs on Render's free tier and may sleep after approximately 15 minutes of inactivity. The first request after inactivity can take 50 seconds or more while the service wakes up.

### Example API Request

```http
https://apiratemanager-huka.onrender.com/demo/request?apiKey=demo-user&algorithm=token-bucket
```

---

## Project Overview

In online ticket booking platforms, popular concerts can attract thousands of users attempting to book tickets simultaneously. Excessive incoming requests can overload servers and affect service availability.

ApiRateManager addresses this problem by implementing API rate limiting, which controls the number of requests a client can make within a specified time period.

The system is demonstrated through TicketNest, where users can explore concerts, select seats and simulate ticket bookings while observing how different rate-limiting algorithms handle incoming requests.

The primary objective is to ensure controlled request processing, prevent excessive traffic and compare the behaviour of different rate-limiting techniques.

---

## Features

- Implementation of Fixed Window Counter, Sliding Window Counter and Token Bucket algorithms.
- Independent rate-limiting state for each API key and algorithm.
- REST API for request admission and rejection.
- Interactive TicketNest concert ticket booking interface.
- Concert seat selection and simulated ticket booking.
- Booking history stored locally in the browser.
- Real-time visualization of accepted and rejected requests.
- Boundary-burst comparison across all three algorithms.
- Standalone benchmark using deterministic timestamps.
- Automated Java testing and Postman API testing.
- Docker-based deployment on Render.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend development |
| Spring Boot 4.2.0 | REST API and application framework |
| Maven | Dependency management and build |
| HTML5 | Frontend structure |
| CSS3 | Frontend styling |
| JavaScript | Frontend interactions and API integration |
| JUnit | Unit testing |
| Postman | API testing |
| Docker | Containerization |
| Render | Cloud deployment |
| Git and GitHub | Version control and collaboration |

---

## System Architecture

```mermaid
flowchart TD
    A[TicketNest Browser / Postman] --> B[REST Controller]
    B --> C[API Key Validation and Algorithm Selection]
    C --> D[RateLimiter Interface]

    D --> E[Fixed Window Counter]
    D --> F[Sliding Window Counter]
    D --> G[Token Bucket]

    E --> H[RateLimitResult]
    F --> H
    G --> H

    H --> B
    B --> I[HTTP Response]
    I --> A
```

The frontend is served directly by Spring Boot from:

`src/main/resources/static/index.html`

All three rate-limiting implementations follow the common `RateLimiter` interface and return a `RateLimitResult` containing:

- `allowed` – Indicates whether the request is accepted.
- `remaining` – Number of requests or available tokens remaining.
- `retryAfterMs` – Suggested waiting time before retrying.

---

## Rate-Limiting Algorithms

### 1. Fixed Window Counter

Fixed Window Counter divides time into fixed intervals and maintains a request counter for each interval.

For example, with a limit of 5 requests per 10 seconds, only five requests are allowed during each fixed window.

**Advantages:**
- Simple implementation.
- Low memory usage.
- Fast request processing.

**Limitation:**
- Can allow a sudden burst of requests across adjacent window boundaries.

### 2. Sliding Window Counter

Sliding Window Counter improves upon Fixed Window Counter by considering requests from both the current and previous windows.

It uses a weighted calculation to estimate the number of requests in the recent time interval.

**Advantages:**
- Reduces boundary-burst problems.
- Uses limited memory.
- Efficient request processing.

**Limitation:**
- Uses an approximation rather than maintaining an exact timestamp for every request.

### 3. Token Bucket

Token Bucket maintains a bucket of tokens that are replenished at a fixed rate.

Each incoming request consumes one token. If sufficient tokens are unavailable, the request is rejected.

**Advantages:**
- Supports controlled bursts.
- Allows gradual token replenishment.
- Provides flexible traffic management.

**Limitation:**
- Requires maintaining token balance and refill timing for each client.

### Algorithm Comparison

| Algorithm | Configuration | Behaviour |
|---|---|---|
| Fixed Window | 5 requests / 10 seconds | Resets the counter at fixed time boundaries |
| Sliding Window Counter | 5 requests / 10 seconds | Estimates recent usage using weighted window counts |
| Token Bucket | Capacity 5; refill 0.5 tokens/sec | Allows bursts up to available tokens and replenishes gradually |

---

## Getting Started

### Prerequisites

- JDK 21
- Git
- Internet connection for initial Maven dependency downloads
- Postman (optional, for API testing)

Ensure that `JAVA_HOME` points to your JDK 21 installation.

### Clone the Repository

```bash
git clone https://github.com/Ashrit21/ApiRateManager.git
cd ApiRateManager
```

### Run the Application

**Windows (PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux/macOS:**

```bash
./mvnw spring-boot:run
```

Open the following URL in your browser:

```text
http://localhost:8080
```

You can access TicketNest, explore the concert booking interface, select seats, simulate bookings and compare the three rate-limiting algorithms through the Analytics & Benchmark section.

No separate frontend server is required.

---

## Deployment

The application is containerized using a multi-stage Dockerfile.

- Build image: `eclipse-temurin:21-jdk`
- Runtime image: `eclipse-temurin:21-jre`
- Deployment platform: Render
- Service type: Docker Web Service

The server port is configured using the `PORT` environment variable, defaulting to 8080 for local execution.

```properties
server.port=${PORT:8080}
```

### Deploy Your Own Copy

1. Fork or clone the GitHub repository.
2. Open the Render dashboard.
3. Select **New + → Web Service**.
4. Connect your GitHub repository.
5. Select Docker as the environment.
6. Choose the `main` branch.
7. Select the Free instance type.
8. Click **Deploy Web Service**.

Render builds the Docker image on its own servers, so Docker does not need to be installed locally for deployment.

If automatic deployment is unavailable, use:

**Manual Deploy → Deploy latest commit**

to deploy the latest code from the configured branch.

---

## REST API

### Send a Request

**Endpoint:**

```http
GET /demo/request
```

### Request Parameters

| Parameter | Required | Description |
|---|---|---|
| `apiKey` | Yes | Nonblank client identifier |
| `algorithm` | No | `fixed-window`, `sliding-window` or `token-bucket` (default) |

### Example API Request

```http
GET http://localhost:8080/demo/request?apiKey=demo-user&algorithm=fixed-window
```

For the hosted application:

```http
GET https://apiratemanager-huka.onrender.com/demo/request?apiKey=demo-user&algorithm=fixed-window
```

### Testing with Postman

1. Open Postman.
2. Create a new HTTP request.
3. Select the GET method.
4. Enter the API endpoint.
5. Open the Params tab.
6. Set `apiKey` to `demo-user`.
7. Set `algorithm` to `fixed-window`.
8. Click Send.
9. Repeat requests rapidly to observe rate limiting.

Use a fresh API key to start with an unused quota.

To compare the algorithms, change the algorithm parameter to:

- `fixed-window`
- `sliding-window`
- `token-bucket`

### Example Successful Response

**HTTP 200 OK**

```json
{
  "allowed": true,
  "remaining": 4,
  "retryAfterMs": 0
}
```

### Example Rejected Response

**HTTP 429 Too Many Requests**

```json
{
  "allowed": false,
  "remaining": 0,
  "retryAfterMs": 1500
}
```

The retry duration is illustrative and depends on the algorithm and request timing.

### HTTP Status Codes

| Status Code | Meaning |
|---|---|
| 200 | Request admitted |
| 429 | Rate limit exceeded |
| 400 | Missing or blank API key, or unknown algorithm |

---

## Boundary-Burst Benchmark

The project includes a standalone `BoundaryBurstBenchmark` to compare the behaviour of the three algorithms under burst traffic.

### Experiment Configuration

- Rate limit: 5 requests per 10 seconds.
- Total requests: 50 per algorithm.
- Requests before boundary: 25 at 9,999 ms.
- Requests after boundary: 25 at 10,000 ms.
- Token Bucket capacity: 5.
- Token refill rate: 0.5 tokens per second.

### Observed Results

| Algorithm | Admitted | Rejected | Excess over reference quota |
|---|---:|---:|---:|
| Fixed Window | 10 | 40 | 5 (100%) |
| Sliding Window Counter | 5 | 45 | 0 (0%) |
| Token Bucket | 5 | 45 | 0 (0%) |

### Result Analysis

Fixed Window Counter admits five requests before the window resets and another five immediately after the boundary.

This demonstrates the boundary-burst problem, where 10 requests can be admitted in a short period despite the configured limit of five requests per 10 seconds.

Sliding Window Counter reduces this problem by considering weighted usage from the previous window.

Token Bucket controls the number of requests through token availability and gradual replenishment.

In this particular deterministic experiment, Sliding Window Counter and Token Bucket admit only five requests.

These results demonstrate admission behaviour for the specified experiment. They are not latency or throughput measurements and do not establish universal quota guarantees.

### Reproduce the Benchmark

**Windows:**

```powershell
.\mvnw.cmd compile
java -cp target/classes com.apiratemanager.BoundaryBurstBenchmark
```

**Linux/macOS:**

```bash
./mvnw compile
java -cp target/classes com.apiratemanager.BoundaryBurstBenchmark
```

---

## Testing

The project includes Java unit tests and automated API testing using Postman.

### Run Java Tests

**Windows:**

```powershell
.\mvnw.cmd test
```

**Linux/macOS:**

```bash
./mvnw test
```

### Recorded Java Test Results

| Test Category | Passed |
|---|---:|
| Application Context | 1/1 |
| Fixed Window | 9/9 |
| Sliding Window Counter | 6/6 |
| Token Bucket | 6/6 |
| **Total** | **22/22** |

### Automated API Testing with Postman

1. Start the Spring Boot application.
2. Open Postman.
3. Import `postman/ApiRateManager.postman_collection.json`.
4. Run the collection against `http://localhost:8080`.
5. Use one iteration with no additional request delay.

For the hosted application, change the base URL to:

```text
https://apiratemanager-huka.onrender.com
```

The recorded local Postman run passed **60/60 assertions**.

The collection covers:

- Request admission.
- Request rejection.
- Client isolation.
- Recovery.
- Input validation.

Timing-sensitive boundary-burst and gradual-refill behaviour were also examined manually.

---

## TicketNest Frontend

TicketNest integrates a simulated concert ticket booking system with the API rate-limiting backend.

### Main Features

- Concert browsing and event details.
- Interactive seat selection.
- Simulated ticket booking.
- Booking history stored locally in the browser.
- Real-time rate-limiting visualization.
- Accepted and rejected request tracking.
- Interactive demonstrations of all three algorithms.
- Analytics and benchmark comparison.
- Boundary-burst demonstration.

### Backend Integration

The frontend communicates with the Spring Boot backend.

When users attempt to book tickets, the application sends requests to the backend and displays the corresponding HTTP responses.

- **HTTP 200:** Request accepted.
- **HTTP 429:** Request rejected because the rate limit has been exceeded.

Ticket bookings are simulated for demonstration purposes. No real payments or actual ticket reservations are processed.

---

## Project Structure

```text
ApiRateManager/
│
├── Dockerfile
├── pom.xml
├── mvnw
├── mvnw.cmd
│
├── postman/
│   └── ApiRateManager.postman_collection.json
│
└── src/
    ├── main/
    │   ├── java/com/apiratemanager/
    │   │   ├── ApiRateManagerApplication.java
    │   │   ├── RateLimitDemoController.java
    │   │   ├── BoundaryBurstBenchmark.java
    │   │   │
    │   │   └── limiter/
    │   │       ├── RateLimiter.java
    │   │       ├── RateLimitResult.java
    │   │       ├── FixedWindowRateLimiter.java
    │   │       ├── SlidingWindowCounterLimiter.java
    │   │       └── TokenBucketRateLimiter.java
    │   │
    │   └── resources/
    │       ├── application.properties
    │       └── static/
    │           └── index.html
    │
    └── test/
        └── java/
```

---

## Limitations and Future Improvements

- Rate-limiter state is stored in memory and is lost when the application restarts.
- Rate-limiter state is not shared across multiple server instances.
- The hosted application runs on a free instance and may experience cold starts.
- API keys identify clients for demonstration purposes and are not authentication credentials.
- Distributed rate limiting and state synchronization can be explored in future versions.
- State eviction and configurable quotas can improve scalability.
- Production-level authentication and authorization can be added.
- Load testing for throughput, latency and concurrent traffic is outside the scope of the current boundary-burst benchmark.

---

## Team Contributions

This project was developed collaboratively.

| Team Member | Contribution |
|---|---|
| D. Aishwarya | Sliding Window Counter algorithm and TicketNest frontend integration |
| Yogi | Token Bucket algorithm and benchmarking |
| Ashrit | Fixed Window Counter algorithm, README documentation and repository management |

The team collaborated on backend integration, testing, benchmarking, deployment and project demonstration.

---

## Conclusion

ApiRateManager demonstrates how different API rate-limiting algorithms control incoming requests and manage traffic under different conditions.

Through TicketNest, the project connects theoretical rate-limiting concepts with a practical concert ticket booking scenario.

By implementing Fixed Window Counter, Sliding Window Counter and Token Bucket, the application provides an interactive way to understand request admission, traffic control and boundary-burst behaviour.

**Live Application:** https://apiratemanager-huka.onrender.com

**GitHub Repository:** https://github.com/Ashrit21/ApiRateManager

---

*Developed as a collaborative academic project.*
