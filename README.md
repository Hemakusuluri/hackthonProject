# Starlight Stays — Complete API Test Cases (PS004)
**Collection**: Starlight Stays - Complete API Testing Suite (PS004)  
**Gateway URL**: `http://localhost:8085`  
**Eureka URL**: `http://localhost:8761`  
**Dev OTP Bypass**: `123456` (always accepted)

---

> [!IMPORTANT]
> ## 🔑 HOW TO GET accessToken / adminToken — READ BEFORE ANY AUTH TEST
>
> **Step 1** — `GET http://localhost:8085/auth/captcha`  
> Read the `question` field (e.g. `"What is 4 + 6?"`) → answer = `10`. Copy `captchaId`.
>
> **Step 2** — `POST http://localhost:8085/auth/login`  
> ```json
> { "email": "admin@starlight.com", "password": "Admin@123456", "captchaId": "PASTE_ID", "captchaAnswer": "10" }
> ```
> Copy the `tempToken` from the response.
>
> **Step 3** — `POST http://localhost:8085/auth/verify-otp`  
> ```json
> { "tempToken": "PASTE_TEMP_TOKEN", "otp": "123456" }
> ```
> Copy the `accessToken` (long `eyJhbGci...` string) from the response.
>
> **Step 4** — In any request needing auth, add Header:  
> `Authorization: Bearer eyJhbGci...YOUR_TOKEN_HERE`
>
> ⚠️ Each CAPTCHA is single-use and expires in 3 minutes. Get a fresh one for every login attempt.

---

## Seeded Test Credentials
| Role | Email | Password |
|------|-------|----------|
| ADMIN | admin@starlight.com | Admin@123456 |
| PROPERTY_MANAGER | manager.mumbai@starlight.com | Manager@123456 |
| USER | john@example.com | User@123456 |

---

## 01 — User Service & Authentication Testing

---

**Test Case ID**: TC-001  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get CAPTCHA successfully  
**Objective**: Verify that the CAPTCHA endpoint returns a unique captchaId and math question on each call.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/auth/captcha`  
**Headers**: *(none required)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Open Postman.
2. Select `GET`.
3. Enter URL: `http://localhost:8085/auth/captcha`
4. Click **Send**.
5. In the Response body, read the `question` field (e.g., `"What is 3 + 7 = ?"`).
6. Note the `captchaId` value.
7. Set the environment variable `captchaId` = the returned value.
8. Set the environment variable `captchaAnswer` = the correct numeric answer.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "captchaId": "some-uuid-string",
  "question": "What is 3 + 7?"
}
```
- `captchaId` must be a non-empty string (UUID format).
- `question` must be a non-empty string containing a simple math expression.
- No authentication required.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-002  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Register a new user with valid data  
**Objective**: Verify that a new user can be registered with all valid fields.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/register`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "fullName": "Test User Alpha",
  "email": "testalpha@example.com",
  "phone": "9876543210",
  "password": "Test@123456",
  "captchaId": "{{captchaId}}",
  "captchaAnswer": "{{captchaAnswer}}"
}
```
**Steps to Execute in Postman**:
1. First run TC-001 to get a valid `captchaId` and answer.
2. Open Postman. Select `POST`.
3. Enter URL: `http://localhost:8085/auth/register`
4. Add Header: `Content-Type: application/json`
5. Select **Body → raw → JSON**.
6. Paste the request body — replace `captchaId` with the actual UUID, `captchaAnswer` with the correct number.
7. Click **Send**.

> [!IMPORTANT]
> **Fix for 400 error**: You must use the **exact captchaId** from the GET /auth/captcha response AND the **correct math answer** from the question. Each captchaId is single-use and expires in 3 minutes. Use a **new email** each test run (testalpha2@, testalpha3@...).

**Expected Result**:
- HTTP Status: `201 Created`
- Response contains user data (id, email, role).

**Actual Result**: 400 Bad Request (caused by wrong/reused captchaAnswer — see fix above)  
**Test Status**: FAIL ❌ — Fix: Use fresh captcha with correct math answer

---

**Test Case ID**: TC-003  
**Service Name**: User Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Register with duplicate email  
**Objective**: Verify that registering with an already-used email is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/register`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "fullName": "Duplicate User",
  "email": "admin@starlight.com",
  "phone": "9876543211",
  "password": "Test@123456",
  "captchaId": "{{captchaId}}",
  "captchaAnswer": "{{captchaAnswer}}"
}
```
**Steps to Execute in Postman**:
1. Run TC-001 first to get a fresh captcha.
2. Select `POST`, enter URL, add `Content-Type` header.
3. Paste request body. Click **Send**.

**Expected Result**:
- HTTP Status: `400 Bad Request` or `409 Conflict`
- Response contains an error message indicating email already exists.
- No new user record is created.

**Actual Result**: 400 Bad Request ✅  
**Test Status**: PASS ✅ *(400 is the correct/expected result for this negative test)*

---

**Test Case ID**: TC-004  
**Service Name**: User Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Register with missing required fields  
**Objective**: Verify that registration with missing mandatory fields is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/register`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "email": "incomplete@example.com"
}
```
**Steps to Execute in Postman**:
1. Select `POST`, enter URL, add header.
2. Paste minimal body. Click **Send**.

**Expected Result**:
- HTTP Status: `400 Bad Request`
- Response body contains validation error details.
- No user record is created.

**Actual Result**: 400 Bad Request ✅  
**Test Status**: PASS ✅ *(400 is the correct/expected result for this validation test)*

---

**Test Case ID**: TC-005  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Login with valid admin credentials  
**Objective**: Verify admin can login and receives a tempToken for OTP verification.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/login`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "email": "admin@starlight.com",
  "password": "Admin@123456",
  "captchaId": "{{captchaId}}",
  "captchaAnswer": "{{captchaAnswer}}"
}
```
**Steps to Execute in Postman**:
1. Run TC-001 first. Read the question. Calculate the correct answer. Set `captchaAnswer`.
2. Select `POST`, enter URL, add header.
3. Paste body with **actual captchaId and correct answer**. Click **Send**.
4. Copy the `tempToken` from the response.
5. Set environment variable `tempToken` = returned value.

