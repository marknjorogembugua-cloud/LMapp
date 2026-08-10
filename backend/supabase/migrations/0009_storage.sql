-- Emun — Storage buckets and their RLS policies.
-- See docs/ARCHITECTURE.md §3.7. Object paths follow a `<ownerId>/<filename>`
-- convention (chat-media uses `<conversationId>/<filename>`) so
-- storage.foldername(name)[1] can be checked against auth.uid() the same
-- way the table-level "owner" policies check a column value.

insert into storage.buckets (id, name, public)
values
  ('portfolio', 'portfolio', true),
  ('verification', 'verification', false),
  ('certificates', 'certificates', false),
  ('chat-media', 'chat-media', false)
on conflict (id) do nothing;

-- ============================================================
-- portfolio — public read (portfolio images are shown on public profiles),
-- owner-only write
-- ============================================================
create policy "portfolio bucket public read" on storage.objects
  for select using (bucket_id = 'portfolio');

create policy "portfolio bucket owner write" on storage.objects
  for insert with check (bucket_id = 'portfolio' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "portfolio bucket owner update" on storage.objects
  for update using (bucket_id = 'portfolio' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "portfolio bucket owner delete" on storage.objects
  for delete using (bucket_id = 'portfolio' and (storage.foldername(name))[1] = auth.uid()::text);

-- ============================================================
-- verification — private: owner + admin read, owner write, no delete
-- (a submitted document shouldn't be removable by the submitter)
-- ============================================================
create policy "verification bucket owner and admin read" on storage.objects
  for select using (
    bucket_id = 'verification'
    and ((storage.foldername(name))[1] = auth.uid()::text or is_admin())
  );

create policy "verification bucket owner write" on storage.objects
  for insert with check (bucket_id = 'verification' and (storage.foldername(name))[1] = auth.uid()::text);

-- ============================================================
-- certificates — private: owner + admin read, owner write
-- ============================================================
create policy "certificates bucket owner and admin read" on storage.objects
  for select using (
    bucket_id = 'certificates'
    and ((storage.foldername(name))[1] = auth.uid()::text or is_admin())
  );

create policy "certificates bucket owner write" on storage.objects
  for insert with check (bucket_id = 'certificates' and (storage.foldername(name))[1] = auth.uid()::text);

-- ============================================================
-- chat-media — private: scoped to the conversation's two participants,
-- path convention `<conversationId>/<filename>`
-- ============================================================
create policy "chat-media bucket participant read" on storage.objects
  for select using (
    bucket_id = 'chat-media'
    and is_conversation_participant(((storage.foldername(name))[1])::uuid)
  );

create policy "chat-media bucket participant write" on storage.objects
  for insert with check (
    bucket_id = 'chat-media'
    and is_conversation_participant(((storage.foldername(name))[1])::uuid)
  );
