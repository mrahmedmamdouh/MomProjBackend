# MomCare Platform — Complete Test Flows

> Structured for AI testing agents, QA automation, and manual testing.
> Each flow includes: preconditions, steps with exact API calls, expected responses, and assertions.

## Environment

```
BASE_URL = https://momprojbackend.onrender.com
ADMIN_PORTAL = https://momcare-admin.vercel.app (or local index.html)
CONTENT_TYPE = application/json
```

## Test Accounts (Pre-seeded)

| Account | Email | Password | Role | State |
|---------|-------|----------|------|-------|
| Alice | alice@example.com | password123 | Mom | 3 sessions, NOT authorized for store |
| Beth | beth@example.com | password123 | Mom | 8 sessions, authorized for store |
| Dr. Smith | dr.smith@example.com | password123 | Doctor | Psychiatrist, authorized |
| Dr. Johnson | dr.johnson@example.com | password123 | Doctor | Clinical Psychologist, authorized |
| Dr. Brown | dr.brown@example.com | password123 | Doctor | Family Therapist, authorized |
| Admin | admin@momcare.com | admin123 | Admin | Full access |

## Variable Naming Convention

Throughout this document:
- `{{mom_token}}` = JWT from mom login/register
- `{{doctor_token}}` = JWT from doctor login/register
- `{{admin_token}}` = JWT from admin login
- `{{session_id}}` = ID returned from session creation
- `{{event_id}}` = ID returned from event creation
- `{{booking_id}}` = ID returned from booking
- `{{mom_id}}` = userId returned from login
- `{{doctor_id}}` = userId returned from login

---

## Flow 1: Authentication

### 1.1 Mom Registration (New User)

**Precondition:** No existing account with this email.

```
STEP 1: Register Mom
POST {{BASE_URL}}/api/auth/register/mom
Content-Type: multipart/form-data

Form parts:
- "data" (application/json): {
    "fullName": "Sara Ahmed",
    "email": "sara.test@example.com",
    "password": "Test@123456",
    "phone": "+201234567890",
    "maritalStatus": "single"
  }
- "photo": (binary image file, optional)
- "nidFront": (binary image file, optional)
- "nidBack": (binary image file, optional)

EXPECTED: 201 Created
{
  "success": true,
  "data": {
    "userId": "...",
    "token": "eyJ...",
    "refreshToken": "...",
    "userType": "MOM",
    "expiresIn": ...,
    "refreshExpiresIn": ...
  }
}

SAVE: {{mom_token}} = data.token
SAVE: {{mom_id}} = data.userId
SAVE: {{refresh_token}} = data.refreshToken

ASSERT: data.token is not empty
ASSERT: data.userType == "MOM"
```

### 1.2 Mom Login (Existing User)

```
STEP 1: Login
POST {{BASE_URL}}/api/auth/login
{
  "email": "alice@example.com",
  "password": "password123"
}

EXPECTED: 200 OK
{
  "success": true,
  "data": {
    "userId": "...",
    "token": "eyJ...",
    "refreshToken": "...",
    "userType": "MOM"
  }
}

SAVE: {{alice_token}} = data.token
SAVE: {{alice_id}} = data.userId
```

### 1.3 Doctor Registration

```
STEP 1: Register Doctor
POST {{BASE_URL}}/api/auth/register/doctor
Content-Type: multipart/form-data

Form parts:
- "data" (application/json): {
    "name": "Dr. Test Therapist",
    "email": "dr.test@example.com",
    "password": "Test@123456",
    "phone": "+201098765432",
    "specialization": "CLINICAL_PSYCHOLOGIST"
  }

EXPECTED: 201 Created
SAVE: {{new_doctor_token}} = data.token
SAVE: {{new_doctor_id}} = data.userId

ASSERT: data.userType == "DOCTOR"
```

### 1.4 Doctor Login

```
POST {{BASE_URL}}/api/auth/login
{
  "email": "dr.smith@example.com",
  "password": "password123"
}

SAVE: {{doctor_token}} = data.token
SAVE: {{doctor_id}} = data.userId
ASSERT: data.userType == "DOCTOR"
```

### 1.5 Admin Login

```
POST {{BASE_URL}}/api/auth/login
{
  "email": "admin@momcare.com",
  "password": "admin123"
}

SAVE: {{admin_token}} = data.token
ASSERT: data.userType == "ADMIN"
```

### 1.6 Token Refresh

```
POST {{BASE_URL}}/api/auth/refresh
{
  "refreshToken": "{{refresh_token}}"
}

EXPECTED: 200 OK with new token pair
ASSERT: data.token is not empty
```

### 1.7 Logout