> [!IMPORTANT]
> **Fix for 400 error**: You MUST solve the math question from TC-001. E.g. if question is `"What is 5 + 3?"` then `captchaAnswer` must be `"8"`. Each captchaId works only once. Get a fresh one before every login attempt.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "tempToken": "some-uuid-string",
  "message": "OTP sent to your registered email"
}
```

**Actual Result**: 400 Bad Request (caused by wrong captchaAnswer — see fix above)  
**Test Status**: FAIL ❌ — Fix: Use fresh captcha with correct math answer

---

**Test Case ID**: TC-006  
**Service Name**: User Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Login with incorrect password  
**Objective**: Verify that login with wrong password is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/login`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "email": "admin@starlight.com",
  "password": "WrongPassword123",
  "captchaId": "{{captchaId}}",
  "captchaAnswer": "{{captchaAnswer}}"
}
```
**Steps to Execute in Postman**:
1. Get fresh captcha (TC-001). Set answer.
2. Select `POST`, enter URL, add header. Paste body. Click **Send**.

**Expected Result**:
- HTTP Status: `400 Bad Request` or `401 Unauthorized`
- Response contains error message about invalid credentials.
- No `tempToken` is returned.
- After 5 consecutive failures, the account gets locked for 15 minutes.

**Actual Result**: 400 Bad Request ✅  
**Test Status**: PASS ✅ *(400 is the correct/expected result for this negative test)*

---

**Test Case ID**: TC-009  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Verify OTP with dev bypass code 123456  
**Objective**: Verify that OTP `123456` is accepted as a development bypass and returns full auth tokens.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": "123456"
}
```
**Steps to Execute in Postman**:
1. First fix and complete TC-005 (Login) successfully to get a valid `tempToken`.
2. Set `tempToken` environment variable with the UUID from TC-005 response.
3. Select `POST`, enter URL, add header.
4. Paste body with the actual tempToken. Click **Send**.
5. Copy `accessToken` from response. This is your Bearer token for all auth tests.

> [!IMPORTANT]
> **Fix for 400 error**: TC-005 (Login) must succeed first. If TC-005 returns 400, fix that first (captcha issue). The `tempToken` must be a valid UUID from a **successful** TC-005 response.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "accessToken": "eyJhbGci...",
  "refreshToken": "eyJhbGci...",
  "tokenType": "Bearer",
  "expiresInMs": 3600000,
  "user": {
    "id": 1,
    "fullName": "Admin User",
    "email": "admin@starlight.com",
    "role": "ADMIN"
  }
}
```

**Actual Result**: 400 Bad Request (tempToken invalid because TC-005 had not yet succeeded)  
**Test Status**: FAIL ❌ — Fix: First successfully complete TC-005, copy its tempToken here

---

**Test Case ID**: TC-010  
**Service Name**: User Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Verify OTP with wrong OTP code  
**Objective**: Verify that an incorrect OTP is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": "000000"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request` or `401 Unauthorized`
- Error message indicating invalid OTP.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-011  
**Service Name**: User Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Verify OTP with invalid tempToken  
**Objective**: Verify that a non-existent tempToken is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "00000000-0000-0000-0000-000000000000",
  "otp": "123456"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request` or `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-012  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Refresh access token  
**Objective**: Verify a valid refreshToken can be used to get a new accessToken.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/refresh`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "refreshToken": "{{refreshToken}}"
}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response contains new `accessToken`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-013  
**Service Name**: User Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Refresh with invalid token  
**Objective**: Verify that an invalid refreshToken is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/refresh`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "refreshToken": "invalid-refresh-token-xyz"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request` or `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-014  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Forgot password  
**Objective**: Verify the forgot password endpoint accepts a valid email.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/forgot-password`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "email": "john@example.com"
}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response contains a success message.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-015  
**Service Name**: User Service  
**Testing Type**: Functional Testing + Authentication Testing  
**Test Case Name**: Get current user profile with valid JWT  
**Objective**: Verify authenticated user can retrieve their own profile.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken**: Complete TC-001 → TC-005 → TC-009 in sequence. Copy the `accessToken` from TC-009 response. Add it as `Authorization: Bearer eyJhbGci...YOUR_TOKEN` in the Headers tab.

**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Complete login flow (TC-001 + TC-005 + TC-009) to get `accessToken`.
2. Select `GET`, enter URL.
3. Add Header: `Authorization: Bearer <paste accessToken here>`
4. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "id": 1,
  "fullName": "Admin User",
  "email": "admin@starlight.com",
  "phone": "...",
  "role": "ADMIN",
  "enabled": true
}
```

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-016  
**Service Name**: User Service / API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Access protected route without Authorization header  
**Objective**: Verify that requests without a JWT token are blocked by the API Gateway.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**: *(none — deliberately omit Authorization)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. Do NOT add any Authorization header.
2. Click **Send**.

**Expected Result**:
- HTTP Status: `401 Unauthorized`
- Response body contains error message like `"Missing or malformed Authorization header"`.
- Request is blocked at the **API Gateway** level.

**Actual Result**: 401 Unauthorized ✅  
**Test Status**: PASS ✅ *(401 is the correct/expected result for this security test)*

---

