-- =============================================================
-- order_db - executed automatically by the mysql container
-- =============================================================

CREATE DATABASE IF NOT EXISTS order_db;
USE order_db;

CREATE TABLE IF NOT EXISTS orders (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    customer_name  VARCHAR(100)  NOT NULL,
    customer_email VARCHAR(150)  NOT NULL,
    total_amount   DECIMAL(12,2) NOT NULL,
    status         VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_orders_status (status),
    KEY idx_orders_customer_email (customer_email),
    CONSTRAINT chk_orders_status  CHECK (status IN ('PENDING','CONFIRMED','REJECTED')),
    CONSTRAINT chk_orders_amount  CHECK (total_amount >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS order_items (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    order_id   BIGINT        NOT NULL,
    product_id BIGINT        NOT NULL,
    quantity   INT           NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT chk_order_items_qty   CHECK (quantity   > 0),
    CONSTRAINT chk_order_items_price CHECK (unit_price >= 0),
    CONSTRAINT uq_order_items_order_product UNIQUE (order_id, product_id)
) ENGINE = InnoDB;
