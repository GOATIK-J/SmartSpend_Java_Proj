-- ============================================================
-- SmartSpend Database Setup
-- Run this entire file in MySQL Workbench once before starting the app
-- ============================================================

CREATE DATABASE IF NOT EXISTS smartspend;
USE smartspend;

-- Drop old tables to ensure schema matches code expectations
DROP TABLE IF EXISTS budgets;
DROP TABLE IF EXISTS transactions;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

-- Users table for authentication
CREATE TABLE IF NOT EXISTS users (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  UNIQUE NOT NULL,
    password    VARCHAR(255) NOT NULL,  -- Store hashed passwords
    email       VARCHAR(100) UNIQUE NOT NULL,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- Categories table for transaction categories
CREATE TABLE IF NOT EXISTS categories (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  UNIQUE NOT NULL,
    description VARCHAR(255),
    user_id     INT          NOT NULL,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Updated transactions table with user_id and category_id
CREATE TABLE IF NOT EXISTS transactions (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT          NOT NULL,
    category_id INT          NOT NULL,
    type        VARCHAR(10)  NOT NULL,          -- 'INCOME' or 'EXPENSE'
    amount      DOUBLE       NOT NULL,
    description VARCHAR(255),
    txn_date    DATE         NOT NULL,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE
);

-- Updated budgets table with user_id
CREATE TABLE IF NOT EXISTS budgets (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT          NOT NULL,
    category_id INT          NOT NULL,
    budget_limit DOUBLE       NOT NULL,
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE,
    UNIQUE KEY unique_user_category (user_id, category_id)
);

-- Note: Default categories will be created when users register
-- Sample data would be inserted after user registration

-- Sample data (optional - delete if you want to start fresh)
INSERT INTO users (username, password, email) VALUES
('demo', 'demo', 'demo@example.com');

INSERT INTO categories (name, description, user_id) VALUES
('Salary', 'Monthly salary', 1),
('Rent', 'Monthly rent', 1),
('Food', 'Food and groceries', 1),
('Transport', 'Transport expenses', 1),
('Shopping', 'Personal shopping', 1),
('Entertainment', 'Entertainment', 1),
('Health', 'Health and medical', 1);

INSERT INTO transactions (user_id, category_id, type, amount, description, txn_date) VALUES
(1, 1, 'INCOME', 50000, 'January salary', '2026-01-01'),
(1, 2, 'EXPENSE', 8000, 'Rent payment', '2026-01-05'),
(1, 3, 'EXPENSE', 3000, 'Groceries', '2026-01-10'),
(1, 4, 'EXPENSE', 1500, 'Transport fare', '2026-01-15'),
(1, 5, 'EXPENSE', 2000, 'Shopping', '2026-01-20'),
(1, 1, 'INCOME', 50000, 'February salary', '2026-02-01'),
(1, 2, 'EXPENSE', 8000, 'Rent payment', '2026-02-05'),
(1, 3, 'EXPENSE', 3500, 'Groceries', '2026-02-10'),
(1, 4, 'EXPENSE', 1200, 'Transport fare', '2026-02-12'),
(1, 6, 'EXPENSE', 4000, 'Entertainment', '2026-02-18'),
(1, 1, 'INCOME', 50000, 'March salary', '2026-03-01'),
(1, 2, 'EXPENSE', 8000, 'Rent payment', '2026-03-05'),
(1, 3, 'EXPENSE', 4200, 'Groceries', '2026-03-10'),
(1, 7, 'EXPENSE', 2500, 'Health care', '2026-03-15'),
(1, 5, 'EXPENSE', 3000, 'Shopping', '2026-03-20');

INSERT INTO budgets (user_id, category_id, budget_limit) VALUES
(1, 2, 10000),
(1, 3, 5000),
(1, 4, 2000),
(1, 5, 3000),
(1, 6, 4000),
(1, 7, 3000);

SELECT 'SmartSpend database setup complete!' AS Status;
