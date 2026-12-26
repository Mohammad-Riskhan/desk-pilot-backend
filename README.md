# DeskPilot — Backend (`desk_pilot_b`)

DeskPilot is a customer support (ticketing) system that several companies can use. Customers raise tickets, and the company's agents, team leaders and admins handle them. One company never sees another company's data.

This repo is the **REST + WebSocket API**. The web app lives in [`desk_pilot_f`](../desk_pilot_f).

> **Status:** this is a demo project that runs on a local machine. Everything in the spec is built: company sign-up, customer registration, login, staff accounts, categories, tickets, conversation, attachments, auto-assignment, SLA timers, notifications, real-time updates, ratings, reports, the audit log, the AI features, company settings and sample data.

## Features

- **Tickets and attachments:** files are stored in a local `uploads/` folder and downloaded through the API after a permission check.
- **Conversation:** a message thread on each ticket, plus internal notes that customers never see.
- **Auto-assignment:** each ticket goes to an available agent for its category with the fewest open tickets.
- **Priorities:** `LOW`, `MEDIUM`, `HIGH`, `URGENT`.
- **SLA timers (24/7):** agents get a warning at 80% of the target, and a missed target escalates the ticket automatically.
- **Real-time updates:** over STOMP/WebSocket.
- **Ratings, reports** and an **audit log** whose entries can't be edited or deleted in the app.
- **AI assistance (Claude API):** triage, sentiment flags, thread summaries and reply drafts in English, Sinhala and Tamil. AI only suggests; a person decides.

## Tech stack

Java 17 · Spring Boot 4 · PostgreSQL · Flyway · Spring Security (JWT) · Spring Data JPA · WebSocket/STOMP · Claude API · Lombok · Maven

## How it works

```
Browser → JwtAuthFilter → Controller → Service → Repository → PostgreSQL
```

1. Users log in with their **company code**, email and password, and get a JWT that is valid for 8 hours.
2. **JwtAuthFilter** validates the token, reads the user and `tenant_id` (the company) from it, and loads the user's role from the database.
3. The **Controller** checks the role with `@PreAuthorize` and validates the DTO.
4. The **Service** passes the user's `tenant_id` to the **Repository**, and every query filters by it. A record from another company returns `404`.

Background work uses Spring's own `@Scheduled` (the SLA check, every minute) and `@Async` (AI triage).

Errors from every endpoint come back as one JSON format, produced by `GlobalExceptionHandler`. The full design is in [`docs/SPEC.md`](../docs/SPEC.md) and [`docs/ARCHITECTURE.md`](../docs/ARCHITECTURE.md).

## Project structure

```
src/main/java/com/riskhan/desk_pilot_b/
├── common/        # config, security, exception
├── ticket/        # one package per feature, each with the folders it needs from:
├── message/       #   controller/ dto/ entity/ mapper/ repository/ service/ service/impl/
├── sla/
├── ai/
└── ...            # auth, tenant, user, category, attachment, notification, rating, report, audit
src/main/resources/
├── application.properties
└── db/migration/  # Flyway migrations (V1__init.sql, ...)
```

## Getting started

### Prerequisites
- JDK 17
- PostgreSQL
- The Maven wrapper is included (`./mvnw`)

### 1. Create the database
```sql
CREATE DATABASE desk_pilot;
```

### 2. Add your settings
Copy `local.properties.example` to `local.properties` (ignored by git) and fill it in. Environment variables with the same names also work.

To put the app online, see [deploy/README.md](deploy/README.md).

| Variable | Example |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/desk_pilot` |
| `DB_USERNAME` / `DB_PASSWORD` | your local PostgreSQL user and password |
| `JWT_SECRET` | a random string of at least 32 bytes |
| `CLAUDE_API_KEY` | optional; without it, only the AI features are unavailable |

### 3. Run
```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```
The API runs on `http://localhost:8080`, and Flyway creates the tables on the first start.

If the database has no company yet, the backend also loads a demo company with nine tickets. Log in with company code `DEMO` and password `Demo12345`:

| Role | Email |
|---|---|
| Company Admin | `admin@demo.lk` |
| Team Leader | `leader@demo.lk` |
| Agent | `agent1@demo.lk`, `agent2@demo.lk` (billing only) |
| Customer | `customer@demo.lk` |

Each ticket shows something different:

| Ticket | What it shows |
|---|---|
| Slow connection every evening | Closed with a 2-star rating; staff accepted the AI suggestion |
| Voicemail does not work | Reopened by the customer and given to another agent |
| Do you have an office in Kandy? | The agent got an SLA warning |
| The app logs me out all the time | Waiting on the customer, so the SLA timer is paused |
| How do I change my package? | Resolved; the customer can rate, close or reopen it |
| Charged twice this month | In progress, with an attachment and an internal note |
| Internet has been down all day | Escalated after a missed SLA target; unhappy customer |
| Wrong amount on my last bill | An AI suggestion to accept or ignore |
| Can I keep my router when I move? | Created by staff for the customer; unassigned, so an agent can take it |

The SLA timers keep running, so more of the open tickets are escalated if you leave them for some hours.

To start without it, add `app.sample-data=false` to `local.properties`. If `CLAUDE_API_KEY` is set when the sample data is loaded, the AI also checks these nine tickets once.

### 4. Test
```bash
./mvnw test
./mvnw test -Dtest=ClassName  # one test class
```
The tests use the same database as the app and roll back their changes.

## Contributing

- Create every branch from `development`: `feat/<feature_name>`, `fix/<bug_name>`, `chore/<task_name>`.
- Write commit messages in the [Conventional Commits](https://www.conventionalcommits.org/) format (`feat:`, `fix:`, `docs:`…) and keep each commit small.
- Merge into `development` first. `main` holds the stable version.
