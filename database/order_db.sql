-- =============================================================
-- Smart Order Processing System - order_db
-- Execute this script in MySQL Workbench against localhost:3306
-- =============================================================

DROP SCHEMA IF EXISTS order_db;
CREATE SCHEMA order_db;
USE order_db;

-- -------------------------------------------------------------
-- orders: one row per customer order
-- -------------------------------------------------------------
CREATE TABLE orders (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    customer_name VARCHAR(100) NOT NULL,
    customer_email VARCHAR(150) NOT NULL,
    total_amount  DECIMAL(12,2) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_orders_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED')),
    CONSTRAINT chk_orders_amount CHECK (total_amount >= 0),
    CONSTRAINT uq_orders_email_created
        UNIQUE (customer_email, id)
) ENGINE = InnoDB;

-- Status column is filtered on constantly (find PENDING orders, etc.)
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_customer_email ON orders (customer_email);

-- -------------------------------------------------------------
-- order_items: line items belonging to a single order
-- -------------------------------------------------------------
CREATE TABLE order_items (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    order_id   BIGINT        NOT NULL,
    product_id BIGINT        NOT NULL,   -- logical reference to inventory_db.products (no FK across services)
    quantity   INT           NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE CASCADE,
    CONSTRAINT chk_order_items_qty CHECK (quantity > 0),
    CONSTRAINT chk_order_items_price CHECK (unit_price >= 0),
    CONSTRAINT uq_order_items_order_product UNIQUE (order_id, product_id)
) ENGINE = InnoDB;

-- Speeds up "all items of one order" lookups
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_product ON order_items (product_id);

-- -------------------------------------------------------------
-- Useful join query (order + its items) for testing in Workbench
-- -------------------------------------------------------------
-- SELECT o.id, o.customer_name, o.status, oi.product_id, oi.quantity, oi.unit_price
-- FROM orders o
-- JOIN order_items oi ON oi.order_id = o.id
-- WHERE o.id = 1;
