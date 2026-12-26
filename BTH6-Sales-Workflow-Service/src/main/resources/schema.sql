CREATE TABLE IF NOT EXISTS checkouts (
 idempotency_key VARCHAR(128) PRIMARY KEY,
 customer_name VARCHAR(150) NOT NULL,
 customer_email VARCHAR(254) NOT NULL,
 actor VARCHAR(150) NOT NULL,
 items_json TEXT NOT NULL,
 status VARCHAR(40) NOT NULL,
 order_id BIGINT,
 report_id BIGINT,
 error_message VARCHAR(2000),
 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
