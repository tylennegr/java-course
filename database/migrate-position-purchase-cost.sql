-- Existing installations: stop the application and run once before deploying.
-- mysql -u <user> -p finance_course < database/migrate-position-purchase-cost.sql
USE finance_course;

ALTER TABLE positions ADD COLUMN purchase_cost DECIMAL(36, 10) NULL AFTER quantity;

-- Older databases may not have the automatically updated timestamp.
SET @backfill_purchase_cost = CONCAT(
    'UPDATE positions SET purchase_cost = quantity * average_purchase_price',
    IF(EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'positions' AND COLUMN_NAME = 'updated_at'
    ), ', updated_at = updated_at', '')
);
PREPARE backfill_purchase_cost FROM @backfill_purchase_cost;
EXECUTE backfill_purchase_cost;
DEALLOCATE PREPARE backfill_purchase_cost;

ALTER TABLE positions
    MODIFY COLUMN purchase_cost DECIMAL(36, 10) NOT NULL,
    /*!80016 DROP CHECK chk_positions_price, */
    DROP COLUMN average_purchase_price,
    ADD CONSTRAINT chk_positions_purchase_cost CHECK (purchase_cost >= 0);
