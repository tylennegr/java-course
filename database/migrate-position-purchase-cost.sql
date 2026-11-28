-- Existing installations: stop the application and run once before deploying.
-- mysql -u <user> -p finance_course < database/migrate-position-purchase-cost.sql
USE finance_course;

ALTER TABLE positions ADD COLUMN purchase_cost DECIMAL(36, 10) NULL AFTER quantity;

UPDATE positions
SET purchase_cost = quantity * average_purchase_price,
    updated_at = updated_at;

ALTER TABLE positions
    MODIFY COLUMN purchase_cost DECIMAL(36, 10) NOT NULL,
    /*!80016 DROP CHECK chk_positions_price, */
    DROP COLUMN average_purchase_price,
    ADD CONSTRAINT chk_positions_purchase_cost CHECK (purchase_cost >= 0);
