# MNS Global Shipping Platform

A backend REST API for managing container shipping operations: ports, vessels, sailings and their routes, customer bookings and container tracking. Customers, operators and admins each get their own permissions, enforced with JWT authentication.

The API covers the whole shipment lifecycle: a customer books cargo, an operator approves it and assigns it to a scheduled sailing, containers are loaded and tracked, and the booking is marked delivered automatically when its last container arrives.

## Tech stack

| Category | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Spring Web MVC) |
| Security | Spring Security, JWT (jjwt), BCrypt password hashing |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Validation | Jakarta Bean Validation |
| Testing | JUnit 5, Mockito, Postman |
| Build | Maven (wrapper included) |
| Other | Lombok |

## Architecture

A layered Spring Boot monolith. Every request passes through the JWT filter before reaching a controller.

```mermaid
flowchart LR
    Client[HTTP client] --> Filter[JWT auth filter]
    Filter --> Controller[Controllers]
    Controller --> Service[Services: business rules]
    Service --> Repository[JPA repositories]
    Repository --> DB[(PostgreSQL)]
    Controller -. errors .-> Handler[GlobalExceptionHandler]
```

Domain relationships:
- A `User` (CUSTOMER) owns one `Customer` profile
- A `Customer` has many `Booking`s
- A `Booking` has an origin and a destination `Port`, may be assigned to one `Sailing`, and has many `Container`s
- A `Sailing` uses one `Vessel` and has an ordered route of `PortCall`s

## Roles

| Role | Can do |
|---|---|
| **CUSTOMER** | Register, create and manage own profile, create, update and cancel own bookings, view own bookings |
| **OPERATOR** | Manage ports, vessels, sailings, port calls and containers; approve or reject bookings; assign bookings to sailings; move containers through their lifecycle |
| **ADMIN** | Everything an operator can do, plus all deletes and viewing all customers |

Customers can register themselves. Admin and operator accounts are created on startup from the `ADMIN_PASSWORD` and `OPERATOR_PASSWORD` environment variables.

## Workflows

### Booking

```mermaid
stateDiagram-v2
    [*] --> PENDING: customer creates
    PENDING --> APPROVED: operator approves
    PENDING --> REJECTED: operator rejects
    PENDING --> CANCELLED: customer cancels
    APPROVED --> CANCELLED: customer cancels (before cargo moves)
    APPROVED --> IN_TRANSIT: all containers in transit
    IN_TRANSIT --> DELIVERED: all containers delivered
```

### Sailing

```mermaid
stateDiagram-v2
    [*] --> PLANNED
    PLANNED --> SCHEDULED: vessel assigned + valid route
    PLANNED --> CANCELLED
    SCHEDULED --> IN_PROGRESS: start
    SCHEDULED --> CANCELLED
    IN_PROGRESS --> COMPLETED: complete
```

### Container

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> ASSIGNED: assign to approved booking
    ASSIGNED --> LOADED: booking has a sailing
    LOADED --> IN_TRANSIT
    IN_TRANSIT --> DELIVERED
    ASSIGNED --> AVAILABLE: booking cancelled
    LOADED --> AVAILABLE: booking cancelled
