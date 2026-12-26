# Tomato Live
### Real-Time Food Order Dispatch & Delivery Tracking Backend

**India AI Open — Round 2 | Backend Engineering Challenge**

Tomato Live is a food delivery backend designed to coordinate orders, restaurants, riders, payments, and live delivery updates. The system focuses on reliable order processing, efficient rider allocation, secure APIs, and scalable backend architecture.

The goal is to build a system that can handle **50,000 orders per day in a single city**, while minimizing delivery assignment delays and preventing duplicate rider assignments.

## Project Highlights

- Order Management: Create and manage food delivery orders.
- Authentication and Authorization: JWT-based authentication with role-based access.
- Restaurant Workflow: Restaurants can manage order progress.
- Rider Management: Rider profiles, availability, capacity, and location updates.
- Delivery Dispatch: Generate delivery offers for available riders.
- Payment Processing: Payment records and signed webhook processing.
- Database Persistence: PostgreSQL-backed storage using Spring Data JPA.
- API Security: Protected endpoints and access restrictions based on user roles.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming |
| Spring Boot | REST API development |
| Spring Security | Authentication and authorization |
| JWT | Stateless authentication |
| Spring Data JPA | Database operations |
| PostgreSQL | Persistent data storage |
| Maven | Dependency and build management |
| Docker | Containerized deployment |
| Postman | API testing |
| Neon | Hosted PostgreSQL database |

## System Architecture

The application follows a layered backend architecture:

```text
                 Clients
                    |
                    v
              REST Controllers
                    |
                    v
               Service Layer
                    |
          +---------+---------+
          |         |         |
          v         v         v
       Security   Business   Validation
                  Logic
                    |
                    v
             Repository Layer
                    |
                    v
               PostgreSQL
```

### Core Modules

- Authentication Module: Registration, login, JWT generation, and role-based access.
- Order Module: Order creation, retrieval, and status management.
- Restaurant Module: Restaurant-side order processing.
- Rider Module: Rider profiles, availability, and location management.
- Dispatch Module: Delivery offer generation and rider assignment workflow.
- Payment Module: Payment records and webhook verification.

Detailed design decisions and data relationships are documented in [ARCHITECTURE.md](ARCHITECTURE.md).

## API Overview

The backend is designed around the challenge's required API contracts.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create an order |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}` | Retrieve order details |
| POST | `/api/riders/{id}/location` | Update rider location |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept a delivery offer |
| GET | `/api/riders/{id}/offers` | Retrieve rider offers |
| GET | `/api/orders/{id}/track` | Track an order |
| POST | `/api/payments/webhook` | Receive payment webhook |
| POST | `/api/eval/actors` | Create evaluation actors when enabled |

**API documentation:** The required `/docs` contract is subject to final verification.

## Development and Testing Progress

The project has been developed incrementally, with individual API workflows tested using Postman and database records checked in PostgreSQL.

### Implemented and Tested Workflows

- User registration and login.
- JWT-based authentication.
- Role-based access restrictions.
- Address creation and retrieval.
- Product management APIs.
- Rider profile creation and availability.
- Customer order creation.
- Customer access to their own orders.
- Protection against unauthorized access to another customer's order.
- Restaurant order acceptance.
- Restaurant order status update to READY.
- Delivery offer generation.
- Payment record creation with PENDING status.

### Further Integration Validation

The following areas are part of the final integration and evaluation checklist:

- Successful rider offer acceptance and assignment.
- Rider pickup and delivery transitions.
- Duplicate order and webhook handling.
- Payment signature verification.
- Live tracking and ETA updates.
- Dispatch concurrency and rider capacity protection.
- Evaluation actor endpoint.
- AI-powered support endpoint.

The implementation and testing status will be updated as these workflows are verified.

## Local Setup

### Prerequisites

- Java 21
- PostgreSQL
- Git
- IntelliJ IDEA or another Java IDE

### 1. Clone the Repository

```bash
git clone https://github.com/Anushri-yadav/tomato-live.git
cd tomato-live
```

### 2. Configure Environment Variables

Create a `.env` file in the project root:

```properties
DATABASE_URL=jdbc:postgresql://<host>:5432/<database>?sslmode=require
DATABASE_USERNAME=<username>
DATABASE_PASSWORD=<password>
JWT_SECRET=<your_jwt_secret>
PAYMENT_WEBHOOK_SECRET=<your_webhook_secret>
```

Use `.env.example` as the configuration template.

### 3. Run the Application

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux/macOS:**

```bash
./mvnw spring-boot:run
```

The application runs at:

`http://localhost:8180`

Health endpoint:

`http://localhost:8180/actuator/health`

## Testing

API testing has been performed using Postman.

Testing includes:

- Authentication and authorization.
- Valid and invalid API requests.
- Role-based endpoint access.
- Order creation and retrieval.
- Restaurant order processing.
- Rider and delivery offer workflows.
- PostgreSQL persistence verification.

Test accounts should be created through the registration API. Evaluator-ready credentials and instructions will be provided separately once verified.

## Deployment

**Platform:** Render  
**Database:** Neon PostgreSQL  
**Containerization:** Docker

**Live Application:** To be added after deployment and verification.

The deployment configuration uses environment variables for database connectivity, JWT signing, and payment webhook verification. Secrets are not intended to be committed to the repository.

## AI Usage and Development Approach

AI tools were used as development assistants during the project.

Areas where AI assistance was used:

- Understanding the challenge requirements.
- Planning backend modules and API structure.
- Reviewing Java and Spring Boot implementation.
- Debugging application and database integration issues.
- Reviewing API contracts and test scenarios.
- Preparing technical documentation.

Implementation decisions, code integration, API testing, debugging, and project development were carried out as part of the development process. AI-generated suggestions were reviewed and adapted to the project.

## Engineering Focus

The project emphasizes several important backend engineering concerns:

1. Reliability: Consistent order and payment processing.
2. Security: JWT authentication and role-based access control.
3. Data Integrity: Persistent relational data and controlled state transitions.
4. Dispatch Efficiency: Finding and assigning suitable riders.
5. Scalability: Designing backend workflows for high order volumes.
6. Maintainability: Separation of controllers, services, repositories, entities, and configuration.

## Developer

**Anushri Yadav**  
B.Tech — Computer Science and Engineering

- GitHub: https://github.com/Anushri-yadav
- Project: https://github.com/Anushri-yadav/tomato-live

---

Developed for the India AI Open Round 2 Backend Engineering Challenge.