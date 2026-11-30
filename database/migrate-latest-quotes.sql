-- Existing installations: stop the application and back up the database.
-- Run once before deploying the updated application.
-- mysql -u <user> -p finance_course < database/migrate-latest-quotes.sql
USE finance_course;

DELETE q
FROM quotes q
LEFT JOIN (
    SELECT asset_id, MAX(quoted_at) AS latest_at
    FROM quotes
    WHERE price > 0
    GROUP BY asset_id
) latest ON latest.asset_id = q.asset_id
WHERE latest.asset_id IS NULL OR q.quoted_at <> latest.latest_at;

ALTER TABLE quotes
    DROP COLUMN id,
    DROP PRIMARY KEY,
    DROP INDEX uq_quotes_asset_time,
    ADD PRIMARY KEY (asset_id),
    /*!80016 DROP CHECK chk_quotes_price, */
    ADD CONSTRAINT chk_quotes_price CHECK (price > 0);
