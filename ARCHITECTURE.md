# Tomato Live — System Architecture

## 1. Project Overview

Tomato Live is a food delivery backend developed for the India AI Open Round 2 Backend Engineering Challenge.

The system manages customers, restaurants, products, orders, payments, riders, and delivery offers.

The primary engineering objective is to design a reliable backend capable of supporting up to 50,000 orders per day in a single city.

Key design priorities:

- Secure authentication and authorization.
- Reliable order lifecycle management.
- Efficient rider allocation.
- Prevention of duplicate assignments.
- Rider availability and capacity management.
- Payment verification.
- Real-time delivery tracking.
- Maintainable and modular backend design.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java 21 |
| Backend Framework | Spring Boot |
| Security | Spring Security |
| Authentication | JWT |
| Persistence | Spring Data JPA |
| Database | PostgreSQL |
| Build Tool | Maven |
| API Testing | Postman |
| Database Hosting | Neon |
| Deployment | Docker and Render |

## 3. High-Level Architecture

The application follows a layered architecture.

```text
                  CLIENT APPLICATIONS
                           |
                           v
                    REST API LAYER
                           |
             +-------------+-------------+
             |             |             |
             v             v             v
       Authentication    Order       Rider APIs
          APIs           APIs
             |             |             |
             +-------------+-------------+
                           |
                           v
                     SERVICE LAYER
                           |
       +-------------------+-------------------+
       |                   |                   |
       v                   v                   v
  User Service       Order Service       Rider Service
       |                   |                   |
       v                   v                   v
 Authentication       Order Logic        Dispatch Logic
       |                   |                   |
       +-------------------+-------------------+
                           |
                           v
                   REPOSITORY LAYER
                           |
                           v
                      PostgreSQL
```

The layered approach separates HTTP handling, business rules, security, and database operations.

## 4. Core Modules

### 4.1 Authentication and Authorization

The authentication module manages user registration and login.

Responsibilities:

- User registration.
- Password-based authentication.
- JWT generation and validation.
- Role-based authorization.
- Protected API access.

Supported roles include:

- CUSTOMER
- RESTAURANT
- RIDER
- ADMIN

### 4.2 Order Management

The order module handles order creation and lifecycle management.

Responsibilities:

- Creating customer orders.
- Retrieving order details.
- Managing order items.
- Calculating order totals.
- Updating order status.
- Maintaining relationships between customers, addresses, products, and payments.

### 4.3 Restaurant Management

The restaurant workflow allows restaurants to process incoming orders.

Important transitions include:

```text
PLACED
   |
   v
ACCEPTED
   |
   v
READY
```

Order status updates are handled through the order management workflow.

### 4.4 Rider Management

The rider module manages delivery personnel.

Responsibilities:

- Rider profile management.
- Availability status.
- Current location.
- Delivery capacity.
- Receiving delivery offers.
- Accepting delivery offers.

### 4.5 Dispatch Management

The dispatch module is responsible for connecting ready orders with available riders.

The intended dispatch workflow is:

```text
Restaurant Marks Order READY
              |
              v
       Find Available Riders
              |
              v
      Calculate Rider Distance
              |
              v
       Generate Delivery Offers
              |
              v
       Rider Accepts Offer
              |
              v
       Assign Rider to Order
```

Important engineering considerations:

- A rider must have available capacity.
- An assigned order must not be assigned to another rider.
- Offers should expire after the allowed acceptance window.
- Late acceptance must not override an existing assignment.
- Assignment operations must be protected against concurrent requests.

### 4.6 Payment Management

The payment module maintains payment records associated with orders.

Responsibilities:

- Creating payment records.
- Maintaining payment status.
- Processing payment webhook events.
- Verifying webhook signatures.
- Preventing duplicate event processing.

The expected successful payment workflow is:

```text
Payment Webhook Received
           |
           v
   Verify X-Signature
           |
           v
     Validate Event
           |
           v
   Check Duplicate Event
           |
           v
    Verify Order Amount
           |
           v
    Update Payment Status
           |
           v
   Update Order Workflow
```

## 5. Order Lifecycle

The main order lifecycle is:

```text
PLACED
   |
   v
ACCEPTED
   |
   v
READY
   |
   v
ASSIGNED
   |
   v
PICKED_UP
   |
   v
DELIVERED
```

Cancellation rules must be enforced through the order service.

Only valid transitions should be permitted. Invalid transitions should return an appropriate API error.

## 6. Database Design

PostgreSQL is used for persistent storage.

### Main Entities

