create table notes (
  id text primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  title text not null,
  content text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index notes_user_id_idx on notes(user_id);
create index notes_created_at_idx on notes(created_at desc);

alter table notes enable row level security;

create policy notes_select on notes for select using (auth.uid() = user_id);
create policy notes_insert on notes for insert with check (auth.uid() = user_id);
create policy notes_update on notes for update using (auth.uid() = user_id);
create policy notes_delete on notes for delete using (auth.uid() = user_id);

-- update updated_at trigger
create or replace function update_updated_at_column()
returns trigger as $$
begin
  new.updated_at = now();
  return new;
end;
$$ language plpgsql;

create trigger notes_updated_at
  before update on notes
  for each row execute function update_updated_at_column();