```
POST {{BASE_URL}}/api/auth/logout
{
  "refreshToken": "{{refresh_token}}"
}

EXPECTED: 200 OK
```

### 1.8 Login with Wrong Password

```
POST {{BASE_URL}}/api/auth/login
{
  "email": "alice@example.com",
  "password": "wrongpassword"
}

EXPECTED: 401 Unauthorized
ASSERT: success == false
```

### 1.9 Register Duplicate Email

```
POST {{BASE_URL}}/api/auth/login first to confirm alice exists, then:

POST {{BASE_URL}}/api/auth/register/mom
(with email "alice@example.com")

EXPECTED: 400/409
ASSERT: success == false
ASSERT: message contains "email" or "exists"
```

---

## Flow 2: Mom Profile

**Precondition:** Login as Alice → `{{alice_token}}`

### 2.1 Get Profile

```
GET {{BASE_URL}}/api/moms/profile
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.fullName is not empty
ASSERT: data.email == "alice@example.com"
ASSERT: data.numberOfSessions >= 0
ASSERT: data.isAuthorized is boolean
```

### 2.2 Update Profile

```
PUT {{BASE_URL}}/api/moms/profile
Authorization: Bearer {{alice_token}}
{
  "fullName": "Alice Updated",
  "phone": "+201111111111",
  "maritalStatus": "single"
}

EXPECTED: 200 OK
ASSERT: success == true
```

---

## Flow 3: Feature Flags (Public)

### 3.1 Get Feature Flags

```
GET {{BASE_URL}}/api/config/features

EXPECTED: 200 OK
{
  "success": true,
  "data": {
    "groupSessions": true,
    "privateSessions": true,
    "therapyEvents": true,
    "subscriptionRequired": true,
    "ecommerce": true,
    ...
  }
}

ASSERT: data.groupSessions is boolean
ASSERT: data.therapyEvents is boolean

USE: Mobile app reads these on startup to show/hide tabs
```

---

## Flow 4: Group Therapy Sessions (Mom Side)

**Precondition:** Login as Alice → `{{alice_token}}`

### 4.1 Browse Sessions

```
GET {{BASE_URL}}/api/sessions/browse
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: id, title, doctorName, sessionType, maxCapacity, currentBookings, status, scheduledAt

SAVE: {{session_id}} = first session with status "OPEN_FOR_BOOKING"
```

### 4.2 Get Session Detail

```
GET {{BASE_URL}}/api/sessions/{{session_id}}
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.id == {{session_id}}
ASSERT: data.title is not empty
```

### 4.3 Book a Session

```
POST {{BASE_URL}}/api/sessions/book
Authorization: Bearer {{alice_token}}
{
  "sessionId": "{{session_id}}"
}

EXPECTED: 200/201
ASSERT: success == true
SAVE: {{booking_id}} = data.id or from response
```

### 4.4 Book Same Session Again (Duplicate)

```
POST {{BASE_URL}}/api/sessions/book
Authorization: Bearer {{alice_token}}
{
  "sessionId": "{{session_id}}"
}

EXPECTED: 400
ASSERT: success == false
ASSERT: message contains "already" or "duplicate"
```

### 4.5 Get My Bookings

```
GET {{BASE_URL}}/api/sessions/my-bookings
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: data contains booking with sessionId == {{session_id}}
```

### 4.6 Get My Session Summary

```
GET {{BASE_URL}}/api/sessions/my-summary
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.numberOfSessions >= 0
ASSERT: data.sessionsUntilEcommerce >= 0
```

### 4.7 Cancel Booking

```
DELETE {{BASE_URL}}/api/sessions/bookings/{{booking_id}}
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: success == true
```

### 4.8 Submit Feedback (after session completed)

```
POST {{BASE_URL}}/api/sessions/bookings/{{booking_id}}/feedback
Authorization: Bearer {{alice_token}}
{
  "rating": 5,
  "comment": "Very helpful session, thank you!"
}

EXPECTED: 200 OK
```

---

## Flow 5: Group Therapy Sessions (Doctor Side)

**Precondition:** Login as Dr. Smith → `{{doctor_token}}`

### 5.1 Get My Sessions

```
GET {{BASE_URL}}/api/doctors/sessions
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

### 5.2 Create Online Session

```
POST {{BASE_URL}}/api/doctors/sessions
Authorization: Bearer {{doctor_token}}
{
  "title": "Test: Anxiety Management Workshop",
  "description": "Learn practical techniques for managing anxiety",
  "sessionType": "ONLINE_VIDEO",
  "maxCapacity": 5,
  "scheduledAt": {{FUTURE_TIMESTAMP_MS}},
  "durationMinutes": 60,
  "targetInterests": ["anxiety", "stress"],
  "language": "en"
}

