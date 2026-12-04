-- Sample data for manual testing
-- Run after schema.sql:  mysql -u root -p < database/sample_data.sql

USE expense_tracker;

INSERT INTO transactions (type, amount, category, description, transaction_date) VALUES
('INCOME',  45000.00, 'Salary',        'November salary',        '2026-11-01'),
('EXPENSE', 12000.00, 'Rent',          'Room rent',              '2026-11-02'),
('EXPENSE',   850.50, 'Food',          'Groceries',              '2026-11-05'),
('EXPENSE',  1200.00, 'Travel',        'Bus pass',               '2026-11-06'),
('EXPENSE',  2499.00, 'Shopping',      'Shoes',                  '2026-11-12'),
('EXPENSE',   399.00, 'Entertainment', 'Movie tickets',          '2026-11-15'),
('EXPENSE',  3500.00, 'Education',     'Online Java course',     '2026-11-20'),
('INCOME',  45000.00, 'Salary',        'December salary',        '2026-12-01'),
('EXPENSE', 12000.00, 'Rent',          'Room rent',              '2026-12-02'),
('EXPENSE',   640.00, 'Food',          'Restaurant dinner',      '2026-12-03');