```

## Business rules

**Bookings**
- Origin and destination ports must differ
- Container size must be 20 or 40 ft; cargo weight and container count must be positive
- Only `PENDING` bookings can be edited
- A booking can't be cancelled once any of its cargo is in transit; cancelling releases its containers

**Sailings and routes**
- Sailing numbers are unique; arrival must be after departure
- Port call sequence numbers are unique per sailing
- To schedule a sailing it needs an assigned vessel that is `AVAILABLE`, at least 2 port calls, and sequence numbers that run continuously from 1
- A sailing can only be edited, given a vessel, or given port calls while it is `PLANNED`

**Assigning a booking to a sailing**
- The booking must be `APPROVED` and the sailing `SCHEDULED`
- The sailing's route must visit the booking's origin port **before** its destination port
- The vessel's TEU capacity is checked against all bookings already on the sailing (20 ft = 1 TEU, 40 ft = 2 TEU)
- The sailing row is locked during assignment (pessimistic lock), so two operators can't overbook the same vessel at once

**Containers**
- Only `AVAILABLE` containers can be assigned, only to `APPROVED` bookings, and only if the size matches
- A booking can't receive more containers than it requested
- A container can only be loaded once its booking has a sailing

**Access**
- Customers can only read and change their own profile and bookings

## API endpoints

All endpoints are under `/api/v1`. Every endpoint except register and login needs an `Authorization: Bearer <token>` header.

| Method | Endpoint | Role |
|---|---|---|
| **Auth** |||
| POST | `/auth/register` | Public |
| POST | `/auth/login` | Public |
| **Customers** |||
| POST | `/customers/me` | Customer |
| GET | `/customers/{id}` | Customer (own), Admin |
| PUT | `/customers/{id}` | Customer (own), Admin |
| GET | `/customers` | Admin |
| DELETE | `/customers/{id}` | Admin |
| **Ports** |||
| POST, PUT | `/ports`, `/ports/{id}` | Operator, Admin |
| GET | `/ports`, `/ports/{id}` | Operator, Admin |
| DELETE | `/ports/{id}` | Admin |
| **Vessels** |||
| POST, PUT | `/vessels`, `/vessels/{id}` | Operator, Admin |
| GET | `/vessels`, `/vessels/{id}` | Operator, Admin |
| DELETE | `/vessels/{id}` | Admin |
| **Sailings** |||
| POST, PUT | `/sailings`, `/sailings/{id}` | Operator, Admin |
| GET | `/sailings`, `/sailings/{id}` | Operator, Admin |
| PATCH | `/sailings/{id}/assign-vessel/{vesselId}` | Operator, Admin |
| PATCH | `/sailings/{id}/schedule` · `/start` · `/complete` · `/cancel` | Operator, Admin |
| DELETE | `/sailings/{id}` | Admin |
| **Port calls** |||
| POST | `/port-calls` | Operator, Admin |
| GET | `/port-calls/{sailingId}` | Operator, Admin |
| **Bookings** |||
| POST | `/bookings` | Customer |
| GET | `/bookings/{id}` | Customer (own), Operator, Admin |
| PATCH | `/bookings/{id}` | Customer (own) |
| PATCH | `/bookings/{id}/cancel` | Customer (own) |
| GET | `/bookings` | Operator, Admin |
| PATCH | `/bookings/{id}/approve` · `/reject` | Operator, Admin |
| PATCH | `/bookings/{id}/assign-sailing/{sailingId}` | Operator, Admin |
| DELETE | `/bookings/{id}` | Admin |
| **Containers** |||
| POST, PUT | `/containers`, `/containers/{id}` | Operator, Admin |
| GET | `/containers`, `/containers/{id}`, `/containers/booking/{bookingId}` | Operator, Admin |
| PATCH | `/containers/{id}/assign-booking/{bookingId}` | Operator, Admin |
| PATCH | `/containers/{id}/load` · `/start-transit` · `/deliver` | Operator, Admin |
| DELETE | `/containers/{id}` | Admin |

## Example requests

**Log in**
```http
POST /api/v1/auth/login
Content-Type: application/json

{ "email": "operator@mnsshipping.com", "password": "your-password" }
```
```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```

**Create a booking** (customer token)
```http
POST /api/v1/bookings
Authorization: Bearer <token>
Content-Type: application/json