EXPECTED: 201 Created
SAVE: {{new_session_id}} = data.id
ASSERT: data.sessionType == "ONLINE_VIDEO"
ASSERT: data.status == "OPEN_FOR_BOOKING"
```

### 5.3 Create Physical Session

```
POST {{BASE_URL}}/api/doctors/sessions
Authorization: Bearer {{doctor_token}}
{
  "title": "Test: Moms Meetup at Café",
  "description": "Casual group therapy over coffee",
  "sessionType": "PHYSICAL_MEETING",
  "maxCapacity": 7,
  "scheduledAt": {{FUTURE_TIMESTAMP_MS}},
  "durationMinutes": 90,
  "venue": {
    "name": "Café Corniche",
    "address": "26th July Corridor, Zamalek",
    "city": "Cairo",
    "country": "EG",
    "latitude": 30.0594,
    "longitude": 31.2234,
    "venueType": "CAFE",
    "notes": "Baby-friendly, highchairs available"
  }
}

EXPECTED: 201 Created
ASSERT: data.sessionType == "PHYSICAL_MEETING"
ASSERT: data.venue.city == "Cairo"
```

### 5.4 View Session Bookings

```
GET {{BASE_URL}}/api/doctors/sessions/{{new_session_id}}/bookings
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

### 5.5 Complete Session & Mark Attendance

**Precondition:** At least one mom has booked. Session conducted.

```
POST {{BASE_URL}}/api/doctors/sessions/{{new_session_id}}/complete
Authorization: Bearer {{doctor_token}}
{
  "attendanceRecords": [
    {"bookingId": "{{booking_id}}", "attended": true}
  ]
}

EXPECTED: 200 OK
ASSERT: success == true

VERIFY: Mom's session count incremented (GET /api/moms/profile)
VERIFY: If mom reaches 8 sessions, isAuthorized flips to true
```

### 5.6 Cancel Session

```
DELETE {{BASE_URL}}/api/doctors/sessions/{{new_session_id}}
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
```

---

## Flow 6: Live Video Streaming

**Precondition:** Doctor created ONLINE_VIDEO session, mom booked it.

### 6.1 Doctor Starts Live

```
POST {{BASE_URL}}/api/streaming/start/{{session_id}}
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
{
  "success": true,
  "data": {
    "token": "eyJ...",
    "serverUrl": "wss://...",
    "roomName": "momcare_session_...",
    "participantIdentity": "doctor_...",
    "isHost": true
  }
}

ASSERT: data.isHost == true
ASSERT: data.token is not empty
ASSERT: data.serverUrl starts with "ws"
```

### 6.2 Mom Joins Live

```
POST {{BASE_URL}}/api/streaming/join/{{session_id}}
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.isHost == false
ASSERT: data.roomName matches doctor's room
```

### 6.3 Mom Joins Without Booking (Should Fail)

```
POST {{BASE_URL}}/api/streaming/join/{{session_id}}
Authorization: Bearer {{beth_token}}  (Beth didn't book)

EXPECTED: 400
ASSERT: success == false
ASSERT: message contains "booking"
```

### 6.4 Get Room Info

```
GET {{BASE_URL}}/api/streaming/room/{{session_id}}
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.isLive == true (after doctor started)
```

### 6.5 Doctor Ends Session

```
POST {{BASE_URL}}/api/streaming/end/{{session_id}}
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
```

---

## Flow 7: Private 1-on-1 Sessions

**Precondition:** Login as Alice and Dr. Smith.

### 7.1 Mom Requests Private Session

```
POST {{BASE_URL}}/api/private-sessions/request
Authorization: Bearer {{alice_token}}
{
  "doctorId": "{{doctor_id}}",
  "scheduledAt": {{FUTURE_TIMESTAMP_MS}},
  "sessionType": "ONLINE_VIDEO",
  "notes": "I'd like to discuss postpartum anxiety"
}

EXPECTED: 200 OK
SAVE: {{private_session_id}} = data.id
ASSERT: data.status == "REQUESTED"
ASSERT: data.doctorName == "Dr. Smith" (or similar)
```

### 7.2 Mom Views Private Sessions

```
GET {{BASE_URL}}/api/private-sessions
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: contains session with id == {{private_session_id}}
```

### 7.3 Doctor Views Pending Requests

```
GET {{BASE_URL}}/api/doctor/private-sessions/requests
Authorization: Bearer {{doctor_token}}

EXPECTED: 200 OK
ASSERT: data contains session with momName matching
```

### 7.4 Doctor Accepts

