-- Emun — Row Level Security policies and RPC functions
-- See docs/DATABASE_SCHEMA.md § Row Level Security Policies and
-- docs/ARCHITECTURE.md §3 for the design rationale.

-- ============================================================
-- HELPER FUNCTIONS
-- ============================================================

-- Not SECURITY DEFINER on purpose: it reads the caller's own `users` row,
-- which the "users read own row" policy below already permits, so this
-- stays inside the normal RLS chain instead of needing an escape hatch.
create function is_admin()
returns boolean
language sql
stable
as $$
  select exists (
    select 1 from users where id = auth.uid() and role = 'admin'
  );
$$;

-- Also not SECURITY DEFINER: the inner select is itself subject to the
-- "participants read own bookings" policy, so a caller who isn't a party to
-- p_booking_id simply gets zero rows back (and this returns false) — the
-- authorization check and the data access check are the same check.
create function is_booking_participant(p_booking_id uuid)
returns boolean
language sql
stable
as $$
  select exists (
    select 1 from bookings
    where id = p_booking_id
      and (customer_id = auth.uid() or worker_id = auth.uid())
  ) or is_admin();
$$;

create function is_conversation_participant(p_conversation_id uuid)
returns boolean
language sql
stable
as $$
  select exists (
    select 1 from chat_conversations
    where id = p_conversation_id
      and (customer_id = auth.uid() or worker_id = auth.uid())
  ) or is_admin();
$$;

create function set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create trigger trg_users_updated_at before update on users
  for each row execute function set_updated_at();
create trigger trg_worker_profiles_updated_at before update on worker_profiles
  for each row execute function set_updated_at();
create trigger trg_bookings_updated_at before update on bookings
  for each row execute function set_updated_at();
create trigger trg_transactions_updated_at before update on transactions
  for each row execute function set_updated_at();

-- ============================================================
-- ENABLE RLS — default-deny on every table until a policy says otherwise
-- ============================================================
alter table users enable row level security;
alter table customer_profiles enable row level security;
alter table categories enable row level security;
alter table worker_profiles enable row level security;
alter table worker_skills enable row level security;
alter table worker_working_hours enable row level security;
alter table portfolio_media enable row level security;
alter table certificates enable row level security;
alter table verification_requests enable row level security;
alter table favorites enable row level security;
alter table trust_badges enable row level security;
alter table worker_trust_badges enable row level security;
alter table bookings enable row level security;
alter table booking_media enable row level security;
alter table booking_status_history enable row level security;
alter table reviews enable row level security;
alter table transactions enable row level security;
alter table chat_conversations enable row level security;
alter table chat_messages enable row level security;
alter table notifications enable row level security;
alter table notification_preferences enable row level security;
alter table device_tokens enable row level security;
alter table disputes enable row level security;
alter table dispute_evidence enable row level security;
alter table audit_logs enable row level security;

-- ============================================================
-- USERS & PROFILES
-- ============================================================
create policy "users read own row" on users
  for select using (auth.uid() = id or is_admin());
create policy "users update own row" on users
  for update using (auth.uid() = id) with check (auth.uid() = id);
-- Broad public exposure of names/avatars for booking counterparts is
-- intentionally NOT a blanket policy — see docs/DATABASE_SCHEMA.md's note
-- on exposing a restricted view instead of widening this table's SELECT.

create policy "customers manage own customer profile" on customer_profiles
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "admins read customer profiles" on customer_profiles
  for select using (is_admin());

create policy "categories are publicly readable" on categories
  for select using (is_active = true or is_admin());
create policy "admins manage categories" on categories
  for all using (is_admin()) with check (is_admin());

create policy "worker profiles are publicly readable" on worker_profiles
  for select using (
    (verification_status = 'approved' and is_paused = false)
    or auth.uid() = user_id
    or is_admin()
  );
create policy "workers manage own profile" on worker_profiles
  for update using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "workers insert own profile" on worker_profiles
  for insert with check (auth.uid() = user_id);
create policy "admins manage all worker profiles" on worker_profiles
  for all using (is_admin()) with check (is_admin());

create policy "worker skills are publicly readable" on worker_skills
  for select using (true);
create policy "workers manage own skills" on worker_skills
  for all using (auth.uid() = worker_id) with check (auth.uid() = worker_id);

create policy "working hours are publicly readable" on worker_working_hours
  for select using (true);
create policy "workers manage own working hours" on worker_working_hours
  for all using (auth.uid() = worker_id) with check (auth.uid() = worker_id);

