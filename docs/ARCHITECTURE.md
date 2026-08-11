# Emun — System Architecture

Companion to [PRD.md](./PRD.md) and [SRS.md](./SRS.md) · Last updated: 2026-08-11

Repo layout is a monorepo:

```
LMapp/
├── docs/         PRD, SRS, architecture, schema, API spec
├── mobile/       Native Android app (Kotlin, Jetpack Compose) — single app, role-based UI
├── backend/      Firebase project: Firestore rules, indexes, Cloud Functions
├── admin-web/    Admin dashboard (Next.js), talks to Firebase directly
└── .github/      CI/CD workflows
```

There is no separately-hosted application server at launch. "Backend" means a Firebase project: Cloud Firestore (NoSQL document database), Firebase Auth, Cloud Storage, Cloud Functions for anything that can't live in a Security Rule or the client, and Cloud Messaging for push. This is the second backend pivot this project has made — the first was NestJS→Supabase for solo-dev ops reasons; this one is Supabase→Firebase per a direct product decision, not a technical failure of the Supabase design. The trade this time is different: Firestore's NoSQL document model replaces the relational Postgres schema (no joins, deliberate denormalization, no native geo-radius queries), in exchange for Google-account signup with no regional/payment friction and one of the most mature mobile SDK ecosystems available.

---

## 1. High-Level System Diagram

```mermaid
flowchart LR
    subgraph Clients
        A[Native Android App<br/>Customer + Worker roles]
        C[Admin Web Dashboard - Next.js]
    end

    subgraph Firebase[Firebase Project]
        FS[(Cloud Firestore)]
        RULES[Security Rules]
        CF[Cloud Functions<br/>Callable + HTTP + Triggers]
        ST[(Cloud Storage)]
        AUTH[Firebase Auth]
        SCHED[Cloud Scheduler]
    end

    subgraph External
        SMS[Phone Auth SMS delivery]
        GOOG[Google Sign-In]
        FCM[Firebase Cloud Messaging]
        MAPS[Google Maps Platform]
        DARAJA[Safaricom Daraja API]
    end

    A --> FS
    A --> CF
    A --> ST
    A --> AUTH
    C --> FS
    C --> CF

    FS --> RULES
    ST --> RULES
    CF --> FS
    CF --> ST
    SCHED --> CF

    AUTH --> SMS
    AUTH --> GOOG
    CF --> DARAJA
    CF --> FCM
    CF --> MAPS
```

## 2. Native Android App Architecture (`mobile/`)

### 2.1 Principles

- **Clean Architecture**, 3 layers per feature: `presentation` → `domain` → `data`. This layering is exactly why the Supabase→Firebase migration is scoped the way it is (§2.7 below): every ViewModel and use case depends on a `domain` repository *interface*, never on Supabase or Firebase types directly, so only the `data` package per feature needed rewriting.
- **Jetpack Compose** for UI (Material 3), **MVVM**: each screen has a `ViewModel` exposing a `StateFlow<UiState>`, no business logic in Composables.
- **Hilt** for dependency injection (constructor injection everywhere, no service locators).
- **Kotlin Coroutines + Flow** for async work; no callback-based APIs in `domain`/`data`.
- **Offline-first**: Firestore's own offline persistence cache now covers most read/write paths for free (see §2.5) — **Room** (SQLite) is scoped down to the cases Firestore's cache doesn't help with, plus a `sync_queue` table for the handful of writes that go through a Cloud Function rather than a direct Firestore write (those don't get Firestore's automatic offline queueing). **DataStore** (not SharedPreferences) for session/prefs key-value data.
- **Feature-first folder structure**, same rationale as before: each module in the PRD maps to one folder, independently testable.
- **Firebase Android SDKs** (`firebase-auth-ktx`, `firebase-firestore-ktx`, `firebase-functions-ktx`, `firebase-storage-ktx`, `firebase-messaging-ktx`) are the networking layer, all via one `FirebaseModule` Hilt module providing each service singleton.