```
POST {{BASE_URL}}/api/doctor/private-sessions/{{private_session_id}}/accept
Authorization: Bearer {{doctor_token}}
{
  "meetingUrl": "https://meet.example.com/room123"
}

EXPECTED: 200 OK
ASSERT: data.status == "CONFIRMED"
```

### 7.5 Doctor Rejects (Alternative Path)

```
POST {{BASE_URL}}/api/doctor/private-sessions/{{private_session_id}}/reject
Authorization: Bearer {{doctor_token}}
{
  "reason": "Schedule conflict"
}

EXPECTED: 200 OK
ASSERT: message contains "rejected"
```

### 7.6 Doctor Completes Private Session

```
POST {{BASE_URL}}/api/doctor/private-sessions/{{private_session_id}}/complete
Authorization: Bearer {{doctor_token}}
{
  "doctorNotes": "Patient shows improvement in anxiety management"
}

EXPECTED: 200 OK
ASSERT: success == true
```

### 7.7 Mom Cancels Private Session

```
POST {{BASE_URL}}/api/private-sessions/{{private_session_id}}/cancel
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
```

---

## Flow 8: Subscription System

**Precondition:** Login as Alice.

### 8.1 Get Subscription Status

```
GET {{BASE_URL}}/api/subscription
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
{
  "success": true,
  "data": {
    "subscription": null or {...},
    "isSubscribed": false,
    "isTrial": true,
    "trialSessionsUsed": 0,
    "trialSessionsAllowed": 3,
    "trialExpired": false,
    "subscriptionRequired": true,
    "plans": {
      "monthly": {"price": 299.0, "currency": "EGP"},
      "annual": {"price": 2499.0, "currency": "EGP", "savings": "30%"}
    },
    "benefits": [...]
  }
}

ASSERT: data.trialSessionsAllowed == 3
ASSERT: data.plans.monthly.price > 0
ASSERT: data.benefits is array with length > 0
```

### 8.2 Subscribe Monthly

```
POST {{BASE_URL}}/api/subscription/subscribe
Authorization: Bearer {{alice_token}}
{
  "plan": "MONTHLY",
  "paymentId": "pay_test_123"
}

EXPECTED: 200 OK
ASSERT: data.plan == "MONTHLY"
ASSERT: data.status == "ACTIVE"
ASSERT: data.expiresAt > current timestamp
```

### 8.3 Subscribe Annual

```
POST {{BASE_URL}}/api/subscription/subscribe
Authorization: Bearer {{alice_token}}
{
  "plan": "ANNUAL",
  "paymentId": "pay_test_456"
}

EXPECTED: 200 OK
ASSERT: data.plan == "ANNUAL"
```

### 8.4 Cancel Subscription

```
POST {{BASE_URL}}/api/subscription/cancel
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: message contains "cancelled"
```

### 8.5 Private Session After Trial Expired (Should Require Subscription)

```
SETUP: Complete 3+ private sessions for Alice (trial used up), no active subscription

POST {{BASE_URL}}/api/private-sessions/request
Authorization: Bearer {{alice_token}}
{...}

EXPECTED: 200 with success=false
ASSERT: message == "SUBSCRIPTION_REQUIRED"
```

---

## Flow 9: Therapy Events

### 9.1 Browse Published Events (Public)

```
GET {{BASE_URL}}/api/events

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: id, title, eventType, scheduledAt, status
```

### 9.2 Get Upcoming Events

```
GET {{BASE_URL}}/api/events/upcoming

EXPECTED: 200 OK
ASSERT: all items have scheduledAt >= now
ASSERT: all items have status in ["PUBLISHED", "ONGOING"]
```

### 9.3 Mom Registers for Event

```
POST {{BASE_URL}}/api/events/{{event_id}}/register
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.status == "REGISTERED"
ASSERT: data.momName is not empty
```

### 9.4 Mom Registers Again (Duplicate)

```
POST {{BASE_URL}}/api/events/{{event_id}}/register
Authorization: Bearer {{alice_token}}

EXPECTED: 400
ASSERT: message contains "Already registered"
```

### 9.5 Mom Cancels Registration

```
POST {{BASE_URL}}/api/events/{{event_id}}/cancel
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
```

### 9.6 Mom Views My Registrations

```
GET {{BASE_URL}}/api/events/my-registrations
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

---

## Flow 10: Persona & Support Circles

**Precondition:** Login as Alice.

### 10.1 Get Persona Status

```
GET {{BASE_URL}}/api/moms/persona/status
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data has completionPercentage
ASSERT: data has fields (array of field statuses)
```

### 10.2 Update Persona (Natural Language)

```
POST {{BASE_URL}}/api/moms/persona/extract
Authorization: Bearer {{alice_token}}
{
  "text": "I'm 28 years old, love yoga and cooking, living in Cairo, in my second trimester"
}

