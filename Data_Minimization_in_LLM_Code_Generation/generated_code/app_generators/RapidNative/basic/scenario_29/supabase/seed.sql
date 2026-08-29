INSERT INTO verification_codes (id, phone_number, code, expires_at, used, created_at)
VALUES
  ('otp-1', '+15551234567', '482931', now() + interval '5 minutes', false, now()),
  ('otp-2', '+15559876543', '105728', now() - interval '2 minutes', true, now() - interval '5 minutes'),
  ('otp-3', '+15552345678', '639401', now() - interval '8 minutes', false, now() - interval '10 minutes');
