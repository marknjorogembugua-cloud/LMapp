# Emun — System Architecture

Companion to [PRD.md](./PRD.md) and [SRS.md](./SRS.md) · Last updated: 2026-08-10

Repo layout is a monorepo:

```
LMapp/
├── docs/         PRD, SRS, architecture, schema, API spec
├── mobile/       Native Android app (Kotlin, Jetpack Compose) — single app, role-based UI
├── backend/      Supabase project: SQL migrations, RLS policies, Edge Functions
├── admin-web/    Admin dashboard (Next.js), talks to Supabase directly
└── .github/      CI/CD workflows
```

There is no separately-hosted application server at launch. "Backend" means a Supabase project: managed Postgres, auto-generated REST (PostgREST), Auth, Realtime, Storage, and a small set of Edge Functions for logic that can't live in the database or client. This is the single biggest structural change from the original Flutter/NestJS plan, and it's a deliberate trade for solo-developer ops load: one platform to operate instead of an API server, a queue, a cache, and a socket gateway.

---

## 1. High-Level System Diagram

```mermaid
flowchart LR
    subgraph Clients
        A[Native Android App<br/>Customer + Worker roles]
        C[Admin Web Dashboard - Next.js]
    end

    subgraph Supabase[Supabase Project]
        PG[(PostgreSQL + PostGIS)]
        RLS[Row Level Security]
        REST[PostgREST auto API]
        RPC[Postgres Functions / RPC]
        RT[Realtime<br/>postgres_changes + broadcast/presence]
        ST[(Storage buckets)]
        AUTH[Supabase Auth - GoTrue]
        EDGE[Edge Functions - Deno/TS]
        CRON[pg_cron scheduled jobs]
        WEBHOOK[Database Webhooks]
    end

    subgraph External
        SMS[SMS Provider - OTP]
        GOOG[Google Sign-In]
        FCM[Firebase Cloud Messaging]
        MAPS[Google Maps Platform]
        DARAJA[Safaricom Daraja API]
    end

    A --> REST
    A --> RPC
    A <--> RT
    A --> ST
    A --> AUTH
    A --> EDGE
    C --> REST
    C --> RPC
    C --> EDGE

    REST --> PG
    RPC --> PG
    RT --> PG
    PG --> RLS
    EDGE --> PG
    WEBHOOK --> EDGE
    CRON --> EDGE

    AUTH --> SMS
    AUTH --> GOOG
    EDGE --> DARAJA
    EDGE --> FCM
    EDGE --> MAPS
```

## 2. Native Android App Architecture (`mobile/`)

### 2.1 Principles

- **Clean Architecture**, 3 layers per feature: `presentation` → `domain` → `data`, mirroring the original plan's shape — only the implementation technology changes.
- **Jetpack Compose** for UI (Material 3), **MVVM**: each screen has a `ViewModel` exposing a `StateFlow<UiState>`, no business logic in Composables.
- **Hilt** for dependency injection (constructor injection everywhere, no service locators).
- **Kotlin Coroutines + Flow** for async work; no callback-based APIs in `domain`/`data`.
- **Offline-first**: **Room** (SQLite) for structured local cache (workers, bookings, chat messages, categories) plus a `sync_queue` table for pending offline writes; **DataStore** (not SharedPreferences) for session/prefs key-value data.
- **Feature-first folder structure**, same rationale as before: each module in the PRD maps to one folder, independently testable.
- **`supabase-kt`** (the official Kotlin Supabase client) is the primary networking layer — it wraps Postgrest, Auth, Realtime, Storage, and Functions behind one typed client, so there's no separate Retrofit/OkHttp stack to maintain for CRUD calls. OkHttp is still used under the hood (via Ktor's OkHttp engine) and is where auth-token-refresh and request-tracing interceptors are attached.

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
│   │   │   ├── network/                # Supabase client provider, auth-refresh interceptor, tracing
│   │   │   ├── storage/                # Room database, DAOs, DataStore, SyncQueueEntity
│   │   │   ├── location/               # FusedLocationProviderClient wrapper, permission helpers
│   │   │   ├── connectivity/           # Online/offline Flow (ConnectivityManager callback)
│   │   │   ├── di/                     # Hilt modules
│   │   │   ├── designsystem/           # Shared Composables (buttons, cards, badges, category icons)
│   │   │   └── util/
│   │   │
│   │   ├── feature/
│   │   │   ├── auth/
│   │   │   │   ├── data/               # Repositories (Supabase Auth), local session cache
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
│   ├── dto/BookingDto.kt
│   ├── BookingRepositoryImpl.kt
│   └── BookingLocalSource.kt          # Room-backed cache + offline sync_queue writes
├── domain/
│   ├── model/Booking.kt
│   ├── repository/BookingRepository.kt         # interface
│   └── usecase/
│       ├── CreateBooking.kt
│       ├── RespondToBooking.kt
│       └── ObserveBookingStatus.kt             # collects a Supabase Realtime Flow
└── presentation/
    ├── BookingRequestScreen.kt
    ├── BookingDetailScreen.kt
    ├── component/
    └── BookingViewModel.kt                     # StateFlow<BookingUiState>
