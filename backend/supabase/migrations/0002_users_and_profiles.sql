-- Emun — identity, profiles, categories, worker profile detail
-- See docs/DATABASE_SCHEMA.md for the full design rationale.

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

-- Every new Supabase Auth identity gets a matching public.users row.
-- role/full_name are read from the signup metadata passed to
-- signInWith(OTP)/signUpWith(Email) (`data = { role, fullName }`).
create function handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.users (id, role, phone_number, email, full_name)
  values (
    new.id,
    coalesce((new.raw_user_meta_data->>'role')::user_role, 'customer'),
    new.phone,
    new.email,
    coalesce(new.raw_user_meta_data->>'fullName', 'New User')
  );
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function handle_new_auth_user();

create table customer_profiles (
  user_id           uuid primary key references users(id) on delete cascade,
  default_address_text text,
  default_lat       double precision,
  default_lng       double precision,
  created_at        timestamptz not null default now()
);

-- ============================================================
-- CATEGORIES
-- ============================================================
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

-- ============================================================
-- WORKER PROFILE
-- ============================================================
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
