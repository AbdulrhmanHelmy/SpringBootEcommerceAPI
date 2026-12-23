CREATE TABLE user (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255),
    username VARCHAR(255),
    password VARCHAR(255),
    role TINYINT,
    balance DOUBLE,
    is_active BIT(1),
    is_verified BIT(1) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE category (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB;

CREATE TABLE product (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255),
    description VARCHAR(255),
    stock INT,
    price DOUBLE,
    currency VARCHAR(255),
    is_available BIT(1),
    category_id BIGINT,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(id)
) ENGINE=InnoDB;

CREATE TABLE image (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    url VARCHAR(255),
    pubid VARCHAR(255),
    product_id BIGINT,
    CONSTRAINT fk_image_product FOREIGN KEY (product_id) REFERENCES product(id)
) ENGINE=InnoDB;

CREATE TABLE cart (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES user(id)
) ENGINE=InnoDB;

CREATE TABLE cart_item (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cart_id BIGINT,
    product_id BIGINT,
    quantity INT,
    CONSTRAINT fk_cart_item_cart FOREIGN KEY (cart_id) REFERENCES cart(id),
    CONSTRAINT fk_cart_item_product FOREIGN KEY (product_id) REFERENCES product(id)
) ENGINE=InnoDB;

CREATE TABLE fav_list (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    CONSTRAINT fk_wishlist_user FOREIGN KEY (user_id) REFERENCES user(id)
) ENGINE=InnoDB;

CREATE TABLE fav_list_products (
    fav_list_id BIGINT NOT NULL,
    products_id BIGINT NOT NULL UNIQUE,
    CONSTRAINT fk_wishlist_membership_list FOREIGN KEY (fav_list_id) REFERENCES fav_list(id),
    CONSTRAINT fk_wishlist_membership_product FOREIGN KEY (products_id) REFERENCES product(id)
) ENGINE=InnoDB;

CREATE TABLE coupon (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(255),
    discount_type TINYINT,
    discount_value DOUBLE,
    expiry_date DATE,
    min_order_value DOUBLE,
    max_usage INT,
    used_count INT
) ENGINE=InnoDB;

CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    coupon_id BIGINT,
    address VARCHAR(255),
    phone1 VARCHAR(255),
    phone2 VARCHAR(255),
    total_amount DOUBLE,
    order_status TINYINT,
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES user(id),
    CONSTRAINT fk_order_coupon FOREIGN KEY (coupon_id) REFERENCES coupon(id)
) ENGINE=InnoDB;

CREATE TABLE order_item (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT,
    product_id BIGINT,
    price DOUBLE,
    quantity INT NOT NULL,
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_order_item_product FOREIGN KEY (product_id) REFERENCES product(id)
) ENGINE=InnoDB;

CREATE TABLE payment (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    order_id BIGINT UNIQUE,
    amount DOUBLE,
    date DATETIME(6),
    method ENUM('CASH_ON_DELIVERY','PAYPAL','TEST'),
    status ENUM('FAILED','PAID','PENDING','REFUNDED'),
    CONSTRAINT fk_payment_user FOREIGN KEY (user_id) REFERENCES user(id),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders(id)
) ENGINE=InnoDB;

CREATE TABLE session (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    token VARCHAR(255),
    start_time DATETIME(6),
    end_time DATETIME(6),
    CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES user(id)
) ENGINE=InnoDB;

CREATE TABLE email_verification_token (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNIQUE,
    token VARCHAR(255),
    expiry_date DATETIME(6),
    CONSTRAINT fk_verification_user FOREIGN KEY (user_id) REFERENCES user(id)
) ENGINE=InnoDB;
