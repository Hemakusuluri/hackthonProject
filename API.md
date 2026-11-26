# Starlight Stays — REST API Documentation

All microservices are accessed via the **API Gateway** on port `8080`.
Protected endpoints require: `Authorization: Bearer <accessToken>`.

---

## 1. Authentication & 2FA (`/auth/**`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/auth/captcha` | Public | Generates a 3-minute single-use CAPTCHA question |
| `POST` | `/auth/register` | Public | Registers a new customer (requires valid CAPTCHA) |
| `POST` | `/auth/login` | Public | 2FA Step 1: validates credentials + CAPTCHA, returns `tempToken` |
| `POST` | `/auth/verify-otp` | Public | 2FA Step 2: validates `tempToken` + OTP, returns `accessToken` & `refreshToken` |
| `POST` | `/auth/refresh` | Public | Issues a new `accessToken` using a valid `refreshToken` |
| `POST` | `/auth/forgot-password` | Public | Dispatches password reset link (constant response time to avoid enumeration) |
| `POST` | `/auth/reset-password` | Public | Sets new password using reset token |

### 2FA Login Flow Example
1. `GET /auth/captcha`  
   **Response (200 OK):**
   ```json
   {
     "captchaId": "c88f914b-2f34-4b55-b7b5-0a25fa776101",
     "question": "What is 14 + 23?"
   }
   ```
2. `POST /auth/login`  
   **Request Body:**
   ```json
   {
     "email": "admin@starlight.com",
     "password": "Admin@123456",
     "captchaId": "c88f914b-2f34-4b55-b7b5-0a25fa776101",
     "captchaAnswer": "37"
   }
   ```
   **Response (200 OK):**
   ```json
   {
     "tempToken": "ey...",
     "message": "OTP sent to your registered channel. Step 1 passed."
   }
   ```
3. `POST /auth/verify-otp`  
   **Request Body:**
   ```json
   {
     "tempToken": "ey...",
     "otp": "123456"
   }
   ```
   **Response (200 OK):**
   ```json
   {
     "accessToken": "ey...",
     "refreshToken": "ey...",
     "tokenType": "Bearer",
     "expiresIn": 3600,
     "user": {
       "id": 1,
       "email": "admin@starlight.com",
       "role": "ADMIN"
     }
   }
   ```

---

## 2. User Management (`/users/**`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/users/me` | Authenticated | Retrieves current authenticated profile |
| `PUT` | `/users/me` | Authenticated | Updates current profile |
| `PUT` | `/users/me/change-password` | Authenticated | Changes password |
| `GET` | `/users` | `ADMIN` | Lists all registered users |
| `GET` | `/users/{id}` | `ADMIN` | Retrieves user details by ID |
| `PUT` | `/users/{id}/role` | `ADMIN` | Updates user role (`USER`, `PROPERTY_MANAGER`, `ADMIN`) |
| `PUT` | `/users/{id}/enabled` | `ADMIN` | Enables or disables an account |
| `POST` | `/users/managers` | `ADMIN` | Creates a property manager tied to a `propertyId` |

---

## 3. Properties & Rooms (`/properties/**`, `/rooms/**`, `/seasonal-pricing/**`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/properties` | Public | Lists all active resorts and properties |
| `POST` | `/properties` | `ADMIN` | Adds a new property |
| `GET` | `/rooms` | Public | Filter rooms by `propertyId`, `type`, `status`, `maxPrice` |
| `GET` | `/rooms/{id}` | Public | Details of a room |
| `GET` | `/rooms/{id}/price` | Public | Computes total price between check-in and check-out with seasonal multipliers |
| `GET` | `/rooms/instance-info` | Public | Returns instance hostname/port + sets `X-Served-By` |
| `GET` | `/seasonal-pricing` | Public | Lists seasonal peak pricing multipliers |
| `POST` | `/seasonal-pricing` | `ADMIN`, `PROPERTY_MANAGER` | Creates seasonal pricing rule |

---

## 4. Bookings & Reservations (`/bookings/**`)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/bookings/availability` | Public | Checks active rooms available for requested dates & guests |
| `GET` | `/bookings/availability/rooms/{id}` | Public | Checks single room availability for date range |
| `POST` | `/bookings` | Authenticated | Creates reservation with advisory lock + overlap check |
| `GET` | `/bookings/my` | Authenticated | Lists bookings of authenticated user |
| `GET` | `/bookings/{id}` | Authenticated | Retrieves booking (owner, property manager, or admin) |
| `GET` | `/bookings` | `ADMIN`, `PROPERTY_MANAGER` | Paginated booking list with filters |
| `PUT` | `/bookings/{id}/cancel` | Authenticated | Cancels reservation (>48h free, <=48h 50% charge) |
| `PUT` | `/bookings/{id}/modify-dates` | Authenticated | Modifies booking dates (excluding self from overlap) |
| `GET` | `/bookings/reports/occupancy` | `ADMIN`, `PROPERTY_MANAGER` | Occupancy report across date range |
| `GET` | `/bookings/reports/revenue` | `ADMIN` | Financial revenue & cancellation fee analytics |