**Test Case ID**: TC-017  
**Service Name**: User Service / API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Access protected route with tampered/invalid JWT  
**Objective**: Verify that a forged or tampered JWT is rejected.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.FAKE.SIGNATURE
```
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL.
2. Add Header: `Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.FAKE.SIGNATURE`
3. Click **Send**.

**Expected Result**:
- HTTP Status: `401 Unauthorized`
- Response body contains `"Invalid or expired JWT token"`.

**Actual Result**: 401 Unauthorized ✅  
**Test Status**: PASS ✅ *(401 is the correct/expected result for this security test)*

---

**Test Case ID**: TC-018  
**Service Name**: User Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Update my profile  
**Objective**: Verify authenticated user can update their profile.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
**Request Body**:
```json
{
  "fullName": "Admin Updated Name",
  "phone": "9000000001"
}
```
**Expected Result**:
- HTTP Status: `200 OK`
- `fullName` in response equals `"Admin Updated Name"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-019  
**Service Name**: User Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Get all users — Admin role  
**Objective**: Verify Admin can list all users.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users?page=0&size=10`  
**Headers**:
```
Authorization: Bearer {{adminToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Paginated list of users.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-020  
**Service Name**: User Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Get all users — Non-admin (access denied)  
**Objective**: Verify regular USER role cannot list all users.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
*(Login as john@example.com to get a USER-role token)*  
**Expected Result**:
- HTTP Status: `403 Forbidden`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 02 — CAPTCHA & OTP Testing

---

**Test Case ID**: TC-021  
**Service Name**: User Service  
**Testing Type**: Functional Testing  
**Test Case Name**: Verify each CAPTCHA call returns a unique ID  
**Objective**: Verify CAPTCHA IDs are unique per request (not reused).  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/auth/captcha`  
**Steps to Execute in Postman**:
1. Run the request twice in succession.
2. Compare the `captchaId` from both responses.

**Expected Result**:
- HTTP Status: `200 OK` both times.
- The two `captchaId` values must be **different** UUIDs.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-022  
**Service Name**: User Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Verify OTP with 5-digit code (too short)  
**Objective**: Verify that an OTP shorter than 6 digits is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": "12345"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`
- Error message indicating invalid OTP format or length.

**Actual Result**: 400 Bad Request ✅  
**Test Status**: PASS ✅ *(400 is the correct/expected result for this boundary test)*

---

**Test Case ID**: TC-023  
**Service Name**: User Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Verify OTP with 7-digit code (too long)  
**Objective**: Verify that an OTP longer than 6 digits is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": "1234567"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-024  
**Service Name**: User Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Verify OTP with empty string  
**Objective**: Verify that an empty OTP is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": ""
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-025  
**Service Name**: User Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Verify OTP with alphanumeric input  
**Objective**: Verify that a non-numeric OTP is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "tempToken": "{{tempToken}}",
  "otp": "ABC123"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`
- Error message about invalid OTP.

**Actual Result**: 400 Bad Request ✅  
**Test Status**: PASS ✅ *(400 is the correct/expected result for this validation test)*

---

## 03 — Property Management Testing

---

**Test Case ID**: TC-026  
**Service Name**: Room Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get all properties without authentication  
**Objective**: Verify that the public properties endpoint returns property listings without requiring a JWT.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**: *(none required)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. No auth header needed.
2. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response is a JSON array of properties:
```json
[
  {
    "id": 1,
    "name": "Starlight Oceanfront Resort",
    "city": "Mumbai",
    "address": "123 Marine Drive, Mumbai 400001",
    "description": "...",
    "active": true
  }
]
```
- At least 3 properties returned (Oceanfront Resort, Highland Palace, Royal Oasis).

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-027  
**Service Name**: Room Service  
**Testing Type**: Positive Testing + Authorization Testing  
**Test Case Name**: Create a new property as Admin  
**Objective**: Verify that an Admin can create a new property.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{adminToken}}
```
> **How to get adminToken**: TC-001 (get captcha + read math answer) → TC-005 (login as admin@starlight.com) → TC-009 (verify-otp with 123456) → copy `accessToken` from response → paste as `Bearer YOUR_TOKEN` in Authorization header.

**Request Body**:
```json
{
  "name": "Starlight Test Resort",
  "city": "Goa",
  "address": "123 Beach Road, Calangute, Goa 403516",
  "description": "A luxury beachfront resort for testing."
}
```
**Steps to Execute in Postman**:
1. Login as Admin (TC-001 + TC-005 + TC-009). Copy `accessToken`.
2. Select `POST`. Enter URL.
3. Add Header `Content-Type: application/json`.
4. Add Header `Authorization: Bearer YOUR_COPIED_TOKEN`.
5. Paste body. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK` or `201 Created`
- Response contains the created property with auto-generated `id`.
- `active` is `true` by default.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-028  
**Service Name**: Room Service / API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Create property without authentication  
**Objective**: Verify unauthenticated users cannot create properties.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "name": "Unauthorized Resort",
  "city": "Goa",
  "address": "123 Beach Road",
  "description": "Should not be created"
}
```
**Expected Result**:
- HTTP Status: `401 Unauthorized`
- Request blocked at Gateway. No property created.

**Actual Result**: 401 Unauthorized ✅  
**Test Status**: PASS ✅ *(401 is the correct/expected result for this security test)*

---

**Test Case ID**: TC-029  
**Service Name**: Room Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Create property as USER role (access denied)  
**Objective**: Verify regular USER role cannot create a property.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{userToken}}
```
*(Login as john@example.com to get userToken)*  
**Request Body**:
```json
{
  "name": "Unauthorized Property",
  "city": "Delhi",
  "address": "123 Main Street",
  "description": "Should be blocked"
}
```
**Expected Result**:
- HTTP Status: `403 Forbidden`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-030  
**Service Name**: Room Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Create property with missing required fields  
**Objective**: Verify that creating a property with missing name is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{adminToken}}
```
**Request Body**:
```json
{
  "city": "Goa"
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 04 — Room Service & Inventory Testing

---

**Test Case ID**: TC-031  
**Service Name**: Room Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get all rooms (public endpoint)  
**Objective**: Verify that all rooms can be retrieved without authentication.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms?page=0&size=10`  
**Headers**: *(none)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL with query params.
2. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response is a paginated object with `content` array.
- Each room has: `id`, `roomNumber`, `type`, `capacity`, `basePricePerNight`, `amenities`, `status`, `version`.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-032  
**Service Name**: Room Service  
**Testing Type**: Functional Testing  
**Test Case Name**: Get rooms filtered by propertyId  
**Objective**: Verify rooms can be filtered by property.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms?propertyId=1`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- All returned rooms have `propertyId: 1`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-033  
**Service Name**: Room Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get room by ID  
**Objective**: Verify a single room can be retrieved by its ID.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/1`  
**Headers**: *(none)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Run TC-031 first to confirm valid room IDs.
2. Select `GET`. Enter URL with room ID `1`. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response contains a single room object with fields: `id`, `roomNumber`, `type`, `capacity`, `basePricePerNight`, `amenities`, `status`, `version`.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-034  
**Service Name**: Room Service  
**Testing Type**: Error Handling Testing  
**Test Case Name**: Get room by non-existent ID  
**Objective**: Verify that requesting a non-existent room returns 404.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/99999`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `404 Not Found`
- Response contains an error message.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-035  
**Service Name**: Room Service  
**Testing Type**: Functional Testing  
**Test Case Name**: Get room price with seasonal breakdown  
**Objective**: Verify the price calculation endpoint returns a nightly breakdown with seasonal multipliers applied.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/1/price?checkIn=2026-12-20&checkOut=2026-12-25`  
**Headers**: *(none)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL with query params.
2. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "roomId": 1,
  "propertyId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "numberOfNights": 5,
  "basePricePerNight": 5000.00,
  "totalAmount": 37500.00,
  "nightlyBreakdown": [
    {
      "date": "2026-12-20",
      "basePrice": 5000.00,
      "multiplier": 1.5,
      "price": 7500.00,
      "appliedSeason": "Christmas Peak Season"
    }
  ]
}
```

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-036  
**Service Name**: Room Service  
**Testing Type**: Load Balancing Testing  
**Test Case Name**: Get room service instance info  
**Objective**: Verify the instance-info endpoint returns server identity information for load balancing demonstration.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/instance-info`  
**Headers**: *(none)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. Click **Send**.
2. Check both the response body AND the `X-Served-By` response header.
3. Run 3-5 times and check if `instanceId` or `port` changes.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "instanceId": "hostname:ROOM-SERVICE:8082",
  "host": "192.168.1.X",
  "port": 8082,
  "serviceName": "ROOM-SERVICE"
}
```
- Response header `X-Served-By` contains the instance identifier.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-037  
**Service Name**: Room Service  
**Testing Type**: Positive Testing + Authorization Testing  
**Test Case Name**: Create room as Admin  
**Objective**: Verify Admin can create a room in a property.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/rooms`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{adminToken}}
```
**Request Body**:
```json
{
  "propertyId": 1,
  "roomNumber": "T101",
  "type": "DELUXE",
  "capacity": 2,
  "basePricePerNight": 4500.00,
  "amenities": "AC, WiFi, TV, Mini Bar"
}
```
**Expected Result**:
- HTTP Status: `200 OK` or `201 Created`
- Response has `id` and `roomNumber: "T101"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-038  
**Service Name**: Room Service  
**Testing Type**: Functional Testing  
**Test Case Name**: Get rooms filtered by type DELUXE  
**Objective**: Verify rooms can be filtered by type.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms?type=DELUXE`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- All returned rooms have `type: "DELUXE"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-039  
**Service Name**: Room Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Get rooms filtered by maxPrice=0  
**Objective**: Verify that maxPrice=0 returns no rooms (boundary).  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms?maxPrice=0`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- Empty result set (no rooms priced at or below 0).

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-040  
**Service Name**: Room Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Get room price with checkOut before checkIn  
**Objective**: Verify that an invalid date range is rejected.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/1/price?checkIn=2026-12-25&checkOut=2026-12-20`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 05 — Seasonal Pricing Testing

