# Cron Job Scheduler

A Spring Boot REST service for registering cron-scheduled jobs, executing them at their scheduled time, and recording a full run history.

## Stack

- **Java 17** + **Spring Boot 3.2**
- **MySQL** — persistent storage
- **H2** — in-memory database for tests
- **Spring TaskScheduler** — dynamic cron scheduling at runtime

## Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8+ running locally

## Setup

### 1. Create the MySQL database

```sql
CREATE DATABASE job_scheduler;
```

### 2. Configure credentials

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/job_scheduler?createDatabaseIfNotExist=true
spring.datasource.username=root
spring.datasource.password=your_password
```

### 3. Build

```bash
mvn clean package -DskipTests
```

### 4. Run

```bash
mvn spring-boot:run
```

The service starts on `http://localhost:8080`.

## Running Tests

Tests use an in-memory H2 database — no MySQL needed.

```bash
mvn test
```

---

## API Reference

### Jobs

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/jobs` | Create a new job |
| `GET` | `/api/jobs` | List all jobs |
| `GET` | `/api/jobs/{id}` | Get a job by ID |
| `PUT` | `/api/jobs/{id}` | Update a job |
| `DELETE` | `/api/jobs/{id}` | Delete a job |
| `GET` | `/api/jobs/{id}/runs` | List recent runs for a job |

### Runs

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/runs?page=0&size=20` | Paginated list of all runs (newest first) |

---

## Example Usage

### Create a job (fires every minute)

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Heartbeat",
    "cronExpr": "0 * * * * *",
    "command": "echo heartbeat",
    "enabled": true
  }'
```

**Note:** Spring uses 6-field cron format: `second minute hour day-of-month month day-of-week`

Common expressions:
- `0 * * * * *` — every minute at second 0
- `0 */5 * * * *` — every 5 minutes
- `0 0 * * * *` — every hour
- `0 0 9 * * MON-FRI` — weekdays at 09:00

### List runs for a job

```bash
curl http://localhost:8080/api/jobs/1/runs
```

### List all recent runs (paginated)

```bash
curl "http://localhost:8080/api/runs?page=0&size=10"
```

---

## How Scheduling Works

On startup, `SchedulerService` loads all enabled jobs from the database and registers each with Spring's `TaskScheduler` using a `CronTrigger`. The active tasks are tracked in a `ConcurrentHashMap<jobId, ScheduledFuture<?>>`.

- **Create** → register new `CronTrigger`
- **Update** → cancel old trigger, register new one
- **Delete** → cancel trigger, remove from map

When a job fires, the service:
1. Re-fetches the job from DB (to avoid stale state)
2. Runs the command via `sh -c <command>` with a 30-second timeout
3. Records a `Run` with `status`, `duration_ms`, `started_at`, `finished_at`, and `error_msg` (on failure)

Next run time is computed using Spring's `CronExpression.parse(expr).next(ZonedDateTime.now())`.

---

## Project Structure

```
src/main/java/com/scheduler/
├── CronJobSchedulerApplication.java
├── config/SchedulerConfig.java       # TaskScheduler bean + @EnableScheduling
├── model/Job.java                    # jobs table entity
├── model/Run.java                    # runs table entity
├── repository/JobRepository.java
├── repository/RunRepository.java
├── dto/                              # Request/Response DTOs
├── exception/                        # GlobalExceptionHandler, JobNotFoundException
├── service/JobService.java           # CRUD + cron validation
├── service/SchedulerService.java     # Dynamic scheduling + job execution
└── service/RunService.java           # Run history queries
```
