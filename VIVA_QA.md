# Starlight Stays — Viva Voce Technical Defense Q&A

This guide prepares the engineering team to defend the architecture, code, and security of the **Starlight Stays & Resorts (PS004)** backend microservices platform during university examination and viva evaluation.

---

## Section 1: Architecture & Microservices Fundamentals

### Q1: Why did you choose a microservices architecture instead of a monolith?
**Answer**:
Starlight Stays has distinct bounded contexts with differing scalability and operational characteristics:
1. **User Service**: High security, sensitive credentials, 2FA, low compute requirement.
2. **Room Service**: Read-heavy catalog traffic (browsing properties and checking photos/amenities) which requires horizontal scaling and caching.
3. **Booking Service**: Transaction-heavy, requires strict serializability and concurrency control to prevent double booking.
Isolating them into independent microservices with independent databases ensures that a surge in room searches does not starve booking transactions of connection pools or memory.

### Q2: What is the "Database-per-Service" pattern and why is it important here?
**Answer**:
Each microservice owns its own private database (`users_db`, `rooms_db`, `bookings_db`). No service is allowed to execute direct SQL queries or joins across another service's tables.
- **Loose Coupling**: Schema changes in `room-service` cannot break `booking-service` queries.
- **Fault Isolation**: A slow table lock or database crash in `bookings_db` leaves user authentication operational.
- **Independent Scaling**: The database tier can scale each database replica or IOPS profile according to write intensity.

### Q3: How do services communicate with each other?
**Answer**:
Inter-service communication is synchronous REST over HTTP using **OpenFeign** declarative clients with **Spring Cloud LoadBalancer** and **Netflix Eureka** service discovery:
- `booking-service` calls `room-service` using `@FeignClient(name = "ROOM-SERVICE")`.
- Physical IP addresses and ports are never hard-coded; they are resolved dynamically from Eureka.
- Resilience4j wraps every Feign call with a CircuitBreaker, Retry, and TimeLimiter.

---

## Section 2: Concurrency & Double-Booking Prevention

### Q4: How does Starlight Stays guarantee that two users cannot double-book the same room for the same date?
**Answer**:
We implement a **3-tier defense-in-depth model**:
1. **Application Logic**: Range query checking `(existing.checkIn < new.checkOut AND existing.checkOut > new.checkIn AND status = 'CONFIRMED')`.
2. **PostgreSQL Advisory Lock (`pg_advisory_xact_lock`)**: Inside `@Transactional`, an exclusive transaction-scoped advisory lock is acquired on `roomId`. This serializes all concurrent reservation attempts for that specific room at the database engine level without locking unaffected rooms or properties.
3. **Database Exclusion Constraint (`btree_gist`)**: As the final immutable safeguard:
   ```sql
   ALTER TABLE bookings ADD CONSTRAINT bookings_no_overlap EXCLUDE USING gist (
       room_id WITH =,
       daterange(check_in_date, check_out_date, '[)') WITH &&
   ) WHERE (status = 'CONFIRMED');
   ```
   If two requests somehow execute simultaneously, the database engine raises an exclusion violation, which our `GlobalExceptionHandler` converts to an HTTP `409 Conflict`.

### Q5: What is the difference between an Advisory Lock and standard Table/Row Locks (`SELECT ... FOR UPDATE`)?
**Answer**:
A `SELECT ... FOR UPDATE` row lock requires an existing row in the table to lock. When a room has *no* existing bookings on the requested dates, there is no row to lock! Locking the entire `bookings` table would serialize all reservations across all properties, destroying throughput.
A PostgreSQL **advisory lock** (`pg_advisory_xact_lock(roomId)`) creates an application-defined mutex lock managed by PostgreSQL’s lock manager using an arbitrary 64-bit integer (`roomId`). It requires no existing table row and only blocks threads attempting to book the *same room*. It automatically releases when the transaction commits or rolls back.

### Q6: Can a guest check in on the same day another guest checks out (back-to-back bookings)?
**Answer**:
Yes. Our date overlap query uses strict inequality:
`existing.checkIn < new.checkOut AND existing.checkOut > new.checkIn`
If Guest A checks out on `2026-12-05` and Guest B checks in on `2026-12-05`:
`existing.checkOut (Dec 5) > new.checkIn (Dec 5)` is **FALSE**.
Therefore, no overlap is detected, and back-to-back bookings are cleanly accepted. This is verified in our test `createBooking_backToBack_allowed()`.

---

## Section 3: Authentication, Security & 2FA