---

**Test Case ID**: TC-041  
**Service Name**: Room Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get seasonal pricing for a property (public)  
**Objective**: Verify seasonal pricing rules can be retrieved without authentication.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/seasonal-pricing?propertyId=1`  
**Headers**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL with `propertyId=1`. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response is an array of seasonal pricing rules:
```json
[
  {
    "id": 1,
    "propertyId": 1,
    "name": "Christmas Peak Season",
    "startDate": "2026-12-20",
    "endDate": "2026-12-31",
    "multiplier": 1.75
  }
]
```

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-042  
**Service Name**: Room Service  
**Testing Type**: Positive Testing + Authorization Testing  
**Test Case Name**: Create seasonal pricing as Admin  
**Objective**: Verify Admin can create seasonal pricing rules.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/seasonal-pricing`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{adminToken}}
```
> **How to get adminToken**: TC-001 (captcha) → TC-005 (login as admin@starlight.com / Admin@123456) → TC-009 (otp: 123456) → copy `accessToken` from TC-009 response → paste as `Bearer YOUR_TOKEN` in Authorization header.

**Request Body**:
```json
{
  "propertyId": 1,
  "name": "New Year Peak 2027",
  "startDate": "2026-12-28",
  "endDate": "2027-01-05",
  "multiplier": 1.5
}
```
**Expected Result**:
- HTTP Status: `200 OK` or `201 Created`
- Response contains created pricing rule with `id`, `name`, `multiplier`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-043  
**Service Name**: Room Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Create seasonal pricing with multiplier 0  
**Objective**: Verify that a zero multiplier is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/seasonal-pricing`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{adminToken}}
```
**Request Body**:
```json
{
  "propertyId": 1,
  "name": "Zero Season",
  "startDate": "2027-02-01",
  "endDate": "2027-02-10",
  "multiplier": 0
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-044  
**Service Name**: Room Service  
**Testing Type**: Security Testing  
**Test Case Name**: Create seasonal pricing without authentication  
**Objective**: Verify unauthenticated access is blocked.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/seasonal-pricing`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "propertyId": 1,
  "name": "Hack Season",
  "startDate": "2027-03-01",
  "endDate": "2027-03-10",
  "multiplier": 2.0
}
```
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-045  
**Service Name**: Room Service  
**Testing Type**: Functional Testing  
**Test Case Name**: Verify price reflects seasonal multiplier  
**Objective**: Verify that nightly price breakdown shows the seasonal multiplier applied correctly.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/1/price?checkIn=2026-12-28&checkOut=2026-12-30`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- `nightlyBreakdown[0].appliedSeason` is a non-empty string.
- `nightlyBreakdown[0].multiplier` is > 1.0.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 06 — Booking Service Testing

---

**Test Case ID**: TC-046  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Check room availability for a property (public)  
**Objective**: Verify that availability can be checked without authentication.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/availability?propertyId=1&checkIn=2026-12-20&checkOut=2026-12-25&guests=2`  
**Headers**: *(none)*  
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL with all 4 query params. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response is an array of availability entries with `roomId`, `available`, `totalPrice`, `totalNights`.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-047  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Check single room availability  
**Objective**: Verify single room availability check works.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/availability/rooms/1?checkIn=2026-12-20&checkOut=2026-12-25`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- Response has `available` boolean and `roomId`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-048  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing + Authentication Testing  
**Test Case Name**: Create a booking with valid auth token  
**Objective**: Verify authenticated user can successfully create a booking.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken and set Authorization**:
> 1. `GET http://localhost:8085/auth/captcha` → read the math question → note captchaId and calculate the answer
> 2. `POST http://localhost:8085/auth/login` with email/password/captchaId/captchaAnswer → copy `tempToken`
> 3. `POST http://localhost:8085/auth/verify-otp` with tempToken and otp `123456` → copy `accessToken`
> 4. In this request's **Headers** tab: Key = `Authorization`, Value = `Bearer eyJhbGci...YOUR_TOKEN`

**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 2
}
```
**Steps to Execute in Postman**:
1. Complete login flow to get `accessToken`.
2. Select `POST`. Enter URL. Add both headers.
3. Paste body. Click **Send**.
4. Copy the returned `id`. This is your `bookingId` for cancel tests.

**Expected Result**:
- HTTP Status: `200 OK` or `201 Created`
- Response JSON:
```json
{
  "id": 1,
  "bookingReference": "SS-20261220-XXXXXX",
  "userId": 1,
  "roomId": 1,
  "propertyId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 2,
  "totalAmount": 37500.00,
  "status": "CONFIRMED"
}
```

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-049  
**Service Name**: Booking Service / API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Create booking without authentication  
**Objective**: Verify unauthenticated booking creation is blocked.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
```
**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 2
}
```
**Expected Result**:
- HTTP Status: `401 Unauthorized`
- Blocked at Gateway. No booking created.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅ *(401 is the correct/expected result for this security test)*

---

**Test Case ID**: TC-050  
**Service Name**: Booking Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Create booking with past check-in date  
**Objective**: Verify that bookings with past dates are rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken**: TC-001 → TC-005 → TC-009 (3-step login flow). Copy `accessToken` from TC-009 response. Add as `Authorization: Bearer YOUR_TOKEN` in Headers.

**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2020-01-01",
  "checkOutDate": "2020-01-05",
  "guests": 2
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`
- Validation error: `checkInDate` must be today or a future date.

