-- Emun — search & home feed RPCs
-- PostGIS-backed distance/filter/sort query that plain PostgREST filter
-- syntax can't express — see docs/API_SPEC.md §3.

create function search_workers(
  p_lat double precision default null,
  p_lng double precision default null,
  p_radius_km double precision default 25,
  p_category_id uuid default null,
  p_min_price integer default null,
  p_max_price integer default null,
  p_min_rating numeric default null,
  p_verified_only boolean default false,
  p_emergency_only boolean default false,
  p_sort text default 'nearest', -- nearest | rating | price_asc | experience | most_booked
  p_limit integer default 20,
  p_offset integer default 0
)
returns table (
  user_id uuid,
  full_name varchar,
  avatar_url text,
  business_name varchar,
  primary_category_id uuid,
  starting_price_cents integer,
  rating_avg numeric,
  rating_count integer,
  completed_jobs_count integer,
  years_experience smallint,
  verification_status verification_status,
  emergency_service boolean,
  distance_km double precision
)
language sql
stable
as $$
  select
    w.user_id,
    u.full_name,
    u.avatar_url,
    w.business_name,
    w.primary_category_id,
    w.starting_price_cents,
    w.rating_avg,
    w.rating_count,
    w.completed_jobs_count,
    w.years_experience,
    w.verification_status,
    w.emergency_service,
    case
      when p_lat is not null and p_lng is not null and w.location is not null
        then st_distance(w.location, st_setsrid(st_makepoint(p_lng, p_lat), 4326)::geography) / 1000.0
      else null
    end as distance_km
  from worker_profiles w
  join users u on u.id = w.user_id
  where w.verification_status = 'approved'
    and w.is_paused = false
    and (p_category_id is null or w.primary_category_id = p_category_id)
    and (p_min_price is null or w.starting_price_cents >= p_min_price)
    and (p_max_price is null or w.starting_price_cents <= p_max_price)
    and (p_min_rating is null or w.rating_avg >= p_min_rating)
    and (not p_verified_only or w.verification_tier >= 1)
    and (not p_emergency_only or w.emergency_service = true)
    and (
      p_lat is null or p_lng is null or w.location is null
      or st_dwithin(w.location, st_setsrid(st_makepoint(p_lng, p_lat), 4326)::geography, p_radius_km * 1000)
    )
  order by
    case when p_sort = 'nearest' and p_lat is not null and p_lng is not null
      then st_distance(w.location, st_setsrid(st_makepoint(p_lng, p_lat), 4326)::geography) end asc nulls last,
    case when p_sort = 'rating' then w.rating_avg end desc nulls last,
    case when p_sort = 'price_asc' then w.starting_price_cents end asc nulls last,
    case when p_sort = 'experience' then w.years_experience end desc nulls last,
    case when p_sort = 'most_booked' then w.completed_jobs_count end desc nulls last,
    w.rating_avg desc
  limit p_limit
  offset p_offset;
$$;

-- Home feed aggregates a few common queries into one round trip; trending
-- offers and AI recommendations are Phase 2 placeholders (empty for now)
-- per docs/PRD.md §8.
create function home_feed(p_lat double precision default null, p_lng double precision default null)
returns jsonb
language sql
stable
as $$
  select jsonb_build_object(
    'nearby', (
      select coalesce(jsonb_agg(w), '[]'::jsonb)
      from (select * from search_workers(p_lat, p_lng, 25, null, null, null, null, false, false, 'nearest', 10, 0)) w
    ),
    'topRated', (
      select coalesce(jsonb_agg(w), '[]'::jsonb)
      from (select * from search_workers(null, null, null, null, null, null, 4, false, false, 'rating', 10, 0)) w
    ),
    'categories', (
      -- Explicit column list (not `jsonb_agg(c)`) so the JSON shape exactly
      -- matches the Android client's CategoryRowDto — the row also has
      -- parent_id/is_active/created_at, which the client doesn't need.
      select coalesce(
        jsonb_agg(
          jsonb_build_object('id', c.id, 'name', c.name, 'slug', c.slug, 'icon_url', c.icon_url, 'sort_order', c.sort_order)
          order by c.sort_order
        ),
        '[]'::jsonb
      )
      from categories c where c.is_active = true
    )
  );
$$;
