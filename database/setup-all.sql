-- Run once in MySQL Workbench; no DROP or destructive commands.

-- BTH3-Product-Service
-- Run once in MySQL Workbench (or use the Docker Compose configuration).
CREATE DATABASE IF NOT EXISTS BTH3_PRODUCT
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE BTH3_PRODUCT;

CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(2000) NULL,
    price DECIMAL(15, 2) NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL
);

-- To verify:
-- SELECT * FROM BTH3_PRODUCT.products;


-- BTH4-Order-Service
-- Run in MySQL Workbench. The database is independent from BTH3_PRODUCT.
CREATE DATABASE IF NOT EXISTS BTH4_ORDER CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE BTH4_ORDER;

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(150) NOT NULL,
    customer_email VARCHAR(254) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    total_amount DECIMAL(18,2) NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    unit_price DECIMAL(18,2) NOT NULL,
    quantity INT NOT NULL,
    subtotal DECIMAL(18,2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders(id) ON DELETE CASCADE
);


-- BTH5-Report-Service
CREATE DATABASE IF NOT EXISTS BTH5_REPORT
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE BTH5_REPORT;

CREATE TABLE IF NOT EXISTS product_costs (
    product_id BIGINT PRIMARY KEY,
    unit_cost DECIMAL(15,2) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT chk_product_cost_nonnegative CHECK (unit_cost >= 0)
);

CREATE TABLE IF NOT EXISTS report_runs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    generated_at DATETIME(6) NOT NULL,
    catalog_products INT NOT NULL,
    total_orders INT NOT NULL,
    completed_orders INT NOT NULL,
    stock_quantity BIGINT NOT NULL,
    sold_quantity BIGINT NOT NULL,
    revenue DECIMAL(19,2) NOT NULL,
    cost DECIMAL(19,2) NOT NULL,
    profit DECIMAL(19,2) NOT NULL
);

CREATE TABLE IF NOT EXISTS report_product_rows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    in_catalog BOOLEAN NOT NULL,
    stock_quantity INT NULL,
    sold_quantity BIGINT NOT NULL,
    unit_cost DECIMAL(15,2) NULL,
    revenue DECIMAL(19,2) NOT NULL,
    cost DECIMAL(19,2) NOT NULL,
    profit DECIMAL(19,2) NOT NULL,
    CONSTRAINT fk_product_report FOREIGN KEY (report_id) REFERENCES report_runs(id) ON DELETE CASCADE,
    INDEX idx_product_report (report_id, product_id)
);

CREATE TABLE IF NOT EXISTS report_order_rows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    order_status VARCHAR(20) NOT NULL,
    order_created_at DATETIME(6) NULL,
    order_value DECIMAL(19,2) NOT NULL,
    counted_as_sale BOOLEAN NOT NULL,
    sold_quantity BIGINT NOT NULL,
    revenue DECIMAL(19,2) NOT NULL,
    cost DECIMAL(19,2) NOT NULL,
    profit DECIMAL(19,2) NOT NULL,
    CONSTRAINT fk_order_report FOREIGN KEY (report_id) REFERENCES report_runs(id) ON DELETE CASCADE,
    INDEX idx_order_report (report_id, order_id)
);

CREATE TABLE IF NOT EXISTS report_order_item_rows (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_row_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15,2) NOT NULL,
    unit_cost DECIMAL(15,2) NULL,
    order_value DECIMAL(19,2) NOT NULL,
    recognized_revenue DECIMAL(19,2) NOT NULL,
    recognized_cost DECIMAL(19,2) NOT NULL,
    CONSTRAINT fk_order_item_report FOREIGN KEY (order_row_id) REFERENCES report_order_rows(id) ON DELETE CASCADE
);


-- BTH6-Sales-Workflow-Service
CREATE DATABASE IF NOT EXISTS BTH6_WORKFLOW CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE BTH6_WORKFLOW;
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