**Actual Result**: *(leave blank — run after getting token)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-051  
**Service Name**: Booking Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Create booking with 0 guests (below minimum)  
**Objective**: Verify that 0 guests violates the minimum of 1 (`@Min(1)` validation).  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken**: TC-001 → TC-005 → TC-009 (3-step login). Copy `accessToken`. Add as `Authorization: Bearer YOUR_TOKEN` in Headers.

**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 0
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`
- Validation error: `"At least 1 guest is required"`.

**Actual Result**: *(leave blank — run after getting token)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-052  
**Service Name**: Booking Service  
**Testing Type**: Boundary Value Testing  
**Test Case Name**: Create booking with 21 guests (above maximum)  
**Objective**: Verify that 21 guests violates the maximum of 20 (`@Max(20)` validation).  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken**: TC-001 → TC-005 → TC-009 (3-step login). Copy `accessToken`. Add as `Authorization: Bearer YOUR_TOKEN` in Headers.

**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 21
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`
- Validation error: `"Maximum 20 guests allowed"`.

**Actual Result**: *(leave blank — run after getting token)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-053  
**Service Name**: Booking Service  
**Testing Type**: Error Handling Testing  
**Test Case Name**: Create booking with non-existent room  
**Objective**: Verify that booking a non-existent room returns an error.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
**Request Body**:
```json
{
  "roomId": 99999,
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-25",
  "guests": 2
}
```
**Expected Result**:
- HTTP Status: `400 Bad Request` or `404 Not Found`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-054  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get my bookings  
**Objective**: Verify authenticated user can retrieve their own bookings.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/my`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response is array or paginated list of user's bookings.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-055  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get booking by ID  
**Objective**: Verify authenticated user can get a specific booking.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response has `id`, `bookingReference`, `status`, `totalAmount`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-056  
**Service Name**: Booking Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Get all bookings as Admin  
**Objective**: Verify Admin can list all bookings.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings?page=0&size=10`  
**Headers**:
```
Authorization: Bearer {{adminToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Paginated object with all bookings.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-057  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Modify booking dates  
**Objective**: Verify a confirmed booking's dates can be modified.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/modify-dates`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
**Request Body**:
```json
{
  "checkInDate": "2026-12-20",
  "checkOutDate": "2026-12-26"
}
```
**Expected Result**:
- HTTP Status: `200 OK`
- `checkOutDate` updated to `"2026-12-26"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 07 — Booking Cancellation Testing

---

**Test Case ID**: TC-058  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing + Functional Testing  
**Test Case Name**: Cancel a confirmed booking  
**Objective**: Verify that a confirmed booking can be successfully cancelled and a refund amount is calculated.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/cancel`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken and bookingId**:
> 1. Get token: TC-001 → TC-005 → TC-009 → copy `accessToken`
> 2. Create a booking: TC-048 → note the `id` from response (e.g. id=5) → that is your bookingId
> 3. Add Header: `Authorization: Bearer YOUR_ACCESS_TOKEN`
> 4. Replace `{{bookingId}}` in the URL with the actual id number (e.g. `/bookings/5/cancel`)

**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. First create a booking (TC-048). Note the `id`. 
2. Select `PUT`. Enter URL replacing `{{bookingId}}` with the actual ID.
3. Add Authorization header. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "bookingId": 1,
  "bookingReference": "SS-20261220-XXXXXX",
  "status": "CANCELLED",
  "totalAmount": 37500.00,
  "cancellationCharge": 7500.00,
  "refundAmount": 30000.00,
  "message": "Booking cancelled successfully."
}
```

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-059  
**Service Name**: Booking Service  
**Testing Type**: Negative Testing  
**Test Case Name**: Cancel an already cancelled booking  
**Objective**: Verify that attempting to cancel an already-cancelled booking is rejected.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/cancel`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
> **How to set up**: First run TC-058 to cancel the booking. Then run this same URL again immediately with the same token and same bookingId.

**Steps to Execute in Postman**:
1. First run TC-058 to cancel the booking.
2. Run the **same** cancel request again immediately.

**Expected Result**:
- HTTP Status: `400 Bad Request`
- Error message indicating the booking is already cancelled.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-060  
**Service Name**: Booking Service  
**Testing Type**: Security Testing  
**Test Case Name**: Cancel booking without authentication  
**Objective**: Verify unauthenticated cancel is blocked.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/cancel`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-061  
**Service Name**: Booking Service  
**Testing Type**: Error Handling Testing  
**Test Case Name**: Cancel non-existent booking  
**Objective**: Verify that cancelling a non-existent booking returns 404.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/99999/cancel`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
**Expected Result**:
- HTTP Status: `404 Not Found`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-062  
**Service Name**: Booking Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Cancel another user's booking  
**Objective**: Verify a user cannot cancel another user's booking.  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/cancel`  
**Headers**:
```
Authorization: Bearer {{userToken}}
```
*(Login as john@example.com; booking must belong to admin)*  
**Expected Result**:
- HTTP Status: `403 Forbidden` or `404 Not Found`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 08 — Revenue & Reports Testing