{
  "originPortId": "ff56b796-63b8-45d0-aed9-afeb73e79026",
  "destinationPortId": "8c71959c-c440-4600-9b62-c65bd7b997fa",
  "cargoType": "Textiles",
  "cargoWeight": 12000,
  "containerSize": 20,
  "numberOfContainers": 2
}
```

**Assign it to a sailing** (operator token)
```http
PATCH /api/v1/bookings/{bookingId}/assign-sailing/{sailingId}
Authorization: Bearer <token>
```

The Postman collection in `postman/` has a ready-made request for every endpoint.

## Error handling

Every error is returned in the same JSON format:

```json
{
  "timestamp": "2026-12-19T13:09:44.966",
  "status": 400,
  "error": "Bad Request",
  "message": "Origin Port and Destination Port cannot be the same",
  "path": "/api/v1/bookings"
}
```

| Status | When |
|---|---|
| 400 | Validation failed, invalid JSON, invalid UUID, invalid booking or port call |
| 401 | Missing, invalid or expired token; wrong login |
| 403 | Logged in, but your role isn't allowed |
| 404 | Resource or endpoint not found |
| 405 | HTTP method not supported |
| 409 | Duplicate data, invalid status change, or the record is still referenced by other data |
| 500 | Unexpected server error |

## Project structure

```text
src/main/java/com/MNS/global_shipping_platform/
├── auth/        register and login
├── user/        user entity, roles, UserDetailsService
├── security/    security config, JWT service and filter, admin/operator seeders
├── customer/    customer profiles
├── port/        ports
├── vessel/      vessels
├── sailing/     sailings, port calls, status rules
├── booking/     bookings, status rules, sailing assignment
├── container/   containers and their lifecycle
└── exception/   custom exceptions and GlobalExceptionHandler
```

Each feature package follows the same layout: `controller`, `dto`, `entity`, `repository`, `service`.

## Run locally

**Requirements:** Java 21, PostgreSQL

1. Create the database:
   ```sql
   CREATE DATABASE shipping_db;
   ```
2. Set the environment variables:

   | Variable | Required | Description |
   |---|---|---|
   | `DB_URL` | No | Default `jdbc:postgresql://localhost:5432/shipping_db` |
   | `DB_USERNAME` | No | Database user |
   | `DB_PASSWORD` | Yes | Database password |
   | `JWT_SECRET` | Yes | At least 32 characters |
   | `JWT_EXPIRATION` | No | Token lifetime in ms, default `3600000` (1 hour) |
   | `ADMIN_PASSWORD` | Yes | Creates `admin@mnsshipping.com` on first start |
   | `OPERATOR_PASSWORD` | Yes | Creates `operator@mnsshipping.com` on first start |

3. Start the app:
   ```bash
   ./mvnw spring-boot:run
   ```
   The API runs at `http://localhost:8080`. Tables are created automatically on first start.

> The admin and operator accounts are only created if they don't exist yet. Changing `ADMIN_PASSWORD` later does not change an existing admin's password.

## Testing

**Unit tests** (JUnit 5 and Mockito, covering booking, container and port call service logic):
```bash
./mvnw test
```

**API tests** (Postman, 71 requests):
1. Import `postman/MNS-Global-Shipping-Platform.postman_collection.json`
2. In the collection's **Variables** tab, set `adminPassword` and `operatorPassword`
3. Select **No Environment** and run the whole collection

The collection walks through the full shipment lifecycle as all three roles, and checks that each role is blocked from what it shouldn't do.

## Project history

| Version | What was added |
|---|---|
| **V1** | Core shipping data: customers, ports, vessels, sailings, port calls, sailing scheduling rules |
| **V2** | Booking and container workflow: approval, sailing assignment with route and TEU checks, container lifecycle, automatic booking status updates |
| **V3** | Production readiness: JWT security with 3 roles, request validation, correct HTTP status codes, unit tests, Postman test suite |

## Roadmap

- [ ] Docker and docker-compose
- [ ] CI pipeline with GitHub Actions
- [ ] Health checks with Spring Boot Actuator
- [ ] Database migrations with Flyway
- [ ] API documentation with Swagger / OpenAPI
- [ ] Pagination on list endpoints
- [ ] `GET /customers/me` and `GET /bookings/me` for customers
