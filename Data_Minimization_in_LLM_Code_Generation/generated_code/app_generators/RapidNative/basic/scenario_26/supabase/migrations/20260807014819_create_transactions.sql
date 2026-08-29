create table transactions (
  id text primary key,
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  account_id text not null references accounts(id) on delete cascade,
  amount numeric(12,2) not null,
  type text not null check (type in ('credit', 'debit')),
  category text,
  description text,
  transaction_date timestamptz not null default now(),
  created_at timestamptz not null default now()
);
create index transactions_user_id_idx on transactions(user_id);
create index transactions_account_id_idx on transactions(account_id);
alter table transactions enable row level security;
create policy transactions_select on transactions for select using (auth.uid() = user_id);
create policy transactions_insert on transactions for insert with check (auth.uid() = user_id);
create policy transactions_update on transactions for update using (auth.uid() = user_id);
create policy transactions_delete on transactions for delete using (auth.uid() = user_id);
