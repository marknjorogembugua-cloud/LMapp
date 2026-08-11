> **Stale — pending Firebase update.** This still describes the Postgres/Supabase schema; the project has since moved to Firebase (see [ARCHITECTURE.md](./ARCHITECTURE.md) §3). Table shapes/RLS below are a reference for translating to Firestore collections/Security Rules, not the current design. Code (backend/, mobile/) is the source of truth until this is rewritten.

# Emun — Database Schema (PostgreSQL, pre-Firebase)

Companion to [ARCHITECTURE.md](./ARCHITECTURE.md) · Last updated: 2026-08-10

- Primary keys: `uuid` (`gen_random_uuid()`, requires `pgcrypto` extension).
- All timestamps: `timestamptz`.
- Money stored as `integer` **cents in KES** (avoids float rounding on M-Pesa amounts); rendered as shillings in the app.
- Requires `postgis` extension for geo columns/queries (enabled by default on Supabase projects).
- This file is the source-of-truth ERD in SQL, and — unlike the original Prisma-based plan — it *is* the migration content almost verbatim: each `-- ====` section below becomes (or already is) one file under `backend/supabase/migrations/`, applied via the Supabase CLI (`supabase db push`). There is no ORM translation step.
- `public.users.id` is a foreign key into Supabase Auth's own `auth.users(id)` — Supabase Auth (GoTrue) is the identity system of record. `public.users` is a *profile* table keyed to that identity, not a second source of truth for credentials.
- Row Level Security is enabled on every table below; see [§ Row Level Security Policies](#row-level-security-policies) at the end of this file for the policy definitions. Nothing in `public` is readable or writable by default once RLS is on — every access path is an explicit `create policy`.

```sql
create extension if not exists "pgcrypto";
create extension if not exists "postgis";

-- ============================================================
-- ENUMS
-- ============================================================
create type user_role as enum ('customer', 'worker', 'admin');
create type account_status as enum ('active', 'suspended', 'deleted');
create type verification_status as enum ('unverified', 'pending', 'approved', 'rejected');
create type media_type as enum ('image', 'video');
create type booking_status as enum (
  'requested', 'countered', 'confirmed', 'in_progress',
  'completed', 'reviewed', 'declined', 'cancelled', 'disputed'
);
create type payment_method as enum ('cash', 'mpesa');
create type payment_type as enum ('deposit', 'balance', 'full', 'refund');
create type transaction_status as enum ('pending', 'success', 'failed', 'refunded');
create type review_direction as enum ('customer_to_worker', 'worker_to_customer');
create type review_status as enum ('visible', 'hidden');
create type message_type as enum ('text', 'image', 'voice', 'location', 'quick_reply');
create type message_status as enum ('sent', 'delivered', 'read');
create type dispute_status as enum ('open', 'under_review', 'resolved');
create type notification_channel_status as enum ('unread', 'read');

-- ============================================================
-- USERS & PROFILES
-- ============================================================
create table users (
  id                uuid primary key references auth.users(id) on delete cascade,
  role              user_role not null,
  phone_number      varchar(20) unique,          -- E.164, e.g. +2547XXXXXXXX — denormalized copy of auth.users.phone
  email             varchar(255) unique,          -- denormalized copy of auth.users.email
  full_name         varchar(120) not null,
  avatar_url        text,
  status            account_status not null default 'active',
  last_seen_at      timestamptz,
  created_at        timestamptz not null default now(),
  updated_at        timestamptz not null default now(),
  constraint chk_users_identity check (phone_number is not null or email is not null)
);
create index idx_users_role on users (role);
create index idx_users_status on users (status);

-- A trigger on auth.users (after insert) creates the matching public.users row
-- with role defaulted from signup metadata (`raw_user_meta_data->>'role'`) and
-- phone/email copied across, so the app never inserts into public.users directly —
-- it only ever updates the row Supabase Auth's own signup flow created.

create table customer_profiles (
  user_id           uuid primary key references users(id) on delete cascade,
  default_address_text text,
  default_lat       double precision,
  default_lng       double precision,
  created_at        timestamptz not null default now()
);

create table categories (
  id                uuid primary key default gen_random_uuid(),
  name              varchar(80) not null,
  slug              varchar(80) not null unique,
  icon_url          text,
  parent_id         uuid references categories(id),
  is_active         boolean not null default true,
  sort_order        integer not null default 0,
  created_at        timestamptz not null default now()
);

create table worker_profiles (
  user_id                 uuid primary key references users(id) on delete cascade,
  business_name           varchar(120),
  primary_category_id     uuid references categories(id),
  bio                     text,
  years_experience        smallint default 0,
  county                  varchar(60),
  town                    varchar(60),
  location                geography(Point, 4326),   -- PostGIS point (lng, lat)
  languages               text[] default '{}',
  starting_price_cents    integer,
  emergency_service       boolean not null default false,
  is_paused               boolean not null default false,
  response_time_minutes   integer,                  -- rolling computed average
  verification_status     verification_status not null default 'unverified',
  verification_tier       smallint not null default 0,  -- 0=basic,1=ID verified,2=+business license
  rating_avg              numeric(3,2) not null default 0,
  rating_count            integer not null default 0,
  completed_jobs_count    integer not null default 0,
  repeat_customer_count   integer not null default 0,
  is_featured             boolean not null default false,
  created_at              timestamptz not null default now(),
  updated_at              timestamptz not null default now()
);
create index idx_worker_location on worker_profiles using gist (location);
create index idx_worker_category on worker_profiles (primary_category_id);
create index idx_worker_verification on worker_profiles (verification_status);
create index idx_worker_rating on worker_profiles (rating_avg desc);

create table worker_skills (
  id            uuid primary key default gen_random_uuid(),
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  category_id   uuid not null references categories(id),
  skill_name    varchar(80) not null,
  sort_order    integer not null default 0,
  unique (worker_id, category_id, skill_name)
);

create table worker_working_hours (
  id            uuid primary key default gen_random_uuid(),
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  day_of_week   smallint not null check (day_of_week between 0 and 6), -- 0=Sunday
  start_time    time not null,
  end_time      time not null,
  unique (worker_id, day_of_week)
);

create table portfolio_media (
  id            uuid primary key default gen_random_uuid(),
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  type          media_type not null,
  url           text not null,
  thumbnail_url text,
  sort_order    integer not null default 0,
  created_at    timestamptz not null default now()
);
create index idx_portfolio_worker on portfolio_media (worker_id);

create table certificates (
  id            uuid primary key default gen_random_uuid(),
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  title         varchar(120) not null,
  file_url      text not null,
  issued_by     varchar(120),
  issued_date   date,
  verified      boolean not null default false,
  created_at    timestamptz not null default now()
);

create table verification_requests (
  id                    uuid primary key default gen_random_uuid(),
  worker_id             uuid not null references worker_profiles(user_id) on delete cascade,
  id_document_url       text not null,
  selfie_url            text not null,
  business_license_url  text,
  status                verification_status not null default 'pending',
  reviewer_id           uuid references users(id),
  reject_reason         text,
  reviewed_at           timestamptz,
  created_at            timestamptz not null default now()
);
create index idx_verification_status on verification_requests (status);

create table favorites (
  id            uuid primary key default gen_random_uuid(),
  customer_id   uuid not null references users(id) on delete cascade,
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  created_at    timestamptz not null default now(),
  unique (customer_id, worker_id)
);

-- ============================================================
-- TRUST SYSTEM
-- ============================================================
create table trust_badges (
  id            uuid primary key default gen_random_uuid(),
  code          varchar(60) not null unique,   -- e.g. 'VERIFIED_ID', 'TOP_RATED'
  name          varchar(120) not null,
  description   text,
  icon_url      text
);

create table worker_trust_badges (
  worker_id     uuid not null references worker_profiles(user_id) on delete cascade,
  badge_id      uuid not null references trust_badges(id) on delete cascade,
  awarded_at    timestamptz not null default now(),
  primary key (worker_id, badge_id)
);

-- ============================================================
-- BOOKINGS
-- ============================================================
create table bookings (
  id                  uuid primary key default gen_random_uuid(),
  customer_id         uuid not null references users(id),
  worker_id           uuid not null references worker_profiles(user_id),
  category_id         uuid references categories(id),
  status              booking_status not null default 'requested',
  scheduled_at         timestamptz not null,
  job_description     text not null,
  address_text        text not null,
  address_lat         double precision,
  address_lng         double precision,
  budget_cents        integer,
  agreed_price_cents  integer,
  special_instructions text,
  cancelled_by        uuid references users(id),
  cancel_reason       text,
  created_at          timestamptz not null default now(),
  updated_at          timestamptz not null default now()
);
create index idx_bookings_customer on bookings (customer_id);
create index idx_bookings_worker on bookings (worker_id);
create index idx_bookings_status on bookings (status);

create table booking_media (
  id            uuid primary key default gen_random_uuid(),
  booking_id    uuid not null references bookings(id) on delete cascade,
  url           text not null,
  type          media_type not null,
  created_at    timestamptz not null default now()
);

create table booking_status_history (
  id            uuid primary key default gen_random_uuid(),
  booking_id    uuid not null references bookings(id) on delete cascade,
  from_status   booking_status,
  to_status     booking_status not null,
  actor_id      uuid references users(id),
  reason        text,
  created_at    timestamptz not null default now()
);
create index idx_booking_history_booking on booking_status_history (booking_id);

-- ============================================================
-- PAYMENTS
-- ============================================================
create table transactions (
  id                        uuid primary key default gen_random_uuid(),
  booking_id                uuid not null references bookings(id),
  payer_id                  uuid not null references users(id),
  payee_id                  uuid not null references users(id),
  type                      payment_type not null,
  method                    payment_method not null,
  amount_cents              integer not null,
  currency                  varchar(3) not null default 'KES',
  status                    transaction_status not null default 'pending',
  mpesa_checkout_request_id varchar(100),
  mpesa_receipt_number      varchar(100),
  raw_callback              jsonb,
  failure_reason            text,
  created_at                timestamptz not null default now(),
  updated_at                timestamptz not null default now()
);
create unique index uq_txn_checkout_request on transactions (mpesa_checkout_request_id)
  where mpesa_checkout_request_id is not null;
create index idx_txn_booking on transactions (booking_id);
create index idx_txn_status on transactions (status);

-- ============================================================
-- REVIEWS
-- ============================================================
create table reviews (
  id                  uuid primary key default gen_random_uuid(),
  booking_id          uuid not null references bookings(id),
  reviewer_id         uuid not null references users(id),
  reviewee_id         uuid not null references users(id),
  direction           review_direction not null,
  quality             smallint check (quality between 1 and 5),
  communication       smallint check (communication between 1 and 5),
  professionalism     smallint check (professionalism between 1 and 5),
  value               smallint check (value between 1 and 5),
  punctuality         smallint check (punctuality between 1 and 5),
  would_hire_again    boolean,
  comment             text,
  photo_urls          text[] default '{}',
  status              review_status not null default 'visible',
  moderated_by        uuid references users(id),
  moderation_reason   text,
  created_at          timestamptz not null default now(),
  unique (booking_id, direction)
);
create index idx_reviews_reviewee on reviews (reviewee_id);

-- ============================================================
-- CHAT
-- ============================================================
create table chat_conversations (
  id              uuid primary key default gen_random_uuid(),
  booking_id      uuid references bookings(id),   -- null for pre-booking inquiry threads
  customer_id     uuid not null references users(id),
  worker_id       uuid not null references worker_profiles(user_id),
  last_message_at timestamptz,
  created_at      timestamptz not null default now(),
  unique (booking_id)
);
create index idx_chat_customer on chat_conversations (customer_id);
create index idx_chat_worker on chat_conversations (worker_id);

create table chat_messages (
  id                uuid primary key default gen_random_uuid(),
  conversation_id   uuid not null references chat_conversations(id) on delete cascade,
  sender_id         uuid not null references users(id),
  type              message_type not null,
  content           text,               -- text body or quick-reply key
  media_url         text,               -- image/voice note
  latitude          double precision,
  longitude         double precision,
  client_message_id varchar(64) not null,  -- for offline dedup
  status            message_status not null default 'sent',
  created_at        timestamptz not null default now(),
  unique (conversation_id, client_message_id)
);
create index idx_messages_conversation on chat_messages (conversation_id, created_at);

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
create table notifications (
  id            uuid primary key default gen_random_uuid(),
  user_id       uuid not null references users(id) on delete cascade,
  type          varchar(60) not null,   -- e.g. 'booking.accepted', 'payment.received'
  title         varchar(160) not null,
  body          text,
  data          jsonb,
  read_status   notification_channel_status not null default 'unread',
  created_at    timestamptz not null default now()
);
create index idx_notifications_user on notifications (user_id, created_at desc);

create table notification_preferences (
  user_id       uuid not null references users(id) on delete cascade,
  category      varchar(60) not null,   -- 'promotions', 'reminders', etc.
  enabled       boolean not null default true,
  primary key (user_id, category)
);

create table device_tokens (
  id            uuid primary key default gen_random_uuid(),
  user_id       uuid not null references users(id) on delete cascade,
  fcm_token     text not null,
  platform      varchar(20) not null,  -- 'android' | 'ios'
  created_at    timestamptz not null default now(),
  unique (fcm_token)
);

-- ============================================================
-- DISPUTES
-- ============================================================
create table disputes (
  id            uuid primary key default gen_random_uuid(),
  booking_id    uuid not null references bookings(id),
  raised_by     uuid not null references users(id),
  reason        text not null,
  status        dispute_status not null default 'open',
  resolution    text,
  resolved_by   uuid references users(id),
  resolved_at   timestamptz,
  created_at    timestamptz not null default now()
);
create index idx_disputes_status on disputes (status);

create table dispute_evidence (
  id            uuid primary key default gen_random_uuid(),
  dispute_id    uuid not null references disputes(id) on delete cascade,
  url           text not null,
  type          media_type not null,
  uploaded_by   uuid not null references users(id),
  created_at    timestamptz not null default now()
);

-- ============================================================
-- ADMIN / AUDIT
-- ============================================================
create table audit_logs (
  id            uuid primary key default gen_random_uuid(),
  actor_id      uuid references users(id),
  action        varchar(80) not null,     -- e.g. 'worker.approve', 'review.hide'
  target_type   varchar(60) not null,
  target_id     uuid,
  before_state  jsonb,
  after_state   jsonb,
  ip_address    inet,
  created_at    timestamptz not null default now()
);
create index idx_audit_actor on audit_logs (actor_id);
create index idx_audit_target on audit_logs (target_type, target_id);
```

## Entity Relationship Summary

- `users` is the identity root for **all** roles; `worker_profiles` and `customer_profiles` are 1:1 extension tables keyed on `user_id`. Admins are `users` rows with `role = 'admin'` and no extension table.
- `bookings` is the transactional spine — it links a `customer` and a `worker_profiles` row, and everything else (payments, chat, reviews, disputes, media) hangs off `booking_id`.
- `chat_conversations.booking_id` is nullable to support a pre-booking inquiry chat, but becomes non-null once a booking is created from that thread (Phase 2 nuance to confirm during implementation).
- Ratings are stored per-direction (`customer_to_worker` / `worker_to_customer`) on the same `reviews` table rather than two tables, since the column shape is identical — `direction` plus a unique constraint on `(booking_id, direction)` prevents duplicate reviews.
- `worker_profiles.rating_avg` / `completed_jobs_count` / `repeat_customer_count` / `response_time_minutes` are **denormalized, computed columns** refreshed by a Postgres trigger/RPC function on relevant events (new review, booking completed) — kept on the profile row so search/sort queries don't need to aggregate `reviews`/`bookings` at read time.

## Row Level Security Policies

Every table above ships with `alter table <name> enable row level security;` in its migration. Below is the representative policy pattern per access class — the full policy set (one block per table) lives in `backend/supabase/migrations/0007_rls_policies.sql`, following these same shapes.

```sql
-- ============================================================
-- Pattern 1: self-owned profile row (users, customer_profiles)
-- ============================================================
alter table users enable row level security;

create policy "users read own row" on users
  for select using (auth.uid() = id);

create policy "users read public profile fields" on users
  for select using (true);  -- see note below on column-level exposure

create policy "users update own row" on users
  for update using (auth.uid() = id) with check (auth.uid() = id);

create policy "admins read all users" on users
  for select using (
    exists (select 1 from users u where u.id = auth.uid() and u.role = 'admin')
  );

-- Note: Postgres RLS is row-level, not column-level. To hide sensitive fields
-- (e.g., a customer's phone_number before a booking is confirmed — see SRS
-- NFR-6) from a broad "read public profile" policy, expose a restricted VIEW
-- (e.g., worker_public_profile) instead of granting broad SELECT on the base
-- table, and grant SELECT on the view, not the table, to anon/authenticated.

-- ============================================================
-- Pattern 2: publicly readable, owner-writable (worker_profiles, portfolio_media)
-- ============================================================
alter table worker_profiles enable row level security;

create policy "worker profiles are publicly readable" on worker_profiles
  for select using (verification_status = 'approved' and is_paused = false);

create policy "workers manage own profile" on worker_profiles
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "admins manage all worker profiles" on worker_profiles
  for all using (
    exists (select 1 from users u where u.id = auth.uid() and u.role = 'admin')
  );

-- ============================================================
-- Pattern 3: participant-only (bookings, chat_messages, transactions, reviews)
-- ============================================================
alter table bookings enable row level security;

create policy "participants read own bookings" on bookings
  for select using (auth.uid() = customer_id or auth.uid() = worker_id);

create policy "customers create bookings" on bookings
  for insert with check (auth.uid() = customer_id);

-- Status transitions are NOT granted via a generic "update" policy — they go
-- through fn_transition_booking() (SECURITY DEFINER, see ARCHITECTURE §3.3),
-- which performs its own participant/admin check before writing. This keeps
-- "can this transition happen at all" logic in one place instead of split
-- between an RLS predicate and application code.

create policy "admins read all bookings" on bookings
  for select using (
    exists (select 1 from users u where u.id = auth.uid() and u.role = 'admin')
  );

-- chat_messages, transactions, reviews, disputes, dispute_evidence,
-- booking_media, booking_status_history all follow the same participant-only
-- shape: SELECT scoped to the booking's customer_id/worker_id (joined through
-- bookings), INSERT scoped to auth.uid() = sender_id/payer_id/reviewer_id,
-- admin override on every one.

-- ============================================================
-- Pattern 4: admin-only (verification_requests write, audit_logs, categories write)
-- ============================================================
alter table audit_logs enable row level security;

create policy "admins read audit logs" on audit_logs
  for select using (
    exists (select 1 from users u where u.id = auth.uid() and u.role = 'admin')
  );

-- No insert/update/delete policy is defined for audit_logs at all — rows are
-- written exclusively by Edge Functions using the service-role key, which
-- bypasses RLS by design. This guarantees the audit trail cannot be edited
-- or deleted through the client-facing API under any policy misconfiguration.

-- ============================================================
-- Pattern 5: private, signed-URL-only media (Storage, not a table)
-- ============================================================
-- verification_requests.id_document_url / selfie_url and the `verification`
-- Storage bucket are governed by storage.objects policies mirroring Pattern 4:
-- owner can INSERT their own submission, only admins can SELECT (via a signed
-- URL request), nobody can UPDATE/DELETE a submitted document.
```

Categories are a special case: publicly readable by everyone (including unauthenticated `anon` — the home screen category grid must work pre-login), writable only by admins:

```sql
alter table categories enable row level security;

create policy "categories are publicly readable" on categories
  for select using (is_active = true);

create policy "admins manage categories" on categories
  for all using (
    exists (select 1 from users u where u.id = auth.uid() and u.role = 'admin')
  );
```