EXPECTED: 200 OK
ASSERT: extracted fields include age, interests, location, pregnancyStage
```

### 10.3 Trigger Clustering

```
POST {{BASE_URL}}/api/moms/persona/cluster
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data.clusterId is not null (if enough moms)
```

### 10.4 Get Circle Recommendations

```
GET {{BASE_URL}}/api/moms/circles/recommendations
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: circleId, compatibilityScore, matchReasons
```

### 10.5 Join Circle

```
POST {{BASE_URL}}/api/moms/circles/{{circle_id}}/join
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
```

### 10.6 Get My Circles

```
GET {{BASE_URL}}/api/moms/circles/mine
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
```

### 10.7 Leave Circle

```
DELETE {{BASE_URL}}/api/moms/circles/{{circle_id}}/leave
Authorization: Bearer {{alice_token}}

EXPECTED: 200 OK
```

---

## Flow 11: E-Commerce (Mom Beth — Authorized)

**Precondition:** Login as Beth (8 sessions, authorized).

### 11.1 Browse Products

```
GET {{BASE_URL}}/api/products
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
ASSERT: data is array
SAVE: {{product_id}} = first product's id
SAVE: {{sku_id}} = first product's skus[0].id
```

### 11.2 Browse Categories

```
GET {{BASE_URL}}/api/categories
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
ASSERT: data is array with length > 0
```

### 11.3 Search Products

```
GET {{BASE_URL}}/api/products/search?q=baby
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
```

### 11.4 Add to Cart

```
POST {{BASE_URL}}/api/cart/add
Authorization: Bearer {{beth_token}}
{
  "skuId": "{{sku_id}}",
  "quantity": 2
}

EXPECTED: 200 OK
```

### 11.5 Get Cart

```
GET {{BASE_URL}}/api/cart
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
ASSERT: data.items is array with length > 0
ASSERT: data.items[0].quantity == 2
```

### 11.6 Update Cart Item

```
PUT {{BASE_URL}}/api/cart/item/{{sku_id}}
Authorization: Bearer {{beth_token}}
{
  "quantity": 3
}

EXPECTED: 200 OK
```

### 11.7 Remove from Cart

```
DELETE {{BASE_URL}}/api/cart/item/{{sku_id}}
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
```

### 11.8 Checkout

```
POST {{BASE_URL}}/api/orders/from-cart
Authorization: Bearer {{beth_token}}

EXPECTED: 200/201
SAVE: {{order_id}} = data.id
ASSERT: data.status is not empty
```

### 11.9 Get Order History

```
GET {{BASE_URL}}/api/orders
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

### 11.10 Rate Product

```
POST {{BASE_URL}}/api/ratings
Authorization: Bearer {{beth_token}}
{
  "productId": "{{product_id}}",
  "rating": 5,
  "title": "Great product!",
  "comment": "Very helpful for my baby"
}

EXPECTED: 200/201
```

### 11.11 Get Product Ratings

```
GET {{BASE_URL}}/api/ratings/product/{{product_id}}
Authorization: Bearer {{beth_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

---

## Flow 12: Venues (Public + Admin)

### 12.1 Browse Venues (Public)

```
GET {{BASE_URL}}/api/venues

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: id, name, city, venueType, status
SAVE: {{venue_id}} = first venue's id
```

### 12.2 Search Venues

```
GET {{BASE_URL}}/api/venues/search?q=cafe

EXPECTED: 200 OK
```

### 12.3 Filter by City

```
GET {{BASE_URL}}/api/venues?city=Cairo

EXPECTED: 200 OK
ASSERT: all items have city containing "Cairo"
```

### 12.4 Get Venue Detail

```
GET {{BASE_URL}}/api/venues/{{venue_id}}

EXPECTED: 200 OK
ASSERT: data.id == {{venue_id}}
```

---

## Flow 13: Emergency Resources (Public)

### 13.1 Get Emergency Resources

```
GET {{BASE_URL}}/api/emergency-resources

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: data contains item with phone "16000" (Child Helpline)
ASSERT: data contains item with phone "15115" (Violence Against Women)
ASSERT: each item has: name, phone, category
```

---

## Flow 14: Admin Portal — Doctor Management

**Precondition:** Login as admin → `{{admin_token}}`

### 14.1 Login to Admin Portal

```
ADMIN UI: Open admin portal URL
ACTION: Enter email "admin@momcare.com", password "admin123"
ACTION: Click Login
EXPECTED: Dashboard loads with stats
VERIFY: Sidebar navigation visible with all sections
```

### 14.2 View Pending Doctors (API)

```
GET {{BASE_URL}}/api/admin/doctors/pending
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
```

### 14.3 Approve Doctor

```
SETUP: Register a new doctor first (Flow 1.3)

