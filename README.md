# MNS Global Shipping Platform
 
A backend REST API for managing container shipping operations: ports, vessels, sailings, customer bookings and container tracking, with role-based access for customers, operators and admins.
 
## Tech stack
 
- Java 21, Spring Boot 4
- Spring Security with JWT authentication
- Spring Data JPA (Hibernate), PostgreSQL
- Bean Validation, JUnit
- Postman for API testing
 
## Roles
 
| Role | Can do |
|---|---|
| **CUSTOMER** | Register, manage own profile, create, update and cancel own bookings |
| **OPERATOR** | Manage ports, vessels, sailings, port calls and containers; approve or reject bookings; assign bookings to sailings |
| **ADMIN** | Everything an operator can do, plus deletes and viewing all customers |
 
## Shipment workflow
 
```
Ports + Vessel -> Sailing -> Port calls -> Assign vessel -> Schedule
Customer profile -> Booking (PENDING) -> Approve -> Assign to sailing
Containers -> Assign to booking -> Load -> Sailing starts -> In transit -> Delivered
```
 
Business rules enforced by the API:
- Booking and sailing status changes follow a fixed set of allowed transitions
- A booking can only join a sailing whose route visits the origin port before the destination port
- Vessel TEU capacity is checked when a booking is assigned (20 ft = 1 TEU, 40 ft = 2 TEU)
- A booking moves to `IN_TRANSIT` and then `DELIVERED` automatically as its containers move
- Customers can only see and change their own profile and bookings
 
## Run locally
 
**Requirements:** Java 21, PostgreSQL
 
1. Create a database:
   ```sql
   CREATE DATABASE shipping_db;
   ```
2. Set environment variables:
 
   | Variable | Description |
   |---|---|
   | `DB_URL` | e.g. `jdbc:postgresql://localhost:5432/shipping_db` |
   | `DB_USERNAME` | Database user |
   | `DB_PASSWORD` | Database password |
   | `JWT_SECRET` | At least 32 characters |
   | `JWT_EXPIRATION` | Token lifetime in ms (default `3600000`) |
   | `ADMIN_PASSWORD` | Creates `admin@mnsshipping.com` on first start |
   | `OPERATOR_PASSWORD` | Creates `operator@mnsshipping.com` on first start |
 
3. Start the app:
   ```bash
   ./mvnw spring-boot:run
   ```
   The API runs at `http://localhost:8080`.
 
## API overview
 
All endpoints are under `/api/v1`. Every endpoint except register and login needs an `Authorization: Bearer <token>` header.
 
| Resource | Base path |
|---|---|
| Auth | `/auth/register`, `/auth/login` |
| Customers | `/customers` |
| Ports | `/ports` |
| Vessels | `/vessels` |
| Sailings | `/sailings` |
| Port calls | `/port-calls` |
| Bookings | `/bookings` |
| Containers | `/containers` |
 
Errors are returned as JSON with `timestamp`, `status`, `error`, `message` and `path`.
 
## Testing
 
- Unit tests: `./mvnw test`
- API tests: import the Postman collection from `postman/`, set `adminPassword` and `operatorPassword` in the collection variables, and run the whole collection. It covers every endpoint for all three roles, including permission checks.
 
## Roadmap
 
- [ ] Docker and docker-compose
- [ ] CI pipeline with GitHub Actions
- [ ] Health checks with Spring Boot Actuator
- [ ] Database migrations with Flyway
 