### 2.2 Folder Structure

```
mobile/
├── app/
│   ├── src/main/java/co/ke/emun/
│   │   ├── EmunApp.kt                # @HiltAndroidApp Application class
│   │   ├── MainActivity.kt
│   │   │
│   │   ├── app/                        # App shell: navigation graph, theming, DI bootstrap
│   │   │   ├── navigation/
│   │   │   │   └── EmunNavHost.kt    # Navigation Compose graph
│   │   │   └── theme/
│   │   │       ├── Color.kt
│   │   │       ├── Theme.kt            # Material 3, light + dark
│   │   │       └── Type.kt
│   │   │
│   │   ├── core/                       # Cross-cutting, no feature knowledge
│   │   │   ├── network/                # FirebaseModule: Auth/Firestore/Functions/Storage providers
│   │   │   ├── storage/                # Room database, DAOs, DataStore, SyncQueueEntity
│   │   │   ├── location/               # FusedLocationProviderClient wrapper, permission helpers
│   │   │   ├── connectivity/           # Online/offline Flow (ConnectivityManager callback)
│   │   │   ├── di/                     # Hilt modules
│   │   │   ├── designsystem/           # Shared Composables (buttons, cards, badges, category icons)
│   │   │   └── util/
│   │   │
│   │   ├── feature/
│   │   │   ├── auth/
│   │   │   │   ├── data/               # Repositories (Firebase Auth), local session cache
│   │   │   │   ├── domain/             # Entities, repository interfaces, use cases
│   │   │   │   └── presentation/       # Screens, ViewModels
│   │   │   ├── onboardingworker/       # Verification flow: ID, selfie, phone, business license
│   │   │   ├── profileworker/
│   │   │   ├── profilecustomer/
│   │   │   ├── home/
│   │   │   ├── search/
│   │   │   ├── map/
│   │   │   ├── booking/
│   │   │   ├── chat/
│   │   │   ├── calling/
│   │   │   ├── payments/
│   │   │   ├── reviews/
│   │   │   ├── trustbadges/
│   │   │   ├── notifications/
│   │   │   └── favorites/
│   │   │
│   │   └── res/                        # strings.xml (en, sw), drawables, etc.
│   │
│   ├── src/test/                       # JVM unit tests mirroring main/ structure
│   └── src/androidTest/                # Instrumented + Compose UI tests, golden path per module
│
├── gradle/libs.versions.toml           # Version catalog
└── build.gradle.kts
```

### 2.3 Feature-Internal Structure (example: `booking/`)

```
feature/booking/
├── data/
│   ├── dto/BookingDto.kt              # Firestore document (de)serialization
│   ├── BookingRepositoryImpl.kt
│   └── BookingLocalSource.kt          # Room-backed cache for the sync_queue path only
├── domain/
│   ├── model/Booking.kt
│   ├── repository/BookingRepository.kt         # interface — UNCHANGED by the backend migration
│   └── usecase/
│       ├── CreateBooking.kt
│       ├── RespondToBooking.kt
│       └── ObserveBookingStatus.kt             # collects a Firestore snapshots() Flow
└── presentation/
    ├── BookingRequestScreen.kt
    ├── BookingDetailScreen.kt
    ├── component/
    └── BookingViewModel.kt                     # StateFlow<BookingUiState>
```

### 2.4 State Management Pattern

- Each screen has a `ViewModel` (Hilt `@HiltViewModel`) exposing a single `StateFlow<UiState>` plus one-off `Channel`/`SharedFlow` for navigation/snackbar events.
- ViewModels call `domain` use cases, never `data` repositories directly — keeps business rules (e.g., "cannot book yourself", "counter-offer must be > 0") in the domain layer, unit-testable without Android/Compose test infrastructure.
- Repository interfaces live in `domain`; implementations in `data` are bound via Hilt `@Binds`, making them swappable for tests (fake repositories) — and, as of this migration, swappable across backend providers without touching a single ViewModel.

