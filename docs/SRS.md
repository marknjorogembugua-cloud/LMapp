# Emun — Software Requirements Specification (SRS)

Status: Draft v1 · Companion to [PRD.md](./PRD.md) · Last updated: 2026-08-10

Requirement IDs use the prefix `FR-<module>-<n>` (functional) and `NFR-<n>` (non-functional) for traceability into test cases and tickets.

---

## 1. System Context

```
                    ┌────────────────────┐
   Customer  ─────► │                    │
   (Native Android) │                    │◄──── Firebase Auth (Phone OTP/Google/Email)
                     │    Emun Backend    │◄──── Firebase Cloud Messaging (push)
   Worker    ─────►  │     (Firebase)     │◄──── Safaricom Daraja API (M-Pesa)
   (Native Android)  │                    │◄──── Google Maps Platform
                     │                    │◄──── Firebase Storage (media)
   Admin     ─────►  │                    │
   (Web dashboard)   └─────────┬──────────┘
                                │
                   ┌────────────┴────────────┐
                   │   Cloud Firestore        │
                   │ (Security Rules · Cloud  │
                   │       Functions)         │
                   └──────────────────────────┘
```

Customer and worker experiences ship as a single native Android app (role-based navigation), not two separate builds. Firestore's real-time listeners (`snapshots()`) run alongside Cloud Functions for chat, live booking status, and typing/online presence — no separately-hosted Socket.IO/Redis layer to operate.

## 2. Functional Requirements

### 2.1 Authentication & Account (AUTH)

- **FR-AUTH-1**: Users can register/login via phone number + OTP (primary path).
- **FR-AUTH-2**: Users can register/login via Google Sign-In.
- **FR-AUTH-3**: Users can register/login via email + password.
- **FR-AUTH-4**: Firebase Auth issues an ID token (JWT, 1-hour expiry, silently refreshed by the client SDK) + refresh token pair on successful auth. The Android app never talks to a separate Emun-issued token — the Firebase ID token is the system of record and is verified server-side by every Cloud Function via the Admin SDK.
- **FR-AUTH-5**: New accounts select a role (Customer or Worker) at signup; role determines onboarding path. Admin roles are provisioned internally, not self-service.
- **FR-AUTH-6**: Workers must complete identity verification (national ID photo, selfie for liveness/match, phone verification) before appearing in search results; optional business license upload for a higher trust tier.
- **FR-AUTH-7**: Verification submissions enter an Admin review queue with states `pending → approved | rejected(reason)`.
- **FR-AUTH-8**: Users can log out, which revokes the refresh token server-side.

### 2.2 Worker Profile (PROFILE)

- **FR-PROF-1**: Worker profile includes: profile photo, full name, business name (optional), profession/category, bio, skills (multi-select from category taxonomy), years of experience, county, town, GPS coordinates, languages spoken, availability calendar, working hours, starting price, emergency-service flag, portfolio images/videos, certificates, and derived fields (rating, review count, completed jobs, repeat-customer count, average response time, verification badges).
- **FR-PROF-2**: Workers can edit their profile at any time; changes to verification-sensitive fields (name, ID) re-trigger admin review.
- **FR-PROF-3**: Portfolio media upload supports images and short videos, client-side compressed before upload.
- **FR-PROF-4**: Workers set working hours per day of week and can mark themselves temporarily unavailable ("pause bookings").

### 2.3 Customer Home & Discovery (HOME)

- **FR-HOME-1**: Home screen shows: search bar, nearby workers (based on GPS or last known/selected location), popular categories, emergency services shortcut, recently viewed workers, top-rated professionals, active offers/promotions, trending services, and an AI-recommendation rail.
- **FR-HOME-2**: Category grid is driven by the admin-managed category list, not hardcoded.

### 2.4 Search (SEARCH)

- **FR-SEARCH-1**: Search supports filtering by category, location (county/town or radius from GPS), price range, availability, minimum rating, distance, experience (years), verified-only, open-now, and emergency-service.
- **FR-SEARCH-2**: Search supports sort by nearest, highest rated, lowest price, most experienced, most booked.
- **FR-SEARCH-3**: Search results paginate (cursor-based) and support pull-to-refresh; results are cached client-side for offline re-viewing of the last query.

### 2.5 Map (MAP)