create policy "portfolio media is publicly readable" on portfolio_media
  for select using (true);
create policy "workers manage own portfolio" on portfolio_media
  for all using (auth.uid() = worker_id) with check (auth.uid() = worker_id);

create policy "certificates are publicly readable" on certificates
  for select using (true);
create policy "workers manage own certificates" on certificates
  for all using (auth.uid() = worker_id) with check (auth.uid() = worker_id);

create policy "workers read own verification requests" on verification_requests
  for select using (auth.uid() = worker_id or is_admin());
create policy "workers submit own verification requests" on verification_requests
  for insert with check (auth.uid() = worker_id);
-- No client-facing update policy: approve/reject go through the
-- admin-actions Edge Function (service-role key) so every decision is
-- audit-logged in the same transaction — see ARCHITECTURE.md §4/§5.

create policy "customers manage own favorites" on favorites
  for all using (auth.uid() = customer_id) with check (auth.uid() = customer_id);

create policy "trust badges are publicly readable" on trust_badges
  for select using (true);
create policy "worker trust badges are publicly readable" on worker_trust_badges
  for select using (true);
-- No write policy on either table: badges are awarded only by the internal
-- recompute trigger (SECURITY DEFINER), never directly by a client.

-- ============================================================
-- BOOKINGS & REVIEWS
-- ============================================================
create policy "participants read own bookings" on bookings
  for select using (auth.uid() = customer_id or auth.uid() = worker_id or is_admin());
create policy "customers create bookings" on bookings
  for insert with check (auth.uid() = customer_id);
-- No update policy: every status/price change goes through
-- fn_transition_booking / counter_booking / accept_counter below, which are
-- SECURITY DEFINER and perform their own participant/admin check plus
-- transition-table validation — see docs/ARCHITECTURE.md §3.3.

create policy "participants read own booking media" on booking_media
  for select using (is_booking_participant(booking_id));
create policy "participants add own booking media" on booking_media
  for insert with check (is_booking_participant(booking_id));

create policy "participants read own booking history" on booking_status_history
  for select using (is_booking_participant(booking_id));
-- No write policy: only fn_transition_booking (SECURITY DEFINER) writes here.

create policy "reviews are publicly readable when visible" on reviews
  for select using (status = 'visible' or is_admin());
-- No direct insert policy: reviews are created via submit_review() below,
-- which validates the booking is completed/reviewed and infers `direction`
-- from the caller's role rather than trusting a client-supplied value.

-- ============================================================
-- PAYMENTS
-- ============================================================
create policy "participants read own transactions" on transactions
  for select using (auth.uid() = payer_id or auth.uid() = payee_id or is_admin());
-- No client-facing write policy at all: every transactions row is written
-- by the mpesa-stk-push / mpesa-callback Edge Functions (service-role) or
-- the mark_cash_paid() RPC below — see docs/API_SPEC.md §3-4.

-- ============================================================
-- CHAT
-- ============================================================
create policy "participants read own conversations" on chat_conversations
  for select using (auth.uid() = customer_id or auth.uid() = worker_id or is_admin());
create policy "customers start conversations" on chat_conversations
  for insert with check (auth.uid() = customer_id);

create policy "participants read own messages" on chat_messages
  for select using (is_conversation_participant(conversation_id));
create policy "participants send own messages" on chat_messages
  for insert with check (
    sender_id = auth.uid() and is_conversation_participant(conversation_id)
  );

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
create policy "users read own notifications" on notifications
  for select using (auth.uid() = user_id);
create policy "users update own notification read-state" on notifications
  for update using (auth.uid() = user_id) with check (auth.uid() = user_id);
-- No insert policy: notifications are written server-side only (RPCs /
-- Edge Functions with the service-role key), never directly by a client.

create policy "users manage own notification preferences" on notification_preferences
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "users manage own device tokens" on device_tokens
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- ============================================================
-- DISPUTES
-- ============================================================
create policy "participants read own disputes" on disputes
  for select using (is_booking_participant(booking_id));
create policy "participants raise disputes" on disputes
  for insert with check (
    raised_by = auth.uid() and is_booking_participant(booking_id)
  );
-- No update policy: resolution goes through the admin-actions Edge
-- Function so it's always audit-logged.

create policy "participants read own dispute evidence" on dispute_evidence
  for select using (
    exists (select 1 from disputes d where d.id = dispute_id and is_booking_participant(d.booking_id))
  );
