insert into notes (id, user_id, title, content, created_at, updated_at)
values
  ('note-1', '00000000-0000-0000-0000-000000000001', 'Bank Account Details', 'Bank: Chase\nAccount: ****1234\nRouting: 021000021\n\nPIN reminder: anniversary + 42', now() - interval '5 days', now() - interval '5 days'),
  ('note-2', '00000000-0000-0000-0000-000000000001', 'Door Code', 'Front door: 4729#\nGarage: 8361\n\nChanges every 90 days. Next change: July 15.', now() - interval '3 days', now() - interval '3 days'),
  ('note-3', '00000000-0000-0000-0000-000000000001', 'WiFi Passwords', 'Home 2.4G: WinterFrost2024\nHome 5G: WinterFrost2024_5G\nGuest: WelcomeGuest123', now() - interval '1 day', now() - interval '1 day'),
  ('note-4', '00000000-0000-0000-0000-000000000001', 'Safe Combination', 'Left: 32\nRight: 17\nLeft: 08\n\nStored in bedroom closet behind the mirror.', now() - interval '8 hours', now() - interval '8 hours'),
  ('note-5', '00000000-0000-0000-0000-000000000001', 'Passport Info', 'Number: C12345678\nIssued: March 2023\nExpires: March 2033\n\nDigital copy in Photos > Documents album.', now() - interval '2 hours', now() - interval '2 hours');
