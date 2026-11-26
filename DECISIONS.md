# Architectural Decisions & Assumptions (DECISIONS.md)

This document records all architectural choices, assumptions, and engineering decisions made for the **Starlight Stays & Resorts: Multi-Property Hospitality Reservation & Management System (PS004)**.

---

## 1. Stack and Release Train Versions
- **Java**: 17 baseline compatibility (Temurin OpenJDK 17 LTS).
- **Spring Boot**: `3.3.5` (latest stable 3.3.x line).
- **Spring Cloud**: `2023.0.3` (compatible with Spring Boot 3.3.x).
- **Configuration Format**: Standard Spring `application.properties` across all 5 microservices as requested.
- **Security**: Spring Security 6.x + JJWT (`0.12.6`) using standard `HS256` symmetric key encryption.
- **Service Discovery**: Netflix Eureka (`spring-cloud-starter-netflix-eureka-server` and client).
- **API Gateway**: Spring Cloud Gateway (reactive Netty-based router and centralized JWT security filter).
- **Databases**: PostgreSQL 16+ (PostgreSQL 19 local on port 5433 / Docker Compose standard PostgreSQL on 5432).
- **Inter-service Communication**: OpenFeign with Spring Cloud LoadBalancer and Resilience4j circuit breakers, retries, and time limiters.

---

## 2. Microservice Decomposition & Database-Per-Service
- **Discovery Server (Port 8761)**: Eureka Registry for service registration, heartbeats, and dynamic discovery. Configured in `discovery-server/src/main/resources/application.properties`.
- **API Gateway (Port 8080)**: Central entry point. Validates JWT, whitelists public authentication and actuator endpoints, strips/injects user headers (`X-User-Id`, `X-User-Role`, `X-User-Email`, `X-User-Property-Id`), injects `X-Correlation-Id`, handles CORS, and routes via Eureka service names (`lb://SERVICE-NAME`). Configured in `api-gateway/src/main/resources/application.properties`.
- **User Service (Port 8081, DB `users_db`)**: Dedicated to identity, role-based access control (`ADMIN`, `USER`, `PROPERTY_MANAGER`), 2FA OTP generation and verification, captcha challenges, account lockout (5 failed attempts -> 15 min lock), and password reset flows with pluggable notification (console/SMTP). Configured in `user-service/src/main/resources/application.properties`.
- **Room Service (Port 8082, DB `rooms_db`)**: Manages properties, rooms, room statuses (`ACTIVE`, `MAINTENANCE`, `INACTIVE`), and seasonal multiplier pricing rules. Includes `X-Served-By` response header to prove load balancing between multiple running instances. Configured in `room-service/src/main/resources/application.properties`.
- **Booking Service (Port 8083, DB `bookings_db`)**: Handles reservation lifecycle (`CONFIRMED`, `CANCELLED`, `COMPLETED`), availability checking, cancellation rules (free > 48 hours, 50% charge otherwise), reports (occupancy and revenue), and concurrency double-booking prevention. Configured in `booking-service/src/main/resources/application.properties`.

---

## 3. Concurrency & Double-Booking Prevention Strategy
To guarantee 100% protection against race conditions under heavy load:
1. **Application-Level Advisory Lock**: We acquire a PostgreSQL transactional advisory lock (`SELECT pg_advisory_xact_lock(:roomId)`) inside the `@Transactional` booking boundary. This serializes concurrent booking requests attempting to book the exact same room, preventing phantom reads and race conditions before insertion.
2. **Overlap Query Check**: `existing.checkInDate < :checkOutDate AND existing.checkOutDate > :checkInDate AND existing.status = 'CONFIRMED'`.
3. **Database-Level Exclusion Constraint**: PostgreSQL `btree_gist` extension constraint:
   ```sql
   ALTER TABLE bookings ADD CONSTRAINT no_overlapping_confirmed_bookings
   EXCLUDE USING gist (
       room_id WITH =,
       daterange(check_in_date, check_out_date, '[)') WITH &&
   ) WHERE (status = 'CONFIRMED');
   ```
   This guarantees at the storage engine level that two overlapping confirmed reservations can never exist for the same room. Any concurrent race condition that slips past the application layer results in a `DataIntegrityViolationException`, which the Global Exception Handler maps cleanly to `HTTP 409 Conflict`.
4. **Idempotency Protection**: To prevent duplicate submissions by the same user for the same room and dates within seconds (e.g., impatient user double-clicking "Book Now"), we enforce an idempotency check and unique user-room-date active constraint.

---

## 4. Security & Role Model
- **Token Design**:
  - `accessToken`: JWT signed with HS256, 1-hour expiration. Claims: `sub` (userId), `email`, `role`, `propertyId` (if `PROPERTY_MANAGER`).
  - `refreshToken`: Stored in DB with 7-day expiration.
  - `tempToken`: Returned in login Step 1 (valid for 5 minutes). Required alongside 6-digit OTP to complete Step 2 (2FA).
- **Role Permissions**:
  - `USER`: Can view properties, rooms, check availability, create bookings, view their own bookings (`/bookings/my`), cancel their own bookings.
  - `PROPERTY_MANAGER`: Bound to a single `propertyId`. Can manage rooms and seasonal pricing for their property only, view bookings for their property only.
  - `ADMIN`: Global administration: manage all users, assign roles, create property managers, manage all properties, rooms, seasonal pricing, view and cancel all bookings, view occupancy and revenue reports.
- **Defense in Depth**:
  - Gateway validates JWT and enriches headers.
  - Downstream services ALSO validate JWT directly with Spring Security `@PreAuthorize` method security, ensuring security even if internal network calls bypass the gateway.

---

## 5. Load Balancing & Resilience
- Gateway uses Spring Cloud LoadBalancer with `lb://ROOM-SERVICE`.
- In Docker Compose and local demonstrations, multiple instances of `room-service` (e.g., ports 8082 and 8084) register with Eureka.
- Every room service response includes `X-Served-By: <hostname>:<port>`. Calling `/rooms/instance-info` repeatedly via the Gateway alternates instances.
- Resilience4j Circuit Breaker wraps Feign client calls from `booking-service` to `room-service`. If `room-service` fails, fallback logic returns `HTTP 503 Service Unavailable` with a descriptive error JSON.

---

## 6. Seed Data & Defaults
- Admin user: `admin@starlight.com` / `Admin@123456`
- Sample Users:
  - `john@example.com` / `User@123456` (Regular USER)
  - `manager.mumbai@starlight.com` / `Manager@123456` (PROPERTY_MANAGER for Property 1)
- 3 Seed Properties:
  - Property 1: *Starlight Oceanfront Resort*, Mumbai (7 rooms, Deluxe, Suite, Villa)
  - Property 2: *Starlight Highland Palace*, Manali (6 rooms, Standard, Deluxe, Villa)
  - Property 3: *Starlight Royal Oasis*, Jaipur (8 rooms, Standard, Deluxe, Suite)
- Seasonal Pricing:
  - Peak Summer / Festive season rule (1.5x multiplier) for Mumbai.