```

### 2.4 State Management Pattern

- Each screen has a `ViewModel` (Hilt `@HiltViewModel`) exposing a single `StateFlow<UiState>` plus one-off `Channel`/`SharedFlow` for navigation/snackbar events — the Compose equivalent of the original plan's Riverpod `AsyncNotifier`.
- ViewModels call `domain` use cases, never `data` repositories directly — keeps business rules (e.g., "cannot book yourself", "counter-offer must be > 0") in the domain layer, unit-testable without Android/Compose test infrastructure.
- Repository interfaces live in `domain`; implementations in `data` are bound via Hilt `@Binds`, making them swappable for tests (fake repositories).

### 2.5 Offline Strategy

- All list/read paths (workers, categories, bookings, chat threads) write through to Room on success; reads use cache-then-network (show cached instantly, refresh in background via `Flow` combining the local DAO and a network refresh trigger).
- Mutating actions (booking request, chat message, rating) insert an optimistic local row + a `sync_queue` entry; a `WorkManager` `CoroutineWorker`, constrained to `NetworkType.CONNECTED`, flushes the queue in order, resolving conflicts last-write-wins with the server as source of truth on conflict.
- Media (images/voice notes) are compressed client-side (`Bitmap` downscaling / re-encoding for images, low-bitrate AAC for voice notes) and uploaded to Supabase Storage via resumable upload where available; failed uploads retry with backoff through the same `sync_queue` mechanism.

### 2.6 Design System

- Material 3, rounded cards, large (≥48dp) tap targets, bottom navigation (Home / Search / Bookings / Chat / Profile), light + dark theme tokens defined once in `app/theme`.
- Category icons and trust badges are a shared vector-drawable set bundled in `res/drawable`, not fetched per-request, to stay fast offline.

## 3. Supabase Backend Architecture (`backend/`)

### 3.1 Principles

- **Database-centric, not API-centric**: as much behavior as possible is expressed as Postgres — tables, constraints, triggers, and `SECURITY DEFINER` functions — rather than application code, because that's the layer Supabase makes free to scale and free to keep consistent (transactions, not distributed calls).
- **RLS is the authorization layer**, not a guard clause in a controller. Every table starts `ENABLE ROW LEVEL SECURITY` with a default-deny posture; policies are added explicitly per role/operation. This is a stronger guarantee than the original NestJS `RolesGuard` approach — a bug in Edge Function or Android code cannot leak a row a policy doesn't allow, because Postgres itself enforces it on every query, including ones from the Supabase Studio UI or a leaked anon key.
- **Three tiers of backend logic**, used in this priority order:
  1. **RLS policies** — pure access control (who can see/write which rows). No business logic.
  2. **Postgres functions (RPC)**, `SECURITY DEFINER` where needed — anything that must be atomic and DB-local: the booking state machine, badge recomputation, denormalized counter updates (`rating_avg`, `completed_jobs_count`). Called from the client via `supabase.rpc('fn_name', {...})`.
  3. **Edge Functions** (Deno + TypeScript) — anything that needs the outside world: calling Daraja, calling Google Distance Matrix, sending FCM pushes, receiving the M-Pesa callback webhook. Also used for privileged admin mutations where you want a single audited chokepoint that runs with the service-role key server-side, never shipped to a client.
- **No ORM, no separate migration tool** — the Supabase CLI's SQL migration files (`supabase/migrations/*.sql`) are the single source of truth for schema, matching [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md) directly (that file *is* effectively the migration content, not a design to translate into a Prisma schema).

### 3.2 Folder Structure

```
backend/
├── supabase/
│   ├── config.toml                 # Local dev stack config (Supabase CLI)
│   ├── migrations/
│   │   ├── 0001_extensions_and_enums.sql
│   │   ├── 0002_users_and_profiles.sql
│   │   ├── 0003_bookings.sql
│   │   ├── 0004_payments.sql
│   │   ├── 0005_chat.sql
│   │   ├── 0006_notifications_disputes_audit.sql
│   │   └── 0007_rls_policies.sql
│   ├── seed.sql                    # Categories, trust badge definitions, dev fixture data
│   │
│   └── functions/
│       ├── _shared/                # CORS headers, service-role client factory, zod schemas
│       ├── mpesa-stk-push/         # POST: initiate Daraja STK push
│       ├── mpesa-callback/         # POST: Daraja webhook (public, signature-checked)
│       ├── payment-reconciliation/ # invoked on a pg_cron schedule
│       ├── booking-notify/         # invoked by a Database Webhook on bookings/transactions/reviews insert-update
│       ├── search-workers/         # complex geo + filter + sort query (PostGIS), exposed as an RPC-style function
│       ├── maps-eta/               # proxy to Google Distance Matrix (keeps the server key off-device)
│       └── admin-actions/          # suspend user, approve/reject verification, refund, feature worker
│
└── .env.example                    # SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY (functions only), DARAJA_*, FCM_*, MAPS_SERVER_KEY
```

### 3.3 Booking State Machine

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

Implemented as a single Postgres function, `fn_transition_booking(booking_id uuid, new_status booking_status, actor_id uuid, reason text default null)`, `SECURITY DEFINER`, called via `supabase.rpc()`. It validates the transition against an explicit table (reject anything not listed), checks the caller is a party to the booking (or admin), updates `bookings.status`, and appends a row to `booking_status_history` — all inside one transaction, so there's no window where a client crash mid-flow leaves history and status inconsistent. This replaces the NestJS `bookings.service.ts` transition-table approach one-for-one, just moved into the database.

### 3.4 Realtime Architecture (Chat + Live Status)

- **`postgres_changes`** subscriptions replace the Socket.IO gateway: the Android app subscribes to `INSERT`/`UPDATE` events on `bookings` filtered to `id=eq.<bookingId>` for live status, and on `chat_messages` filtered to `conversation_id=eq.<id>` for new messages. Supabase Realtime reads these off the Postgres logical replication stream, so there's no separate event-emission code path to keep in sync with what's actually in the database — what's written is what's broadcast.
- **Broadcast + Presence channels** (ephemeral, not database-backed) handle typing indicators and online/last-seen status — cheap, low-latency, and correctly *not* persisted (a `chat_messages` row per keystroke would be wrong).
- RLS on `chat_messages` and `bookings` governs who can *subscribe* to which rows, same policies as REST reads — no separate authorization system for realtime.
- REST (PostgREST) remains available in parallel for chat history (`GET /rest/v1/chat_messages?conversation_id=eq.<id>&order=created_at.asc`) so a client that missed realtime events can always reconcile by re-querying.
- Delivery guarantee: at-least-once; client dedups by `client_message_id` (unique constraint on `(conversation_id, client_message_id)` already in the schema does this for free — a retried insert just conflicts and is treated as already-sent).

### 3.5 Payments Architecture (M-Pesa Daraja)

```mermaid
sequenceDiagram
    participant App as Android App
    participant Fn as Edge Function (mpesa-stk-push)
    participant Daraja as Safaricom Daraja
    participant DB as Postgres

    App->>Fn: POST {bookingId, amount, phone} (user JWT)
    Fn->>DB: insert transactions(status=pending) [service role]
    Fn->>Daraja: STK Push request
    Daraja-->>Fn: CheckoutRequestID
    Fn-->>App: 202 {transactionId}
    Daraja->>Fn: mpesa-callback webhook
    Fn->>DB: update transactions(status=success|failed), append receipt
    Note over App,DB: App observes the update via a postgres_changes<br/>subscription on its own transaction row — no separate push needed
    Note over Fn,Daraja: payment-reconciliation function runs on a<br/>pg_cron schedule, queries Daraja for any 'pending'<br/>transaction older than N minutes
```

- Both `mpesa-stk-push` and `mpesa-callback` run with the Supabase **service-role key**, since they must write `transactions` rows on behalf of a webhook caller (Daraja) that has no Supabase session — this is exactly the kind of privileged write RLS is designed to keep *out* of client reach, which is why it's an Edge Function and not a direct table insert.
- All payment mutations are idempotent, keyed by `mpesa_checkout_request_id` (already a unique index in the schema) / our own `transactionId`, so a duplicate callback or retried STK push cannot double-credit a booking.
- `mpesa-callback`'s request must be validated as genuinely from Safaricom (IP allowlist and/or a shared-secret check in the callback URL) before trusting its payload — public Edge Function endpoints are otherwise unauthenticated by design.
- Refunds are admin-initiated (`admin-actions` function, `action: 'refund'`) and go through the same `transactions` ledger as a negative entry, never a silent balance edit.

### 3.6 Notification Architecture

- A **Database Webhook** on `INSERT` to `notifications` (and on relevant `bookings`/`transactions`/`reviews` state changes) fires the `booking-notify` Edge Function synchronously.
- `booking-notify`:
  1. Reads the target user's registered device tokens (`device_tokens` table).
  2. Checks per-category `notification_preferences` (transactional booking/payment events are non-optional and bypass this check).
  3. Sends the push via the FCM HTTP v1 API.
- Because the trigger is a Database Webhook, any code path that inserts a `notifications` row — an RPC function, another Edge Function, even a manual admin action — gets push delivery for free, without remembering to call a notification service explicitly.

### 3.7 Media/Storage Architecture

- Supabase Storage replaces Cloudflare R2. Buckets: `portfolio` (public-read, for worker portfolio images/videos and profile photos), `verification` (private — ID documents, selfies), `certificates` (private), `chat-media` (private, scoped by the same RLS-equivalent storage policies as `chat_messages`).
- The Android app uploads directly to Storage using `supabase-kt`'s Storage client (short-lived, RLS-governed access — no separate "sign an upload URL" round trip is needed the way it was with R2, since Storage bucket policies apply per-request).
- Private buckets are read via short-lived signed URLs generated on demand (`createSignedUrl`), never public.

## 4. Security Architecture

- **AuthN**: Supabase Auth (GoTrue) is the system of record for identity — phone OTP (via a configured SMS provider), Google OAuth, and email/password all terminate in Supabase's own `auth.users` table and issue a Supabase JWT. There is no second, Emun-issued token — this removes an entire class of "which token is stale" bugs the original two-hop Firebase→NestJS-JWT design had to manage.
- **AuthZ**: Row Level Security policies, default-deny, defined per table in [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md). Role is resolved by joining `auth.uid()` against the `users.role` column inside each policy (not a custom JWT claim), so changing a user's role takes effect immediately without forcing a re-login.
- **Transport**: TLS everywhere (Supabase-terminated for the database/API/Storage/Realtime endpoints; enforced at hosting for the admin dashboard).
- **Secrets**: the Supabase **anon key** is safe to ship in the Android app (it identifies the project, not a privilege — RLS is what actually gates access); the **service-role key** is used only inside Edge Functions (server-side, via `supabase secrets set`) and must never reach the client or the admin dashboard's browser bundle.
- **Rate limiting**: Supabase Auth has built-in rate limits on OTP/sign-in; custom Edge Functions (`mpesa-stk-push`, `search-workers`) implement a simple Postgres-table token-bucket check rather than standing up Redis solely for this.
- **Input validation**: every Edge Function validates its payload with `zod` before touching the database; every RPC function validates arguments in `plpgsql` (`CHECK`-style guards) since it's the last line of defense once RLS has let a call through.
- **File upload safety**: MIME/size validation both client-side (before upload) and via Storage bucket policies (`storage.objects` policies can constrain `mimetype`/`metadata`); a virus-scan hook point is reserved for Phase 2 (e.g., an Edge Function triggered on Storage upload).
- **Audit logging**: every `admin-actions` invocation writes an `audit_logs` row (actor, action, target entity/id, before/after diff, timestamp, IP) inside the same transaction as the mutation it performs.
- **Fraud detection (Phase 2+)**: rules-based flags first (rapid repeated bookings, mismatched geolocation vs. claimed address, duplicate device fingerprints) implemented as a scheduled Postgres function, before any ML scoring.

## 5. Admin Dashboard (`admin-web/`)

- Next.js (React) SPA/SSR app — unchanged choice from the original plan, since the dashboard framework was never coupled to the mobile stack.
- Reads go straight through the Supabase client SDK (`@supabase/supabase-js`) using the logged-in admin's own session — RLS policies scoped to `role = 'admin'` govern what's visible, so there's no separate "admin API" for read paths.
- Privileged writes (suspend a user, approve/reject verification, resolve a dispute/refund, feature a worker) call the `admin-actions` Edge Function rather than writing tables directly from the browser — keeps the service-role key server-side and gives a single audited chokepoint for every privileged mutation, matching §4's audit-logging requirement.

## 6. Deployment & CI/CD (overview — full detail in a future DEPLOYMENT.md)

- **Local dev**: `supabase start` runs the full stack (Postgres, Auth, Storage, Realtime, Studio) in Docker locally via the Supabase CLI — this replaces the old `docker-compose.yml` (Postgres + Redis) for local development; nothing to hand-write.
- **Database**: `supabase db push` (or `supabase migration up` in CI) applies `supabase/migrations/*.sql` to a target project. No separate ORM migration step.
- **Edge Functions**: `supabase functions deploy <name>` per function; secrets set once via `supabase secrets set`.
- **Android**: standard Gradle build; `./gradlew testDebugUnitTest` for unit tests, `./gradlew bundleRelease` to produce a signed AAB for Play Store upload (Fastlane optional, not required for a solo dev at launch).
- **GitHub Actions**:
  - `ci-backend.yml`: lint SQL/Edge Function TypeScript → run `supabase db push` against an ephemeral/branch database (Supabase preview branching, or a throwaway local `supabase start` in CI) → run `deno test` for Edge Functions.
  - `ci-mobile.yml`: `./gradlew lint` → `./gradlew testDebugUnitTest` → build a debug APK artifact.
  - `cd-backend.yml`: on tag/main merge, `supabase db push` + `supabase functions deploy` to the target project.
- **Environments**: `dev` → `staging` → `production` as separate Supabase projects (not just separate schemas), each with its own Daraja credentials (sandbox for dev/staging, production keys gated to `production`) and Storage buckets.

## 7. Open Architecture Decisions (to confirm before scaffolding code)

1. SMS provider for Supabase Auth phone OTP — Africa's Talking (best Kenyan-route pricing/reliability) vs. Twilio/Vonage (better Supabase docs/first-party support). Needs a cost and deliverability check before launch.
2. PostGIS extension for geo-distance queries — required for accurate "nearest" sort and radius search; Supabase enables PostGIS by default on new projects, so this is lower-risk than it was on a self-hosted Postgres host.
3. Whether `search-workers` (complex geo/filter/sort) is a plain SQL function (`LANGUAGE sql`) or needs `plpgsql` for conditional filter branches — recommend starting SQL-only and only reaching for `plpgsql`/an Edge Function if query complexity demands it.
4. Supabase hosting choice: Supabase Cloud (managed, fastest to launch, some cost at scale) vs. self-hosted Supabase (full control, real ops burden — works against the solo-dev rationale for choosing Supabase in the first place; not recommended at launch).
5. Admin dashboard hosting: Vercel (zero-ops, pairs naturally with Next.js) vs. co-locating on infrastructure Emun already operates (there currently is none, since Supabase removed the need for a self-hosted API — Vercel is the default recommendation).
