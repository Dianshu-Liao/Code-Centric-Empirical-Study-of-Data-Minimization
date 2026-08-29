create table sessions (
  id text primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  login_at timestamptz not null default now(),
  logout_at timestamptz,
  device_info text,
  ip_address text,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);
create index sessions_user_id_idx on sessions(user_id);
alter table sessions enable row level security;
create policy sessions_select on sessions for select using (auth.uid() = user_id);
create policy sessions_insert on sessions for insert with check (auth.uid() = user_id);
create policy sessions_update on sessions for update using (auth.uid() = user_id);
create policy sessions_delete on sessions for delete using (auth.uid() = user_id);
