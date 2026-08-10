-- Emun — payments/transactions
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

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
