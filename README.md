# Tomato Live
### Real-Time Food Order Dispatch & Delivery Tracking Backend

Tomato Live is a Spring Boot backend designed to manage food orders, process delivery assignments, and support real-time delivery tracking.

The system focuses on reliable order processing, location-based rider assignment, concurrency-safe dispatching, and secure REST APIs.

**Hackathon:** India AI Open – Round 2  
**Problem Statement:** Tomato Live – Order Dispatch and Live Tracking Backend

---

## Project Overview

Tomato Live addresses the challenge of efficiently assigning delivery riders to ready food orders.

The backend is designed around the following capabilities:

- Customer order creation and management.
- Restaurant-driven order status updates.
- Automatic rider assignment when food is ready.
- Location-based nearest-rider selection.
- Rider availability and delivery capacity management.
- Secure rider offer acceptance.
- Live order tracking.
- Payment webhook processing.
- JWT-based authentication and authorization.

The target workload is up to **50,000 orders per day in a single city**.

---

## Technology Stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Backend Framework | Spring Boot |
| Build Tool | Maven |
| Database | PostgreSQL |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Authentication | JWT |
| Password Hashing | BCrypt |
| API Documentation | Springdoc OpenAPI / Swagger |
| Monitoring | Spring Boot Actuator |
| Deployment | Render |
| Database Hosting | Neon PostgreSQL |
| Version Control | Git and GitHub |

---

## Architecture

The application follows a layered architecture.

```text
                 Client Applications
                         |
                         v
                  REST Controllers
                         |
                         v
                    Services
                         |
             +-----------+-----------+
             |           |           |
             v           v           v
         Repositories  Security   Dispatch Logic
             |           |           |
             +-----------+-----------+
                         |
                         v
                  PostgreSQL
```

### Main Components

- **Controller Layer:** Exposes REST endpoints and handles HTTP requests.
- **Service Layer:** Contains business logic for orders, riders, payments, and dispatch.
- **Repository Layer:** Handles database operations through Spring Data JPA.
- **Security Layer:** Provides JWT authentication and role-based authorization.
- **Dispatch Layer:** Handles rider selection and delivery offer creation.
- **Tracking Layer:** Supports customer-facing order tracking.

For detailed design decisions, refer to [`ARCHITECTURE.md`](ARCHITECTURE.md).

---

## Core Features

### 1. Order Management

- Create food orders.
- Manage order status transitions.
- Retrieve order details.
- Support idempotent order creation.

### 2. Intelligent Rider Dispatch

- Find eligible online riders.
- Calculate proximity using geographical coordinates.
- Prioritize nearby riders.
- Check rider availability and delivery capacity.
- Prevent duplicate assignment through transactional checks and database locking.

### 3. Rider Management

- Rider registration and profiles.
- Online/offline availability.
- Location updates.
- Delivery capacity tracking.
- Delivery offer acceptance.

### 4. Authentication and Security

- JWT-based authentication.
- BCrypt password encoding.
- Role-based access control.
- Stateless security configuration.
- Protected API endpoints.

### 5. Payment Webhooks

- Receive payment provider events.
- Validate webhook signatures.
- Process payment status updates.
- Prevent duplicate event processing.

### 6. Order Tracking

- Retrieve current order information.
- Provide a tracking endpoint using the supported streaming mechanism.

---

## API Endpoints

Base URL:

```text
https://tomato-live-o3oq.onrender.com
```

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Authenticate a user |

### Orders

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create an order |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}` | Retrieve order details |
| GET | `/api/orders/{id}/track` | Track order |

Order creation supports the `Idempotency-Key` request header.

### Riders

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/riders/{id}/location` | Update rider location |
| GET | `/api/riders/{id}/offers` | Retrieve delivery offers |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept a delivery offer |

### Evaluation

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/eval/actors` | Create evaluation actors |

The evaluation endpoint is controlled by the `EVALUATION_ENABLED` environment variable.

### Payments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/payments/webhook` | Receive payment webhook events |

---

## API Documentation

Swagger UI:

```text
https://tomato-live-o3oq.onrender.com/docs
```

OpenAPI specification:

```text
https://tomato-live-o3oq.onrender.com/v3/api-docs
```

Health check:

```text
https://tomato-live-o3oq.onrender.com/actuator/health
```

---

## Local Setup

### Prerequisites

- Java 21
- Git
- Maven (or the included Maven Wrapper)
- PostgreSQL database
- IntelliJ IDEA or another Java IDE

### 1. Clone the Repository

```bash
git clone https://github.com/Anushri-yadav/tomato-live.git
cd tomato-live
```

### 2. Configure Environment Variables

Create a `.env` file in the project root.

```properties
DATABASE_URL=jdbc:postgresql://YOUR_HOST/YOUR_DATABASE?sslmode=require
DATABASE_USERNAME=YOUR_DATABASE_USERNAME
DATABASE_PASSWORD=YOUR_DATABASE_PASSWORD

JWT_SECRET=YOUR_BASE64_ENCODED_SECRET
PAYMENT_WEBHOOK_SECRET=YOUR_WEBHOOK_SECRET

EVALUATION_ENABLED=true
```

Replace the placeholder values with your own configuration.

**Never commit `.env` or expose database credentials, JWT secrets, or webhook secrets in GitHub.**

### 3. Build the Project

Windows:

```powershell
.\mvnw.cmd clean package
```

Linux/macOS:

```bash
./mvnw clean package
```

### 4. Run the Application

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

The application uses port `8180` by default unless the `PORT` environment variable overrides it.

---

## Deployment

| Component | Platform |
|---|---|
| Backend | Render |
| Database | Neon PostgreSQL |
| Runtime | Docker |
| Java Version | Java 21 |

**Live Backend:**

https://tomato-live-o3oq.onrender.com

**Health Check:**

https://tomato-live-o3oq.onrender.com/actuator/health

**API Documentation:**

https://tomato-live-o3oq.onrender.com/docs

Deployment availability and endpoint behavior should be verified against the live service.

---

## Testing

Compile the project:

```powershell
.\mvnw.cmd clean compile
```

Run automated tests:

```powershell
.\mvnw.cmd test
```

Build the deployable JAR:

```powershell
.\mvnw.cmd clean package
```

API endpoints can also be tested using Postman or Swagger UI.

Important scenarios to validate:

- User registration and login.
- Order creation and idempotency.
- Order status transitions.
- Rider location updates.
- Nearest eligible rider selection.
- Rider capacity enforcement.
- Concurrent dispatch attempts.
- Delivery offer acceptance.
- Payment webhook signature validation.
- Duplicate payment event handling.
- Evaluation actor creation.
- Live tracking behavior.

No fixed demo credentials are provided. Register users through the authentication API or create evaluation actors when evaluation mode is enabled.

---

## Environment Variables

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | PostgreSQL JDBC connection URL |
| `DATABASE_USERNAME` | Database username |
| `DATABASE_PASSWORD` | Database password |
| `JWT_SECRET` | Base64-encoded JWT signing secret |
| `PAYMENT_WEBHOOK_SECRET` | Payment webhook signature secret |
| `EVALUATION_ENABLED` | Enables or disables evaluation actor creation |
| `PORT` | Application server port |

Keep all credentials in environment variables rather than source code.

---

## AI Usage Log

AI tools were used as development assistance during the project.

Areas where AI assistance was used:

- Reviewing backend architecture and API design.
- Debugging Spring Boot and Maven issues.
- Reviewing JPA entities and repository queries.
- Improving dispatch concurrency handling.
- Reviewing JWT security configuration.
- Preparing API documentation and project documentation.
- Debugging deployment and configuration issues.

All generated or suggested code was reviewed and integrated into the project during development.

---

## Project Structure

```text
tomato-live/
│
├── src/
│   ├── main/
│   │   ├── java/com/tomato/tomato_live/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── enums/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│
├── Dockerfile
├── settings.xml
├── pom.xml
├── README.md
└── ARCHITECTURE.md
```

---

## Developer

**Anushri Yadav**

GitHub: [Anushri-yadav](https://github.com/Anushri-yadav)

Repository: [tomato-live](https://github.com/Anushri-yadav/tomato-live)

---

## Project Goal

Build a reliable, secure, and scalable backend for real-time food order dispatch and delivery tracking, with particular emphasis on concurrency safety, rider availability, and efficient order processing.