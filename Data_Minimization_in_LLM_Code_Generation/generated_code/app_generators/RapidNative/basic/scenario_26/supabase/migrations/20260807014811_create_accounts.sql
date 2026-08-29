create table accounts (
  id text primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  name text not null,
  type text not null check (type in ('checking', 'savings', 'credit', 'investment')),
  balance numeric(12,2) not null default 0,
  currency text not null default 'USD',
  institution text,
  account_number text,
  created_at timestamptz not null default now()
);
create index accounts_user_id_idx on accounts(user_id);
alter table accounts enable row level security;
create policy accounts_select on accounts for select using (auth.uid() = user_id);
create policy accounts_insert on accounts for insert with check (auth.uid() = user_id);
create policy accounts_update on accounts for update using (auth.uid() = user_id);
create policy accounts_delete on accounts for delete using (auth.uid() = user_id);
