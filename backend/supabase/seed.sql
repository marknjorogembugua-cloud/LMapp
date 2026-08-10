-- Emun — local dev seed data: categories + trust badge definitions.
-- Runs automatically after migrations on `supabase db reset` / `supabase start`.

insert into categories (name, slug, sort_order) values
  ('Electrical', 'electrical', 1),
  ('Plumbing', 'plumbing', 2),
  ('Cleaning', 'cleaning', 3),
  ('Painting', 'painting', 4),
  ('Construction', 'construction', 5),
  ('Mechanics', 'mechanics', 6),
  ('Moving', 'moving', 7),
  ('Furniture Assembly', 'furniture-assembly', 8),
  ('Appliance Repair', 'appliance-repair', 9),
  ('Beauty', 'beauty', 10),
  ('Photography', 'photography', 11),
  ('Events', 'events', 12),
  ('Tutoring', 'tutoring', 13),
  ('Gardening', 'gardening', 14),
  ('Delivery', 'delivery', 15),
  ('Car Wash', 'car-wash', 16),
  ('Tailoring', 'tailoring', 17),
  ('Computer Repair', 'computer-repair', 18),
  ('Phone Repair', 'phone-repair', 19),
  ('Graphic Design', 'graphic-design', 20),
  ('Writing', 'writing', 21),
  ('Virtual Assistance', 'virtual-assistance', 22);

insert into trust_badges (code, name, description) values
  ('VERIFIED_ID', 'Verified ID', 'National ID and selfie verified by an Emun admin'),
  ('TOP_RATED', 'Top Rated', 'Maintains a 4.5+ average rating over 10+ reviews'),
  ('HUNDRED_JOBS', '100 Jobs Completed', 'Completed at least 100 bookings'),
  ('FAST_RESPONSE', 'Fast Response', 'Average response time under 15 minutes'),
  ('HIGHLY_RECOMMENDED', 'Highly Recommended', '90%+ "would hire again" rate over 10+ reviews'),
  ('COMMUNITY_FAVOURITE', 'Community Favourite', 'Featured by Emun admins for consistent quality'),
  ('REPEAT_CLIENTS', 'Repeat Clients', 'At least 5 customers who booked more than once'),
  ('BACKGROUND_VERIFIED', 'Background Verified', 'Phase 3 placeholder — background check integration not yet live');