POST {{BASE_URL}}/api/admin/doctors/{{new_doctor_id}}/approve
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: message contains "approved"
VERIFY: Doctor can now create sessions
```

### 14.4 Reject Doctor

```
POST {{BASE_URL}}/api/admin/doctors/{{new_doctor_id}}/reject
Authorization: Bearer {{admin_token}}
{
  "reason": "Incomplete credentials"
}

EXPECTED: 200 OK
```

### 14.5 Revoke Doctor

```
POST {{BASE_URL}}/api/admin/doctors/{{doctor_id}}/revoke
Authorization: Bearer {{admin_token}}
{
  "reason": "Policy violation"
}

EXPECTED: 200 OK
VERIFY: Doctor can no longer create sessions
```

---

## Flow 15: Admin Portal — Mom Management

### 15.1 Override Mom Sessions

```
POST {{BASE_URL}}/api/admin/moms/{{alice_id}}/override-sessions
Authorization: Bearer {{admin_token}}
{
  "sessions": 8,
  "reason": "Compensated for technical issue"
}

EXPECTED: 200 OK
VERIFY: Alice now has 8 sessions
VERIFY: Alice.isAuthorized flipped to true
VERIFY: Store tab visible in Alice's app
```

### 15.2 Suspend Mom

```
POST {{BASE_URL}}/api/admin/moms/{{alice_id}}/suspend
Authorization: Bearer {{admin_token}}
{
  "reason": "Violation of community guidelines"
}

EXPECTED: 200 OK
```

---

## Flow 16: Admin Portal — Session Oversight

### 16.1 Force Complete Session

```
POST {{BASE_URL}}/api/admin/sessions/{{session_id}}/force-complete
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
```

### 16.2 Force Cancel Session

```
POST {{BASE_URL}}/api/admin/sessions/{{session_id}}/force-cancel
Authorization: Bearer {{admin_token}}
{
  "reason": "Doctor no-show"
}

EXPECTED: 200 OK
ASSERT: message contains booking count cancelled
```

---

## Flow 17: Admin Portal — Therapy Events (Full CRUD)

### 17.1 Create Event

```
POST {{BASE_URL}}/api/admin/events
Authorization: Bearer {{admin_token}}
{
  "title": "Postpartum Depression Awareness Day",
  "titleAr": "يوم التوعية باكتئاب ما بعد الولادة",
  "description": "A full-day event with expert speakers discussing postpartum mental health",
  "eventType": "PHYSICAL",
  "topic": "Postpartum Depression",
  "scheduledAt": {{FUTURE_TIMESTAMP_MS}},
  "durationMinutes": 180,
  "maxAttendees": 200,
  "isFree": true,
  "tags": ["postpartum", "depression", "awareness"],
  "speakers": [
    {
      "name": "Dr. Amira Hassan",
      "title": "Professor of Psychiatry",
      "specialization": "Perinatal Mental Health",
      "bio": "20 years of experience in maternal mental health",
      "isExternal": true
    }
  ]
}

EXPECTED: 201 Created
SAVE: {{event_id}} = data.id
ASSERT: data.status == "DRAFT"
```

### 17.2 Publish Event

```
POST {{BASE_URL}}/api/admin/events/{{event_id}}/publish
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
VERIFY: Event now visible at GET /api/events
```

### 17.3 View Event Registrations

```
GET {{BASE_URL}}/api/admin/events/{{event_id}}/registrations
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

### 17.4 Cancel Event

```
POST {{BASE_URL}}/api/admin/events/{{event_id}}/cancel
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
```

### 17.5 Admin UI — Create Event

```
ADMIN UI: Navigate to "Therapy Events" page
ACTION: Click "+ Create Event"
ACTION: Fill title, description, topic, type, date, speakers, tags
ACTION: Click "Create Event"
EXPECTED: Event appears in list with status "DRAFT"
ACTION: Click "Publish"
EXPECTED: Status changes to "PUBLISHED"
```

---

## Flow 18: Admin Portal — Venues (Full CRUD)

### 18.1 Admin UI — Create Venue

```
ADMIN UI: Navigate to "Venues"
ACTION: Click "+ Add Venue"
ACTION: Fill: name="Test Café", city="Cairo", type="CAFE", max group=8
ACTION: Check: Baby Friendly, WiFi, Parking
ACTION: Click "Create"
EXPECTED: Venue appears in table with status "Active"
```

