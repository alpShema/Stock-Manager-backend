# Dalyda Stock Manager — Backend

A Spring Boot REST API for managing stock, sales, debts, advances, and till transactions for the Dalyda business.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.4.1 |
| Security | Spring Security 6 + JWT |
| Database | PostgreSQL 15 |
| Migrations | Flyway |
| Messaging | Apache Kafka |
| Email | JavaMailSender (Gmail / MailHog) |
| Excel | Apache POI |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Build | Maven |
| Container | Docker + Docker Compose |

---

## Prerequisites

### Run with Docker (recommended)
- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
- That is all — no Java or Maven needed locally

### Run locally
- Java 21
- Maven 3.9+
- PostgreSQL 15 running on port 5432

---

## Quick Start (Docker)

**1. Clone the repo**
```bash
git clone <repo-url>
cd Dalyda-Stock-Manager-Backend
```

**2. Create your `.env` file**
```bash
cp .env.example .env
```
Then edit `.env` and set a real `JWT_SECRET` (any random string, min 32 characters).

**3. Start everything**
```bash
docker-compose up --build
```

This starts:
- PostgreSQL (port 5432)
- Kafka (port 9092)
- MailHog — fake email inbox (port 8025)
- Spring Boot app (port 8087)

**4. Open the API**
- Swagger UI: http://localhost:8087/swagger-ui/index.html
- MailHog (emails): http://localhost:8025

---

## Quick Start (Local)

**1. Set up PostgreSQL**

Create a database named `DALYDA` and a user with your credentials.

**2. Configure `.env`**
```
JWT_SECRET=your-secret-key-here
MAIL_USERNAME=your-gmail@gmail.com
MAIL_PASSWORD=your-app-password
```

**3. Run**
```bash
mvn spring-boot:run
```

**Stop:**
```powershell
# Windows
Get-NetTCPConnection -LocalPort 8087 | Select-Object -ExpandProperty OwningProcess | ForEach-Object { Stop-Process -Id $_ -Force }
```

---

## Demo Accounts

| Email | Password | Role |
|---|---|---|
| superadmin@dalyda.com | password | SUPER_ADMIN |
| admin@dalyda.com | password | ADMIN |
| user@dalyda.com | password | USER |

> Demo data is seeded automatically by Flyway on first startup.

---

## API Overview

| Module | Base Path | Endpoints |
|---|---|---|
| Auth | `/api/v1/auth` | Login, Logout |
| Users | `/api/v1/user` | Register, Update, Delete, Search, Change Password |
| Stock | `/api/v1/stock` | Add, Update, Delete, Search, Bulk Upload, Export Template |
| Sales | `/api/v1/sales` | Add, Update, Delete, Search, Today Stats, Excel Export |
| Debt | `/api/v1/debt` | Add, Pay, Update, Delete, Filter by Status |
| Advance | `/api/v1/advance` | Add, Update, Delete, Search |
| Till | `/api/v1/till` | Balance, Transactions, CDF→USD Conversion, Expenses |

Full endpoint documentation: [`docs/API_TESTING_GUIDE.md`](docs/API_TESTING_GUIDE.md)

---

## Authentication

All endpoints except login and forgot-password require a JWT token:

```http
Authorization: Bearer <token>
```

Get a token by calling `POST /api/v1/auth/login`.

---

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `JWT_SECRET` | Yes | Secret key for signing JWT tokens |
| `MAIL_USERNAME` | Local only | Gmail address for sending emails |
| `MAIL_PASSWORD` | Local only | Gmail app password |

> In Docker, emails are caught by MailHog — no real SMTP needed.

---

## Project Structure

```
src/main/java/.../
├── configurations/     # Spring Security, beans
├── controllers/        # REST endpoints
├── dtos/               # Request/response objects
├── entities/           # JPA entities
├── exceptions/         # Custom exceptions
├── handlers/           # Global error handler
├── kafka/              # Kafka producer and events
├── mappers/            # Entity ↔ DTO converters
├── repositories/       # Spring Data JPA repositories
└── services/           # Business logic
    └── Impl/

src/main/resources/
├── application.properties
└── db/migration/       # Flyway SQL migrations (V1–V4)
```

---

## CI/CD

| Workflow | Trigger | What it does |
|---|---|---|
| `maven.yml` | Push / PR to `main` | Runs tests against PostgreSQL + Kafka |
| `docker-image.yml` | After `maven.yml` passes | Builds and pushes Docker image to Docker Hub |

Required GitHub secrets: `DOCKER_USERNAME`, `DOCKER_PASSWORD`

---

## Kafka Topics

| Topic | Events |
|---|---|
| `dalyda.users` | USER_REGISTERED |
| `dalyda.stock` | STOCK_ADDED, STOCK_UPDATED, STOCK_DELETED |
| `dalyda.sales` | SALE_CREATED, SALE_UPDATED, SALE_DELETED |
| `dalyda.debt` | DEBT_ADDED, DEBT_UPDATED, DEBT_DELETED |
| `dalyda.advance` | ADVANCE_ADDED, ADVANCE_UPDATED, ADVANCE_DELETED |
| `dalyda.till` | TRANSACTION_RECORDED, EXPENSE_ADDED |
