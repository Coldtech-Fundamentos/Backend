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

Open [Swagger UI](http://localhost:8080/swagger-ui.html) to browse the seven
service APIs. To try a protected operation, create a synthetic
account, sign in through IAM, and use the returned token in Swagger's
**Authorize** dialog. Docker publishes only port `8080` on localhost. The
applications use separate development databases with persistent volumes.
Flyway initializes each schema in Compose, then Hibernate validates it.
The monolith's initial migration also adopts existing local Compose volumes:
it records a baseline and creates missing tables without replacing existing
ones or deleting their data.

Stop the stack with `docker compose down`. Data remains in the volumes.
Changing `.env` alone does not change users or passwords in existing MySQL
volumes. If you already have a `.env`, add the `SERVICE_REQUESTS_DB_*`,
`TECHNICIANS_DB_*` and `FEEDBACK_DB_*` settings from `.env-example` before
starting the updated stack.

| Gateway route | Destination in Compose | Internal port |
| --- | --- | --- |
| `/api/v1/authentication`, `/api/v1/users` | IAM | 8082 |
| `/api/v1/sites`, `/api/v1/equipment` | Assets | 8083 |
| `/api/v1/alert` | Monitoring | 8084 |
| `/api/v1/reports` | Reporting | 8085 |
| `/api/v1/service-requests`, `/api/v1/interventions` | Service Requests | 8086 |
| `/api/v1/technicians` | Technicians | 8087 |
| `/api/v1/reviews` | Feedback | 8088 |
| Other `/api/**` paths | Monolith | 8081 |

Outside Compose, the Gateway uses the monolith for these API routes unless
their service URLs are configured. Reporting defaults to port 8085. See the
[service configuration](CONTRIBUTING.md#development-setup) for the opt-in URLs
and the [context cutover notes](docs/5.4.1-deployment.md#context-cutovers) before
switching existing traffic.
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
    ├── reporting-service/        # Reports
    ├── service-requests-service/ # Service requests and interventions
    ├── technicians-service/      # Technician roster by provider
    └── feedback-service/         # Reviews of completed service requests
```

## Angular integration

Run Angular in development mode against the Gateway on port 8080. These contracts
use the extracted IAM, Assets and Service Requests destinations configured by
Compose. For a native run, set the service URLs described above.

To present a Vercel-hosted frontend from this computer, use its loopback
presentation build. Set `ANGULAR_PRESENTATION_ORIGIN` in the local `.env` to
the exact trusted HTTPS frontend origin (without a trailing slash), then
recreate the Gateway with `docker compose up -d api-gateway`. Keep the Gateway
bound to `127.0.0.1`; the presenter's browser connects to it directly.

- Omitting `assignedTo` when creating a service request puts it in the open
  queue. Signed-in providers can list open requests at
  `GET /api/v1/service-requests/available`, which returns only ID, type and
  priority. The existing `PATCH /{id}/accept` operation assigns an open request
  to the first provider to claim it. Only the owner and assigned provider can
  read the full request. Existing directly assigned requests remain private.

- A maintenance request returns the site and equipment names verified at creation
  and the technician name verified at assignment. Only request participants can
  read the request. Older rows may have null names and clients can display the IDs.
- Equipment creation accepts an optional numeric `currentTemperature` in °C.
  Assets records it alongside equipment creation in one transaction.
  Submit further measurements with `POST /api/v1/equipment/{id}/readings`
  and a JSON body such as `{"temperature":-3.5}`. Assets assigns the UTC
  recording time. `GET /api/v1/equipment/readings` returns the caller's readings
  in chronological order and accepts an optional numeric `equipmentId` filter.
- Sign-up accepts an optional display name (`name`). Sign-in returns it.
  Authenticated users can change their own name with
  `PUT /api/v1/users/me/profile` and a JSON body containing `name`.

## Test without the local stack

Use JDK 21 and the Maven Wrapper (`bash mvnw` on Linux/macOS):

```powershell
./mvnw.cmd test
./mvnw.cmd -f services/api-gateway/pom.xml test
./mvnw.cmd -f services/iam-service/pom.xml test
./mvnw.cmd -f services/assets-service/pom.xml test
./mvnw.cmd -f services/monitoring-service/pom.xml test
./mvnw.cmd -f services/reporting-service/pom.xml test
./mvnw.cmd -f services/service-requests-service/pom.xml test
./mvnw.cmd -f services/technicians-service/pom.xml test
./mvnw.cmd -f services/feedback-service/pom.xml test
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
