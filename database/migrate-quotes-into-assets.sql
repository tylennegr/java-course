-- Stop the application, back up the database, and run before deploying.
-- Run without --force so that a failed copy stops before DROP TABLE.
-- mysql -u <user> -p finance_course < database/migrate-quotes-into-assets.sql
USE finance_course;

-- The column check allows a retry if the script stopped after ALTER TABLE.
SET @add_quote_columns = IF(EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'assets' AND COLUMN_NAME = 'quoted_at'
), 'DO 0', CONCAT(
    'ALTER TABLE assets ADD COLUMN price DECIMAL(18, 4) NULL, ADD COLUMN quoted_at DATETIME NULL'
    /*!80016 , ', ADD CONSTRAINT chk_assets_quote CHECK (
        (price IS NULL AND quoted_at IS NULL)
        OR (price IS NOT NULL AND price > 0 AND quoted_at IS NOT NULL)
    )' */
));
PREPARE add_quote_columns FROM @add_quote_columns;
EXECUTE add_quote_columns;
DEALLOCATE PREPARE add_quote_columns;

-- Accept both the historical table and the table with one quote per asset.
SET @copy_quotes = IF(EXISTS (
    SELECT 1 FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quotes'
), '
    UPDATE assets a
    JOIN (
        SELECT asset_id, MAX(quoted_at) AS quoted_at
        FROM quotes
        WHERE price > 0
        GROUP BY asset_id
    ) latest ON latest.asset_id = a.id
    JOIN quotes q ON q.asset_id = latest.asset_id AND q.quoted_at = latest.quoted_at
    SET a.price = q.price, a.quoted_at = q.quoted_at
    WHERE a.quoted_at IS NULL OR a.quoted_at < q.quoted_at
', 'DO 0');
PREPARE copy_quotes FROM @copy_quotes;
EXECUTE copy_quotes;
DEALLOCATE PREPARE copy_quotes;

DROP TABLE IF EXISTS quotes;