create policy "participants add own dispute evidence" on dispute_evidence
  for insert with check (
    uploaded_by = auth.uid()
    and exists (select 1 from disputes d where d.id = dispute_id and is_booking_participant(d.booking_id))
  );

-- ============================================================
-- ADMIN / AUDIT
-- ============================================================
create policy "admins read audit logs" on audit_logs
  for select using (is_admin());
-- No insert/update/delete policy at all: rows are written exclusively by
-- Edge Functions using the service-role key, which bypasses RLS by design —
-- this guarantees the audit trail can't be edited through the client API
-- under any policy misconfiguration.

-- ============================================================
-- RPC FUNCTIONS — booking state machine
-- ============================================================

-- SECURITY DEFINER: bookings has no client-facing UPDATE policy (see
-- above), so this function is the only path that can change
-- bookings.status. It re-implements the authorization check itself
-- (participant or admin) since it isn't relying on RLS for that.
create function transition_booking(
  p_booking_id uuid,
  p_new_status booking_status,
  p_reason text default null
)
returns bookings
language plpgsql
security definer
set search_path = public
as $$
declare
  v_booking bookings;
  v_is_participant boolean;
  v_allowed boolean := false;
begin
  select * into v_booking from bookings where id = p_booking_id;
  if not found then
    raise exception 'booking % not found', p_booking_id using errcode = 'P0002';
  end if;

  v_is_participant := (auth.uid() = v_booking.customer_id or auth.uid() = v_booking.worker_id);
  if not (v_is_participant or is_admin()) then
    raise exception 'not a participant of this booking' using errcode = '42501';
  end if;

  v_allowed := case (v_booking.status, p_new_status)
    when ('requested', 'confirmed') then auth.uid() = v_booking.worker_id or is_admin()
    when ('requested', 'declined') then auth.uid() = v_booking.worker_id or is_admin()
    when ('requested', 'cancelled') then v_is_participant or is_admin()
    when ('countered', 'confirmed') then auth.uid() = v_booking.customer_id or is_admin()
    when ('countered', 'cancelled') then v_is_participant or is_admin()
    when ('confirmed', 'in_progress') then auth.uid() = v_booking.worker_id or is_admin()
    when ('confirmed', 'cancelled') then v_is_participant or is_admin()
    when ('confirmed', 'disputed') then v_is_participant or is_admin()
    when ('in_progress', 'completed') then auth.uid() = v_booking.worker_id or is_admin()
    when ('in_progress', 'disputed') then v_is_participant or is_admin()
    when ('completed', 'reviewed') then auth.uid() = v_booking.customer_id or is_admin()
    when ('disputed', 'completed') then is_admin()
    when ('disputed', 'cancelled') then is_admin()
    else false
  end;

  if not v_allowed then
    raise exception 'illegal transition from % to %', v_booking.status, p_new_status
      using errcode = '22023';
  end if;

  update bookings
    set status = p_new_status,
        cancelled_by = case when p_new_status = 'cancelled' then auth.uid() else cancelled_by end,
        cancel_reason = case when p_new_status = 'cancelled' then p_reason else cancel_reason end
    where id = p_booking_id
    returning * into v_booking;

  insert into booking_status_history (booking_id, from_status, to_status, actor_id, reason)
  values (p_booking_id, v_booking.status, p_new_status, auth.uid(), p_reason);

  return v_booking;
end;
$$;

create function counter_booking(
  p_booking_id uuid,
  p_price_cents integer,
  p_scheduled_at timestamptz default null
)
returns bookings
language plpgsql
security definer
set search_path = public
as $$
declare
  v_booking bookings;
begin
  select * into v_booking from bookings where id = p_booking_id;
  if not found then
    raise exception 'booking % not found', p_booking_id using errcode = 'P0002';
  end if;
  if auth.uid() <> v_booking.worker_id then
    raise exception 'only the assigned worker can counter-offer' using errcode = '42501';
  end if;
  if v_booking.status not in ('requested', 'countered') then
    raise exception 'cannot counter a booking in status %', v_booking.status using errcode = '22023';
  end if;
  if p_price_cents <= 0 then
    raise exception 'counter-offer price must be greater than zero' using errcode = '22023';
  end if;

  update bookings
    set status = 'countered',
        agreed_price_cents = p_price_cents,
        scheduled_at = coalesce(p_scheduled_at, scheduled_at)
    where id = p_booking_id
    returning * into v_booking;

  insert into booking_status_history (booking_id, from_status, to_status, actor_id, reason)
  values (p_booking_id, 'requested', 'countered', auth.uid(), 'counter-offer: ' || p_price_cents || ' cents');

  return v_booking;