- **FR-MAP-1**: Map view plots nearby workers as pins with distance and availability status.
- **FR-MAP-2**: Map view shows the customer's current location and estimated arrival time for a selected worker.
- **FR-MAP-3**: Selecting a worker pin opens a preview card with a shortcut to full profile / booking.
- **FR-MAP-4** *(Phase 2)*: Turn-by-turn navigation support for workers en route to a customer.

### 2.6 Booking (BOOK)

- **FR-BOOK-1**: Customer creates a booking request specifying date, time, job description, optional photos/videos, address (map-pin + text), budget, and special instructions.
- **FR-BOOK-2**: Worker receives the request and can Accept, Decline, or Counter-offer (revised price/time).
- **FR-BOOK-3**: On worker acceptance (direct or after customer accepts a counter-offer), booking status moves to `confirmed`.
- **FR-BOOK-4**: Booking lifecycle states: `requested → countered → confirmed → in_progress → completed → reviewed` with terminal alternates `declined`, `cancelled`, `disputed`.
- **FR-BOOK-5**: Either party can cancel prior to `in_progress`, subject to a cancellation policy (documented, not necessarily penalized in v1).
- **FR-BOOK-6**: Customers can track booking status in real time (a Firestore `snapshots()` listener on their booking document) with push-notification fallback.

### 2.7 Chat (CHAT)

- **FR-CHAT-1**: Chat supports text, image attachments, voice notes, and one-shot location sharing, scoped to a booking or a pre-booking inquiry thread.
- **FR-CHAT-2**: Chat provides quick-reply templates (e.g., "On my way", "Running 10 min late").
- **FR-CHAT-3**: Chat shows read receipts, typing indicators, and online/last-seen status.
- **FR-CHAT-4**: Messages composed offline are queued and sent on reconnect (at-least-once delivery, client-side de-dup by client message ID).

### 2.8 Calling (CALL)

- **FR-CALL-1**: Profile and active-booking screens expose a "Call" button that opens the native dialer with the counterpart's number (subject to privacy rules — see NFR-SEC).
- **FR-CALL-2**: A WhatsApp shortcut deep-links to `wa.me` with the counterpart's number.
- **FR-CALL-3** *(Phase 3, future-ready)*: In-app video consultation — architecture should not preclude adding this later (e.g., via a pluggable RTC provider).

### 2.9 Payments (PAY)

- **FR-PAY-1**: Supported methods: cash (marked paid by worker, confirmed by customer) and M-Pesa STK Push (deposit or full amount).
- **FR-PAY-2**: STK Push initiates a Daraja `Lipa Na M-Pesa Online` request; system polls/receives the callback and updates booking payment status idempotently.
- **FR-PAY-3**: System generates an automatic digital receipt (in-app + optionally shareable) for every completed payment.
- **FR-PAY-4**: Deposit payments are tracked separately from final/balance payments; a booking can have multiple payment records (milestones, Phase 2).
- **FR-PAY-5**: Refunds follow an admin-mediated workflow tied to a dispute or cancellation reason.
- **FR-PAY-6**: Customers and workers can view a transaction history with statuses (`pending`, `success`, `failed`, `refunded`).
- **FR-PAY-7** *(Phase 3)*: In-app wallet for holding worker payout balances.

### 2.10 Ratings & Reviews (RATE)

- **FR-RATE-1**: After a booking reaches `completed`, the customer is prompted to rate the worker on quality, communication, professionalism, value, punctuality, and an overall "would hire again" flag, plus optional text/photo review.
- **FR-RATE-2**: Workers can rate customers (Phase 2) on comparable dimensions (e.g., clarity of instructions, punctuality, payment reliability).
- **FR-RATE-3**: Reviews are moderatable by Admin (hide/remove for policy violations) with an audit trail of the action.
- **FR-RATE-4**: A worker's displayed rating is a weighted/decayed average designed to resist single-review manipulation (exact algorithm documented in Architecture doc).

### 2.11 Trust System (TRUST)

- **FR-TRUST-1**: System computes and displays badges: Verified ID, Top Rated, 100 Jobs Completed, Fast Response, Highly Recommended, Community Favourite, Repeat Clients, Background Verified (Phase 3, placeholder flag).
- **FR-TRUST-2**: Badge thresholds are configurable by Admin without an app release.

### 2.12 Notifications (NOTIF)

- **FR-NOTIF-1**: Push notifications (FCM) are sent for: new booking request, booking accepted/countered, booking cancelled, payment received, new review, upcoming-booking reminder, promotions, and system announcements.
- **FR-NOTIF-2**: Users can manage notification preferences per category (transactional notifications cannot be fully disabled).
- **FR-NOTIF-3**: Notifications deep-link into the relevant screen (booking detail, chat thread, etc.).

