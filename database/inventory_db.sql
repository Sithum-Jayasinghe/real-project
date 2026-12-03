-- =============================================================
-- Smart Order Processing System - inventory_db
-- Execute this script in MySQL Workbench against localhost:3306
-- =============================================================

DROP SCHEMA IF EXISTS inventory_db;
CREATE SCHEMA inventory_db;
USE inventory_db;

-- -------------------------------------------------------------
-- products: catalog and stock levels
-- -------------------------------------------------------------
CREATE TABLE products (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    product_name      VARCHAR(150)  NOT NULL,
    description       VARCHAR(500)  NULL,
    price             DECIMAL(12,2) NOT NULL,
    available_quantity INT           NOT NULL,
    created_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                            ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_products_name UNIQUE (product_name),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_qty CHECK (available_quantity >= 0)
) ENGINE = InnoDB;

-- Name search / duplicate prevention support
CREATE INDEX idx_products_name ON products (product_name);

-- -------------------------------------------------------------
-- processed_orders: idempotency guard for Kafka event consumption
-- -------------------------------------------------------------
CREATE TABLE processed_orders (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    order_id     BIGINT      NOT NULL,
    result       VARCHAR(20) NOT NULL,
    processed_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_processed_orders_order UNIQUE (order_id),
    CONSTRAINT chk_processed_result CHECK (result IN ('CONFIRMED', 'REJECTED'))
) ENGINE = InnoDB;

CREATE INDEX idx_processed_orders_order ON processed_orders (order_id);

-- -------------------------------------------------------------
-- Optional: seed data so the API can be tested immediately
-- -------------------------------------------------------------
INSERT INTO products (product_name, description, price, available_quantity) VALUES
('Laptop Pro 15',   '15-inch laptop, 16GB RAM, 512GB SSD', 1250.00, 10),
('Wireless Mouse',  'Ergonomic 2.4GHz wireless mouse',       25.50, 100),
('USB-C Hub',       '7-in-1 USB-C hub with HDMI',            45.00,  50),
('Mechanical Keyboard', 'RGB backlit mechanical keyboard',   85.00,  30);

-- -------------------------------------------------------------
-- Inspection query for Workbench
-- -------------------------------------------------------------
-- SELECT * FROM products WHERE available_quantity > 0 ORDER BY product_name;