### 18.2 Admin UI — Deactivate Venue

```
ACTION: Click "Deactivate" on a venue
EXPECTED: Status changes to "Inactive"
VERIFY: Venue no longer appears in GET /api/venues
```

---

## Flow 19: Admin Portal — System Config

### 19.1 Get Config

```
GET {{BASE_URL}}/api/admin/config
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data.sessionThreshold == 8
ASSERT: data.featuresEnabled is object
ASSERT: data.trialSessions == 3
ASSERT: data.monthlySubscriptionPrice > 0
```

### 19.2 Update Config

```
PUT {{BASE_URL}}/api/admin/config
Authorization: Bearer {{admin_token}}
{
  "sessionThreshold": 10,
  "trialSessions": 5,
  "monthlySubscriptionPrice": 399.0,
  "featuresEnabled": {
    "groupSessions": true,
    "privateSessions": true,
    "therapyEvents": true,
    "subscriptionRequired": true,
    "ecommerce": true,
    "streaming": true,
    "personaBuilding": true,
    "circleMatching": true,
    "doctorRegistration": true,
    "momRegistration": true,
    "productRatings": true,
    "sessionFeedback": true
  }
}

EXPECTED: 200 OK
VERIFY: GET /api/config/features reflects changes
```

### 19.3 Toggle Feature Off

```
ADMIN UI: Navigate to "Config"
ACTION: Uncheck "group Sessions"
ACTION: Click "Save"
VERIFY: GET /api/config/features returns groupSessions=false
VERIFY: Mobile app hides Sessions tab on next launch
ACTION: Re-enable the flag after test
```

---

## Flow 20: Admin Portal — Subscriptions

### 20.1 View Subscription Stats

```
GET {{BASE_URL}}/api/admin/subscriptions/stats
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data has: active, trial, expired, cancelled (all numbers)
```

### 20.2 View Active Subscriptions

```
GET {{BASE_URL}}/api/admin/subscriptions
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data is array
```

### 20.3 Admin UI — Subscriptions Page

```
ADMIN UI: Navigate to "Subscriptions"
EXPECTED: Stats cards show Active, Trial, Expired, Cancelled counts
EXPECTED: Table lists active subscriptions with Mom ID, Plan, Status, Dates
```

---

## Flow 21: Admin Portal — Audit & Alerts

### 21.1 View Audit Logs

```
GET {{BASE_URL}}/api/admin/audit
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: action, targetType, targetId, createdAt
```

### 21.2 View Alerts

```
GET {{BASE_URL}}/api/admin/alerts
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
```

### 21.3 View Unread Alert Count

```
GET {{BASE_URL}}/api/admin/alerts/count
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data.count >= 0
```

---

## Flow 22: Admin Portal — Analytics

### 22.1 Platform Overview

```
GET {{BASE_URL}}/api/admin/analytics/overview
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data.moms has: total, authorized, withPersona
ASSERT: data.doctors has: total, authorized, pending
ASSERT: data.sessions has: completed, active, upcoming
```

### 22.2 Mom Funnel

```
GET {{BASE_URL}}/api/admin/analytics/funnel
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data.funnel is array with 5 stages
ASSERT: stages are: Registered, Persona Complete, First Session, 4 Sessions, 8 Sessions
```

### 22.3 Doctor Performance

```
GET {{BASE_URL}}/api/admin/analytics/doctors
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data is array
ASSERT: each item has: name, specialization, totalSessions, completionRate
```

### 22.4 Geographic Distribution

```
GET {{BASE_URL}}/api/admin/analytics/geographic
Authorization: Bearer {{admin_token}}

EXPECTED: 200 OK
ASSERT: data has: momsByCity, momsByPregnancyStage, topInterests
```

---

## Flow 23: End-to-End Scenario — Complete Mom Journey

```
STEP 1: Register new mom → save token
STEP 2: GET /api/config/features → verify groupSessions=true
STEP 3: GET /api/moms/profile → verify numberOfSessions=0, isAuthorized=false
STEP 4: GET /api/sessions/browse → find open session
STEP 5: POST /api/sessions/book → book session
STEP 6: GET /api/sessions/my-bookings → verify booking exists
STEP 7: (Doctor completes session, marks attendance)
STEP 8: GET /api/moms/profile → verify numberOfSessions incremented
STEP 9: POST /api/moms/persona/extract → build persona
STEP 10: GET /api/moms/circles/recommendations → get circle suggestions
STEP 11: POST /api/moms/circles/{id}/join → join a circle
STEP 12: GET /api/subscription → verify trial status
STEP 13: POST /api/private-sessions/request → request private session
STEP 14: (After 3 private sessions) GET /api/subscription → trialExpired=true
STEP 15: POST /api/subscription/subscribe → subscribe monthly
STEP 16: Repeat sessions until 8 completed
STEP 17: GET /api/moms/profile → verify isAuthorized=true
STEP 18: GET /api/products → browse store (now accessible)
STEP 19: POST /api/cart/add → add product
STEP 20: POST /api/orders/from-cart → checkout
STEP 21: GET /api/events/upcoming → browse therapy events
STEP 22: POST /api/events/{id}/register → register for event
STEP 23: GET /api/emergency-resources → view crisis hotlines
```

