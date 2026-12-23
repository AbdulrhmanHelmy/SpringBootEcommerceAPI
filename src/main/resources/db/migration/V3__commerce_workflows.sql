ALTER TABLE product ADD sku VARCHAR(64), ADD slug VARCHAR(120);
UPDATE product SET sku=CONCAT('SKU-',id), slug=CONCAT('product-',id);
ALTER TABLE product MODIFY sku VARCHAR(64) NOT NULL, MODIFY slug VARCHAR(120) NOT NULL,
    ADD UNIQUE KEY uk_product_sku(sku), ADD UNIQUE KEY uk_product_slug(slug);
ALTER TABLE orders ADD checkout_key VARCHAR(128), ADD checkout_fingerprint VARCHAR(64),
    ADD tracking_number VARCHAR(100), ADD UNIQUE KEY uk_checkout_key(user_id,checkout_key);
CREATE TABLE inventory_movement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    quantity_delta INT NOT NULL,
    stock_after INT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CHECK (stock_after>=0),
    INDEX ix_movement_product(product_id,id)
);
INSERT INTO inventory_movement(product_id,quantity_delta,stock_after,reason,created_at,updated_at)
SELECT id,stock,stock,'BASELINE',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6) FROM product;
CREATE TABLE shipping_address (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    label VARCHAR(80) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    FOREIGN KEY(user_id) REFERENCES user(id),
    INDEX ix_address_owner(user_id,id)
);
CREATE TABLE image_cleanup (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    public_id VARCHAR(255) NOT NULL,
    attempts INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CHECK(attempts >= 0)
);
ALTER TABLE orders MODIFY order_status ENUM('NEW','PROCESSING','SHIPPED','DELIVERED','CANCELED','RETURNED') NOT NULL;
