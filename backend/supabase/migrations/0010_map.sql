-- Emun — map pin RPC.
-- search_workers() (0008) deliberately only returns distance_km, not raw
-- coordinates — a list/search result has no business exposing exact lat/lng.
-- The map view is the one screen that legitimately needs pin coordinates,
-- so it gets its own narrow function rather than widening search_workers.

create function map_nearby_workers(
  p_lat double precision,
  p_lng double precision,
  p_radius_km double precision default 25
)
returns table (
  user_id uuid,
  full_name varchar,
  avatar_url text,
  rating_avg numeric,
  lat double precision,
  lng double precision,
  is_available boolean
)
language sql
stable
as $$
  select
    w.user_id,
    u.full_name,
    u.avatar_url,
    w.rating_avg,
    st_y(w.location::geometry) as lat,
    st_x(w.location::geometry) as lng,
    not w.is_paused as is_available
  from worker_profiles w
  join users u on u.id = w.user_id
  where w.verification_status = 'approved'
    and w.location is not null
    and st_dwithin(w.location, st_setsrid(st_makepoint(p_lng, p_lat), 4326)::geography, p_radius_km * 1000);
$$;
