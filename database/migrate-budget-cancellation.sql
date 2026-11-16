-- Existing installations: run once before deploying budget cancellation support.
-- mysql -u <user> -p finance_course < database/migrate-budget-cancellation.sql
-- Existing limits remain active; their dates and amounts are unchanged.
USE finance_course;
ALTER TABLE budgets ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE AFTER limit_amount;
