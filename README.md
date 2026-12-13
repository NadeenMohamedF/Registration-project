# University Course Registration System

A university course registration platform built as microservices for the Software Engineering project. Students register for courses, follow their timetable, exams, grades, fees and major selection; administrators manage users, the course catalog, terms, exams, grades and fees.

Seven Spring Boot services (each with its own PostgreSQL database), a service registry (Eureka), an API gateway, and one React frontend, all started with a single `docker compose` command.

## Contents

1. [Architecture](#architecture)
2. [Services and ports](#services-and-ports)
3. [Run the system](#run-the-system)
4. [Important links](#important-links)
5. [Demo accounts](#demo-accounts)
6. [Demo data on first start](#demo-data-on-first-start)
7. [Main business rules](#main-business-rules)
8. [Swagger](#swagger)
9. [Postman](#postman)
10. [Project layout](#project-layout)
11. [Documentation](#documentation)
12. [Troubleshooting](#troubleshooting)
13. [Team](#team)

## Architecture

```
 Browser ──> frontend (nginx, :5173)
                │
                ▼
          api-gateway (:8090) ── checks the JWT, routes by path
                │      │
                │      └── Eureka server (:8761): every service registers here
                ▼
 user · course · schedule · registration · grade · fee · branching
   │      │         │            │           │      │       │
 each service owns one PostgreSQL database (not shared)
```

- The frontend talks **only** to the gateway. The gateway validates the JWT and forwards the request to the right service found through Eureka.
- Services call each other with **OpenFeign** (for example registration asks course, schedule, fee, grade and user), carrying a short-lived service token.
- Security: stateless **JWT**, passwords hashed with BCrypt, roles `ADMIN`, `STUDENT` and an internal `SERVICE` role, enforced with `@PreAuthorize`.
- **AOP** in every service: execution-time logging, an audit log of important actions, and an exception advice.
- Every service has an OpenAPI description (springdoc) and the gateway shows all of them in one Swagger UI.

## Services and ports

| Component | Port | What it does |
| --- | --- | --- |
| frontend | 5173 (nginx :80 in the container) | React + Vite single page app, English and Arabic |
| api-gateway | 8090 (8080 inside Docker) | the only API entry point: JWT check, routing, Swagger aggregation |
| eureka-server | 8761 | service registry and dashboard |
| user-service | 8081 | accounts, login and JWT, academic standing, major audit |
| course-service | 8082 | study systems, majors, courses, prerequisites, curriculum |
| schedule-service | 8083 | terms, registration windows, sections, exams, exam seats |
| registration-service | 8084 | registration, waitlist, drop, group change, audit log |
| grade-service | 8085 | grade entry, term publication, GPA, progress, graduation check |
| fee-service | 8086 | fee policies, invoices, payments |
| branching-service | 8087 | level 3 major selection rounds and allocation |

Only **8090** (gateway), **8761** (Eureka) and **5173** (frontend) are published to your computer. The databases and the business services stay on the internal Docker network.

Technology: Java 21, Spring Boot 3.3, Spring Cloud (Eureka, Gateway, OpenFeign), Spring Data JPA, PostgreSQL 16, React 18 with Vite, Docker Compose.

## Run the system

**Requirements:** Docker Desktop (Linux containers) with Docker Compose v2. About 8 GB of free disk space for the images.

```bash
docker compose up -d --build
```

The first start takes several minutes (Maven builds every service). Check progress with `docker compose ps`; when the services show `healthy`, open the web app.

Useful commands:

```bash
docker compose ps                  # state and health of every container
docker compose logs -f course-service   # follow the log of one service
docker compose down                # stop (the data is kept in Docker volumes)
docker compose down -v             # stop AND delete all data
```

### Run without Docker (development)

Each service is an independent Maven project:

```bash
cd eureka-server && mvn spring-boot:run
cd user-service && mvn spring-boot:run      # then the other services, any order
```

Order that avoids waiting on discovery: `eureka-server`, the seven services, `api-gateway`, then the frontend. For a single service without PostgreSQL use the in-memory profile: `mvn spring-boot:run -Dspring-boot.run.profiles=h2`.

Frontend:

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173, calls the gateway on http://localhost:8090
```

The gateway address is `VITE_API_URL` (default `http://localhost:8090`, set in `frontend/src/api.js` and `frontend/Dockerfile`).

## Important links

| What | URL |
| --- | --- |
| Web application | http://localhost:5173 |
| Gateway API | http://localhost:8090 |
| **Eureka dashboard** | http://localhost:8761 |
| **Swagger UI (all services)** | http://localhost:8090/swagger-ui.html |
| OpenAPI JSON of one service | `http://localhost:8090/docs/<service>/v3/api-docs` |

After startup the Eureka dashboard must list all eight registered applications: `API-GATEWAY`, `USER-SERVICE`, `COURSE-SERVICE`, `SCHEDULE-SERVICE`, `REGISTRATION-SERVICE`, `GRADE-SERVICE`, `FEE-SERVICE`, `BRANCHING-SERVICE`.

## Demo accounts

| Role | Email | Password | Source |
| --- | --- | --- | --- |
| Admin | `admin@uni.edu` | `Admin@123` | `AdminSeeder` in user-service, first start only (change it after the first login) |
| Student | `student1@uni.edu` | `Student@123` | `UserDemoSeeder`, MAINSTREAM, batch 2025, no major yet |

Other students can sign up from the register form on the login page (student code, name, email, a password of at least 8 characters, study system, admission year, and a major for the CREDIT system).

## Demo data on first start

Every service seeds what its own database needs, once, and skips anything that already exists:

| Service | Seeded data |
| --- | --- |
| user-service | the admin and the demo student |
| course-service | study systems MAINSTREAM (major chosen at level 3) and CREDIT (major chosen at admission); majors CS, IS, IT, AI (Mainstream) and SWE, ME (Credit); 7 courses with prerequisites and a curriculum |
| schedule-service | the term "Spring 2027" in REGISTRATION, a registration window for every level, one section per course |
| fee-service | fee policies for MAINSTREAM and CREDIT for batches 2024, 2025 and 2026 |

The section seeding waits for course-service and retries for about two minutes, so on the first start you may see "Waiting for course-service" in the schedule-service log. Set `DEMO_SEED=false` in the services' environment to turn the demo data off (the admin account is still created). Restarting never duplicates data.

## Main business rules

- **Study systems:** a MAINSTREAM student has no major until level 3 and chooses it through a major round (ranked preferences, allocated by GPA). A CREDIT student has a major from admission, and only SWE and ME are offered to them.
- **Registration order of checks:** section exists, account active, term open and deadline not passed, registration window of the student's level open, course in the student's curriculum or major, not already registered or passed, prerequisites passed, fee policy exists and no unpaid previous balance, no time clash and within the credit load (maximum 21 credits per term). A full section puts the student on the waitlist.
- **Grades:** an admin enters one score per course the student is enrolled in, then publishes the term once. Publishing calculates the term GPA, the cumulative GPA, earned hours, the academic level (one level per 30 earned hours) and the academic warning (GPA below 2.0). Published grades are final.
- **Fees:** an invoice is built from the courses a student is enrolled in; unpaid fees block the next registration and exam seating.
- **Errors** always have the same shape: `{ "status": 400, "message": "...", "errors": { "field": "problem" } }`.

## Swagger

Every endpoint has a description, request and response examples, and its status codes. Open the combined UI at http://localhost:8090/swagger-ui.html and choose a service in the dropdown, or use one of these OpenAPI documents (through the gateway):

| Service | OpenAPI document |
| --- | --- |
| user | http://localhost:8090/docs/user-service/v3/api-docs |
| course | http://localhost:8090/docs/course-service/v3/api-docs |
| schedule | http://localhost:8090/docs/schedule-service/v3/api-docs |
| registration | http://localhost:8090/docs/registration-service/v3/api-docs |
| grade | http://localhost:8090/docs/grade-service/v3/api-docs |
| fee | http://localhost:8090/docs/fee-service/v3/api-docs |
| branching | http://localhost:8090/docs/branching-service/v3/api-docs |

To call a protected endpoint in Swagger: log in with `POST /api/auth/login`, copy the `token`, press **Authorize** and paste it.

## Postman

Import [`docs/University-Registration.postman_collection.json`](docs/University-Registration.postman_collection.json). The requests are grouped by service and always call the gateway through the variable `baseUrl` (default `http://localhost:8090`).

1. Open **Sign in and verify access** and send **Login (admin) - valid** and **Login (student) - valid**. The tokens are saved in the collection variables.
2. Use the service folders to send the other requests. Each folder has valid requests and examples of invalid input, missing credentials and insufficient permissions.
3. The **Internal routes - gateway access checks** folder must answer `403`, because those routes are for services only.

## Project layout

```
api-gateway/  eureka-server/  user-service/  course-service/  schedule-service/
registration-service/  grade-service/  fee-service/  branching-service/   one Maven project each
frontend/        React + Vite application (src/pages, src/components, src/locales)
docs/            SRS, OCL constraints, diagrams, report, Postman collection
docker-compose.yml
```

Inside every service: `src/main/java/com/uni/<service>/` with `controller/`, `service/`, `repository/`, `model/`, `dto/`, `config/`, `security/`, `aop/`, `common/` and `feign/`, plus `src/main/resources/application.yml` and a multi-stage `Dockerfile` (Maven build, then a Java 21 runtime).

## Documentation

- [`docs/SRS.md`](docs/SRS.md): software requirements specification and use cases.
- [`docs/OCL.md`](docs/OCL.md): the OCL constraints and where each one is enforced in the code.
- [`docs/diagrams/`](docs/diagrams): use case, class, ERD, sequence, activity and architecture diagrams.
- [`docs/REPORT.md`](docs/REPORT.md): architecture, endpoints, aspects and pointcuts, OCL enforcement, what each member did.
- [`docs/IMPLEMENTATION_GUIDE.md`](docs/IMPLEMENTATION_GUIDE.md): where each requirement is implemented in the code.

## Troubleshooting

| Problem | Fix |
| --- | --- |
| `ports are not available ... 8090` | Another program uses the port. Find it with `netstat -ano \| findstr :8090` and stop it, or change the left number in `"8090:8080"` for `api-gateway` in `docker-compose.yml`, set the same port in `frontend/Dockerfile` and `frontend/src/api.js`, then `docker compose up -d --build`. |
| A service container exits right after the build | Docker is probably out of disk space. Run `docker system prune` and rebuild. |
| The login page loads but the login fails | The services are still starting. Wait until `docker compose ps` shows them `healthy`. |
| A service is missing in Eureka | Wait one minute, then `docker compose logs <service>`. |
| You want a completely fresh database | `docker compose down -v`, then `docker compose up -d --build`. |

## Team

| Member | ID | Service and responsibility |
| --- | --- | --- |
| [name] | [id] | Registration service |
| [name] | [id] | Schedule service |
| [name] | [id] | Course service |
| [name] | [id] | User service, security and the frontend shell |
| [name] | [id] | Branching service, AOP and OCL |
| [name] | [id] | Grade service, Docker and the class diagram |
| [name] | [id] | Fee service, gateway, Eureka, ERD and Postman |