### 2.5 Offline Strategy

- **Firestore's built-in offline persistence** (enabled by default on Android) now does most of what the app's own cache-then-network logic used to do by hand: reads are served from a local cache instantly and reconciled when a listener reconnects, and *direct Firestore writes* (favorites, chat messages, most profile edits) are queued locally by the SDK itself and replayed on reconnect — no app-level `sync_queue` entry needed for these.
- **The `sync_queue` (Room) + WorkManager path is scoped down, not removed**: it's still needed for the handful of writes that must go through a **Callable Cloud Function** rather than a direct Firestore write (booking state transitions, cash-payment marking, review submission) — those calls don't benefit from Firestore's offline write queue, since a Cloud Function isn't a Firestore document write. Booking creation and chat messages fall into this category and keep their own offline-queue handling exactly as before; everything else that used to need a hand-rolled cache-then-network path (categories, worker lists, favorites) can now lean on Firestore's cache directly.
- Media (images/voice notes) are compressed client-side (`Bitmap` downscaling / re-encoding for images, low-bitrate AAC for voice notes) and uploaded to Cloud Storage via `putFile`'s built-in resumable upload; failed uploads retry with backoff through the Storage SDK's own retry policy, not the `sync_queue`.

### 2.6 Design System

- Material 3, rounded cards, large (≥48dp) tap targets, bottom navigation (Home / Search / Bookings / Chat / Profile), light + dark theme tokens defined once in `app/theme`.
- Category icons and trust badges are a shared vector-drawable set bundled in `res/drawable`, not fetched per-request, to stay fast offline.

### 2.7 What Changed From the Supabase Version (and What Didn't)

Since this is the second time this document has described a backend swap, it's worth being explicit about the blast radius:

| Layer | Changed? |
|---|---|
| `domain/model`, `domain/repository` (interfaces), `domain/usecase` | **No** — identical across both backends |
| `presentation` (ViewModels, Composables) | **No** — depends only on `domain`, never saw Supabase or Firebase types |
| `data` (repository implementations, DTOs) | **Yes** — every feature's `data` package rewritten against Firestore/Cloud Functions/Storage instead of Postgrest/RPC/Realtime/Supabase Storage |
| `core/network` | **Yes** — `SupabaseModule` → `FirebaseModule` |
| `core/storage` (Room) | **Reduced scope**, not rewritten — same entities/DAOs, fewer of them actually needed now that Firestore's cache covers direct-write paths |
| Backend (`backend/`) | **Full rewrite** — SQL migrations/RLS/Postgres functions/Edge Functions all replaced by Firestore data model/Security Rules/Cloud Functions, see §3 |

## 3. Firebase Backend Architecture (`backend/`)

### 3.1 Principles

- **Security Rules are the authorization layer**, not a guard clause in a controller — the direct Firestore equivalent of what RLS was for Postgres. Every collection is default-deny; rules are added explicitly per collection/operation, evaluated by Firestore itself on every read and write, so a bug in a Cloud Function or the Android app cannot leak a document a rule doesn't allow.
- **Three tiers of backend logic**, same shape as the Supabase version, different technology per tier:
  1. **Security Rules (`firestore.rules`, `storage.rules`)** — pure access control (who can read/write which documents/objects). No business logic.
  2. **Callable Cloud Functions**, using the Admin SDK (which bypasses Security Rules by design) — anything that must be atomic across documents: the booking state machine, review submission + rating recompute, denormalized counter updates. Firestore transactions (`runTransaction`) give the same atomicity guarantee a Postgres `SECURITY DEFINER` function had, just expressed as a document-level read-modify-write instead of SQL.
  3. **HTTP Cloud Functions** — anything the outside world calls into: the Daraja M-Pesa callback webhook. Scheduled functions (Cloud Scheduler → Pub/Sub → Cloud Function) cover what `pg_cron` did for payment reconciliation.
