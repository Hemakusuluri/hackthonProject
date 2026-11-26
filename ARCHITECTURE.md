# System Architecture & Technical Specifications (ARCHITECTURE.md)

This document provides complete architectural specifications, component interactions, sequence diagrams, and entity-relationship models for the **Starlight Stays & Resorts** distributed platform.

---

## 1. High-Level Component Architecture

```mermaid
flowchart TD
    Client["Client / Postman / Automated Tests"] -->|HTTP / JSON| Gateway["API Gateway (Port 8080)"]
    Gateway -->|Service Discovery| Eureka["Discovery Server - Eureka (Port 8761)"]
    
    subgraph Microservices ["Microservices Layer (Docker / JVM)"]
        UserService["User Service (Port 8081)"]
        RoomService1["Room Service - Instance 1 (Port 8082)"]
        RoomService2["Room Service - Instance 2 (Port 8084)"]
        BookingService["Booking Service (Port 8083)"]
    end

    Gateway -->|lb://USER-SERVICE| UserService
    Gateway -->|lb://ROOM-SERVICE (Load Balanced)| RoomService1
    Gateway -->|lb://ROOM-SERVICE (Load Balanced)| RoomService2
    Gateway -->|lb://BOOKING-SERVICE| BookingService

    BookingService -->|OpenFeign + Resilience4j| RoomService1
    BookingService -->|OpenFeign + Resilience4j| RoomService2

    subgraph DataTier ["Persistence Tier (Database-per-Service)"]
        UsersDB[("PostgreSQL: users_db")]
        RoomsDB[("PostgreSQL: rooms_db")]
        BookingsDB[("PostgreSQL: bookings_db + btree_gist")]
    end

    UserService --> UsersDB
    RoomService1 --> RoomsDB
    RoomService2 --> RoomsDB
    BookingService --> BookingsDB
```

---

## 2. Authentication & Two-Factor (2FA) Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor User as Client
    participant GW as API Gateway
    participant US as User Service
    participant DB as users_db
    participant NS as Notification Service

    User->>GW: GET /auth/captcha
    GW->>US: Forward GET /auth/captcha
    US->>US: Generate math challenge & captchaId
    US-->>User: 200 OK { captchaId, question }

    User->>GW: POST /auth/login { email, password, captchaId, captchaAnswer }
    GW->>US: Forward POST /auth/login
    US->>US: Validate Captcha & Verify Password (BCrypt)
    US->>DB: Check failed attempts & lock status
    US->>US: Generate 6-digit OTP & tempToken
    US->>DB: Store hashed OTP (5-min expiry)
    US->>NS: Deliver OTP (Console log / SMTP)
    US-->>User: 200 OK { tempToken, message: "OTP sent" }

    User->>GW: POST /auth/verify-otp { tempToken, otp }
    GW->>US: Forward POST /auth/verify-otp
    US->>DB: Validate OTP hash & expiration
    US->>US: Generate HS256 Access Token & Refresh Token
    US-->>User: 200 OK { accessToken, refreshToken, tokenType: "Bearer" }
```

---

## 3. High-Concurrency Reservation Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor User as Client
    participant GW as API Gateway
    participant BS as Booking Service
    participant RS as Room Service (via Feign)
    participant BDB as PostgreSQL bookings_db

    User->>GW: POST /bookings (Bearer JWT + Payload)
    GW->>GW: Validate JWT signature & extract claims
    GW->>BS: Forward with X-User-Id, X-User-Role headers
    BS->>BS: Validate dates (today <= checkIn < checkOut <= 30 nights)
    BS->>RS: Feign GET /rooms/{roomId}
    RS-->>BS: RoomDetails { status: ACTIVE, capacity, price }
    
    BS->>BDB: BEGIN TRANSACTION
    BS->>BDB: SELECT pg_advisory_xact_lock(roomId)
    Note over BS,BDB: Serializes concurrent attempts for this room
    BS->>BDB: Check overlapping CONFIRMED bookings
    alt Overlap Detected
        BS->>BDB: ROLLBACK
        BS-->>User: 409 Conflict ("Room already booked for selected dates")
    else Room Available
        BS->>BDB: INSERT INTO bookings (CONFIRMED)
        Note over BDB: btree_gist Exclusion Constraint validates no overlap
        BS->>BDB: COMMIT TRANSACTION
        BS-->>User: 201 Created { bookingReference, totalAmount, status: "CONFIRMED" }
    end
```