### 2.13 Admin Dashboard (ADMIN)

- **FR-ADMIN-1**: Admin can review and approve/reject worker verification submissions with a reason.
- **FR-ADMIN-2**: Admin can moderate reviews, manage disputes (view evidence, message both parties, issue a resolution/refund decision), manage categories (CRUD), feature/unfeature workers, suspend/reinstate accounts, and view platform analytics, revenue, and payment records.
- **FR-ADMIN-3**: All admin actions are written to an immutable audit log (actor, action, target, timestamp, reason).
- **FR-ADMIN-4**: Admin dashboard is a separate web application (not part of the native Android app), authenticated via Firebase Auth with an `admin` role, and using Firestore Security Rules plus Admin-SDK-gated Cloud Functions for privileged mutations.

## 3. Non-Functional Requirements

- **NFR-1 (Performance)**: p95 Firestore query/Cloud Function response time ≤ 800 ms on a simulated 3G profile for read queries; app cold start ≤ 3s on a reference low-end device (2GB RAM).
- **NFR-2 (Offline)**: Home feed, recently viewed workers, saved favorites, and in-progress chat drafts remain viewable/usable offline via Firestore's built-in offline persistence cache (see docs/ARCHITECTURE.md §2.5 for which writes still need the app's own Room-backed queue vs. which Firestore already handles); writes queue locally and sync on reconnect.
- **NFR-3 (Scalability)**: Firestore and Cloud Functions scale horizontally without Emun operating its own stateful services; Cloud Functions concurrency/min-instances tuned per function to bound cold-start latency on booking/payment paths.
- **NFR-4 (Availability)**: Target 99.5% uptime for core booking/payment paths at launch (bounded by Firebase's platform SLA plus Cloud Function/webhook reliability for M-Pesa).
- **NFR-5 (Security)**: Firebase Auth-issued ID tokens; authorization enforced primarily as Firestore Security Rules (default-deny per collection), not an application-layer guard, so a bug in client or Cloud Function code cannot bypass access control; secrets managed via Cloud Functions' Secret Manager integration, TLS everywhere, rate limiting on auth/payment callable functions (App Check + a Firestore-backed token bucket), input validation on every callable/HTTP function payload, signed/short-lived URLs for private Storage objects.
- **NFR-6 (Privacy)**: Phone numbers are not exposed raw between parties until a booking reaches `confirmed`, unless the user opts in; enforced via a Security Rule restricting the field's visibility, not just client-side filtering.
- **NFR-7 (Accessibility)**: Minimum tap target 48dp, WCAG-AA contrast in both light/dark Material 3 themes, supports Android system font scaling (respects `sp`-based Compose typography).
- **NFR-8 (Localization-readiness)**: All user-facing strings pass through Android resource localization (`strings.xml` per locale — English shipped at launch; Swahili scaffolded).
- **NFR-9 (Observability)**: Structured logging in Cloud Functions (Cloud Logging), request tracing IDs propagated from mobile → Firebase (custom header, logged via Functions middleware), Firestore usage/slow-query monitoring via the Firebase console, crash reporting (Firebase Crashlytics) wired on the Android side.
- **NFR-10 (Data retention)**: Audit logs retained ≥ 1 year; chat media retained per a documented Firebase Storage lifecycle policy (Cloud Storage object lifecycle rules) to control storage cost.

## 4. Assumptions & Dependencies

- Firebase project available with Authentication, Cloud Firestore, Cloud Storage, Cloud Functions (2nd gen), and Cloud Messaging enabled; Firebase CLI used for local emulation and deploys.
- SMS provider configured for Firebase Auth phone OTP — Firebase's own phone auth has Kenyan carrier coverage to confirm and a per-verification cost to budget; this is a launch-blocking integration choice.
- Google Maps Platform API key with Maps SDK, Places, and Distance Matrix enabled.
- Safaricom Daraja API credentials (sandbox for dev, production keys before launch) — go-live requires Safaricom approval lead time.
- Firebase Storage buckets/paths provisioned (`portfolio`, `verification`, `certificates`, `chat-media`) with per-path Security Rules.
- Admin dashboard hosting environment (static/Node hosting for the Next.js app, e.g. Firebase Hosting or Vercel).
