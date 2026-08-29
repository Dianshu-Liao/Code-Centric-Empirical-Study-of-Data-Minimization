-- Seed data. Applied after migrations, by `supabase db reset` / `tinbase` on a fresh database.
--
-- Runs as the migration role, so it bypasses RLS. That is convenient and also a trap: rows with no
-- owner are invisible to every user once an owner policy exists (`auth.uid() = user_id`), and the
-- app then looks broken while the data sits in the table. So anything owner-scoped must be stamped
-- with a real auth.users id.
--
-- The demo user below exists so seeded rows have an owner to belong to. Keep the uuid stable —
-- seeds reference it, and regenerating it orphans every seeded row. In the editor preview this
-- user is signed in automatically (the editor sets a password on it at boot), so seeded rows are
-- what the preview actually shows.

insert into auth.users (id, email)
values ('00000000-0000-0000-0000-000000000001', 'demo@rapidnative.com')
on conflict (id) do nothing;

-- Table seeds go below, e.g.
--   insert into workouts (id, user_id, title) values
--     ('workout-1', '00000000-0000-0000-0000-000000000001', 'Morning run');
-- Use stable string ids ('workout-1'): rapidnative.json dynamic-route defaults point at them.
