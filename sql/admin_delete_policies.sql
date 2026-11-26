-- =====================================================================
-- Admin moderation: let EyeField admins delete ANY Echo / Pulse / Product
-- =====================================================================
-- Why: the existing policies only allow `auth.uid() = user_id/seller_id`.
-- When an admin deletes someone else's content, Postgres RLS does NOT raise
-- an error — it silently deletes 0 rows — so the item "comes back" on refresh.
--
-- Run this once in Supabase Dashboard → SQL Editor. Safe to re-run.
-- Keep the email list in sync with AdminAccess.kt (sharedUI/.../utils/AdminAccess.kt).

create or replace function public.is_eyefield_admin()
returns boolean
language sql
stable
as $$
  select lower(coalesce(auth.jwt() ->> 'email', '')) in (
    'nephclick@gmail.com',
    'eyefieldholybusiness@gmail.com'
  );
$$;

-- ---- Echoes (table: posts) -----------------------------------------
alter table public.posts enable row level security;
drop policy if exists "Users can delete their own posts" on public.posts;
drop policy if exists "Owner or admin can delete posts" on public.posts;
create policy "Owner or admin can delete posts"
  on public.posts for delete
  using (auth.uid() = user_id or public.is_eyefield_admin());

-- ---- Pulses ----------------------------------------------------------
alter table public.pulses enable row level security;
drop policy if exists "Users can delete their own pulses" on public.pulses;
drop policy if exists "Owner or admin can delete pulses" on public.pulses;
create policy "Owner or admin can delete pulses"
  on public.pulses for delete
  using (auth.uid() = user_id or public.is_eyefield_admin());

-- ---- Cascadea products -----------------------------------------------
alter table public.products enable row level security;
drop policy if exists "Users can delete their own products" on public.products;
drop policy if exists "Owner or admin can delete products" on public.products;
create policy "Owner or admin can delete products"
  on public.products for delete
  using (auth.uid() = seller_id or public.is_eyefield_admin());

-- ---- Child rows ------------------------------------------------------
-- If a child table references the parent WITHOUT "on delete cascade",
-- the parent delete fails with a foreign-key error. This switches the
-- engagement tables (likes, comments, emojis, saves, reports, reviews)
-- to cascade. Order/payment tables are deliberately NOT touched.
do $$
declare
  r record;
begin
  for r in
    select tc.table_name, tc.constraint_name, kcu.column_name,
           ccu.table_name as parent_table, ccu.column_name as parent_column
    from information_schema.table_constraints tc
    join information_schema.key_column_usage kcu
      on tc.constraint_name = kcu.constraint_name and tc.table_schema = kcu.table_schema
    join information_schema.constraint_column_usage ccu
      on tc.constraint_name = ccu.constraint_name and tc.table_schema = ccu.table_schema
    join information_schema.referential_constraints rc
      on tc.constraint_name = rc.constraint_name and tc.table_schema = rc.constraint_schema
    where tc.constraint_type = 'FOREIGN KEY'
      and tc.table_schema = 'public'
      and ccu.table_name in ('posts', 'pulses', 'products')
      and tc.table_name in (
        'post_comments', 'post_emojis', 'post_applause', 'post_saves', 'post_reports',
        'pulse_likes',
        'product_likes', 'product_reviews', 'product_reports'
      )
      and rc.delete_rule <> 'CASCADE'
  loop
    execute format('alter table public.%I drop constraint %I', r.table_name, r.constraint_name);
    execute format(
      'alter table public.%I add constraint %I foreign key (%I) references public.%I(%I) on delete cascade',
      r.table_name, r.constraint_name, r.column_name, r.parent_table, r.parent_column
    );
    raise notice 'Set ON DELETE CASCADE on %.%', r.table_name, r.constraint_name;
  end loop;
end $$;
