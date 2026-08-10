-- Emun — notifications, disputes, admin/audit
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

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
