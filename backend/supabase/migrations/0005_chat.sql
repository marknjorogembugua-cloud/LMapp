-- Emun — chat
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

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
