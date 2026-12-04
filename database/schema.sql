-- Expense Tracker database schema
-- Run once:  mysql -u root -p < database/schema.sql

CREATE DATABASE IF NOT EXISTS expense_tracker;
USE expense_tracker;

DROP TABLE IF EXISTS transactions;

CREATE TABLE transactions (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    type             VARCHAR(10)    NOT NULL,
    amount           DECIMAL(10, 2) NOT NULL,
    category         VARCHAR(20)    NOT NULL,
    description      VARCHAR(255),
    transaction_date DATE           NOT NULL,

    -- Basic rules enforced by the database itself (MySQL 8.0.16+ enforces CHECK)
    CONSTRAINT chk_type     CHECK (type IN ('INCOME', 'EXPENSE')),
    CONSTRAINT chk_amount   CHECK (amount > 0),
    CONSTRAINT chk_category CHECK (category IN
        ('Salary', 'Food', 'Travel', 'Rent', 'Shopping', 'Education', 'Entertainment', 'Other'))
);