- **No relational joins, deliberate denormalization**: where the Postgres schema relied on a `JOIN` or a Postgrest embed (e.g., a booking's counterpart name/avatar), the Firestore documents carry a denormalized copy of that data instead, kept in sync by the Cloud Function that owns the write (see [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md) for exactly which fields are denormalized where and why).
- **No native geo-radius queries**: Firestore has no PostGIS equivalent. Worker documents carry a **geohash** field (via the `ngeohash` library) alongside raw `lat`/`lng`; "nearby workers" queries do a geohash bounding-box range query (the standard Firestore geo-query pattern) and then filter/sort by exact Haversine distance in the Cloud Function, discarding the small number of false positives a bounding box admits. This is a known, well-documented limitation of the pattern (not a bug to fix later) — acceptable at Emun's launch scale.

### 3.2 Folder Structure

```
backend/
├── firebase.json                   # Project config: firestore, storage, functions, emulators
├── .firebaserc                     # Project aliases (dev/staging/production)
├── firestore.rules
├── firestore.indexes.json          # Composite indexes (geohash range + filter queries need these)
├── storage.rules
│
└── functions/
    ├── package.json                # Node.js 20, TypeScript
    ├── tsconfig.json
    └── src/
        ├── index.ts                 # Exports every function below
        ├── shared/                  # zod schemas, geohash helpers, Daraja client, FCM helpers
        ├── auth/
        │   └── onUserCreate.ts      # Auth trigger: creates the matching Firestore users/{uid} doc
        ├── bookings/
        │   ├── transitionBooking.ts       # Callable: accept/decline/start/complete/cancel
        │   ├── counterBooking.ts          # Callable: worker counter-offer
        │   └── acceptCounter.ts           # Callable: customer accepts a counter-offer
        ├── search/
        │   ├── searchWorkers.ts     # Callable: geohash + filter + sort query
        │   └── getHomeFeed.ts       # Callable: aggregates nearby/top-rated/categories
        ├── map/
        │   └── getNearbyWorkerPins.ts      # Callable: lightweight pin payload for the map view
        ├── payments/
        │   ├── mpesaStkPush.ts      # Callable: initiates a Daraja STK push
        │   ├── mpesaCallback.ts     # HTTP: public Daraja webhook (shared-secret checked)
        │   ├── markCashPaid.ts      # Callable
        │   └── paymentReconciliation.ts    # Scheduled (Cloud Scheduler)
        ├── reviews/
        │   ├── submitReview.ts      # Callable
        │   └── onReviewCreate.ts    # Firestore trigger: recomputes worker rating/badges
        ├── chat/
        │   └── getOrCreateConversation.ts  # Callable
        ├── notifications/
        │   └── onNotificationCreate.ts     # Firestore trigger: sends the FCM push
        └── admin/
            └── adminActions.ts      # Callable, multiplexed by an `action` field (see §5)
```

### 3.3 Data Model (overview — full detail in [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md))

Top-level collections mirror the old Postgres tables where the access pattern is the same; one-to-many relationships that were child tables (worker skills, working hours, portfolio media, booking status history, chat messages) become **subcollections** under their parent document, which is Firestore's native way to express "these rows always belong to exactly one parent and are always queried through it":

```
users/{userId}
customerProfiles/{userId}
categories/{categoryId}
workerProfiles/{userId}
  ├── skills/{skillId}
  ├── workingHours/{dayOfWeek}
  ├── portfolioMedia/{mediaId}
  └── certificates/{certId}
verificationRequests/{requestId}
favorites/{customerId_workerId}
trustBadges/{badgeId}
workerTrustBadges/{workerId_badgeId}
bookings/{bookingId}
  ├── media/{mediaId}
  └── statusHistory/{historyId}
transactions/{transactionId}
reviews/{reviewId}
chatConversations/{conversationId}
  └── messages/{messageId}
notifications/{notificationId}
notificationPreferences/{userId_category}
deviceTokens/{fcmToken}
disputes/{disputeId}
  └── evidence/{evidenceId}
auditLogs/{logId}
```

### 3.4 Booking State Machine

```mermaid
stateDiagram-v2
    [*] --> requested
    requested --> countered: worker counters
    countered --> requested: customer re-counters
    requested --> confirmed: worker accepts
    countered --> confirmed: customer accepts counter
    requested --> declined: worker declines
    confirmed --> in_progress: worker starts job
    in_progress --> completed: worker marks done
    completed --> reviewed: customer submits review
    requested --> cancelled: either party cancels
    confirmed --> cancelled: either party cancels
    confirmed --> disputed: either party raises dispute
    in_progress --> disputed
    disputed --> completed: admin resolves
    disputed --> cancelled: admin resolves
```

Unchanged in shape from the Supabase version, re-implemented as a single Callable Cloud Function, `transitionBooking(bookingId, newStatus, reason?)`. Internally it opens a Firestore `runTransaction`, re-reads the booking document inside the transaction (never trusts a client-supplied "current status"), validates the transition against the same explicit table the Postgres function used, checks the caller is a party to the booking (or admin) via `context.auth.uid`, then writes the new status and appends a `statusHistory` subcollection document — all inside the one transaction, so there's no window where a client crash mid-flow leaves history and status inconsistent. Direct client writes to `bookings.status` are blocked in `firestore.rules`, forcing every transition through this function, the same chokepoint the Postgres RLS design enforced by omitting an UPDATE policy.

### 3.5 Realtime Architecture (Chat + Live Status)

- **Firestore `snapshots()` listeners** replace `postgres_changes`: the Android app attaches a listener to a specific booking document for live status, and to a conversation's `messages` subcollection (ordered by `createdAt`) for new messages. This is arguably simpler than the Supabase version — a snapshot listener *is* the query, so there's no separate "subscribe to a filter" step and no reconciliation gap between what a REST read returns and what the listener reports (they're backed by the same client-side cache).
- **Typing indicators and online/last-seen status** use a lightweight `presence/{userId}` document per user with a short TTL-style pattern (a Cloud Function or the client itself refreshes a `lastActiveAt` timestamp; a stale value is treated as offline) rather than a separate ephemeral channel system — Firestore has no built-in ephemeral broadcast primitive the way Supabase Realtime's Broadcast channel is, so this is a deliberate simplification versus the previous design, not a missing feature.
- Security Rules on `bookings` and `chatConversations/{id}/messages` govern who can *listen*, the same rules that govern reads — no separate authorization system for realtime.
- Delivery guarantee: at-least-once; client dedups by `clientMessageId` (the message document ID *is* the client message ID, so a retried write is a no-op `set`, not a new document).

### 3.6 Payments Architecture (M-Pesa Daraja)

```mermaid
sequenceDiagram
    participant App as Android App
    participant Fn as Callable Function (mpesaStkPush)
    participant Daraja as Safaricom Daraja
    participant HTTP as HTTP Function (mpesaCallback)
    participant FS as Firestore

    App->>Fn: mpesaStkPush({bookingId, amount, phone}) [ID token]
    Fn->>FS: create transactions/{id} (status=pending) [Admin SDK]
    Fn->>Daraja: STK Push request
    Daraja-->>Fn: CheckoutRequestID
    Fn-->>App: {transactionId}
    Daraja->>HTTP: POST callback
    HTTP->>FS: update transactions/{id} (status=success|failed), append receipt
    Note over App,FS: App observes the update via a snapshots()<br/>listener on its own transaction document
    Note over Fn,Daraja: paymentReconciliation runs on a Cloud Scheduler<br/>trigger, queries Daraja for any 'pending'<br/>transaction older than N minutes
```

- Both `mpesaStkPush` and `mpesaCallback` use the **Admin SDK**, since they must write `transactions` documents on behalf of a caller (Daraja, for the callback) that has no Firebase Auth session — the same reasoning that put this behind an Edge Function in the Supabase design.
- All payment mutations are idempotent, keyed by `mpesaCheckoutRequestId` (a Firestore query filter, backed by a single-field index) / the transaction document ID, so a duplicate callback or retried STK push cannot double-credit a booking.
- `mpesaCallback`'s request must be validated as genuinely from Safaricom (IP allowlist and/or a shared-secret query param) before trusting its payload — HTTP Cloud Functions are otherwise unauthenticated by design, same caveat as the Supabase Edge Function version.
- Refunds are admin-initiated (`adminActions`, `action: 'refund'`) and go through the same `transactions` collection as a negative-amount document, never a silent balance edit.

### 3.7 Notification Architecture

- An `onNotificationCreate` **Firestore trigger** fires whenever any code path (a Callable Function, another trigger, an admin action) creates a `notifications/{id}` document. It:
  1. Reads the target user's `deviceTokens` documents.
  2. Checks per-category `notificationPreferences` (transactional booking/payment events are non-optional and bypass this check).
  3. Sends the push via the FCM Admin SDK.
- Because the trigger fires on document creation rather than being called explicitly, any write path that creates a `notifications` document gets push delivery for free — the same "don't have to remember to call a notification service" property the Supabase Database Webhook design had.

### 3.8 Media/Storage Architecture

- **Cloud Storage** (Firebase's storage product) replaces Supabase Storage. Paths: `portfolio/{userId}/...` (public-read, worker portfolio images/videos and profile photos), `verification/{userId}/...` (private — ID documents, selfies), `certificates/{userId}/...` (private), `chatMedia/{conversationId}/...` (private, scoped by the same participant check as `chatConversations`).
- The Android app uploads directly to Storage using `firebase-storage-ktx`'s `putFile`/`putBytes` (resumable by default) — `storage.rules` governs per-path access the same way `firestore.rules` governs Firestore.
- Private paths are read via short-lived signed URLs (`getDownloadUrl()` combined with time-limited custom tokens where extra restriction is needed) rather than public access.

## 4. Security Architecture

- **AuthN**: Firebase Auth is the system of record for identity — phone OTP, Google OAuth, and email/password all terminate in Firebase's own user pool and issue a Firebase ID token (JWT). There is no second, Emun-issued token.
- **AuthZ**: Firestore Security Rules, default-deny, defined per collection in [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md). Role is resolved by reading the caller's own `users/{uid}` document inside the rule (`get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role`) rather than a custom claim, so changing a user's role takes effect immediately without forcing a re-login — same trade-off (an extra document read per rule evaluation, in exchange for not having to sync custom claims) the Supabase design made by joining to the `users` table instead of using a JWT claim.
- **Transport**: TLS everywhere (Firebase-terminated for Firestore/Auth/Storage/Functions endpoints; enforced at hosting for the admin dashboard).
- **Secrets**: the Firebase Android config (`google-services.json`) is safe to ship in the app — like Supabase's anon key, it identifies the project, not a privilege; Security Rules are what actually gate access. Cloud Function secrets (Daraja credentials, Maps server key) are stored via Cloud Functions' Secret Manager integration, never in client code or committed config.
- **Rate limiting**: Firebase App Check (attests requests come from the genuine app, not a script) on Callable Functions, plus a Firestore-backed token-bucket check inside `mpesaStkPush`/`searchWorkers` for the same reason the Supabase version avoided standing up Redis solely for this.
- **Input validation**: every Callable/HTTP function validates its payload with `zod` before touching Firestore.
- **File upload safety**: MIME/size validation both client-side (before upload) and via `storage.rules` (`request.resource.contentType`/`size` constraints); a virus-scan hook point (a Storage-triggered Cloud Function) is reserved for Phase 2.
- **Audit logging**: every `adminActions` invocation writes an `auditLogs` document (actor, action, target entity/id, before/after diff, timestamp, IP) inside the same Firestore transaction as the mutation it performs.
- **Fraud detection (Phase 2+)**: rules-based flags first (rapid repeated bookings, mismatched geolocation vs. claimed address, duplicate device fingerprints) implemented as a scheduled Cloud Function, before any ML scoring.

## 5. Admin Dashboard (`admin-web/`)

- Next.js (React) SPA/SSR app — unchanged choice, since the dashboard framework was never coupled to either backend.
- Reads go straight through the Firebase Web SDK (`firebase/firestore`) using the logged-in admin's own session — Security Rules scoped to `role == 'admin'` govern what's visible, so there's no separate "admin API" for read paths.
- Privileged writes (suspend a user, approve/reject verification, resolve a dispute/refund, feature a worker) call the `adminActions` Callable Function rather than writing documents directly from the browser — keeps every privileged mutation behind the Admin SDK and gives a single audited chokepoint, matching §4's audit-logging requirement.

## 6. Deployment & CI/CD (overview — full detail in a future DEPLOYMENT.md)

- **Local dev**: `firebase emulators:start` runs Firestore, Auth, Storage, and Functions emulators locally — replaces `supabase start` for local development; the Firebase CLI's emulator UI gives the same kind of local inspection Supabase Studio did.
- **Firestore**: `firebase deploy --only firestore:rules,firestore:indexes` applies `firestore.rules`/`firestore.indexes.json`. There is no schema migration step — Firestore is schemaless, so [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md) is a design document the Cloud Functions/Security Rules/mobile DTOs all agree to follow, not something the platform enforces itself the way a Postgres migration did.
- **Cloud Functions**: `firebase deploy --only functions` (or per-function via `--only functions:functionName`); secrets set via `firebase functions:secrets:set`.
- **Android**: standard Gradle build; `./gradlew testDebugUnitTest` for unit tests, `./gradlew bundleRelease` to produce a signed AAB for Play Store upload.
- **GitHub Actions**:
  - `ci-backend.yml`: lint Cloud Functions TypeScript → run against the Firebase emulator suite (`firebase emulators:exec`) → `firebase deploy --only firestore:rules --project staging --dry-run`-equivalent check.
  - `ci-mobile.yml`: `./gradlew lint` → `./gradlew testDebugUnitTest` → build a debug APK artifact.
  - `cd-backend.yml`: on tag/main merge, deploy rules/indexes/functions to the target Firebase project.
- **Environments**: `dev` → `staging` → `production` as separate Firebase projects (aliased in `.firebaserc`), each with its own Daraja credentials (sandbox for dev/staging, production keys gated to `production`) and Storage buckets.

## 7. Open Architecture Decisions (to confirm before scaffolding code)

1. Phone-auth SMS deliverability/cost for Kenyan carriers under Firebase Auth's own phone provider — needs a real-world test before launch; if unreliable, the fallback is a custom SMS provider (Africa's Talking) feeding a custom-token sign-in flow instead of Firebase's native phone auth.
2. Geohash query precision at Nairobi's worker density — confirm the bounding-box-plus-filter pattern (§3.1) doesn't over-fetch at launch scale before optimizing further (e.g., a dedicated geo-indexing service) — premature to add that complexity before real usage data exists.
3. Firestore composite index management — every compound `search_workers`-equivalent query needs a matching entry in `firestore.indexes.json`; confirm the CI step that catches a missing-index deploy failure before it reaches production (Firestore fails the *query*, not the deploy, if an index is missing).
4. Admin dashboard hosting: Firebase Hosting (single-vendor, pairs naturally with the rest of the stack) vs. Vercel (better Next.js-specific DX) — lower-stakes than the backend choice itself, revisit once the dashboard is actually being built.
