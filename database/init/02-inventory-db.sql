-- =============================================================
-- inventory_db - executed automatically by the mysql container
-- =============================================================

CREATE DATABASE IF NOT EXISTS inventory_db;
USE inventory_db;

CREATE TABLE IF NOT EXISTS products (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    product_name       VARCHAR(150)  NOT NULL,
    description        VARCHAR(500)  NULL,
    price              DECIMAL(12,2) NOT NULL,
    available_quantity INT           NOT NULL,
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_products_name (product_name),
    CONSTRAINT chk_products_price CHECK (price >= 0),
    CONSTRAINT chk_products_qty   CHECK (available_quantity >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS processed_orders (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    order_id     BIGINT      NOT NULL,
    result       VARCHAR(20) NOT NULL,
    processed_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_processed_orders_order (order_id),
    KEY idx_processed_orders_order (order_id),
    CONSTRAINT chk_processed_result CHECK (result IN ('CONFIRMED','REJECTED'))
) ENGINE = InnoDB;

-- Seed data - INSERT IGNORE skips duplicates on the unique product_name key
INSERT IGNORE INTO products (product_name, description, price, available_quantity) VALUES
('Laptop Pro 15',       '15-inch laptop, 16GB RAM, 512GB SSD', 1250.00, 10),
('Wireless Mouse',      'Ergonomic 2.4GHz wireless mouse',       25.50, 100),
('USB-C Hub',           '7-in-1 USB-C hub with HDMI',            45.00,  50),
('Mechanical Keyboard', 'RGB backlit mechanical keyboard',        85.00,  30);