| Entity | Responsibility |
|---|---|
| User | Stores user information and roles |
| Address | Stores customer delivery addresses |
| Product | Stores product and seller information |
| Order | Stores customer orders and delivery details |
| OrderItem | Stores individual products in an order |
| Payment | Stores payment details and status |
| Rider | Stores rider availability, location, and capacity |
| DeliveryOffer | Stores delivery offers and their status |

### Entity Relationships

```text
                  USER
                   |
          +--------+--------+
          |                 |
          v                 v
        ADDRESS          PRODUCT
          |                 |
          |                 |
          v                 |
         ORDER <------------+
          |
          +----------------------+
          |                      |
          v                      v
       ORDER_ITEM             PAYMENT
          |
          v
        PRODUCT

         RIDER
           |
           v
     DELIVERY_OFFER
           |
           v
         ORDER
```

### Important Relationships

- A user can have multiple addresses.
- A seller can manage multiple products.
- A customer can create multiple orders.
- An order contains multiple order items.
- An order has an associated payment record.
- A rider can receive multiple delivery offers.
- Delivery offers reference the corresponding orders and riders.

## 7. API Design

The backend exposes REST APIs for the main system workflows.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/orders` | Create an order |
| POST | `/api/orders/{id}/status` | Update order status |
| GET | `/api/orders/{id}` | Retrieve order details |
| POST | `/api/riders/{id}/location` | Update rider location |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept delivery offer |
| GET | `/api/riders/{id}/offers` | Retrieve rider offers |
| GET | `/api/orders/{id}/track` | Track order |
| POST | `/api/payments/webhook` | Process payment webhook |
| POST | `/api/eval/actors` | Evaluation actor creation |

The exact request and response contracts must remain aligned with the challenge specification.

## 8. Scalability Considerations

The challenge targets 50,000 orders per day.

The following engineering approaches are important for scaling:

### Database Optimization

- Use appropriate database indexes.
- Avoid unnecessary database queries.
- Use transactions for critical order and payment updates.
- Protect concurrent assignment operations.

### Asynchronous Dispatch

Dispatch should be moved outside the order HTTP request lifecycle.

A queue-driven worker architecture is the intended approach:

```text
       Order API
           |
           v
      PostgreSQL
           |
           v
      Dispatch Queue
           |
           v
     Dispatch Worker
           |
           v
      Rider Selection
           |
           v
      Delivery Offer
```

This separates order creation from rider allocation and helps the system handle traffic spikes.

### Location Management

Rider location updates are expected approximately every five seconds.

For a larger deployment, Redis GEO or PostGIS can support efficient nearby-rider searches.

Riders without location updates for 60 seconds should be considered offline.

### Real-Time Tracking

Server-Sent Events or WebSockets can deliver order and rider location updates to customers.

Tracking should provide order progress and estimated delivery information.

## 9. Security Considerations

The system uses JWT-based authentication and role-based access control.

Important security requirements:

- Passwords must be stored securely using hashing.
- Protected endpoints must validate JWT tokens.
- Users must only access resources they are authorized to access.
- Payment webhooks must use HMAC signature verification.
- Duplicate payment events must not be processed repeatedly.
- Environment variables must be used for sensitive configuration.
- Secrets must never be committed to GitHub.

## 10. Engineering Trade-offs

| Decision | Reason |
|---|---|
| Spring Boot | Mature Java ecosystem and structured backend development |
| PostgreSQL | Relational consistency and transaction support |
| Spring Data JPA | Simplifies persistence and repository management |
| JWT | Stateless authentication |
| Layered architecture | Separation of responsibilities and maintainability |
| Docker | Consistent deployment environment |
| Neon | Managed PostgreSQL hosting |

### Current Architecture vs. Scaling Architecture

The current implementation uses a Spring Boot application with PostgreSQL.

For a larger production deployment, the system can evolve toward:

- Queue-based asynchronous dispatch.
- Redis GEO for rider location searches.
- Dedicated dispatch workers.
- SSE or WebSocket tracking gateway.
- Database indexing and query optimization.
- Distributed deployment and monitoring.

These are architectural scaling considerations and should not be interpreted as already deployed components unless implemented and verified.

## 11. Future Improvements

- Complete and verify concurrency-safe rider assignment.
- Implement reliable asynchronous dispatch.
- Add real-time customer tracking.
- Improve ETA calculation.
- Complete payment webhook integration.
- Add comprehensive integration and load testing.
- Implement AI-powered customer support grounded in actual order data.
- Add monitoring and performance metrics.

## 12. Conclusion

Tomato Live demonstrates the design and development of a modular food delivery backend using Java and Spring Boot.

The project focuses on secure APIs, structured order management, relational database design, rider workflows, payment processing, and the engineering considerations required for reliable delivery dispatch at scale.