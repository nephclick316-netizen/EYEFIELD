-- =====================================================================
-- Privacy Mode: server-side message expiry
-- =====================================================================
-- Before: private messages were only deleted by the app while the chat was
-- open. If the recipient never opened the chat, the message stayed in the
-- database forever.
--
-- After:
--   * Sender marks a private message  -> expires_at = now() + 24h (unread safety net)
--   * Recipient sees it               -> expires_at = now() + 60s
--   * pg_cron deletes expired rows every minute, and RLS hides them instantly.
--
-- Run once in Supabase Dashboard -> SQL Editor. Safe to re-run.
-- Requires the pg_cron extension (Dashboard -> Database -> Extensions -> pg_cron).

alter table public.chat_messages add column if not exists expires_at timestamptz;
create index if not exists chat_messages_expires_at_idx
  on public.chat_messages (expires_at) where expires_at is not null;

-- Hide expired messages immediately (restrictive = AND-ed with existing select policies)
drop policy if exists "Hide expired private messages" on public.chat_messages;
create policy "Hide expired private messages"
  on public.chat_messages
  as restrictive
  for select
  using (expires_at is null or expires_at > now());

-- Sender: mark own message as private (only when BOTH users have Privacy Mode on)
create or replace function public.mark_message_private(p_message_id text, p_ttl_seconds int default 86400)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.chat_messages m
     set expires_at = now() + make_interval(secs => greatest(60, least(p_ttl_seconds, 604800)))
    from public.chat_rooms r
   where m.id::text = p_message_id
     and m.sender_id = auth.uid()
     and r.id = m.room_id
     and coalesce(r.user1_privacy, false)
     and coalesce(r.user2_privacy, false);
end;
$$;

-- Recipient: private messages in this room have been seen -> delete 60s from now
create or replace function public.mark_private_messages_seen(p_room_id text)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.chat_messages m
     set expires_at = least(m.expires_at, now() + interval '60 seconds')
    from public.chat_rooms r
   where m.room_id::text = p_room_id
     and r.id = m.room_id
     and auth.uid() in (r.user1_id, r.user2_id)
     and m.sender_id <> auth.uid()
     and m.expires_at is not null;
end;
$$;

revoke all on function public.mark_message_private(text, int) from public, anon;
revoke all on function public.mark_private_messages_seen(text) from public, anon;
grant execute on function public.mark_message_private(text, int) to authenticated;
grant execute on function public.mark_private_messages_seen(text) to authenticated;

-- Purge job (every minute)
create extension if not exists pg_cron;
select cron.unschedule('eyefield_purge_expired_private_messages')
 where exists (select 1 from cron.job where jobname = 'eyefield_purge_expired_private_messages');
select cron.schedule(
  'eyefield_purge_expired_private_messages',
  '* * * * *',
  $$ delete from public.chat_messages where expires_at is not null and expires_at < now() $$
);

-- One-time cleanup: remove private message text already stored as room previews
-- (new private messages store the placeholder "Private message" instead).
update public.chat_rooms
   set last_message = 'Private message'
 where coalesce(user1_privacy, false) and coalesce(user2_privacy, false)
   and last_message is not null
   and last_message <> 'Private message';
