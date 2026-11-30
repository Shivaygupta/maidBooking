# Maid Booking Backend

Backend service for maid onboarding, search, booking (instant, scheduled, recurring), payments, and cancellations using Java 17 and Spring Boot with in-memory persistence.

## How to Run

Prerequisites: Java 17+

Run tests:
```bash
./mvnw test
```

Start the application:
```
./mvnw spring-boot:run
```

The server starts on http://localhost:8080.
Main endpoints:
POST /api/maids - register a maid
POST /api/maids/{maidId}/availability - add availability window
GET /api/maids/{maidId} - get maid details
POST /api/maids/search - search maids with filters
POST /api/bookings - create an instant, scheduled, or recurring booking
POST /api/bookings/cancel - cancel a single occurrence or an entire series
GET /api/bookings/{bookingId} - fetch a booking
GET /api/bookings/customer/{customerId} - list bookings for a customer


Key Design Decisions:
```
Booking and BookingOccurrence split: Booking acts as the aggregate root (holding customer, maid, booking type, and overall status), while each scheduled visit is a BookingOccurrence with its own TimeSlot, OccurrenceStatus, charged amount, and payment reference. This handles single bookings and recurring series uniformly and makes single-occurrence cancellation straightforward without tearing down the rest of the series.
Per-maid locking with two-phase reservation: Concurrency is guarded by a fair ReentrantLock per maidId (PerMaidLockManager). Inside the lock, the service checks availability windows and overlaps, then saves the booking in HELD state. Payment executes outside the lock so slow payment calls do not block other requests for that maid. On success, the lock is re-acquired to mark slots CONFIRMED; on failure, they move to FAILED and the slots are freed. Cancellations use the same per-maid lock.
Pluggable strategies: BookingTypeHandler, PaymentMethod, SearchFilter, PricingStrategy, and CancellationPolicy are interfaces injected via Spring DI (indexed by type in BookingService), so adding a new filter, booking mode, or payment provider does not require changing orchestration code.
Half-open time intervals: TimeSlot uses [start, end) semantics so back-to-back slots (e.g., 10:00-11:00 and 11:00-12:00) do not overlap.
Injected Clock: Time checks for instant booking windows, past-date validation, and refund notice tiers use an injected java.time.Clock for deterministic unit tests.
```
Assumptions:
```
Single-JVM deployment; in-memory ConcurrentHashMap repositories and per-maid ReentrantLocks are sufficient and no distributed locking is needed.
Maid availability is modeled as recurring weekly day/time windows (DayOfWeek, startTime, endTime); date-specific holidays or overrides are out of scope.
Instant bookings must start within 2 hours of the current time (with a 5-minute grace window).
Recurring series support 2 to 52 occurrences (DAILY, WEEKLY, BIWEEKLY, MONTHLY) and are paid upfront in one transaction, with per-occurrence amounts snapshotted for partial refunds.
Cancellation refunds follow notice-based tiers (>= 24h = 100%, >= 2h = 50%, < 2h = 0%).
Ratings and customer management are outside the core booking flow; no authentication is included as requested.
With More Time
Stale HELD cleanup: Add a scheduled expiry job or TTL check so slots held by a crashed request before payment completes get released automatically.
Idempotency keys: Support client-supplied idempotency keys on booking creation and cancellation to guard against duplicate charges on network retries.
Date overrides and travel buffers: Support maid leave/exception dates and configurable buffer time between consecutive bookings.
Availability edit guard: Prevent maids from removing availability windows that conflict with already confirmed future occurrences.
Persistence & distributed locking: Swap the repository implementations for JPA/Postgres and replace PerMaidLockManager with DB row locks or optimistic @Version locking.
```