---

**Test Case ID**: TC-063  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing + Authorization Testing  
**Test Case Name**: Get revenue report as Admin  
**Objective**: Verify that Admin can retrieve the revenue report for a date range.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/reports/revenue?from=2026-01-01&to=2026-12-31`  
**Headers**:
```
Authorization: Bearer {{adminToken}}
```
> **How to get adminToken**: TC-001 (get captcha, solve math question) → TC-005 (login as admin@starlight.com / Admin@123456 with correct captchaId and answer) → TC-009 (verify-otp with 123456) → copy `accessToken` from TC-009 response → paste as `Bearer YOUR_TOKEN` in Authorization header.

**Steps to Execute in Postman**:
1. Login as Admin. Set `adminToken`.
2. Select `GET`. Enter URL with date params. Add Authorization header.
3. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response is a JSON object containing revenue summary data.
- Only accessible to `ADMIN` role.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-064  
**Service Name**: Booking Service  
**Testing Type**: Authorization Testing  
**Test Case Name**: Get revenue report as regular USER (access denied)  
**Objective**: Verify regular users cannot access the revenue report endpoint.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/reports/revenue?from=2026-01-01&to=2026-12-31`  
**Headers**:
```
Authorization: Bearer {{userToken}}
```
> **How to get userToken**: Same 3-step login flow but login as `john@example.com` / `User@123456` instead of admin. Copy the `accessToken` from TC-009 response — this is your userToken.

**Expected Result**:
- HTTP Status: `403 Forbidden`
- Access denied. Report not returned.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-065  
**Service Name**: Booking Service  
**Testing Type**: Security Testing  
**Test Case Name**: Get revenue report without authentication  
**Objective**: Verify unauthenticated access to revenue report is blocked.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/reports/revenue?from=2026-01-01&to=2026-12-31`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-066  
**Service Name**: Booking Service  
**Testing Type**: Positive Testing  
**Test Case Name**: Get occupancy report as Manager  
**Objective**: Verify property manager can view occupancy report.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/reports/occupancy?propertyId=1&from=2026-01-01&to=2026-12-31`  
**Headers**:
```
Authorization: Bearer {{adminToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response is a JSON object with occupancy data.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-067  
**Service Name**: Booking Service  
**Testing Type**: Input Validation Testing  
**Test Case Name**: Revenue report with missing date parameters  
**Objective**: Verify missing required query params return an error.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/reports/revenue`  
**Headers**:
```
Authorization: Bearer {{adminToken}}
```
**Expected Result**:
- HTTP Status: `400 Bad Request`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 09 — API Gateway Security Testing

---

**Test Case ID**: TC-068  
**Service Name**: API Gateway  
**Testing Type**: Positive Testing + Functional Testing  
**Test Case Name**: API Gateway health check  
**Objective**: Verify the API Gateway is running and healthy.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/actuator/health`  
**Headers**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. Click **Send**.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{ "status": "UP" }
```

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-069  
**Service Name**: API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Access protected route without token  
**Objective**: Verify no-token request returns 401.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-070  
**Service Name**: API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Access with tampered JWT  
**Objective**: Verify tampered JWT is rejected.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBzdGFybGlnaHQuY29tIn0.TAMPERED_SIGNATURE
```
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-071  
**Service Name**: API Gateway  
**Testing Type**: Security Testing  
**Test Case Name**: Access with malformed Authorization header  
**Objective**: Verify that a non-Bearer Authorization header is rejected.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Token some-random-token
```
**Expected Result**:
- HTTP Status: `401 Unauthorized`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-072  
**Service Name**: API Gateway  
**Testing Type**: Functional Testing  
**Test Case Name**: Verify X-Correlation-Id header is added by Gateway  
**Objective**: Verify that the CorrelationIdFilter adds `X-Correlation-Id` to every response.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/auth/captcha`  
**Headers**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. Click **Send**.
2. In the **Response** panel, click **Headers** tab.
3. Look for `X-Correlation-Id` in the response headers.

**Expected Result**:
- HTTP Status: `200 OK`
- Response header `X-Correlation-Id` is present and contains a UUID string.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-073  
**Service Name**: API Gateway  
**Testing Type**: Functional Testing  
**Test Case Name**: X-User-Id header injected by Gateway  
**Objective**: Verify Gateway injects X-User-Id from JWT into downstream request.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response shows user profile loaded via X-User-Id header forwarded by Gateway.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-074  
**Service Name**: API Gateway  
**Testing Type**: Error Handling Testing  
**Test Case Name**: Access non-existent route  
**Objective**: Verify that an unknown route returns 404.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/nonexistent/route`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `404 Not Found`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 10 — Eureka Service Discovery Testing

---

**Test Case ID**: TC-075  
**Service Name**: Discovery Server  
**Testing Type**: Positive Testing  
**Test Case Name**: Eureka health check  
**Objective**: Verify Eureka server is running and healthy.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/actuator/health`  
**Headers**: *(none)*  
**Expected Result**:
- HTTP Status: `200 OK`
- Response: `{ "status": "UP" }`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-076  
**Service Name**: Discovery Server (Eureka)  
**Testing Type**: Positive Testing + Service Discovery Testing  
**Test Case Name**: Get all registered services from Eureka  
**Objective**: Verify all 4 microservices are registered and discoverable through Eureka.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/eureka/apps`  
**Headers**:
```
Accept: application/json
```
**Request Body**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL.
2. Add Header: `Accept: application/json`
3. Click **Send**.
4. Check the `applications.application` array in the response.

