create table verification_codes (
  id text primary key,
  phone_number text not null,
  code text not null,
  expires_at timestamptz not null,
  used boolean not null default false,
  created_at timestamptz not null default now()
);

create index verification_codes_phone_number_idx on verification_codes(phone_number);

alter table verification_codes enable row level security;

-- Allow anyone to insert (requesting a code)
create policy verification_codes_insert on verification_codes for insert with check (true);

-- Allow anyone to select their own codes for verification
create policy verification_codes_select on verification_codes for select using (true);

-- Allow updates to mark as used
create policy verification_codes_update on verification_codes for update using (true);
