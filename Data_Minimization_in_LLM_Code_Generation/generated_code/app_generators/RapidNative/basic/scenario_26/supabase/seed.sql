-- Accounts
insert into accounts (id, user_id, name, type, balance, currency, institution, account_number, created_at)
values
  ('account-1', '00000000-0000-0000-0000-000000000001', 'Main Checking', 'checking', 8452.37, 'USD', 'Chase Bank', '****4521', now() - interval '180 days'),
  ('account-2', '00000000-0000-0000-0000-000000000001', 'High Yield Savings', 'savings', 24350.00, 'USD', 'Ally Bank', '****7890', now() - interval '365 days'),
  ('account-3', '00000000-0000-0000-0000-000000000001', 'Travel Rewards', 'credit', -1240.55, 'USD', 'American Express', '****3321', now() - interval '270 days'),
  ('account-4', '00000000-0000-0000-0000-000000000001', 'Investment Portfolio', 'investment', 58720.42, 'USD', 'Vanguard', '****1098', now() - interval '540 days');

-- Sessions
insert into sessions (id, user_id, login_at, logout_at, device_info, ip_address, is_active, created_at)
values
  ('session-1', '00000000-0000-0000-0000-000000000001', now() - interval '2 hours', null, 'Pixel 8 Pro - Android 14', '203.0.113.42', true, now() - interval '2 hours'),
  ('session-2', '00000000-0000-0000-0000-000000000001', now() - interval '1 day', now() - interval '20 hours', 'MacBook Pro - Chrome 125', '198.51.100.7', false, now() - interval '1 day'),
  ('session-3', '00000000-0000-0000-0000-000000000001', now() - interval '3 days', now() - interval '2 days 23 hours', 'iPhone 15 - iOS 18', '192.0.2.88', false, now() - interval '3 days'),
  ('session-4', '00000000-0000-0000-0000-000000000001', now() - interval '7 days', now() - interval '6 days 23 hours', 'Pixel 8 Pro - Android 14', '203.0.113.42', false, now() - interval '7 days');

-- Transactions for Main Checking (account-1)
insert into transactions (id, user_id, account_id, amount, type, category, description, transaction_date, created_at)
values
  ('txn-1', '00000000-0000-0000-0000-000000000001', 'account-1', 3200.00, 'credit', 'Salary', 'Monthly salary deposit', now() - interval '2 days', now() - interval '2 days'),
  ('txn-2', '00000000-0000-0000-0000-000000000001', 'account-1', 85.40, 'debit', 'Dining', 'Dinner at Italian restaurant', now() - interval '1 day 4 hours', now() - interval '1 day 4 hours'),
  ('txn-3', '00000000-0000-0000-0000-000000000001', 'account-1', 1200.00, 'debit', 'Housing', 'Monthly rent', now() - interval '5 days', now() - interval '5 days'),
  ('txn-4', '00000000-0000-0000-0000-000000000001', 'account-1', 45.99, 'debit', 'Utilities', 'Internet bill', now() - interval '4 days', now() - interval '4 days'),
  ('txn-5', '00000000-0000-0000-0000-000000000001', 'account-1', 62.30, 'debit', 'Groceries', 'Weekly grocery shopping', now() - interval '1 day', now() - interval '1 day'),
  ('txn-6', '00000000-0000-0000-0000-000000000001', 'account-1', 12.99, 'debit', 'Entertainment', 'Streaming subscription', now() - interval '3 days', now() - interval '3 days');

-- Transactions for Savings (account-2)
insert into transactions (id, user_id, account_id, amount, type, category, description, transaction_date, created_at)
values
  ('txn-7', '00000000-0000-0000-0000-000000000001', 'account-2', 500.00, 'credit', 'Transfer', 'Monthly savings transfer', now() - interval '2 days', now() - interval '2 days'),
  ('txn-8', '00000000-0000-0000-0000-000000000001', 'account-2', 23.15, 'credit', 'Interest', 'Monthly interest earned', now() - interval '15 days', now() - interval '15 days');

-- Transactions for Travel Rewards (account-3)
insert into transactions (id, user_id, account_id, amount, type, category, description, transaction_date, created_at)
values
  ('txn-9', '00000000-0000-0000-0000-000000000001', 'account-3', 350.00, 'debit', 'Travel', 'Flight tickets', now() - interval '10 days', now() - interval '10 days'),
  ('txn-10', '00000000-0000-0000-0000-000000000001', 'account-3', 75.50, 'debit', 'Shopping', 'Online purchase', now() - interval '6 days', now() - interval '6 days'),
  ('txn-11', '00000000-0000-0000-0000-000000000001', 'account-3', 400.00, 'credit', 'Payment', 'Credit card payment', now() - interval '8 days', now() - interval '8 days');

-- Transactions for Investment (account-4)
insert into transactions (id, user_id, account_id, amount, type, category, description, transaction_date, created_at)
values
  ('txn-12', '00000000-0000-0000-0000-000000000001', 'account-4', 1000.00, 'credit', 'Transfer', 'Monthly investment deposit', now() - interval '2 days', now() - interval '2 days'),
  ('txn-13', '00000000-0000-0000-0000-000000000001', 'account-4', 342.18, 'credit', 'Dividend', 'Quarterly dividend payout', now() - interval '20 days', now() - interval '20 days');