---

## 4. Cancellation & Policy Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor User as Client / Admin
    participant GW as API Gateway
    participant BS as Booking Service
    participant BDB as PostgreSQL bookings_db

    User->>GW: PUT /bookings/{id}/cancel
    GW->>BS: Forward with X-User-Id & X-User-Role
    BS->>BDB: Find booking by ID
    BS->>BS: Verify ownership or ADMIN role
    BS->>BS: Check status != CANCELLED and != COMPLETED
    BS->>BS: Calculate time difference: checkInDate - now()
    alt Hours to Check-In > 48 Hours
        BS->>BS: cancellationCharge = 0.00 (Free cancellation)
    else Hours to Check-In <= 48 Hours
        BS->>BS: cancellationCharge = 50% of totalAmount
    end
    BS->>BDB: UPDATE bookings SET status = 'CANCELLED', cancellationCharge, cancelledAt = now()
    Note over BS,BDB: Room dates immediately released for new bookings
    BS-->>User: 200 OK { status: "CANCELLED", cancellationCharge, refundAmount }
```

---

## 5. Database Schemas & Entity Relationship (ER) Diagrams

### 5.1 User Service Database (`users_db`)
```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar phone
        varchar password_hash
        varchar role
        boolean enabled
        int failed_attempts
        timestamp locked_until
        timestamp created_at
        bigint property_id
    }
    OTP_TOKENS {
        bigint id PK
        varchar email
        varchar otp_hash
        varchar temp_token UK
        timestamp expires_at
        boolean used
    }
    PASSWORD_RESET_TOKENS {
        bigint id PK
        varchar email
        varchar token UK
        timestamp expires_at
        boolean used
    }
    USERS ||--o{ OTP_TOKENS : generates
    USERS ||--o{ PASSWORD_RESET_TOKENS : requests
```

### 5.2 Room Service Database (`rooms_db`)
```mermaid
erDiagram
    PROPERTIES {
        bigint id PK
        varchar name
        varchar city
        varchar address
        text description
        boolean active
    }
    ROOMS {
        bigint id PK
        bigint property_id FK
        varchar room_number
        varchar type
        int capacity
        numeric base_price_per_night
        text amenities
        varchar status
        bigint version
    }
    SEASONAL_PRICING {
        bigint id PK
        bigint property_id FK
        varchar name
        date start_date
        date end_date
        numeric multiplier
    }
    PROPERTIES ||--o{ ROOMS : contains
    PROPERTIES ||--o{ SEASONAL_PRICING : applies_to
```

### 5.3 Booking Service Database (`bookings_db`)
```mermaid
erDiagram
    BOOKINGS {
        bigint id PK
        varchar booking_reference UK
        bigint user_id
        bigint room_id
        bigint property_id
        date check_in_date
        date check_out_date
        int guests
        numeric total_amount
        varchar status
        numeric cancellation_charge
        timestamp cancelled_at
        timestamp created_at
        bigint version
    }
```

---

## 6. Architectural Insights & Design Rationale

1. **Why Microservices vs Monolith?**
   - Starlight Stays manages hospitality properties subject to sudden seasonal spikes during holiday booking drives. Separating User Administration from the high-throughput Booking and Availability engines ensures high scalability and failure isolation: a surge in browsing or booking requests does not degrade user authentication or administrative operations.
2. **Why Database-Per-Service?**
   - Enforces loose coupling and prevents hidden cross-domain dependencies. Services interact strictly via documented REST contracts and DTOs.
3. **Double-Booking Defense-in-Depth**:
   - Level 1: Application-level transaction advisory lock (`pg_advisory_xact_lock(roomId)`). This prevents simultaneous threads from entering the overlap check window concurrently.
   - Level 2: Optimistic JPA locking (`@Version`) preventing lost updates.
   - Level 3: PostgreSQL storage-level `btree_gist` Exclusion Constraint. Even if multiple service instances race, the relational engine guarantees at the block level that no two rows with `status = 'CONFIRMED'` have intersecting date ranges for the same room.
4. **Resilience & Fault Tolerance**:
   - Booking service incorporates Resilience4j Circuit Breakers, Retries with exponential backoff, and Time Limiters for Feign calls to Room Service.