**Expected Result**:
- HTTP Status: `200 OK`
- Array must include: `USER-SERVICE`, `ROOM-SERVICE`, `BOOKING-SERVICE`, `API-GATEWAY`.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-077  
**Service Name**: Discovery Server (Eureka)  
**Testing Type**: Service Discovery Testing  
**Test Case Name**: Query USER-SERVICE registration in Eureka  
**Objective**: Verify USER-SERVICE registration details are available via Eureka REST API.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/eureka/apps/USER-SERVICE`  
**Headers**:
```
Accept: application/json
```
**Expected Result**:
- HTTP Status: `200 OK`
- Response contains `application.name` = `"USER-SERVICE"`.
- Instance has `status: "UP"` and port `8081`.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-078  
**Service Name**: Discovery Server  
**Testing Type**: Service Discovery Testing  
**Test Case Name**: Query ROOM-SERVICE registration in Eureka  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/eureka/apps/ROOM-SERVICE`  
**Headers**:
```
Accept: application/json
```
**Expected Result**:
- HTTP Status: `200 OK`
- `application.name` = `"ROOM-SERVICE"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-079  
**Service Name**: Discovery Server  
**Testing Type**: Service Discovery Testing  
**Test Case Name**: Query BOOKING-SERVICE registration in Eureka  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/eureka/apps/BOOKING-SERVICE`  
**Headers**:
```
Accept: application/json
```
**Expected Result**:
- HTTP Status: `200 OK`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-080  
**Service Name**: Discovery Server  
**Testing Type**: Error Handling Testing  
**Test Case Name**: Query non-existent service in Eureka  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8761/eureka/apps/FAKE-SERVICE`  
**Headers**:
```
Accept: application/json
```
**Expected Result**:
- HTTP Status: `404 Not Found`

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 11 — Load Balancing Testing

---

**Test Case ID**: TC-081  
**Service Name**: Room Service (via API Gateway)  
**Testing Type**: Load Balancing Testing  
**Test Case Name**: Instance info - Request 1 of 3  
**Objective**: Verify the instance-info endpoint identifies which service instance handled the request.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/instance-info`  
**Headers**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL. Click **Send**.
2. Note the `instanceId`, `host`, `port` from the response body.
3. Note the `X-Served-By` response header.
4. Run this request 3 times total. Compare results.

**Expected Result**:
- HTTP Status: `200 OK`
- Response JSON:
```json
{
  "instanceId": "HOSTNAME:ROOM-SERVICE:8082",
  "host": "192.168.1.X",
  "port": 8082,
  "serviceName": "ROOM-SERVICE"
}
```
- Response header `X-Served-By` present.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-082  
**Service Name**: Room Service  
**Testing Type**: Load Balancing Testing  
**Test Case Name**: Instance info - Request 2 of 3  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/instance-info`  
**Expected Result**: `200 OK`. Note if instanceId differs from TC-081.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-083  
**Service Name**: Room Service  
**Testing Type**: Load Balancing Testing  
**Test Case Name**: Instance info - Request 3 of 3  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/instance-info`  
**Expected Result**: `200 OK`. Note if instanceId differs from TC-081/082.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 12 — Inter-Service Communication Testing

---

**Test Case ID**: TC-084  
**Service Name**: Booking Service ↔ Room Service (OpenFeign)  
**Testing Type**: Integration Testing  
**Test Case Name**: Booking availability uses Room Service via Feign client  
**Objective**: Verify that the Booking Service communicates with Room Service via OpenFeign to fetch room data.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/availability?propertyId=1&checkIn=2026-12-20&checkOut=2026-12-25&guests=2`  
**Headers**: *(none)*  
**Steps to Execute in Postman**:
1. Select `GET`. Enter URL with query params. Click **Send**.
2. Verify that the response contains room data (roomNumber, type, basePricePerNight) sourced from Room Service.

**Expected Result**:
- HTTP Status: `200 OK`
- Response array includes rooms with `basePricePerNight` and `totalPrice` from Room Service via Feign.

**Actual Result**: Working correctly ✅  
**Test Status**: PASS ✅

---

**Test Case ID**: TC-085  
**Service Name**: API Gateway → User Service (JWT Header Forwarding)  
**Testing Type**: Integration Testing  
**Test Case Name**: JWT claims forwarded as custom headers by Gateway  
**Objective**: Verify the Gateway extracts JWT claims and forwards them as `X-User-Id`, `X-User-Email`, `X-User-Role` headers to downstream services.  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/users/me`  
**Headers**:
```
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken**: TC-001 → TC-005 → TC-009 (3-step login flow). Copy `accessToken` from TC-009 response. Paste as `Authorization: Bearer YOUR_TOKEN`.

**Expected Result**:
- HTTP Status: `200 OK`
- User Service correctly identifies the user (by `X-User-Id` header from Gateway).
- Response contains the user's own profile data.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-086  
**Service Name**: All Services  
**Testing Type**: Integration Testing  
**Test Case Name**: Booking creates record after room validation  
**Objective**: Verify full booking flow across services — Gateway → Booking Service → Room Service (Feign) → DB.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to get accessToken and set Authorization**: TC-001 (get captcha, solve question) → TC-005 (login) → TC-009 (verify OTP with 123456) → copy `accessToken` → add as `Authorization: Bearer YOUR_TOKEN` in Headers tab.

**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2027-01-10",
  "checkOutDate": "2027-01-15",
  "guests": 2
}
```
**Expected Result**:
- HTTP Status: `200 OK` or `201 Created`
- `userId` in response came from JWT (via Gateway X-User-Id header).
- `totalAmount` calculated using Room Service pricing data (via Feign).

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 13 — Integration & End-to-End Testing

---

**Test Case ID**: TC-087  
**Service Name**: All Services (End-to-End)  
**Testing Type**: Integration Testing + E2E Testing  
**Test Case Name**: E2E Step 1 — Get CAPTCHA  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/auth/captcha`  
**Expected Result**: `200 OK` with `captchaId` and `question`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-088  
**Service Name**: All Services (End-to-End)  
**Testing Type**: Integration Testing + E2E Testing  
**Test Case Name**: E2E Step 2 — Admin Login  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/login`  
**Headers**: `Content-Type: application/json`  
**Request Body**:
```json
{
  "email": "admin@starlight.com",
  "password": "Admin@123456",
  "captchaId": "{{captchaId}}",
  "captchaAnswer": "{{captchaAnswer}}"
}
```
**Expected Result**: `200 OK` with `tempToken`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-089  
**Service Name**: All Services (End-to-End)  
**Testing Type**: Integration Testing + E2E Testing  
**Test Case Name**: E2E Step 3 — Verify OTP  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/auth/verify-otp`  
**Request Body**:
```json
{ "tempToken": "{{tempToken}}", "otp": "123456" }
```
**Expected Result**: `200 OK` with `accessToken`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-090  
**Service Name**: All Services (End-to-End)  
**Testing Type**: Integration Testing + E2E Testing  
**Test Case Name**: E2E Step 4 — Create Booking  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**: `Content-Type: application/json`, `Authorization: Bearer {{accessToken}}`  
**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2027-02-01",
  "checkOutDate": "2027-02-05",
  "guests": 2
}
```
**Expected Result**: `200 OK` or `201 Created` with `id` and `status: "CONFIRMED"`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-091  
**Service Name**: All Services (End-to-End)  
**Testing Type**: Integration Testing + E2E Testing  
**Test Case Name**: E2E Step 5 — Cancel Booking  
**HTTP Method**: PUT  
**Complete URL**: `http://localhost:8085/bookings/{{bookingId}}/cancel`  
**Headers**: `Authorization: Bearer {{accessToken}}`  
**Expected Result**: `200 OK` with `status: "CANCELLED"` and `refundAmount`.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## 14 — Performance & Concurrency Testing

