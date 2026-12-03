# Frigora Backend

Frigora manages refrigeration equipment, sites, alerts and maintenance. The
backend is migrating from a Spring Boot monolith to independent services. The
API Gateway is the frontend's entry point; Spring Boot 4, Java 21 and MySQL 8.4
power the local stack.

## Run the local stack

Install Docker with Compose v2 or newer. From the repository root:

```powershell
Copy-Item .env-example .env
```

Fill in the blank values in `.env` with local-only passwords and one freshly
generated HMAC key of at least 32 UTF-8 bytes. Set all `*_JWT_SECRET` variables
to that same key so IAM tokens work across services. Commit only `.env-example`;
Compose reads `.env` and passes each app only its required settings.

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html) to browse IAM, Assets,
Monitoring and Reporting. To try a protected operation, create a synthetic
account, sign in through IAM, and use the returned token in Swagger's
**Authorize** dialog. Docker publishes only port `8080` on localhost. The
applications use separate development databases with persistent volumes.
Flyway initializes extracted services; the monolith bootstraps its legacy
schema with Hibernate only in this local Compose setup.

Stop the stack with `docker compose down`. Data remains in the volumes.
Changing `.env` alone does not change users or passwords in existing MySQL
volumes.

| Gateway route | Destination in Compose | Internal port |
| --- | --- | --- |
| `/api/v1/authentication`, `/api/v1/users` | IAM | 8082 |
| `/api/v1/sites`, `/api/v1/equipment` | Assets | 8083 |
| `/api/v1/alert` | Monitoring | 8084 |
| `/api/v1/reports` | Reporting | 8085 |
| Other `/api/**` paths | Monolith (service requests, interventions, technicians, reviews) | 8081 |

Outside Compose, the Gateway sends IAM, Assets and Monitoring API traffic to the
monolith unless `IAM_SERVICE_URL`, `ASSETS_SERVICE_URL` and `MONITORING_SERVICE_URL`
are set for their respective destinations. Reporting defaults to port 8085.
Swagger fetches service specifications via `/openapi/{service}` and expects the
independent services to be available. Its requests use the Gateway origin.
See [CONTRIBUTING.md](CONTRIBUTING.md) for native Maven runs.

## Repository layout

```text
Backend/
├── .github/workflows/backend-ci.yml
├── .env-example
├── .dockerignore
├── .gitignore
├── AGENTS.md
├── CONTRIBUTING.md
├── Dockerfile                    # Monolith image
├── docker-compose.yml            # Local Gateway, apps and MySQL databases
├── docs/
│   └── 5.4.1-deployment.md
├── pom.xml                       # Monolith Maven project
├── mvnw / mvnw.cmd
├── src/
│   ├── main/                     # Monolith code and configuration
│   └── test/                     # Monolith tests
└── services/
    ├── api-gateway/              # Routing, CORS and centralized Swagger UI
    ├── iam-service/              # Authentication and users
    ├── assets-service/           # Sites, equipment and Cucumber acceptance tests
    ├── monitoring-service/       # Alerts; equipment and site IDs are references
    └── reporting-service/        # Reports
```

## Test without the local stack

Use JDK 21 and the Maven Wrapper (`bash mvnw` on Linux/macOS):

```powershell
./mvnw.cmd test
./mvnw.cmd -f services/api-gateway/pom.xml test
./mvnw.cmd -f services/iam-service/pom.xml test
./mvnw.cmd -f services/assets-service/pom.xml test
./mvnw.cmd -f services/monitoring-service/pom.xml test
./mvnw.cmd -f services/reporting-service/pom.xml test
```

The Assets [Gherkin scenarios](services/assets-service/src/test/resources/features/asset-ownership.feature)
run under Maven with real HTTP requests to a test app backed by H2, with Flyway
and synthetic JWTs. The Gateway tests use disposable HTTP upstreams. The
monolith's MySQL Testcontainers tests are skipped when Docker is unavailable.
The H2 and routing suites do not replace a full Compose test.

## Deployment and data ownership

See [5.4.1 — Deployment](docs/5.4.1-deployment.md) for the local topology and
the remaining work for a cloud rollout and credential rotation. The stack
initializes empty databases: importing historical IDs and switching existing
traffic are separate steps.

Licensed under the [MIT License](LICENSE.md).
