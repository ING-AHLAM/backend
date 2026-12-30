# Backend — DevOps TP

Spring Boot REST API for the DevOps Task Board, persisted in PostgreSQL.

## Stack

| Component | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.16 (Web, Data JPA, Validation, Actuator) |
| Build system | Maven (wrapped by official Maven image) |
| Database | PostgreSQL 15 |
| Schema migrations | Flyway (`V1__create_tasks.sql`) |
| Tests | JUnit 5, Mockito, MockMvc, AssertJ; H2 in PostgreSQL mode |
| Runtime image | `eclipse-temurin:21-jre-alpine`, non-root user `app` |
| Container port | `8080` |

## Configuration

Environment variables (all optional except the password, which has no default):

| Variable | Default | Purpose |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/devops_tp` | JDBC URL. Compose sets `jdbc:postgresql://db:5432/devops_tp`. |
| `SPRING_DATASOURCE_USERNAME` | `devops` | Database user. |
| `SPRING_DATASOURCE_PASSWORD` | *(required)* | Database password. |
| `SERVER_PORT` | `8080` | HTTP port. |

No database password is committed. Docker Compose injects it from `.env`
(local) or from Jenkins credential `postgres-db-creds` (pipeline).

## REST API

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/tasks` | List tasks, newest first. |
| `POST` | `/api/tasks` | Create a task. Body: `{"title":"..."}`. Returns `201`. |
| `PATCH` | `/api/tasks/{id}` | Update `title` and/or `completed`. |
| `DELETE` | `/api/tasks/{id}` | Delete a task. Returns `204`. |
| `GET` | `/actuator/health` | Liveness/readiness health check, including database status. |

Example:

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"Push the Docker image"}'
```

## Run tests locally (Docker, no Maven install needed)

```bash
docker build --target test -t backend-ci-test .
```

The `src/test/resources/application.yml` overrides PostgreSQL with an in-memory
H2 database, so tests do not need a running database.

## Docker image

```bash
docker build -t pyahlam/backend:local .
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/devops_tp \
  -e SPRING_DATASOURCE_USERNAME=devops \
  -e SPRING_DATASOURCE_PASSWORD=your_password \
  pyahlam/backend:local
```

`Dockerfile` is a multi-stage build:

1. `deps` — resolves Maven dependencies with a BuildKit cache mount.
2. `build` — `mvn -DskipTests package`, produces `target/app.jar`.
3. `test` — `mvn test`; built only when Jenkins targets it, never shipped.
4. `runtime` — JRE-only Alpine image with the JAR owned by non-root user `app`.

## Jenkins pipeline (`Jenkinsfile`)

Required Jenkins credential (Username with password):

| Credential ID | Username | Password |
|---|---|---|
| `dockerhub-creds` | `pyahlam` | Docker Hub **access token** (Read & Write) |

Stages: **Checkout → Install Dependencies → Build → Test → Docker Build →
Docker Login → Docker Push**.

Published tags:

- `pyahlam/backend:latest`
- `pyahlam/backend:sha-<first 12 characters of the Git commit SHA>`

The pipeline polls the repository every ~5 minutes (`pollSCM('H/5 * * * *')`)
and can also be started manually with **Build Now**.