end;
$$;

create function accept_counter(p_booking_id uuid)
returns bookings
language sql
as $$
  select transition_booking(p_booking_id, 'confirmed'::booking_status, 'customer accepted counter-offer');
$$;

-- ============================================================
-- RPC FUNCTIONS — cash payments
-- ============================================================
create function mark_cash_paid(p_booking_id uuid, p_amount_cents integer)
returns transactions
language plpgsql
security definer
set search_path = public
as $$
declare
  v_booking bookings;
  v_txn transactions;
begin
  select * into v_booking from bookings where id = p_booking_id;
  if not found then
    raise exception 'booking % not found', p_booking_id using errcode = 'P0002';
  end if;
  if auth.uid() <> v_booking.worker_id then
    raise exception 'only the assigned worker can record a cash payment' using errcode = '42501';
  end if;
  if p_amount_cents <= 0 then
    raise exception 'amount must be greater than zero' using errcode = '22023';
  end if;

  insert into transactions (booking_id, payer_id, payee_id, type, method, amount_cents, status)
  values (p_booking_id, v_booking.customer_id, v_booking.worker_id, 'full', 'cash', p_amount_cents, 'success')
  returning * into v_txn;

  return v_txn;
end;
$$;

-- ============================================================
-- RPC FUNCTIONS — reviews
-- ============================================================
create function submit_review(
  p_booking_id uuid,
  p_quality smallint,
  p_communication smallint,
  p_professionalism smallint,
  p_value smallint,
  p_punctuality smallint,
  p_would_hire_again boolean,
  p_comment text default null,
  p_photo_urls text[] default '{}'
)
returns reviews
language plpgsql
security definer
set search_path = public
as $$
declare
  v_booking bookings;
  v_direction review_direction;
  v_reviewee uuid;
  v_review reviews;
begin
  select * into v_booking from bookings where id = p_booking_id;
  if not found then
    raise exception 'booking % not found', p_booking_id using errcode = 'P0002';
  end if;
  if v_booking.status not in ('completed', 'reviewed') then
    raise exception 'booking must be completed before it can be reviewed' using errcode = '22023';
  end if;

  if auth.uid() = v_booking.customer_id then
    v_direction := 'customer_to_worker';
    v_reviewee := v_booking.worker_id;
  elsif auth.uid() = v_booking.worker_id then
    v_direction := 'worker_to_customer';
    v_reviewee := v_booking.customer_id;
  else
    raise exception 'not a participant of this booking' using errcode = '42501';
  end if;

  insert into reviews (
    booking_id, reviewer_id, reviewee_id, direction,
    quality, communication, professionalism, value, punctuality,
    would_hire_again, comment, photo_urls
  ) values (
    p_booking_id, auth.uid(), v_reviewee, v_direction,
    p_quality, p_communication, p_professionalism, p_value, p_punctuality,
    p_would_hire_again, p_comment, p_photo_urls
  )
  returning * into v_review;

  if v_direction = 'customer_to_worker' and v_booking.status = 'completed' then
    update bookings set status = 'reviewed' where id = p_booking_id;
    insert into booking_status_history (booking_id, from_status, to_status, actor_id, reason)
    values (p_booking_id, 'completed', 'reviewed', auth.uid(), 'customer submitted review');
  end if;

  return v_review;
end;
$$;

-- Denormalized worker_profiles counters (rating_avg, rating_count,
-- completed_jobs_count) are refreshed here rather than in submit_review()
-- itself, so any future insert path into `reviews` gets the same recompute
-- for free — see docs/DATABASE_SCHEMA.md's note on these being computed columns.
create function recompute_worker_rating()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.direction = 'customer_to_worker' and new.status = 'visible' then
    update worker_profiles
      set rating_avg = (
            select round(avg(
              (quality + communication + professionalism + value + punctuality) / 5.0
            )::numeric, 2)
            from reviews
            where reviewee_id = new.reviewee_id and direction = 'customer_to_worker' and status = 'visible'
          ),
          rating_count = (
            select count(*) from reviews
            where reviewee_id = new.reviewee_id and direction = 'customer_to_worker' and status = 'visible'
          ),
          completed_jobs_count = (
            select count(*) from bookings
            where worker_id = new.reviewee_id and status in ('completed', 'reviewed')
          )
      where user_id = new.reviewee_id;
  end if;
  return new;
end;
$$;

create trigger trg_reviews_recompute_rating
  after insert on reviews
  for each row execute function recompute_worker_rating();
