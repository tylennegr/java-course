CREATE DATABASE IF NOT EXISTS finance_course CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE finance_course;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    initial_balance DECIMAL(18, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_accounts_user_name UNIQUE (user_id, name)
);

CREATE TABLE IF NOT EXISTS categories (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    kind ENUM('INCOME', 'EXPENSE') NOT NULL,
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_categories_user_kind_name UNIQUE (user_id, kind, name)
);

CREATE TABLE IF NOT EXISTS finance_transactions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    kind ENUM('INCOME', 'EXPENSE') NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    occurred_on DATE NOT NULL,
    note VARCHAR(500),
    CONSTRAINT fk_transactions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES accounts(id) ON DELETE CASCADE,
    CONSTRAINT fk_transactions_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE,
    CONSTRAINT chk_transactions_amount CHECK (amount > 0),
    INDEX ix_transactions_user_date (user_id, occurred_on),
    INDEX ix_transactions_category_date (category_id, occurred_on)
);

CREATE TABLE IF NOT EXISTS budgets (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    month_start DATE NOT NULL,
    limit_amount DECIMAL(18, 2) NOT NULL,
    CONSTRAINT fk_budgets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_budgets_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE,
    CONSTRAINT uq_budgets_user_category_month UNIQUE (user_id, category_id, month_start),
    CONSTRAINT chk_budgets_limit CHECK (limit_amount > 0)
);

CREATE TABLE IF NOT EXISTS assets (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ticker VARCHAR(30) NOT NULL,
    board VARCHAR(20) NOT NULL,
    name VARCHAR(255) NOT NULL,
    asset_type ENUM('STOCK', 'BOND', 'FUND') NOT NULL,
    CONSTRAINT uq_assets_ticker_board UNIQUE (ticker, board)
);

CREATE TABLE IF NOT EXISTS positions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    quantity DECIMAL(18, 6) NOT NULL,
    average_purchase_price DECIMAL(18, 4) NOT NULL,
    CONSTRAINT fk_positions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_positions_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    CONSTRAINT uq_positions_user_asset UNIQUE (user_id, asset_id),
    CONSTRAINT chk_positions_quantity CHECK (quantity > 0),
    CONSTRAINT chk_positions_price CHECK (average_purchase_price >= 0)
);

CREATE TABLE IF NOT EXISTS quotes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    asset_id BIGINT NOT NULL,
    quoted_at DATETIME NOT NULL,
    price DECIMAL(18, 4) NOT NULL,
    CONSTRAINT fk_quotes_asset FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE,
    CONSTRAINT uq_quotes_asset_time UNIQUE (asset_id, quoted_at),
    CONSTRAINT chk_quotes_price CHECK (price >= 0)
);

CREATE TABLE IF NOT EXISTS investment_plans (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    initial_capital DECIMAL(18, 2) NOT NULL,
    monthly_contribution DECIMAL(18, 2) NOT NULL,
    months INT NOT NULL,
    annual_return_rate DECIMAL(8, 4) NOT NULL,
    annual_inflation_rate DECIMAL(8, 4) NOT NULL,
    nominal_result DECIMAL(18, 2) NOT NULL,
    real_result DECIMAL(18, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_plans_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_plans_capital CHECK (initial_capital >= 0),
    CONSTRAINT chk_plans_contribution CHECK (monthly_contribution >= 0),
    CONSTRAINT chk_plans_months CHECK (months > 0)
);