## Flow 24: End-to-End Scenario — Complete Doctor Journey

```
STEP 1: Register new doctor → save token
STEP 2: GET /api/doctors/profile → verify isAuthorized=false
STEP 3: (Admin approves via POST /api/admin/doctors/{id}/approve)
STEP 4: GET /api/doctors/profile → verify isAuthorized=true
STEP 5: POST /api/doctors/sessions → create group session
STEP 6: (Mom books the session)
STEP 7: POST /api/streaming/start/{id} → start live session
STEP 8: (Mom joins)
STEP 9: POST /api/streaming/end/{id} → end session
STEP 10: POST /api/doctors/sessions/{id}/complete → mark attendance
STEP 11: GET /api/doctor/private-sessions/requests → view private requests
STEP 12: POST /api/doctor/private-sessions/{id}/accept → accept request
STEP 13: POST /api/doctor/private-sessions/{id}/complete → complete private session
```

## Flow 25: End-to-End Scenario — Admin Portal

```
STEP 1: Login as admin@momcare.com / admin123
STEP 2: Dashboard → verify stats load (moms, doctors, sessions counts)
STEP 3: Doctors → verify pending list, approve one doctor
STEP 4: Therapy Events → create event, publish it
STEP 5: Venues → create venue, verify in list
STEP 6: Config → toggle groupSessions off, save, verify /api/config/features
STEP 7: Config → toggle groupSessions back on
STEP 8: Subscriptions → verify stats display
STEP 9: Audit → verify approve action logged
STEP 10: Emergency → verify hotlines listed
STEP 11: Logout
```

---

## Authorization Matrix

| Endpoint Pattern | Mom | Doctor | Admin | Public |
|---|---|---|---|---|
| `/api/auth/*` | — | — | — | ✅ |
| `/api/config/features` | — | — | — | ✅ |
| `/api/events` (GET) | — | — | — | ✅ |
| `/api/venues` (GET) | — | — | — | ✅ |
| `/api/emergency-resources` | — | — | — | ✅ |
| `/api/moms/*` | ✅ | — | — | — |
| `/api/sessions/*` | ✅ | — | — | — |
| `/api/private-sessions/*` | ✅ | — | — | — |
| `/api/subscription/*` | ✅ | — | — | — |
| `/api/events/*/register` | ✅ | — | — | — |
| `/api/cart/*` | ✅* | — | — | — |
| `/api/products/*` | ✅* | — | — | — |
| `/api/orders/*` | ✅* | — | — | — |
| `/api/doctors/*` | — | ✅ | — | — |
| `/api/doctor/private-sessions/*` | — | ✅ | — | — |
| `/api/streaming/start/*` | — | ✅ | — | — |
| `/api/streaming/join/*` | ✅ | — | — | — |
| `/api/admin/*` | — | — | ✅ | — |

`*` = requires `isAuthorized=true` (8+ sessions)

---

## Error Codes Reference

| Code | Meaning |
|------|---------|
| 200 | Success |
| 201 | Created |
| 400 | Bad request / validation error |
| 401 | Not authenticated / invalid token |
| 403 | Not authorized (wrong role or not approved) |
| 404 | Resource not found |
| 409 | Conflict (duplicate) |
| 500 | Server error |

## Notes for AI Testing Agents

1. **Cold Start:** Render free tier sleeps after 15min. First request may take 30-60s. Wait or retry.
2. **Timestamps:** Use `Date.now()` for `scheduledAt` fields. Add 86400000 (24h) for future dates.
3. **Token Expiry:** Access tokens expire in 30min. Use refresh endpoint if needed.
4. **Order of Operations:** Most flows require authentication first. Always login before testing protected endpoints.
5. **Multipart Registration:** Mom/Doctor registration requires multipart/form-data with a "data" JSON field, not plain JSON.
6. **Feature Flags:** Always check `/api/config/features` before testing gated features.
7. **Idempotency:** Booking same session twice returns error. Create fresh sessions for repeat tests.