---

**Test Case ID**: TC-092  
**Service Name**: Room Service  
**Testing Type**: Performance Testing  
**Test Case Name**: Response time — Properties list under 2000ms  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/properties`  
**Headers**: *(none)*  
**Expected Result**: `200 OK` with response time < 2000ms.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-093  
**Service Name**: Room Service  
**Testing Type**: Performance Testing  
**Test Case Name**: Response time — Room price calculation under 3000ms  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/rooms/1/price?checkIn=2026-12-01&checkOut=2026-12-31`  
**Headers**: *(none)*  
**Expected Result**: `200 OK` with response time < 3000ms.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-094  
**Service Name**: Booking Service  
**Testing Type**: Performance Testing  
**Test Case Name**: Response time — Booking creation under 5000ms  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**: `Content-Type: application/json`, `Authorization: Bearer {{accessToken}}`  
**Request Body**:
```json
{
  "roomId": 1,
  "checkInDate": "2027-03-10",
  "checkOutDate": "2027-03-15",
  "guests": 2
}
```
**Expected Result**: `200 OK` or `201 Created` with response time < 5000ms.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-095  
**Service Name**: Booking Service  
**Testing Type**: Concurrency Testing  
**Test Case Name**: Duplicate booking rejected (same room, same dates)  
**Objective**: Verify that attempting to book a room already booked for the same dates is rejected (PostgreSQL btree_gist exclusive constraint).  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to set authorization and get token**: TC-001 (get captcha, solve math) → TC-005 (login) → TC-009 (otp: 123456) → copy `accessToken` → add as `Authorization: Bearer YOUR_TOKEN` in Headers tab.

**Request Body** (same as TC-094 — same room and dates):
```json
{
  "roomId": 1,
  "checkInDate": "2027-03-10",
  "checkOutDate": "2027-03-15",
  "guests": 2
}
```
**Steps to Execute in Postman**:
1. Run TC-094 to create the first booking (Mar 10-15, Room 1) — do NOT cancel it.
2. Run this same request again immediately.

**Expected Result**:
- HTTP Status: `400 Bad Request` or `409 Conflict`
- Error indicating overlapping reservation.
- Only 1 of 2 bookings succeeds; the other is rejected.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-096  
**Service Name**: Booking Service  
**Testing Type**: Concurrency Testing  
**Test Case Name**: Overlapping date range booking rejected  
**Objective**: Verify that a booking with partially overlapping dates for the same room is rejected.  
**HTTP Method**: POST  
**Complete URL**: `http://localhost:8085/bookings`  
**Headers**:
```
Content-Type: application/json
Authorization: Bearer {{accessToken}}
```
> **How to set authorization and get token**: Same 3-step login flow. Copy `accessToken` from TC-009. Add as `Authorization: Bearer YOUR_TOKEN` in Headers tab.

**Request Body** (overlaps TC-094 Mar 10-15):
```json
{
  "roomId": 1,
  "checkInDate": "2027-03-12",
  "checkOutDate": "2027-03-18",
  "guests": 2
}
```
**Steps to Execute in Postman**:
1. Ensure TC-094 booking (Mar 10-15) is still CONFIRMED.
2. Run this request (Mar 12-18 — partial overlap).

**Expected Result**:
- HTTP Status: `400 Bad Request` or `409 Conflict`
- Partial overlap correctly detected and rejected by `btree_gist` PostgreSQL constraint.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

**Test Case ID**: TC-097  
**Service Name**: Booking Service  
**Testing Type**: Performance Testing  
**Test Case Name**: 5 rapid GET requests — availability check  
**HTTP Method**: GET  
**Complete URL**: `http://localhost:8085/bookings/availability?propertyId=1&checkIn=2027-04-01&checkOut=2027-04-07&guests=1`  
**Headers**: *(none)*  
**Steps**: Run this request 5 times quickly (or use Postman Runner with 5 iterations).  
**Expected Result**: Each response `200 OK` with response time < 2000ms.

**Actual Result**: *(leave blank)*  
**Test Status**: NOT EXECUTED

---

## Summary Table

| Folder | Total TCs | PASS | FAIL | NOT EXECUTED |
|--------|-----------|------|------|--------------|
| 01 - User Service & Auth | TC-001 to TC-020 | 5 | 3 | 12 |
| 02 - CAPTCHA & OTP | TC-021 to TC-025 | 3 | 0 | 2 |
| 03 - Property Management | TC-026 to TC-030 | 2 | 0 | 3 |
| 04 - Room Service | TC-031 to TC-040 | 5 | 0 | 5 |
| 05 - Seasonal Pricing | TC-041 to TC-045 | 1 | 0 | 4 |
| 06 - Booking Service | TC-046 to TC-057 | 2 | 0 | 10 |
| 07 - Cancellation | TC-058 to TC-062 | 0 | 0 | 5 |
| 08 - Revenue Reports | TC-063 to TC-067 | 0 | 0 | 5 |
| 09 - API Gateway Security | TC-068 to TC-074 | 2 | 0 | 5 |
| 10 - Eureka Discovery | TC-075 to TC-080 | 2 | 0 | 4 |
| 11 - Load Balancing | TC-081 to TC-083 | 1 | 0 | 2 |
| 12 - Inter-Service Comm. | TC-084 to TC-086 | 1 | 0 | 2 |
| 13 - E2E Integration | TC-087 to TC-091 | 0 | 0 | 5 |
| 14 - Performance & Concurrency | TC-092 to TC-097 | 0 | 0 | 6 |
| **TOTAL** | **97 test cases** | **24** | **3** | **70** |

> [!TIP]
> **To pass the remaining 70 NOT EXECUTED tests**: Complete the 3-step token setup (top of this document) once to get your `accessToken`, then run each test substituting your real token for `{{accessToken}}` / `{{adminToken}}`.
