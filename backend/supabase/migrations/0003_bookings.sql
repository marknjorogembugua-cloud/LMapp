-- Emun — bookings and reviews
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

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
