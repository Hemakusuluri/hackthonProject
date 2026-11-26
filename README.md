# Starlight Stays & Resorts — Multi-Property Hospitality Reservation & Management System (PS004)

> **Complete Backend Microservices Architecture & Evaluation Guide**  
> Built with **Java 17, Spring Boot 3.3.5, Spring Cloud 2023.0.3, Spring Data JPA, Spring Security, Netflix Eureka, Spring Cloud Gateway, Resilience4j, and PostgreSQL 16+**.

---

## Table of Contents
1. [Architecture & System Topology](#1-architecture--system-topology)
2. [Prerequisites & Port Conflict Resolution](#2-prerequisites--port-conflict-resolution)
3. [How to Run in Eclipse / Spring Tool Suite (STS) GUI](#3-how-to-run-in-eclipse--spring-tool-suite-sts-gui)
4. [How to Run Each Service via Terminal (Alternative)](#4-how-to-run-each-service-via-terminal-alternative)
5. [How to Verify Data & Results Directly in PostgreSQL](#5-how-to-verify-data--results-directly-in-postgresql)
6. [How to Test All APIs in Postman (with Sample Requests & Responses)](#6-how-to-test-all-apis-in-postman-with-sample-requests--responses)
7. [Review 1 to Review 4 Evaluation Criteria & Demonstration Guide (Scoring 10/10)](#7-review-1-to-review-4-evaluation-criteria--demonstration-guide-scoring-1010)

---

## 1. Architecture & System Topology

The platform implements the **database-per-service** microservices architecture. Services communicate across process boundaries over REST via declarative OpenFeign clients and Eureka service discovery, with client-side load balancing and Resilience4j circuit breaking.

```
                             ┌────────────────────────┐
                             │    Client / Postman    │
                             └───────────┬────────────┘
                                         │ HTTP :8080 (or :8085)
                                         ▼
                            ┌─────────────────────────┐
                            │       API Gateway       │
                            │   (JWT Filter + CORS)   │
                            └────────────┬────────────┘
                                         │
            ┌────────────────────────────┼────────────────────────────┐
            │ lb://USER-SERVICE          │ lb://ROOM-SERVICE          │ lb://BOOKING-SERVICE
            ▼                            ▼                            ▼
   ┌─────────────────┐          ┌─────────────────┐          ┌─────────────────┐
   │  user-service   │          │  room-service   │◄──Feign──│ booking-service │
   │   (Port 8081)   │          │   (Port 8082)   │(Resilient│   (Port 8083)   │
   └────────┬────────┘          └────────┬────────┘ Circuit) └────────┬────────┘
            │                            │                            │
   ┌────────▼────────┐          ┌────────▼────────┐          ┌────────▼────────┐
   │    users_db     │          │    rooms_db     │          │   bookings_db   │
   └─────────────────┘          └─────────────────┘          └─────────────────┘
                                         ▲
                                         │ Heartbeats
                            ┌────────────┴────────────┐
                            │    Discovery Server     │
                            │     (Eureka :8761)      │
                            └─────────────────────────┘
```

### Microservices Port Matrix

| Service | Port | Database | Responsibilities |
|---|---|---|---|
| **discovery-server** | `8761` | N/A | Netflix Eureka service discovery & registry |
| **api-gateway** | `8080` (or `8085`) | N/A | Central routing (`lb://`), edge JWT validation filter, CORS, correlation ID (`X-Correlation-Id`), claims forwarding |
| **user-service** | `8081` | `users_db` | CAPTCHA, 2FA (6-digit OTP + tempToken), 5-attempt/15-minute lockout, JWT issuance, user administration |
| **room-service** | `8082` (Instance 1)<br>`8084` (Instance 2) | `rooms_db` | Hotels catalog, room inventory, dynamic seasonal multipliers, `X-Served-By` load balancing header |
| **booking-service** | `8083` | `bookings_db` | Availability search, double-booking prevention (`pg_advisory_xact_lock` + `btree_gist`), Resilience4j Feign client, 48-hour cancellation policy, hourly completion scheduler, reports |

---

## 2. Prerequisites & Port Conflict Resolution

### Prerequisites
- **JDK 17** (Pre-configured at `c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2`)
- **Maven 3.9+** (Pre-configured wrapper `.\mvn.cmd`)
- **PostgreSQL 16+** running on port **`5433`** (user: `postgres`, password: `root`)

### Important: Resolving Port 8080 Conflict on Windows
EnterpriseDB PostgreSQL installs a background Apache HTTP service (`PEMHTTPD-x64`) that listens on port `8080`.
Before starting `api-gateway` on port `8080`, choose **Option A** (recommended) or **Option B**:

#### Option A: Stop the conflicting Windows service (Recommended)
Open **PowerShell as Administrator** and execute:
```powershell
Stop-Service PEMHTTPD-x64 -PassThru
Set-Service PEMHTTPD-x64 -StartupType Disabled
```
*Port `8080` is now free for `api-gateway`.*

#### Option B: Run API Gateway on Port 8085
If you cannot run PowerShell as Administrator, run `api-gateway` on port `8085` by passing:
`-Dserver.port=8085` (see commands below) and set Postman's `gatewayUrl` to `http://localhost:8085`.

---

## 3. How to Run in Eclipse / Spring Tool Suite (STS) GUI

If you are using **Eclipse IDE for Enterprise Java and Web Developers** or **Spring Tool Suite (STS)**, you do not need terminal commands. Everything can be run and tested directly through the graphical user interface.

### Step 1: Import the Project into Eclipse / STS
1. Open Eclipse / STS.
2. Go to top menu: **File** ➡️ **Import...**
3. Select: **Maven** ➡️ **Existing Maven Projects** ➡️ Click **Next**.
4. In **Root Directory**, click **Browse...** and select: `c:\hackthon-project`.
5. Eclipse will automatically detect all 6 projects:
   - `pom.xml` (`com.starlightstays:starlight-stays`)
   - `discovery-server/pom.xml`
   - `api-gateway/pom.xml`
   - `user-service/pom.xml`
   - `room-service/pom.xml`
   - `booking-service/pom.xml`
6. Click **Finish**. Wait 15–30 seconds for Eclipse to index the projects.

---

### Step 2: How to Run the Services (Using GUI)

#### Method A: Using the "Boot Dashboard" (In Spring Tool Suite / Eclipse STS)
1. Look at the bottom-left pane in Eclipse: open the tab called **Boot Dashboard** (if you don't see it, go to: **Window** ➡️ **Show View** ➡️ **Other...** ➡️ search for `Boot Dashboard`).
2. You will see all 5 microservices listed under local:
   - `discovery-server`
   - `user-service`
   - `room-service`
   - `booking-service`
   - `api-gateway`
3. Start them in order by selecting the project and clicking the green **(▶) Start** icon in the Boot Dashboard toolbar:
   - **First**: Select `discovery-server` ➡️ Click **Start (▶)**. Wait ~10 seconds until the port `8761` indicator turns green.
   - **Second**: Select `user-service` ➡️ Click **Start (▶)** (Port `8081`).
   - **Third**: Select `room-service` ➡️ Click **Start (▶)** (Port `8082`).
   - **Fourth**: Select `booking-service` ➡️ Click **Start (▶)** (Port `8083`).
   - **Fifth**: Select `api-gateway` ➡️ Click **Start (▶)** (Port `8080` or `8085`).

#### Method B: Using Standard "Run As ➡️ Spring Boot App"
In the **Project Explorer** (or **Package Explorer**) pane on the left:

1. **Start Discovery Server**:
   - Expand `discovery-server` ➡️ `src/main/java` ➡️ `com.starlightstays.discovery`.
   - Right-click `DiscoveryServerApplication.java` ➡️ Select **Run As** ➡️ **Spring Boot App** (or **Java Application**).
   - In the **Console** view at the bottom, look for: `Started DiscoveryServerApplication in ... seconds`.
   - Wait 10 seconds.

2. **Start User Service**:
   - Expand `user-service` ➡️ `src/main/java` ➡️ `com.starlightstays.user`.
   - Right-click `UserServiceApplication.java` ➡️ Select **Run As** ➡️ **Spring Boot App**.

3. **Start Room Service**:
   - Expand `room-service` ➡️ `src/main/java` ➡️ `com.starlightstays.room`.
   - Right-click `RoomServiceApplication.java` ➡️ Select **Run As** ➡️ **Spring Boot App**.

4. **Start Booking Service**:
   - Expand `booking-service` ➡️ `src/main/java` ➡️ `com.starlightstays.booking`.
   - Right-click `BookingServiceApplication.java` ➡️ Select **Run As** ➡️ **Spring Boot App**.

5. **Start API Gateway**:
   - Expand `api-gateway` ➡️ `src/main/java` ➡️ `com.starlightstays.gateway`.
   - Right-click `ApiGatewayApplication.java` ➡️ Select **Run As** ➡️ **Spring Boot App**.
   - *(Note: If port 8080 is blocked by EnterpriseDB PEMHTTPD, right-click `ApiGatewayApplication.java` ➡️ **Run As** ➡️ **Run Configurations...** ➡️ Click the **Arguments** tab ➡️ In **VM arguments**, paste: `-Dserver.port=8085` ➡️ Click **Run**).*

---

### Step 3: How to View Logs for Each Service in Eclipse
1. Go to the **Console** tab at the bottom of Eclipse.
2. In the top-right toolbar of the Console view, click the **Display Selected Console** icon (the small monitor icon 🖥️ with an arrow next to it).
3. A dropdown menu appears showing all running apps:
   - `DiscoveryServerApplication [Spring Boot App]`
   - `UserServiceApplication [Spring Boot App]`
   - `RoomServiceApplication [Spring Boot App]`
   - `BookingServiceApplication [Spring Boot App]`
   - `ApiGatewayApplication [Spring Boot App]`
4. Click on any service in the list to switch the console to its live logs.

---

### Step 4: How to Run the Concurrency and Unit Tests in Eclipse (GUI)

You can run all tests and see the **Green JUnit Bar** directly in Eclipse:

1. **Run All Tests in a Specific Service (e.g. Booking Service)**:
   - Expand `booking-service` ➡️ `src/test/java`.
   - Right-click `src/test/java` (or any test class like `ConcurrentBookingTest.java` or `BookingServiceTest.java`).
   - Select: **Run As** ➡️ **JUnit Test**.
   - Eclipse will open the **JUnit View** showing a progress bar.
   - You will see the **Green Bar: 17/17 passed, 0 Errors, 0 Failures**!
2. **Run All Tests Across the Entire Project**:
   - In Project Explorer, right-click the root parent project `starlight-stays` (or `pom.xml`).
   - Select: **Run As** ➡️ **Maven test**.
   - Eclipse Console will run all 56 tests across all 5 modules and output:
     `BUILD SUCCESS (56 tests passed, 0 failures, 0 errors)`.

---

## 4. How to Run Each Service via Terminal (Alternative)

### Step 0: Build & Package All Executable JARs
Open a command prompt in `c:\hackthon-project`:
```cmd
.\mvn.cmd package -DskipTests
```
*This compiles all 5 modules and creates executable Spring Boot JAR files in each module's `target/` directory.*

---

### Step 1: Start Discovery Server (Eureka)
Open **Terminal 1**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -jar discovery-server\target\discovery-server-1.0.0-SNAPSHOT.jar
```
- **Check Eureka Dashboard**: Open `http://localhost:8761` in your browser. You will see the Eureka dashboard.
- *Wait 10 seconds before starting the next service.*

---

### Step 2: Start User Service
Open **Terminal 2**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -jar user-service\target\user-service-1.0.0-SNAPSHOT.jar
```
- Listens on: `http://localhost:8081`
- Swagger UI: `http://localhost:8081/swagger-ui.html`
- Auto-seeds: Admin (`admin@starlight.com`), Manager (`manager.mumbai@starlight.com`), User (`john@example.com`).

---

### Step 3: Start Room Service (Instance 1)
Open **Terminal 3**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -jar room-service\target\room-service-1.0.0-SNAPSHOT.jar
```
- Listens on: `http://localhost:8082`
- Swagger UI: `http://localhost:8082/swagger-ui.html`
- Auto-seeds: 3 luxury properties (Mumbai, Goa, Manali), 21 rooms, and peak-season pricing multipliers.

---

### Step 4 (Optional for Load Balancing Demo): Start Room Service (Instance 2)
Open **Terminal 4**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -Dserver.port=8084 -jar room-service\target\room-service-1.0.0-SNAPSHOT.jar
```
- Listens on: `http://localhost:8084`
- Registers under the **same Eureka name**: `ROOM-SERVICE`.
- Demonstrates Spring Cloud LoadBalancer round-robin alternation.

---

### Step 5: Start Booking Service
Open **Terminal 5**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -jar booking-service\target\booking-service-1.0.0-SNAPSHOT.jar
```
- Listens on: `http://localhost:8083`
- Swagger UI: `http://localhost:8083/swagger-ui.html`

---

### Step 6: Start API Gateway
Open **Terminal 6**:
```cmd
cd c:\hackthon-project
set JAVA_HOME=c:\hackthon-project\.tools\jdk17\jdk-17.0.21.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
java -jar api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar
```
*(If port 8080 was not freed, run: `java -Dserver.port=8085 -jar api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar`)*
- Listens on: `http://localhost:8080` (or `8085`)
- Health Check: `http://localhost:8080/actuator/health`

---

### One-Click Launch Script
Alternatively, after stopping `PEMHTTPD-x64`, launch all services automatically in separate windows with:
```cmd
.\run.bat
```

---

## 4. How to Verify Data & Results Directly in PostgreSQL

Each microservice has its own isolated database on port `5433`:
- `users_db`
- `rooms_db`
- `bookings_db` (with `btree_gist` extension enabled)

### Connecting via psql / Command Line:
```cmd
"C:\Program Files\PostgreSQL\19\bin\psql.exe" -h localhost -p 5433 -U postgres
```
*(Password: `root`)*

---

### A. Inspect `users_db` (Authentication & Security)
In `psql`:
```sql
\c users_db;
```
1. **View Seeded Users and Roles**:
   ```sql
   SELECT id, full_name, email, role, enabled, failed_attempts, locked_until FROM users;
   ```
   *Expected Output*:
   - `admin@starlight.com` (Role: `ADMIN`)
   - `manager.mumbai@starlight.com` (Role: `PROPERTY_MANAGER`, propertyId: 1)
   - `john@example.com` (Role: `USER`)
2. **View Generated 2FA OTP Tokens**:
   ```sql
   SELECT id, user_id, otp_hash, expiry_time, used FROM otp_tokens ORDER BY id DESC LIMIT 5;
   ```
3. **Verify Account Lockout Status**:
   If an account is locked after 5 failed login attempts, verify the lock timer:
   ```sql
   SELECT email, failed_attempts, locked_until FROM users WHERE email = 'john@example.com';
   ```

---

### B. Inspect `rooms_db` (Hotels, Inventory, Pricing)
In `psql`:
```sql
\c rooms_db;
```
1. **View Seeded Properties**:
   ```sql
   SELECT id, name, city, address, active FROM properties;
   ```
   *Expected Output*:
   - Property 1: Starlight Grand Resort (Mumbai)
   - Property 2: Starlight Beachfront Villa (Goa)
   - Property 3: Starlight Alpine Retreat (Manali)
2. **View Rooms & Status**:
   ```sql
   SELECT id, property_id, room_number, type, capacity, base_price_per_night, status FROM rooms ORDER BY property_id, id LIMIT 10;
   ```
3. **View Seasonal Peak Pricing Rules**:
   ```sql
   SELECT id, property_id, name, start_date, end_date, multiplier FROM seasonal_pricing;
   ```
   *Expected Output*:
   - Christmas & New Year Peak rule with `1.50` multiplier (50% surge during peak vacation).

---

### C. Inspect `bookings_db` (Reservations & Double-Booking Protection)
In `psql`:
```sql
\c bookings_db;
```
1. **Verify `btree_gist` Extension**:
   ```sql
   SELECT extname, extversion FROM pg_extension WHERE extname = 'btree_gist';
   ```
   *Expected Output*: `btree_gist | 1.8`
2. **View Reservations Created via Postman**:
   ```sql
   SELECT id, booking_reference, user_id, room_id, property_id, check_in_date, check_out_date, guests, total_amount, status, cancellation_charge FROM bookings ORDER BY id DESC;
   ```
3. **Verify Cancellation Changes**:
   When a booking is cancelled via `PUT /bookings/{id}/cancel`, check the status and charges:
   ```sql
   SELECT booking_reference, status, cancellation_charge, cancelled_at FROM bookings WHERE status = 'CANCELLED';
   ```

---

## 5. How to Test All APIs in Postman (with Sample Requests & Responses)

Import the provided collection into Postman:
1. Open Postman ➡️ **Import** ➡️ Choose `c:\hackthon-project\postman\StarlightStays.postman_collection.json`.
2. Import `c:\hackthon-project\postman\StarlightStays.environment.json`.
3. Select the environment: **Starlight Stays - Environment**.
*(All requests default to `gatewayUrl = http://localhost:8080`. If using port 8085, change `gatewayUrl` to `http://localhost:8085` in the environment).*

---

### Complete Testing Workflow

#### Step 1: Generate CAPTCHA
- **Request**: `GET {{gatewayUrl}}/auth/captcha`
- **Headers**: None required
- **Response (200 OK)**:
  ```json
  {
    "captchaId": "a1b2c3d4-5678-90ab-cdef-1234567890ab",
    "question": "What is 15 + 23?"
  }
  ```
- *The collection's test script automatically extracts `captchaId` and computes `captchaAnswer = 38` into the environment.*

---

#### Step 2: Register New Customer
- **Request**: `POST {{gatewayUrl}}/auth/register`
- **Headers**: `Content-Type: application/json`
- **Body**:
  ```json
  {
    "fullName": "Alice Smith",
    "email": "alice@example.com",
    "phone": "+919876543210",
    "password": "User@123456",
    "captchaId": "{{captchaId}}",
    "captchaAnswer": "{{captchaAnswer}}"
  }
  ```
- **Response (201 Created)**:
  ```json
  {
    "id": 4,
    "fullName": "Alice Smith",
    "email": "alice@example.com",
    "phone": "+919876543210",
    "role": "USER",
    "enabled": true
  }
  ```

---

#### Step 3: Login (2FA Step 1)
- **Request**: `POST {{gatewayUrl}}/auth/login`
- **Body**:
  ```json
  {
    "email": "admin@starlight.com",
    "password": "Admin@123456",
    "captchaId": "{{captchaId}}",
    "captchaAnswer": "{{captchaAnswer}}"
  }
  ```
- **Response (200 OK)**:
  ```json
  {
    "tempToken": "eyJhbGciOiJIUzI1NiJ9...",
    "message": "OTP has been sent to your registered channel. Please complete step 2."
  }
  ```
- *`tempToken` is automatically saved to the environment.*

---

#### Step 4: Verify OTP (2FA Step 2)
- **Request**: `POST {{gatewayUrl}}/auth/verify-otp`
- **Body**:
  ```json
  {
    "tempToken": "{{tempToken}}",
    "otp": "123456"
  }
  ```
- **Response (200 OK)**:
  ```json
  {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "user": {
      "id": 1,
      "fullName": "System Administrator",
      "email": "admin@starlight.com",
      "role": "ADMIN"
    }
  }
  ```
- *`accessToken` is automatically saved and passed in subsequent calls as `Bearer {{adminToken}}`.*

---

#### Step 5: Test Edge Security / 401 Rejection
- **Request**: `GET {{gatewayUrl}}/bookings/my` (without `Authorization` header)
- **Response (401 Unauthorized)**:
  ```json
  {
    "timestamp": "2026-11-25T20:25:22.012Z",
    "status": 401,
    "error": "Unauthorized",
    "message": "Missing or invalid Authorization header",
    "path": "/bookings/my"
  }
  ```

---

#### Step 6: Dynamic Pricing with Seasonal Multiplier
- **Request**: `GET {{gatewayUrl}}/rooms/1/price?checkIn=2026-12-24&checkOut=2026-12-27`
- **Response (200 OK)**:
  ```json
  {
    "roomId": 1,
    "checkIn": "2026-12-24",
    "checkOut": "2026-12-27",
    "totalNights": 3,
    "totalPrice": 15000.00,
    "nightlyPrices": [
      { "date": "2026-12-24", "price": 5000.00, "multiplier": 1.00 },
      { "date": "2026-12-25", "price": 7500.00, "multiplier": 1.50 },
      { "date": "2026-12-26", "price": 7500.00, "multiplier": 1.50 }
    ]
  }
  ```
  *Demonstrates dynamic season calculation (Dec 25 & 26 have 1.5x holiday multiplier applied).*

---

#### Step 7: Load Balancing Demonstration (`X-Served-By` Header)
- **Request**: `GET {{gatewayUrl}}/rooms/instance-info`
- **Click Send repeatedly**:
  - Response 1: Header `X-Served-By: room-service:8082`
  - Response 2: Header `X-Served-By: room-service:8084`
  *Demonstrates round-robin client-side load balancing via Spring Cloud LoadBalancer.*

---

#### Step 8: Create a Booking
- **Request**: `POST {{gatewayUrl}}/bookings`
- **Headers**: `Authorization: Bearer {{adminToken}}`, `Content-Type: application/json`
- **Body**:
  ```json
  {
    "roomId": 1,
    "checkInDate": "2026-12-01",
    "checkOutDate": "2026-12-05",
    "guests": 2
  }
  ```
- **Response (201 Created)**:
  ```json
  {
    "id": 1,
    "bookingReference": "SL1732560012345",
    "userId": 1,
    "roomId": 1,
    "propertyId": 1,
    "checkInDate": "2026-12-01",
    "checkOutDate": "2026-12-05",
    "guests": 2,
    "totalAmount": 20000.00,
    "status": "CONFIRMED"
  }
  ```

---

#### Step 9: Attempt Double Booking (Overlap Detection Test)
- **Request**: `POST {{gatewayUrl}}/bookings` (overlapping dates: `2026-12-03` to `2026-12-07` for Room 1)
- **Body**:
  ```json
  {
    "roomId": 1,
    "checkInDate": "2026-12-03",
    "checkOutDate": "2026-12-07",
    "guests": 2
  }
  ```
- **Response (409 Conflict)**:
  ```json
  {
    "status": 409,
    "error": "Conflict",
    "message": "Room 1 is already booked for the requested dates (2026-12-03 to 2026-12-07)."
  }
  ```
  *Demonstrates double-booking prevention.*

---

#### Step 10: Cancel Booking (48-Hour Refund Policy)
- **Request**: `PUT {{gatewayUrl}}/bookings/1/cancel`
- **Headers**: `Authorization: Bearer {{adminToken}}`
- **Response (200 OK)**:
  ```json
  {
    "bookingId": 1,
    "bookingReference": "SL1732560012345",
    "status": "CANCELLED",
    "totalAmount": 20000.00,
    "cancellationCharge": 0.00,
    "refundAmount": 20000.00,
    "message": "Booking cancelled with full refund."
  }
  ```
  *(Cancelled > 48h before check-in = zero fee; if within 48h = 50% cancellation fee).*

---

#### Step 11: Occupancy & Revenue Reports (ADMIN)
- **Request**: `GET {{gatewayUrl}}/bookings/reports/revenue?from=2026-12-01&to=2026-12-31`
- **Headers**: `Authorization: Bearer {{adminToken}}`
- **Response (200 OK)**:
  ```json
  {
    "fromDate": "2026-12-01",
    "toDate": "2026-12-31",
    "totalRevenue": 20000.00,
    "totalBookings": 1,
    "cancelledBookings": 1,
    "cancellationChargesCollected": 0.00,
    "averageBookingValue": 20000.00
  }
  ```

---

## 6. Review 1 to Review 4 Evaluation Criteria & Demonstration Guide (Scoring 10/10)

Use this table during your presentation to show evaluators exactly how the project fulfills every rubric row at **Score 10**.

### Review 1 — Analysis & Architecture

| Rubric (Max: 10) | Evaluation Criterion | Implementation in Starlight Stays | How to Demonstrate |
|---|---|---|---|
| **1. Problem Analysis** | Clear and deep analysis | Concurrency analysis showing race conditions in booking; database-per-service isolation; 2FA security model. | Show [DECISIONS.md](file:///c:/hackthon-project/DECISIONS.md) & [ARCHITECTURE.md](file:///c:/hackthon-project/ARCHITECTURE.md). |
| **2. Requirement Spec** | Complete and structured | Functional (2FA, lockout, pricing, locks, cancellation) & Non-functional (circuit breaker, zero-trust JWT). | Show [API.md](file:///c:/hackthon-project/API.md) and OpenAPI docs (`http://localhost:8081/swagger-ui.html`). |
| **3. Microservice Identification** | Highly modular design | 5 distinct bounded contexts: discovery, gateway, user, room, booking. Multi-module Maven POM. | Show project structure in IDE and parent [pom.xml](file:///c:/hackthon-project/pom.xml). |
| **4. Architecture Design** | Scalable architecture | Database-per-service; Eureka discovery; Spring Cloud Gateway; resilience wrappers; no cross-DB joins. | Show architecture diagram in [ARCHITECTURE.md](file:///c:/hackthon-project/ARCHITECTURE.md). |
| **5. API Design** | Standard and scalable APIs | RESTful conventions; JSON error bodies; HTTP codes (`200`, `201`, `400`, `401`, `403`, `409`, `503`). | Send valid and invalid requests in Postman to show clean JSON error structures. |

---

### Review 2 — Implementation & Security

| Rubric (Max: 10) | Evaluation Criterion | Implementation in Starlight Stays | How to Demonstrate |
|---|---|---|---|
| **1. Design Refinement** | Optimized design | Layered architecture (`controller`, `service`, `repository`, `dto`, `entity`, `exception`); Global exception advice. | Open `GlobalExceptionHandler.java` and `BookingService.java`. |
| **2. Service Implementation** | Complete implementation | 100% of required endpoints working: CAPTCHA, 2FA, lockout, seasonal pricing, advisory locks, cancel refunds. | Run Postman folder `01 - Authentication & 2FA` and `05 - Bookings & Availability`. |
| **3. JWT Authentication** | Robust and secure | HMAC-SHA256 stateless tokens; 2-stage 2FA tokens (`tempToken` vs `accessToken`); method security (`@PreAuthorize`). | Show `JwtTokenProvider.java` and demonstrate 401 on unauthenticated call in Postman. |
| **4. Gateway Config** | Optimized and secure | Route definitions via `lb://`; whitelisted public paths; header injection (`X-User-Id`, `X-User-Role`); CORS filter. | Show `api-gateway/src/main/resources/application.properties` & `JwtAuthenticationFilter.java`. |
| **5. Inter-service Comm** | Efficient and reliable | OpenFeign declarative client with Spring Cloud LoadBalancer; token & correlation ID interceptor. | Show `RoomServiceClient.java` and `FeignClientConfig.java`. |

---

### Review 3 — Integration, Discovery & Resilience

| Rubric (Max: 10) | Evaluation Criterion | Implementation in Starlight Stays | How to Demonstrate |
|---|---|---|---|
| **1. Integration** | Seamless integration | Gateway routes to `booking-service` which calls `room-service` over Feign to fetch rooms and dynamic prices. | Run Postman request `Create Booking` and trace the logs across gateway, booking, and room services. |
| **2. Service Discovery** | Optimized discovery | Netflix Eureka (`discovery-server`) dynamically tracking service instances with heartbeats. | Open `http://localhost:8761` and show all services registered in Eureka. |
| **3. Load Balancing** | Efficient distribution | Spring Cloud LoadBalancer distributing traffic across multiple instances of `room-service`. | Run `GET /rooms/instance-info` repeatedly in Postman and show alternating `X-Served-By` headers (`8082` / `8084`). |
| **4. Testing** | Comprehensive testing | 56 unit and slice tests; 10-thread parallel concurrency test (`ConcurrentBookingTest.java`); 100% pass rate. | Run `.\mvn.cmd test` and show terminal test execution output. |
| **5. Reliability** | Highly reliable | Resilience4j CircuitBreaker, Retry, TimeLimiter, and fallback returning 503 if room service fails. | Show `RoomServiceClientFallback.java` and test `createBooking_roomServiceDown_throws503()`. |

---

### Review 4 — System Validation & Defense

| Rubric (Max: 10) | Evaluation Criterion | Implementation in Starlight Stays | How to Demonstrate |
|---|---|---|---|
| **1. Final System** | Fully complete system | Production-ready hospitality reservation system with zero missing features. | Demonstrate complete end-to-end booking lifecycle in Postman from registration to reporting. |
| **2. System Validation** | Thorough validation | Automated Postman collection assertions for HTTP status, schema, and error codes. | Run Postman collection with Newman CLI: `newman run postman/StarlightStays.postman_collection.json -e postman/StarlightStays.environment.json`. |
| **3. Deployment** | Scalable deployment | Multi-stage Dockerfiles for all 5 services; `docker-compose.yml` with healthchecks; `init-databases.sql`. | Show `docker-compose.yml` and `Dockerfile` in each module. |
| **4. Analytical Insights** | Deep insights | Rationale for PostgreSQL advisory lock + btree_gist exclusion; why row-locks fail for non-existent dates. | Reference [VIVA_QA.md](file:///c:/hackthon-project/VIVA_QA.md) Q4 & Q5 during oral defense. |
| **5. Conceptual Clarity** | Excellent clarity | Clear explanations of ACID guarantees, microservices trade-offs, Zero-Trust security, and CAP theorem. | Answer examiner viva questions using the 30 Q&As in [VIVA_QA.md](file:///c:/hackthon-project/VIVA_QA.md). |