### Q7: Describe the Two-Factor Authentication (2FA) workflow.
**Answer**:
1. **Step 1 (`POST /auth/login`)**: The user provides email, password, and a solved CAPTCHA answer. If valid, the system generates a cryptographically secure 6-digit OTP (hashed in DB with a 5-minute expiry) and returns a short-lived `tempToken` (JWT with `type=2FA_TEMP`).
2. **Step 2 (`POST /auth/verify-otp`)**: The user provides `tempToken` and the 6-digit OTP. The service verifies the OTP hash and expiry, then issues a full `accessToken` (1 hour) and a `refreshToken` (7 days).
This prevents single-factor credential stuffing and ensures two independent proofs of identity.

### Q8: How does the system defend against brute-force password guessing?
**Answer**:
In `AuthService.java`:
- Every failed login increments the user's `failedAttempts` counter.
- When `failedAttempts >= 5`, the account's `lockedUntil` timestamp is set to `LocalDateTime.now().plusMinutes(15)`.
- Any subsequent attempt triggers `AccountLockedException` (HTTP 423 / 400).
- Successful login resets `failedAttempts` to 0.

### Q9: Why is JWT validated at the Gateway AND downstream microservices?
**Answer**:
This is the **Zero Trust Defense-in-Depth** pattern:
1. **API Gateway**: Rejects unauthenticated traffic early before it consumes internal network bandwidth or reaches service threads. It extracts claims and injects trusted identity headers (`X-User-Id`, `X-User-Role`, `X-User-Email`).
2. **Downstream Microservices**: If a bad actor gains access inside the internal network or bypasses the gateway, the downstream service's `JwtAuthenticationFilter` and Spring Security `@PreAuthorize` annotations independently validate the JWT signature.

---

## Section 4: Resilience, Routing & Load Balancing

### Q10: What happens if `room-service` goes down while a user is making a booking?
**Answer**:
`booking-service` wraps calls to `room-service` with Resilience4j:
- When `room-service` is unreachable or times out, OpenFeign triggers `RoomServiceClientFallback.java`.
- The fallback throws `ServiceUnavailableException("Room service is currently unavailable. Please try again later.")`.
- `GlobalExceptionHandler` intercepts this and returns HTTP `503 Service Unavailable` with a clean JSON body, preventing thread starvation or unhandled 500 crashes.

### Q11: How does client-side load balancing work in this project?
**Answer**:
- Spring Cloud LoadBalancer is integrated with OpenFeign and Spring Cloud Gateway.
- Multiple instances of `room-service` register under the logical name `ROOM-SERVICE` in Eureka.
- When `booking-service` or the Gateway requests `http://ROOM-SERVICE/rooms/...`, Spring Cloud LoadBalancer queries the Eureka cache and selects an active instance using a round-robin algorithm.
- Each instance sets the `X-Served-By: host:port` response header so clients can verify load distribution.

### Q12: How are correlation IDs used for distributed tracing?
**Answer**:
- `CorrelationIdFilter` on the API Gateway checks incoming requests for `X-Correlation-Id`. If absent, it generates a unique UUID.
- The Gateway adds this header to downstream requests.
- `FeignClientConfig` on `booking-service` inspects `RequestContextHolder` and forwards `X-Correlation-Id` on outgoing Feign calls.
- Every service's `GlobalExceptionHandler` includes `correlationId` in error JSON responses, enabling end-to-end log tracing across distributed containers.

---

## Section 5: Database & Dynamic Pricing

### Q13: How does the dynamic seasonal pricing algorithm work?
**Answer**:
In `PricingCalculator.java`:
- The service iterates day-by-day from `checkInDate` to `checkOutDate.minusDays(1)`.
- For each night, it queries active `SeasonalPricing` rules for that property where the night falls within `[startDate, endDate]`.
- If a seasonal rule matches, `nightPrice = basePrice * multiplier`. Otherwise, `nightPrice = basePrice`.
- Total price is the exact sum of all nightly prices.

### Q14: Explain the 48-hour cancellation policy.
**Answer**:
In `BookingService.java`:
- Check-in time is standardized to 14:00 (2 PM) on `checkInDate`.
- Hours between `LocalDateTime.now()` and check-in are computed via `ChronoUnit.HOURS.between()`.
- If `hours > 48`: Cancellation charge is `0.00`, and full refund is granted.
- If `hours <= 48`: Cancellation charge is `50%` of `totalAmount`.
- In both cases, status is set to `CANCELLED`, releasing the date range immediately for new bookings.
